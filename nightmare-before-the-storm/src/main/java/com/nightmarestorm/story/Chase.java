package com.nightmarestorm.story;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.creature.NightmareMonster;
import com.nightmarestorm.network.ChasePayload;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.world.blueprint.CathedralBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;

import java.util.*;
import java.util.function.Supplier;

/**
 * Scripted chases. A pack is set loose behind the party and the party runs for a goal. Progress is how much
 * of the distance to the goal the furthest runner has covered; at {@link #HANDOFF} (95%) the chase hands off
 * to a cinematic that finishes the escape (the pursuers are staged at the threshold for the shot), so the
 * last stretch is always the camera's, never a lost race at the door.
 *
 * Pursuers are rubber-banded: they surge when far behind and ease off when right on someone's heels, so the
 * chase stays tense without being decided by pathfinding luck. One chase runs at a time; it lives only in
 * memory, so a server restart mid-chase simply lets it trigger again.
 */
public final class Chase {
    public static final float HANDOFF = 0.95f;
    private static final ResourceLocation SPEED_ID = NightmareStorm.id("chase_speed");

    /** A chase: who runs from what, to where, and which cinematic takes over at the end. */
    public record Def(String id, Supplier<EntityType<? extends NightmareMonster>> pursuer, int count, int maxTicks,
                      String cinematic, Supplier<BlockPos> goal) {}

    /** The drowned village's hollowed folk run the party down to the cathedral doors. */
    public static final Def CATHEDRAL_RUN = new Def("cathedral_run", () -> ModEntities.HOLLOW_VILLAGER.get(), 5, 20 * 90,
            "sanctuary", () -> CampaignData.cathedralWorld(CathedralBlueprint.ENTRANCE));

    public static final Map<String, Def> DEFS = Map.of(CATHEDRAL_RUN.id(), CATHEDRAL_RUN);

    private static final class Active {
        Def def;
        ServerLevel level;
        final Set<UUID> runners = new HashSet<>();
        final List<NightmareMonster> pursuers = new ArrayList<>();
        Vec3 start, goal;
        double length;
        float progress;
        int ticks;
    }

    private static Active active;

    public static boolean running() { return active != null; }
    public static int pursuerCount() { return active == null ? 0 : active.pursuers.size(); }
    public static float progress() { return active == null ? 0 : active.progress; }
    public static String describe() { return active == null ? "none" : active.def.id() + " " + Math.round(active.progress * 100) + "% t=" + active.ticks + " pack=" + active.pursuers.size(); }

    /** Starts {@code def} for every player near {@code trigger}. Returns false if a chase is already on. */
    public static boolean start(Def def, ServerPlayer trigger) {
        if (active != null) return false;
        Active a = new Active();
        a.def = def;
        a.level = trigger.serverLevel();
        a.start = trigger.position();
        a.goal = Vec3.atBottomCenterOf(def.goal().get());
        a.length = Math.max(16, horiz(a.start, a.goal));
        for (ServerPlayer p : a.level.players()) {
            if (p.distanceTo(trigger) < 48 && p.isAlive() && !p.isSpectator()) a.runners.add(p.getUUID());
        }
        // Behind the party: away from the goal, spread in an arc so they come from more than one direction.
        Vec3 back = a.start.subtract(a.goal).multiply(1, 0, 1).normalize();
        for (int i = 0; i < def.count(); i++) {
            double ang = (i - (def.count() - 1) / 2.0) * 0.35;
            Vec3 dir = back.yRot((float) ang);
            Vec3 at = a.start.add(dir.scale(22 + a.level.random.nextInt(6)));
            NightmareMonster m = spawnOnGround(a.level, def.pursuer().get(), at);
            if (m != null) a.pursuers.add(m);
        }
        active = a;
        NightmareStorm.LOG.info("Chase {} started: {} runner(s), {} pursuer(s), {} blocks to go", def.id(), a.runners.size(), a.pursuers.size(), (int) a.length);
        a.level.playSound(null, BlockPos.containing(a.start), ModSounds.EVT_STING.get(), SoundSource.HOSTILE, 1.2f, 0.7f);
        for (ServerPlayer p : runners(a)) {
            ModNetwork.send(p, new ChasePayload(true, 0, 0.5f));
            p.serverLevel().playSound(null, a.pursuers.isEmpty() ? p.blockPosition() : a.pursuers.get(0).blockPosition(),
                    ModSounds.HOLLOW_GROAN.get(), SoundSource.HOSTILE, 2.5f, 0.6f);
        }
        return true;
    }

