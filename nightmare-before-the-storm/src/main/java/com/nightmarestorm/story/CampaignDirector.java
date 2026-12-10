package com.nightmarestorm.story;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.block.GateKey;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModDamageTypes;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModItems;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.entity.boss.HollowKing;
import com.nightmarestorm.entity.boss.NightmareBoss;
import com.nightmarestorm.entity.boss.Stormbringer;
import com.nightmarestorm.entity.boss.Widow;
import com.nightmarestorm.entity.npc.FriendEntity;
import com.nightmarestorm.injury.InjuryEvents;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.world.RegionMap;
import com.nightmarestorm.world.blueprint.BuildJobs;
import com.nightmarestorm.world.blueprint.Blueprints;
import com.nightmarestorm.world.blueprint.CathedralBlueprint;
import com.nightmarestorm.world.blueprint.ManorBlueprint;
import com.nightmarestorm.world.blueprint.QueuedBuildContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Runs the campaign: builds Ashgrave Manor, watches where players are and what they carry, and
 * fires the story beats — cinematics, friends being taken, bosses rising, the ending.
 * All triggers are idempotent and re-armable, so a reload or a failed fight never soft-locks the story.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class CampaignDirector {
    public static final BlockPos EYE_CENTER_LOCAL = new BlockPos(0, 1, 0);

    private record Delayed(long at, Runnable task) {}
    private static final List<Delayed> DELAYED = new ArrayList<>();
    /** True while a boss intro is playing (not saved: a restart simply re-arms the arena trigger). */
    private static boolean bossPending;

    public static void later(MinecraftServer server, int ticks, Runnable r) {
        DELAYED.add(new Delayed(server.getTickCount() + ticks, r));
    }

    // ================================================================ lifecycle

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        CampaignData data = CampaignData.get(sp.serverLevel());
        if (ServerConfig.AUTO_START_CAMPAIGN.get() && !data.manorBuilt && !data.buildQueued) startCampaign(sp);
        else if (data.manorBuilt && data.once("welcomed_" + sp.getUUID())) {
            // A player joining a campaign already under way wakes beside someone who is already in it.
            sp.displayClientMessage(Component.translatable("story.nightmarestorm.join").withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC), false);
            later(sp.server, 20, () -> joinTeammate(sp));
        }
    }

    /** Puts a newcomer next to a teammate (one not mid-cinematic, if possible), or on the manor lawn. */
    static void joinTeammate(ServerPlayer sp) {
        if (sp.hasDisconnected()) return;
        ServerPlayer mate = null;
        for (ServerPlayer p : sp.server.getPlayerList().getPlayers()) {
            if (p == sp || p.isSpectator() || !p.isAlive()) continue;
            if (mate == null || com.nightmarestorm.core.ModAttachments.of(mate).cinematicTicks > 0) mate = p;
        }
        if (mate != null) {
            Vec3 at = mate.position().add(Vec3.directionFromRotation(0, mate.getYRot() + 180).scale(1.5));
            sp.teleportTo(mate.serverLevel(), at.x, mate.getY(), at.z, mate.getYRot(), 0);
        } else {
            CampaignData data = CampaignData.get(sp.serverLevel());
            if (data.manorOrigin == null) return;
            BlockPos stand = data.manorWorld(ManorBlueprint.FRONT_DOOR).south(7);
            sp.teleportTo(sp.server.overworld(), stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180f, 0f);
        }
        InjuryEvents.sync(sp);
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent e) { DELAYED.clear(); bossPending = false; Chase.clear(); }

    /** Picks a site near spawn and starts raising Ashgrave Manor. */
    public static void startCampaign(ServerPlayer starter) {
        MinecraftServer server = starter.server;
        ServerLevel ow = server.overworld();
        CampaignData data = CampaignData.get(ow);
        if (data.buildQueued) return;
        if (data.manorOrigin == null) {
            BlockPos spawn = ow.getSharedSpawnPos();
            int d = ServerConfig.MANSION_DISTANCE.get();
            int x = spawn.getX() + d, z = spawn.getZ();
            ow.getChunk(x >> 4, z >> 4);
            int y = Math.max(ow.getSeaLevel() + 1, ow.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z));
            data.manorOrigin = new BlockPos(x, y, z);
        }
        data.buildQueued = true;
        data.setDirty();
        BlockPos origin = data.manorOrigin;
        QueuedBuildContext ctx = new QueuedBuildContext(ow, origin, origin.asLong() ^ 0x5EEDL);
        Blueprints.ASHGRAVE_MANOR.build(ctx);
        BuildJobs.submit(ctx.toJob().onComplete(() -> onManorBuilt(server)));
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.displayClientMessage(Component.translatable("story.nightmarestorm.building").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
        }
        NightmareStorm.LOG.info("Raising Ashgrave Manor at {}", origin);
    }

    static void onManorBuilt(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        CampaignData data = CampaignData.get(ow);
        data.manorBuilt = true;
        data.advance(Chapter.PROLOGUE);
        // Storm weather for the arrival.
        ow.setWeatherParameters(0, 20 * 60 * 10, true, true);
        if (ow.getDayTime() % 24000 < 13000) ow.setDayTime(ow.getDayTime() - ow.getDayTime() % 24000 + 13500);
        BlockPos door = data.manorWorld(ManorBlueprint.FRONT_DOOR);
        // The lawn becomes the world spawn, so a death in the prologue does not strand the player.
        ow.setDefaultSpawnPos(door.south(7), 180f);
        // Anything vanilla that wandered onto the grounds during the build is sent away quietly.
        ow.getEntitiesOfClass(net.minecraft.world.entity.monster.Monster.class, new net.minecraft.world.phys.AABB(data.manorOrigin).inflate(48),
                m -> !NightmareStorm.MODID.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(m.getType()).getNamespace()))
                .forEach(m -> m.discard());
        for (Friend f : Friend.values()) spawnFriend(ow, f, door.south(3 + f.ordinal()).east(f.ordinal() - 1), data);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            if (p.level() != ow) continue;
            BlockPos stand = door.south(7);
            p.teleportTo(ow, stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 180f, 0f);
            Cinematics.play(p, "intro", Vec3.atBottomCenterOf(door), 180f);
            InjuryEvents.sync(p);
        }
    }

    // ================================================================ friends

    public static FriendEntity spawnFriend(ServerLevel level, Friend f, BlockPos at, CampaignData data) {
        if (!data.alive(f)) return null;
        FriendEntity e = ModEntities.FRIEND.get().create(level);
        if (e == null) return null;
        e.setFriend(f);
        e.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180f, 0);
        level.addFreshEntity(e);
        data.friendEntity[f.ordinal()] = e.getUUID();
        data.setDirty();
        return e;
    }

    public static FriendEntity findFriend(ServerLevel level, Friend f) {
        CampaignData data = CampaignData.get(level);
        java.util.UUID id = data.friendEntity[f.ordinal()];
        if (id == null) return null;
        return level.getEntity(id) instanceof FriendEntity fe ? fe : null;
    }

    /** Makes sure every surviving friend is with this player (in this dimension). */
    public static void ensureFriends(ServerPlayer sp) {
        ServerLevel level = sp.serverLevel();
        CampaignData data = CampaignData.get(level);
        for (Friend f : Friend.values()) {
            if (!data.alive(f)) continue;
            FriendEntity fe = findFriend(level, f);
            if (fe == null) spawnFriend(level, f, sp.blockPosition().offset(f.ordinal() * 2 - 2, 0, 2), data);
        }
    }

    /** A friend near the player says a line; falls back to a voice in the dark if none are near. */
    static void friendSays(ServerPlayer sp, Friend f, String suffix) {
        FriendEntity fe = findFriend(sp.serverLevel(), f);
        if (fe != null && fe.distanceTo(sp) < 32) fe.speak(sp, suffix);
        else if (CampaignData.get(sp.serverLevel()).alive(f)) ModNetwork.say(sp, f.id, "friend.nightmarestorm." + f.id + "." + suffix, 80);
    }

    /** Takes a friend: the record is final immediately, the entity fades over {@code fadeTicks}. */
    static void takeFriend(ServerLevel level, Friend f, BlockPos walkTo, int delay, int fadeTicks) {
        CampaignData data = CampaignData.get(level);
        if (!data.alive(f)) return;
        FriendEntity fe = findFriend(level, f);
        data.kill(f);
        if (fe != null) {
            if (walkTo != null) fe.walkTo(walkTo);
            later(level.getServer(), delay, () -> { if (fe.isAlive()) { fe.playAction(FriendEntity.REACH); fe.beginTaken(fadeTicks); } });
        }
    }

    // ================================================================ per-player tick

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post e) {
        MinecraftServer server = e.getServer();
        long now = server.getTickCount();
        if (!DELAYED.isEmpty()) {
            List<Delayed> due = new ArrayList<>();
            for (Iterator<Delayed> it = DELAYED.iterator(); it.hasNext(); ) {
                Delayed d = it.next();
                if (d.at() <= now) { due.add(d); it.remove(); }
            }
            for (Delayed d : due) {
                try { d.task().run(); } catch (Exception ex) { NightmareStorm.LOG.error("Story task failed", ex); }
            }
        }
        Chase.tick();
        if (now % 10 != 0) return;
        CampaignData data = CampaignData.get(server.overworld());
        for (ServerPlayer sp : server.getPlayerList().getPlayers()) {
            if (sp.isSpectator()) continue;
            if (sp.level().dimension() == Level.OVERWORLD) tickOverworld(sp, data);
            else if (sp.level().dimension() == ModWorldgen.OTHERWORLD) tickOtherworld(sp, data);
        }
    }

    private static boolean near(ServerPlayer sp, BlockPos p, double r) {
        return sp.position().distanceToSqr(Vec3.atBottomCenterOf(p)) < r * r;
    }

    private static boolean nearFlat(ServerPlayer sp, BlockPos p, double r, double dy) {
        double dx = sp.getX() - (p.getX() + 0.5), dz = sp.getZ() - (p.getZ() + 0.5);
        return dx * dx + dz * dz < r * r && Math.abs(sp.getY() - p.getY()) < dy;
    }

    private static void tickOverworld(ServerPlayer sp, CampaignData data) {
        if (!data.manorBuilt || data.manorOrigin == null) return;
        if (data.chapter == Chapter.PROLOGUE) {
            // Mara's lantern: every player in the house gets one, including anyone who joins later.
            // A lantern lost to a death in the prologue is replaced; Mara only says her line once.
            if (sp.isAlive() && sp.server.getTickCount() % 40 == 0 && !has(sp, ModItems.ANCIENT_LANTERN.get())) {
                ItemStack lantern = new ItemStack(ModItems.ANCIENT_LANTERN.get());
                if (!sp.getInventory().add(lantern)) sp.drop(lantern, false);
            }
            // Mara's line waits until the intro has finished so it does not talk over the scene.
            if (ModAttachments.of(sp).cinematicTicks <= 0 && data.once("lantern_" + sp.getUUID())) friendSays(sp, Friend.MARA, "trigger.lantern");
            if (near(sp, data.manorWorld(ManorBlueprint.HALL), 6) && data.once("trigger_hall")) friendSays(sp, Friend.MARA, "trigger.hall");
            if (near(sp, data.manorWorld(ManorBlueprint.STUDY), 5) && data.once("trigger_study")) friendSays(sp, Friend.THEO, "trigger.study");
            if (data.flag("rift_gate_open") && near(sp, data.manorWorld(ManorBlueprint.PORTAL_CHAMBER), 6) && data.once("rift_awake")) wakeRift(sp.server, data);
        }
    }

    private static void tickOtherworld(ServerPlayer sp, CampaignData data) {
        stormWall(sp, data);
        if (sp.server.getTickCount() % 200 == 0 && data.chapter.atLeast(Chapter.FOREST) && data.chapter != Chapter.COMPLETE) ensureFriends(sp);
        switch (data.chapter) {
            case FOREST -> {
                if (near(sp, CampaignData.mirrorManorWorld(ManorBlueprint.FRONT_DOOR), 28) && data.once("mirror_seen")) {
                    friendSays(sp, Friend.IRIS, "trigger.mirror");
                    InjuryEvents.sync(sp);
                }
                if (nearFlat(sp, CampaignData.mirrorManorWorld(ManorBlueprint.ARENA_CENTER), 13, 6)) beginWidow(sp, data);
            }
            case WIDOW_FIGHT -> {
                BlockPos c = CampaignData.mirrorManorWorld(ManorBlueprint.ARENA_CENTER);
                if (nearFlat(sp, c, 13, 6) && !bossPending && arenaLoaded(sp.serverLevel(), c, 40) && findBoss(sp.serverLevel(), Widow.class, c, 40) == null) {
                    spawnBoss(sp.serverLevel(), ModEntities.WIDOW.get(), c.north(10), c, ManorBlueprint.ARENA_RADIUS);
                }
            }
            case DROWNED -> {
                if (near(sp, RegionMap.landmark(RegionMap.DROWNED_VILLAGE), 70) && data.once("village_seen")) {
                    friendSays(sp, Friend.IRIS, "trigger.village");
                    InjuryEvents.sync(sp);
                }
                // The last stretch to the cathedral is a run: the village's hollowed folk come for the party.
                BlockPos door = CampaignData.cathedralWorld(CathedralBlueprint.ENTRANCE);
                double toDoor = Math.sqrt(sp.distanceToSqr(door.getX() + 0.5, sp.getY(), door.getZ() + 0.5));
                if (toDoor < 115 && toDoor > 45 && sp.getX() < door.getX() && !data.flag(Chase.CATHEDRAL_RUN.id() + "_done")
                        && !Chase.running() && sp.gameMode.isSurvival() && Chase.start(Chase.CATHEDRAL_RUN, sp)) {
                    friendSays(sp, Friend.MARA, "trigger.run");
                }
                if (nearFlat(sp, CampaignData.cathedralWorld(CathedralBlueprint.NAVE_CENTER), 16, 8)) beginKing(sp, data);
            }
            case KING_FIGHT -> {
                BlockPos c = CampaignData.cathedralWorld(CathedralBlueprint.NAVE_CENTER);
                if (nearFlat(sp, c, 30, 8) && !bossPending && arenaLoaded(sp.serverLevel(), c, 60) && findBoss(sp.serverLevel(), HollowKing.class, c, 60) == null) {
                    spawnBoss(sp.serverLevel(), ModEntities.HOLLOW_KING.get(), CampaignData.cathedralWorld(CathedralBlueprint.THRONE), c, 42);
                }
            }
            case CRIMSON -> {
                if (!data.flag("wrath_found") && has(sp, ModItems.FRAGMENT_OF_WRATH.get())) {
                    data.once("wrath_found");
                    friendSays(sp, Friend.MARA, "trigger.wrath");
                    InjuryEvents.sync(sp);
                }
                if (has(sp, ModItems.STORM_SIGIL.get()) && data.once("sigil_forged")) friendSays(sp, Friend.MARA, "trigger.sigil");
                if (nearFlat(sp, CampaignData.eyeWorld(EYE_CENTER_LOCAL), 34, 12)) beginStorm(sp, data);
            }
            case STORM_FIGHT -> {
                BlockPos c = CampaignData.eyeWorld(EYE_CENTER_LOCAL);
                if (nearFlat(sp, c, 34, 12) && !bossPending && arenaLoaded(sp.serverLevel(), c, 70) && findBoss(sp.serverLevel(), Stormbringer.class, c, 70) == null) {
                    spawnBoss(sp.serverLevel(), ModEntities.STORMBRINGER.get(), c.above(10), c, 40);
                }
            }
            default -> {}
        }
    }

    private static boolean has(ServerPlayer sp, Item item) {
        return sp.getInventory().contains(new ItemStack(item));
    }

    /** The storm wall around the Eye: without the Storm Sigil it throws you back. */
    private static void stormWall(ServerPlayer sp, CampaignData data) {
        if (sp.isCreative()) return;
        BlockPos eye = RegionMap.EYE;
        double dx = sp.getX() - eye.getX(), dz = sp.getZ() - eye.getZ();
        double dist = Math.sqrt(dx * dx + dz * dz);
        if (dist > RegionMap.STORM_WALL || dist < 1) return;
        if (data.flag("eye_open") || has(sp, ModItems.STORM_SIGIL.get())) return;
        double nx = dx / dist, nz = dz / dist;
        sp.push(nx * 0.9, 0.25, nz * 0.9);
        sp.hurtMarked = true;
        sp.hurt(ModDamageTypes.source(sp.serverLevel(), ModDamageTypes.THE_STORM_WALL), 3f);
        sp.serverLevel().sendParticles(ModParticles.STORM_STREAK.get(), sp.getX(), sp.getY() + 1, sp.getZ(), 20, 1, 1, 1, 0.3);
        ModNetwork.fx(sp, ScreenFxPayload.LIGHTNING, 0.6f, 5);
        if (data.once("wall_hint_" + sp.getUUID())) {
            sp.displayClientMessage(Component.translatable("story.nightmarestorm.storm_wall").withStyle(ChatFormatting.AQUA, ChatFormatting.ITALIC), true);
        }
    }

    // ================================================================ beats

    public static void onGateUnsealed(ServerLevel level, BlockPos at, GateKey key) {
        CampaignData data = CampaignData.get(level);
        switch (key) {
            case ASHGRAVE -> {
                if (data.once("rift_gate_open")) for (ServerPlayer p : level.players()) {
                    if (p.blockPosition().closerThan(at, 24)) friendSays(p, Friend.IRIS, "trigger.basement");
                    InjuryEvents.sync(p);
                }
            }
            case WIDOW -> data.once("cathedral_open");
            case STORM -> {
                data.once("eye_open");
                for (ServerPlayer p : level.players()) if (p.blockPosition().closerThan(at, 32)) friendSays(p, Friend.MARA, "trigger.eye_gate");
            }
        }
    }

    /** The basement chamber wakes: the rift opens and drags the friends through. */
    private static void wakeRift(MinecraftServer server, CampaignData data) {
        ServerLevel ow = server.overworld();
        data.advance(Chapter.RIFT_OPENED);
        BlockPos portal = data.manorWorld(ManorBlueprint.PORTAL_CENTER);
        Vec3 anchor = Vec3.atBottomCenterOf(portal);
        for (ServerPlayer p : ow.players()) {
            if (p.blockPosition().closerThan(portal, 40)) Cinematics.play(p, "rift_open", anchor, 90f);
        }
        // The friends are already in the chamber when the scene begins (they followed you down), standing
        // in the cinematic camera's frame; when the rift opens they are drawn to it and through.
        double[][] marks = {{-1.8, 3.6}, {0.1, 2.8}, {1.6, 3.8}};   // MARA, THEO, IRIS — cinematic-local x, z
        for (Friend f : Friend.values()) {
            FriendEntity fe = findFriend(ow, f);
            if (fe == null) continue;
            Vec3 at = CinematicScript.toWorld(anchor, 90f, new Vec3(marks[f.ordinal()][0], 0, marks[f.ordinal()][1]));
            fe.moveTo(at.x, anchor.y - 1, at.z, 270f, 0f);
            fe.setYHeadRot(270f);
            fe.stay(true);
            later(server, 150 + f.ordinal() * 8, () -> { if (fe.isAlive()) fe.walkTo(portal.west(1)); });
            later(server, 250 + f.ordinal() * 8, () -> { if (fe.isAlive()) fe.beginTaken(20); });
        }
        // The wall gives way while the camera is on it, not after the scene ends.
        later(server, 150, () -> {
            QueuedBuildContext ctx = new QueuedBuildContext(ow, data.manorOrigin, 0L);
            ManorBlueprint.openRift(ctx);
            ctx.toJob().finishNow();
            for (Friend f : Friend.values()) data.friendEntity[f.ordinal()] = null;
            data.setDirty();
            for (ServerPlayer p : ow.players()) InjuryEvents.sync(p);
        });
    }

    /** Called after any rift crossing into the Otherworld. */
    public static void onArriveInOtherworld(ServerPlayer sp) {
        CampaignData data = CampaignData.get(sp.serverLevel());
        if (data.chapter == Chapter.RIFT_OPENED || data.chapter == Chapter.PROLOGUE) {
            data.advance(Chapter.FOREST);
        }
        if (data.once("arrived_" + sp.getUUID())) {
            Cinematics.play(sp, "arrival", sp.position(), sp.getYRot());
            if (!has(sp, ModItems.STORM_COMPASS.get())) sp.getInventory().placeItemBackInInventory(new ItemStack(ModItems.STORM_COMPASS.get()));
        }
        // Until a Vigil Lantern is lit, a death in the Otherworld wakes you where you first arrived,
        // not back on the manor lawn with the rift between you and everything.
        if (sp.getRespawnDimension() != ModWorldgen.OTHERWORLD) {
            sp.setRespawnPosition(ModWorldgen.OTHERWORLD, RegionMap.landmark(RegionMap.ARRIVAL).above(1), sp.getYRot(), true, false);
        }
        later(sp.server, 40, () -> { if (sp.isAlive() && sp.level().dimension() == ModWorldgen.OTHERWORLD) ensureFriends(sp); });
        InjuryEvents.sync(sp);
    }

    /**
     * True once every chunk the arena search covers has its entities loaded. Entities arrive a few ticks
     * after their chunk, so right after a player arrives the boss may exist but not be visible yet —
     * spawning then would put a second boss in the arena.
     */
    private static boolean arenaLoaded(ServerLevel level, BlockPos c, double r) {
        r = Math.min(r, 48);   // bosses are leashed within arenaRadius + 6 (at most 48) of the centre
        int x0 = (int) Math.floor((c.getX() - r) / 16.0), x1 = (int) Math.floor((c.getX() + r) / 16.0);
        int z0 = (int) Math.floor((c.getZ() - r) / 16.0), z1 = (int) Math.floor((c.getZ() + r) / 16.0);
        for (int x = x0; x <= x1; x++) for (int z = z0; z <= z1; z++) {
            if (!level.areEntitiesLoaded(net.minecraft.world.level.ChunkPos.asLong(x, z))) return false;
        }
        return true;
    }

    private static <T extends NightmareBoss> T findBoss(ServerLevel level, Class<T> type, BlockPos c, double r) {
        List<T> l = level.getEntitiesOfClass(type, new AABB(c).inflate(r), NightmareBoss::isCampaignBoss);
        if (l.isEmpty()) return null;
        T boss = l.get(0);
        // A boss saved while held for its intro (the server stopped mid-scene) is released here.
        if (!bossPending && boss.isNoAi()) {
            boss.setNoAi(false);
            boss.setInvulnerable(false);
        }
        return boss;
    }

    private static NightmareBoss spawnBoss(ServerLevel level, EntityType<? extends NightmareBoss> type, BlockPos at, BlockPos arena, int radius) {
        NightmareBoss boss = type.create(level);
        if (boss == null) return null;
        boss.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        boss.setArena(arena, radius);
        boss.markCampaignBoss();
        boss.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.EVENT, null);
        level.addFreshEntity(boss);
        level.sendParticles(ModParticles.ENERGY_BURST.get(), boss.getX(), boss.getY() + 1.5, boss.getZ(), 60, 1, 1.5, 1, 0.1);
        return boss;
    }

    /**
     * Plays a cinematic for every player near {@code anchor}. The boss is already on its mark when the
     * scene opens (so the camera has something to look at), held still and untouchable until it ends.
     */
    private static void bossIntro(ServerLevel level, CampaignData data, String script, BlockPos anchor, float yaw, double reach,
                                  java.util.function.Supplier<NightmareBoss> spawn) {
        bossPending = true;
        NightmareBoss boss = spawn.get();
        if (boss != null) {
            boss.setNoAi(true);
            boss.setInvulnerable(true);
            boss.setYRot(yaw + 180f);
            boss.setYHeadRot(yaw + 180f);
            boss.setYBodyRot(yaw + 180f);
        }
        for (ServerPlayer p : level.players()) {
            if (p.blockPosition().closerThan(anchor, reach)) Cinematics.play(p, script, Vec3.atBottomCenterOf(anchor), yaw);
        }
        later(level.getServer(), Cinematics.duration(script), () -> {
            bossPending = false;
            if (boss != null && boss.isAlive()) {
                boss.setNoAi(false);
                boss.setInvulnerable(false);
            }
        });
    }

    /**
     * Puts a surviving friend on a mark given in a cinematic's local frame (x right, z forward of the
     * anchor's yaw), standing on the floor there and facing back along the camera's axis.
     */
    private static FriendEntity stageFriend(ServerLevel level, Friend f, Vec3 anchor, float yaw, double lx, double lz) {
        CampaignData data = CampaignData.get(level);
        if (!data.alive(f)) return null;
        Vec3 at = CinematicScript.toWorld(anchor, yaw, new Vec3(lx, 0, lz));
        BlockPos col = BlockPos.containing(at.x, anchor.y + 4, at.z);
        int y = col.getY();
        while (y > col.getY() - 12 && level.getBlockState(new BlockPos(col.getX(), y - 1, col.getZ())).getCollisionShape(level, col).isEmpty()) y--;
        FriendEntity fe = findFriend(level, f);
        if (fe == null) fe = spawnFriend(level, f, new BlockPos(col.getX(), y, col.getZ()), data);
        if (fe == null) return null;
        fe.moveTo(at.x, y, at.z, yaw + 180f, 0f);
        fe.setYHeadRot(yaw + 180f);
        fe.stay(true);
        return fe;
    }

    private static void beginWidow(ServerPlayer sp, CampaignData data) {
        ServerLevel level = sp.serverLevel();
        data.advance(Chapter.WIDOW_FIGHT);
        BlockPos c = CampaignData.mirrorManorWorld(ManorBlueprint.ARENA_CENTER);
        Vec3 a = Vec3.atBottomCenterOf(c);
        stageFriend(level, Friend.MARA, a, 180f, -2.2, -8);
        stageFriend(level, Friend.IRIS, a, 180f, -3.6, -5.5);
        stageFriend(level, Friend.THEO, a, 180f, 0, 4);
        // Theo goes to her. He always does.
        takeFriend(level, Friend.THEO, c.north(9), 170, 70);
        bossIntro(level, data, "widow_intro", c, 180f, 48, () -> spawnBoss(level, ModEntities.WIDOW.get(), c.north(10), c, ManorBlueprint.ARENA_RADIUS));
        InjuryEvents.sync(sp);
    }

    private static void beginKing(ServerPlayer sp, CampaignData data) {
        ServerLevel level = sp.serverLevel();
        data.advance(Chapter.KING_FIGHT);
        BlockPos throne = CampaignData.cathedralWorld(CathedralBlueprint.THRONE);
        BlockPos nave = CampaignData.cathedralWorld(CathedralBlueprint.NAVE_CENTER);
        Vec3 a = Vec3.atBottomCenterOf(throne);
        // At the foot of the dais: in the late close shots, between the camera and the throne.
        stageFriend(level, Friend.MARA, a, 90f, -2.6, 5);
        stageFriend(level, Friend.IRIS, a, 90f, 2.4, 5.5);
        bossIntro(level, data, "king_intro", throne, 90f, 70, () -> spawnBoss(level, ModEntities.HOLLOW_KING.get(), throne, nave, 42));
        InjuryEvents.sync(sp);
    }

    private static void beginStorm(ServerPlayer sp, CampaignData data) {
        ServerLevel level = sp.serverLevel();
        data.advance(Chapter.STORM_FIGHT);
        BlockPos c = CampaignData.eyeWorld(EYE_CENTER_LOCAL);
        level.setWeatherParameters(0, 20 * 60 * 20, true, true);
        stageFriend(level, Friend.MARA, Vec3.atBottomCenterOf(c), 90f, 2.5, -19);
        bossIntro(level, data, "storm_intro", c, 90f, 70, () -> spawnBoss(level, ModEntities.STORMBRINGER.get(), c.above(10), c, 40));
        InjuryEvents.sync(sp);
    }

    private CampaignDirector() {}
}
