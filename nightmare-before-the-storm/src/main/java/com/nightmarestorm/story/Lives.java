package com.nightmarestorm.story;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.core.PlayerNightmareData;
import com.nightmarestorm.injury.InjuryEvents;
import com.nightmarestorm.network.LifePayload;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.world.RegionMap;
import com.nightmarestorm.world.blueprint.Blueprint;
import com.nightmarestorm.world.blueprint.BuildJobs;
import com.nightmarestorm.world.blueprint.Blueprints;
import com.nightmarestorm.world.blueprint.QueuedBuildContext;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.GameType;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The party shares three lives for the whole campaign. Each death costs one, for everyone, and every
 * client is told at once so their candles go out together. When the last is spent the campaign ends:
 * everyone is left watching as a spectator until someone allowed to (the host, or an operator)
 * begins it again, which rewinds the story to the prologue and rebuilds the world's set pieces.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class Lives {
    public static final int MAX = 3;
    /** Landmark blueprints rebuilt on a restart, so sealed gates, braziers and arenas are as they were. */
    private static final String[] LANDMARKS = {"arrival", "mirror_manor", "drowned_village", "hollow_cathedral", "observatory", "eye_of_the_storm"};

    /** Lives only count once the story has begun and until it is over. */
    public static boolean counting(CampaignData d) {
        return d.manorBuilt && d.chapter.atLeast(Chapter.PROLOGUE) && !d.chapter.atLeast(Chapter.COMPLETE);
    }

    public static boolean canRestart(ServerPlayer sp) {
        return sp.server.isSingleplayerOwner(sp.getGameProfile()) || sp.hasPermissions(2);
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer sp) || !sp.gameMode.isSurvival()) return;   // survival or adventure
        MinecraftServer server = sp.server;
        CampaignData d = CampaignData.get(server.overworld());
        if (!counting(d) || d.gameOver) return;
        d.lives = Math.max(0, d.lives - 1);
        if (d.lives == 0) d.gameOver = true;
        d.setDirty();
        String who = sp.getGameProfile().getName();
        NightmareStorm.LOG.info("{} died; {} lives remain", who, d.lives);
        if (d.gameOver) {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.playNotifySound(ModSounds.GAME_OVER.get(), SoundSource.MASTER, 1f, 1f);
                if (p != sp && p.isAlive()) p.setGameMode(GameType.SPECTATOR);   // the party watches together
            }
            broadcast(server, LifePayload.GAME_OVER, who);
        } else {
            for (ServerPlayer p : server.getPlayerList().getPlayers()) {
                p.playNotifySound(ModSounds.LIFE_LOST.get(), SoundSource.MASTER, 0.9f, 1f);
                if (p != sp) ModNetwork.fx(p, ScreenFxPayload.VIGNETTE, 0.8f, 50);
            }
            broadcast(server, LifePayload.LOST, who);
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        if (CampaignData.get(sp.server.overworld()).gameOver) sp.setGameMode(GameType.SPECTATOR);
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer sp)) return;
        CampaignData d = CampaignData.get(sp.server.overworld());
        if (d.gameOver) sp.setGameMode(GameType.SPECTATOR);
        ModNetwork.send(sp, new LifePayload(d.lives, d.gameOver ? LifePayload.GAME_OVER : LifePayload.SYNC, canRestart(sp), ""));
    }

    static void broadcast(MinecraftServer server, int event, String who) {
        CampaignData d = CampaignData.get(server.overworld());
        for (ServerPlayer p : server.getPlayerList().getPlayers()) ModNetwork.send(p, new LifePayload(d.lives, event, canRestart(p), who));
    }

    public static void requestRestart(ServerPlayer sp) {
        CampaignData d = CampaignData.get(sp.server.overworld());
        if (!d.gameOver || !canRestart(sp)) return;
        restart(sp.server);
    }

    /** Rewinds to the prologue: lives, friends, flags, players and the built world. */
    public static void restart(MinecraftServer server) {
        ServerLevel ow = server.overworld();
        CampaignData d = CampaignData.get(ow);
        NightmareStorm.LOG.info("Restarting the campaign (attempt {})", d.attempt + 1);
        Chase.cancel();
        d.lives = MAX;
        d.gameOver = false;
        d.attempt++;
        d.forceChapter(Chapter.PROLOGUE);
        for (Friend f : Friend.values()) if (!d.alive(f)) d.revive(f);
        d.flags.removeIf(f -> !f.startsWith("welcomed_"));
        for (int i = 0; i < d.friendEntity.length; i++) d.friendEntity[i] = null;
        d.setDirty();

        // Everything the mod put in the world goes: creatures, bosses, the friends (respawned below).
        for (ServerLevel level : server.getAllLevels()) {
            List<Entity> doomed = new ArrayList<>();
            for (Entity en : level.getAllEntities()) {
                if (en instanceof Mob && NightmareStorm.MODID.equals(BuiltInRegistries.ENTITY_TYPE.getKey(en.getType()).getNamespace())) doomed.add(en);
            }
            doomed.forEach(Entity::discard);
        }

        // Everyone wakes on the manor lawn, wherever they fell, and any bed or anchor they set is forgotten.
        BlockPos lawn = d.manorWorld(com.nightmarestorm.world.blueprint.ManorBlueprint.FRONT_DOOR).south(7);
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.setGameMode(GameType.SURVIVAL);
            p.setRespawnPosition(ow.dimension(), null, 0f, false, false);
            p.stopRiding();
            p.teleportTo(ow, lawn.getX() + 0.5, lawn.getY(), lawn.getZ() + 0.5, 180f, 0f);
            p.fallDistance = 0;
            p.getInventory().clearContent();
            p.removeAllEffects();
            p.setHealth(p.getMaxHealth());
            p.getFoodData().eat(20, 1f);
            PlayerNightmareData pd = ModAttachments.of(p);
            java.util.Arrays.fill(pd.limbTimers, 0);
            pd.dread = 0;
            pd.kept.clear();
            pd.dirty = true;
            p.displayClientMessage(Component.translatable("story.nightmarestorm.rewind").withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), false);
            ModNetwork.fx(p, ScreenFxPayload.FADE_BLACK, 1f, 60);
            InjuryEvents.sync(p);
        }
        broadcast(server, LifePayload.RESTARTED, "");

        // The manor first, so the prologue can start; the Otherworld's set pieces follow behind it.
        QueuedBuildContext manor = new QueuedBuildContext(ow, d.manorOrigin, d.manorOrigin.asLong() ^ 0x5EEDL);
        Blueprints.ASHGRAVE_MANOR.build(manor);
        BuildJobs.submit(manor.toJob().onComplete(() -> CampaignDirector.onManorBuilt(server)));
        ServerLevel other = server.getLevel(ModWorldgen.OTHERWORLD);
        if (other != null) for (String id : LANDMARKS) {
            Blueprint bp = Blueprints.get(id);
            BlockPos origin = RegionMap.landmark(Blueprints.landmarkFor(id));
            QueuedBuildContext ctx = new QueuedBuildContext(other, origin, other.getSeed() ^ origin.asLong());
            bp.build(ctx);
            BuildJobs.submit(ctx.toJob());
        }
    }

    private Lives() {}
}
