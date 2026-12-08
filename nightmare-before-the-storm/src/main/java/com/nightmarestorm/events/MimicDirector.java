package com.nightmarestorm.events;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.core.PlayerNightmareData;
import com.nightmarestorm.entity.creature.Mimic;
import com.nightmarestorm.network.MimicCallPayload;
import com.nightmarestorm.network.MimicVoicePrefsPayload;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.story.CampaignData;
import com.nightmarestorm.story.Chapter;
import com.nightmarestorm.story.Friend;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Decides when a Mimic comes for someone and who it wears, and keeps the voice-imitation consents.
 *
 * <p>A Mimic comes for a player who has strayed from the rest of the party in the Otherworld. It wears a
 * teammate (never the victim themselves), or with no teammate about, one of the friends, and appears out
 * of sight. At most one is after any one player.
 *
 * <p>Consent: a player is only ever given a voice by a Mimic if their own client says so
 * ({@link MimicVoicePrefsPayload}). The server keeps that in memory for the session only, forgets it when
 * they leave or opt out, and the only thing it ever passes on is the two numbers that shape a synthetic
 * voice. No audio is involved at any point.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class MimicDirector {
    /** Synthetic voice settings of players who opted in. In memory only; never saved. */
    public record VoicePrefs(float pitch, float timbre) {}
    private static final Map<UUID, VoicePrefs> VOICES = new ConcurrentHashMap<>();
    private static final String COOLDOWN = "MIMIC";
    /** Fictional friends get fixed synthetic voices; they are characters, not people. */
    private static final float[][] FRIEND_VOICE = {{0.55f, 0.25f}, {0.3f, 0.35f}, {0.75f, 0.15f}};

    // ------------------------------------------------------------------ consent

    public static void setVoicePrefs(ServerPlayer sp, MimicVoicePrefsPayload p) {
        if (p.optIn() && Float.isFinite(p.pitch()) && Float.isFinite(p.timbre())) {
            VOICES.put(sp.getUUID(), new VoicePrefs(Mth.clamp(p.pitch(), 0, 1), Mth.clamp(p.timbre(), 0, 1)));
        } else {
            VOICES.remove(sp.getUUID());
        }
    }

    /** The synthetic voice a Mimic may use for this player, only if they opted in and the server allows it. */
    public static Optional<VoicePrefs> voiceFor(UUID player) {
        if (!ServerConfig.MIMIC_VOICES.get()) return Optional.empty();
        return Optional.ofNullable(VOICES.get(player));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) {
        VOICES.remove(e.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ calling out

    /** A beckon from a Mimic, heard by those nearby: voiced only with consent (or for a fictional friend). */
    public static void call(Mimic m, ServerPlayer victim) {
        int line = m.getRandom().nextInt(MimicCallPayload.LINES);
        MimicCallPayload payload;
        Optional<UUID> wearing = m.disguisePlayer();
        if (wearing.isPresent()) {
            ServerPlayer who = victim.server.getPlayerList().getPlayer(wearing.get());
            String name = who == null ? "" : who.getGameProfile().getName();
            Optional<VoicePrefs> v = voiceFor(wearing.get());
            payload = v.map(p -> new MimicCallPayload(m.getId(), line, p.pitch(), p.timbre(), name, true))
                    .orElseGet(() -> new MimicCallPayload(m.getId(), line, 0, 0, name, false));
        } else {
            Friend f = m.disguiseFriend().orElse(Friend.MARA);
            float[] fv = FRIEND_VOICE[f.ordinal()];
            payload = new MimicCallPayload(m.getId(), line, fv[0], fv[1], "@" + f.id, true);
        }
        ModNetwork.sendNear((ServerLevel) m.level(), m.position(), 40, payload);
    }

    // ------------------------------------------------------------------ who it wears

    /** Someone the victim trusts, never the victim: a teammate in the same world if possible, else a living friend. */
    public static Optional<ServerPlayer> chooseTeammate(ServerPlayer victim, RandomSource r) {
        List<ServerPlayer> mates = new ArrayList<>();
        for (ServerPlayer p : victim.serverLevel().players()) {
            if (p != victim && !p.getUUID().equals(victim.getUUID()) && p.isAlive() && !p.isSpectator()) mates.add(p);
        }
        return mates.isEmpty() ? Optional.empty() : Optional.of(mates.get(r.nextInt(mates.size())));
    }

    public static Optional<Friend> chooseFriend(ServerLevel level, RandomSource r) {
        CampaignData d = CampaignData.get(level.getServer().overworld());
        List<Friend> alive = new ArrayList<>();
        for (Friend f : Friend.values()) if (d.alive(f)) alive.add(f);
        return alive.isEmpty() ? Optional.empty() : Optional.of(alive.get(r.nextInt(alive.size())));
    }

    /** Gives a hand-summoned Mimic a victim (the nearest player) and a disguise; it leaves if there is none. */
    public static void adopt(Mimic m) {
        ServerLevel level = (ServerLevel) m.level();
        ServerPlayer near = null;
        for (ServerPlayer p : level.players()) {
            if (p.isSpectator()) continue;
            if (near == null || p.distanceToSqr(m) < near.distanceToSqr(m)) near = p;
        }
        if (near == null || !dress(m, near)) m.discard();
    }

    private static boolean dress(Mimic m, ServerPlayer victim) {
        RandomSource r = m.getRandom();
        m.setVictim(victim.getUUID());
        m.setPersonality(Mimic.Personality.values()[r.nextInt(Mimic.Personality.values().length)]);
        Optional<ServerPlayer> mate = chooseTeammate(victim, r);
        if (mate.isPresent()) return m.setDisguise(mate.get().getUUID());
        return chooseFriend((ServerLevel) m.level(), r).map(m::setDisguise).orElse(false);
    }

    // ------------------------------------------------------------------ when it comes

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 20 != 7) return;
        if (!ServerConfig.MIMICS.get() || ServerConfig.MIMIC_RATE.get() <= 0) return;
        if (sp.isSpectator() || sp.isCreative() || !sp.isAlive()) return;
        ServerLevel level = sp.serverLevel();
        if (level.dimension() != ModWorldgen.OTHERWORLD || level.getDifficulty() == Difficulty.PEACEFUL) return;
        PlayerNightmareData data = ModAttachments.of(sp);
        if (data.cinematicTicks > 0) return;
        CampaignData campaign = CampaignData.get(level.getServer().overworld());
        if (!campaign.chapter.atLeast(Chapter.FOREST) || campaign.chapter.atLeast(Chapter.COMPLETE)) return;
        long now = level.getGameTime();
        Long until = data.eventCooldowns.get(COOLDOWN);
        if (until != null && until > now) return;
        // Only a straggler: nobody else in the party within 20 blocks.
        for (ServerPlayer p : level.players()) {
            if (p != sp && !p.isSpectator() && p.distanceToSqr(sp) < 20 * 20) return;
        }
        if (!level.getEntitiesOfClass(Mimic.class, sp.getBoundingBox().inflate(96), m -> sp.getUUID().equals(m.victimId())).isEmpty()) return;
        RandomSource r = sp.getRandom();
        double chance = 0.005 * ServerConfig.MIMIC_RATE.get() * (1 + data.dread / 100.0);
        if (r.nextDouble() > chance) return;
        if (spawnFor(sp, r)) data.eventCooldowns.put(COOLDOWN, now + 20 * 180);
    }

    /** Puts a Mimic out of the victim's sight, 16–24 blocks away. */
    public static boolean spawnFor(ServerPlayer victim, RandomSource r) {
        ServerLevel level = victim.serverLevel();
        for (int attempt = 0; attempt < 16; attempt++) {
            // behind or to the side, never in front
            double ang = Math.toRadians(victim.getYRot() + 90 + 180 + (r.nextDouble() - 0.5) * 200);
            double d = 16 + r.nextDouble() * 8;
            int x = Mth.floor(victim.getX() + Math.cos(ang) * d), z = Mth.floor(victim.getZ() + Math.sin(ang) * d);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            if (Math.abs(y - victim.getY()) > 8) continue;
            BlockPos pos = new BlockPos(x, y, z);
            if (!level.getBlockState(pos.below()).isSolid()) continue;
            Vec3 at = Vec3.atBottomCenterOf(pos);
            Vec3 to = at.add(0, 1.6, 0).subtract(victim.getEyePosition()).normalize();
            boolean inView = to.dot(victim.getViewVector(1f)) > 0.3;
            boolean clear = level.clip(new ClipContext(victim.getEyePosition(), at.add(0, 1.6, 0), ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, victim)).getType() == HitResult.Type.MISS;
            if (inView && clear) continue;
            Mimic m = ModEntities.MIMIC.get().create(level);
            if (m == null) return false;
            m.moveTo(at.x, at.y, at.z, victim.getYRot(), 0);
            if (!level.noCollision(m)) continue;
            if (!dress(m, victim)) return false;
            m.finalizeSpawn(level, level.getCurrentDifficultyAt(pos), MobSpawnType.EVENT, null);
            level.addFreshEntity(m);
            NightmareStorm.LOG.debug("A Mimic ({}) comes for {}", m.personality(), victim.getGameProfile().getName());
            return true;
        }
        return false;
    }

    private MimicDirector() {}
}