    public static void tick() {
        Active a = active;
        if (a == null) return;
        a.ticks++;
        List<ServerPlayer> runners = runners(a);
        runners.removeIf(p -> !p.isAlive() || p.isSpectator() || p.level() != a.level);
        a.pursuers.removeIf(m -> !m.isAlive());
        if (runners.isEmpty()) { end(a, false, "no runners left"); return; }          // the party fell: it can be tried again
        if (a.ticks > a.def.maxTicks()) { end(a, true, "time ran out"); return; }
        if (a.pursuers.isEmpty()) { end(a, true, "the pack is gone"); return; }

        for (ServerPlayer p : runners) a.progress = Math.max(a.progress, (float) Mth.clamp(1 - horiz(p.position(), a.goal) / a.length, 0, 1));
        if (a.progress >= HANDOFF) { handOff(a, runners); return; }

        float closest = Float.MAX_VALUE;
        for (NightmareMonster m : a.pursuers) {
            ServerPlayer prey = nearest(runners, m.position());
            double d = m.distanceTo(prey);
            closest = Math.min(closest, (float) d);
            if (a.ticks % 10 == 0) {
                m.brain().alertTo(prey);
                double boost = d > 16 ? 0.55 : d > 8 ? 0.3 : d < 4 ? -0.15 : 0.12;
                var speed = m.getAttribute(Attributes.MOVEMENT_SPEED);
                if (speed != null) {
                    speed.removeModifier(SPEED_ID);
                    speed.addTransientModifier(new AttributeModifier(SPEED_ID, boost, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
                }
                // Lost the trail entirely: it finds another way round and comes out of the dark behind them.
                if (d > 34) {
                    Vec3 behind = prey.position().add(a.start.subtract(a.goal).multiply(1, 0, 1).normalize().scale(18));
                    Vec3 at = ground(a.level, behind);
                    if (at != null) m.teleportTo(at.x, at.y, at.z);
                }
            }
        }
        if (a.ticks % 5 == 0) {
            float intensity = Mth.clamp(1 - (closest - 3) / 22f, 0.25f, 1f);
            for (ServerPlayer p : runners) ModNetwork.send(p, new ChasePayload(true, a.progress, intensity));
        }
    }

    /** 95%: the camera takes over. Pursuers are put on their marks just outside the goal, facing in. */
    private static void handOff(Active a, List<ServerPlayer> runners) {
        NightmareStorm.LOG.info("Chase {} handed off to '{}' at {}%", a.def.id(), a.def.cinematic(), Math.round(a.progress * 100));
        float yaw = yawFacing(a.goal, a.start);   // the cinematic looks back out the way they came
        for (int i = 0; i < a.pursuers.size(); i++) {
            NightmareMonster m = a.pursuers.get(i);
            Vec3 mark = CinematicScript.toWorld(a.goal, yaw, new Vec3((i - (a.pursuers.size() - 1) / 2.0) * 2.2, 0, 8 + (i % 2) * 2.5));
            Vec3 at = ground(a.level, mark);
            if (at == null) at = mark;
            m.getNavigation().stop();
            m.setNoAi(true);
            m.moveTo(at.x, at.y, at.z, yaw + 180f, 0);
            m.setYHeadRot(yaw + 180f);
            m.setYBodyRot(yaw + 180f);
        }
        int n = 0;
        for (ServerPlayer p : runners) {
            // Through the doors: the runners are inside, behind the camera, when the scene starts.
            Vec3 in = CinematicScript.toWorld(a.goal, yaw, new Vec3((n++ % 3 - 1) * 1.6, 0, -5 - n / 3 * 1.5));
            p.teleportTo(a.level, in.x, a.goal.y, in.z, yaw, 0);
            ModNetwork.send(p, new ChasePayload(false, 1, 0));
            Cinematics.play(p, a.def.cinematic(), a.goal, yaw);
        }
        List<NightmareMonster> staged = List.copyOf(a.pursuers);
        CampaignDirector.later(a.level.getServer(), Cinematics.duration(a.def.cinematic()), () -> staged.forEach(m -> { if (m.isAlive()) m.discard(); }));
        CampaignData.get(a.level).once(a.def.id() + "_done");
        active = null;
    }

    /** Ends without the hand-off: either everyone fell (retryable) or the pack gave up (done). */
    private static void end(Active a, boolean done, String why) {
        NightmareStorm.LOG.info("Chase {} ended without hand-off at {}%: {}", a.def.id(), Math.round(a.progress * 100), why);
        for (NightmareMonster m : a.pursuers) if (m.isAlive()) m.discard();
        for (ServerPlayer p : runners(a)) ModNetwork.send(p, new ChasePayload(false, a.progress, 0));
        if (done) CampaignData.get(a.level).once(a.def.id() + "_done");
        active = null;
    }

    /** Admin/test: stops a running chase without marking it done. */
    public static void cancel() { if (active != null) end(active, false, "cancelled"); }

    public static void clear() { active = null; }

    private static List<ServerPlayer> runners(Active a) {
        List<ServerPlayer> out = new ArrayList<>();
        for (UUID id : a.runners) {
            ServerPlayer p = a.level.getServer().getPlayerList().getPlayer(id);
            if (p != null && ModAttachments.of(p).cinematicTicks <= 0) out.add(p);
        }
        return out;
    }

    private static ServerPlayer nearest(List<ServerPlayer> ps, Vec3 at) {
        ServerPlayer best = ps.get(0);
        for (ServerPlayer p : ps) if (p.position().distanceToSqr(at) < best.position().distanceToSqr(at)) best = p;
        return best;
    }

    private static NightmareMonster spawnOnGround(ServerLevel level, EntityType<? extends NightmareMonster> type, Vec3 near) {
        Vec3 at = ground(level, near);
        if (at == null) return null;
        NightmareMonster m = type.create(level);
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, level.random.nextFloat() * 360f, 0);
        m.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
        m.setChaser(true);
        level.addFreshEntity(m);
        return m;
    }

    /** Standing height at a column, or null if the chunk isn't loaded. */
    static Vec3 ground(ServerLevel level, Vec3 xz) {
        BlockPos col = BlockPos.containing(xz.x, 0, xz.z);
        if (!level.hasChunkAt(col)) return null;
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, col.getX(), col.getZ());
        return new Vec3(col.getX() + 0.5, y, col.getZ() + 0.5);
    }

    static float yawFacing(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(-(to.x - from.x), to.z - from.z) * Mth.RAD_TO_DEG);
    }

    private static double horiz(Vec3 a, Vec3 b) {
        double dx = a.x - b.x, dz = a.z - b.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    private Chase() {}
}
