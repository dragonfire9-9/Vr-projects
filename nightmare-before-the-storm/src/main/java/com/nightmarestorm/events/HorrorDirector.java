package com.nightmarestorm.events;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.block.RitualCandleBlock;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModEntities;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.core.PlayerNightmareData;
import com.nightmarestorm.entity.creature.Watcher;
import com.nightmarestorm.network.HorrorVisualPayload;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.ScreenFxPayload;
import com.nightmarestorm.story.CampaignData;
import com.nightmarestorm.story.Chapter;
import com.nightmarestorm.story.Friend;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The horror director: paces scripted scares per player. Each second it rolls against a chance
 * that grows with dread and time since the last scare, picks an event whose conditions fit
 * (indoors/outdoors, region, lost friends) and whose own cooldown has expired, and plays it.
 * Visual scares are sent only to the player they are meant for. Ritual candles keep them away.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class HorrorDirector {
    private static final int MIN_GAP = 20 * 25;

    private enum Scare {
        SILHOUETTE(20 * 90), FOOTSTEPS(20 * 60), WHISPER(20 * 45), CORNER_FIGURE(20 * 120), FALSE_FRIEND(20 * 180),
        DISTANT_LIGHT(20 * 120), KNOCK(20 * 120), DOOR(20 * 90), STING(20 * 150), SILENCE(20 * 240), WATCHER(20 * 300);

        final int cooldown;
        Scare(int cooldown) { this.cooldown = cooldown; }
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer sp) || sp.tickCount % 20 != 0 || sp.isSpectator() || sp.isCreative()) return;
        double rate = ServerConfig.HORROR_EVENT_RATE.get();
        if (rate <= 0) return;
        ServerLevel level = sp.serverLevel();
        PlayerNightmareData data = ModAttachments.of(sp);
        if (data.cinematicTicks > 0) return;
        CampaignData campaign = CampaignData.get(level);
        boolean otherworld = level.dimension() == ModWorldgen.OTHERWORLD;
        boolean inManor = level.dimension() == Level.OVERWORLD && campaign.manorOrigin != null
                && !campaign.chapter.atLeast(Chapter.COMPLETE) && sp.blockPosition().closerThan(campaign.manorOrigin, 48);
        if (!otherworld && !inManor) {
            data.dread = Math.max(0, data.dread - 0.5f);
            return;
        }
        if (RitualCandleBlock.isWarded(level, sp.blockPosition())) return;

        long now = level.getGameTime();
        long since = now - data.lastHorrorEvent;
        if (since < MIN_GAP / rate) return;
        // Chance per second: grows from ~1% towards ~6% with time and dread.
        double chance = (0.01 + Math.min(0.03, since / 72000.0) + data.dread / 100.0 * 0.02) * rate;
        RandomSource r = sp.getRandom();
        if (r.nextDouble() > chance) return;

        boolean indoors = !level.canSeeSky(sp.blockPosition().above());
        boolean anyLost = false;
        for (Friend f : Friend.values()) anyLost |= !campaign.alive(f);
        List<Scare> options = new ArrayList<>();
        for (Scare s : Scare.values()) {
            Long until = data.eventCooldowns.get(s.name());
            if (until != null && until > now) continue;
            boolean ok = switch (s) {
                case SILHOUETTE, DISTANT_LIGHT -> !indoors;
                case CORNER_FIGURE, KNOCK, DOOR -> indoors;
                case FALSE_FRIEND -> anyLost && otherworld;
                case WATCHER -> otherworld && !indoors && campaign.chapter.atLeast(Chapter.FOREST);
                case SILENCE -> data.dread > 30;
                default -> true;
            };
            if (ok) options.add(s);
        }
        if (options.isEmpty()) return;
        Scare pick = options.get(r.nextInt(options.size()));
        if (play(sp, level, pick, campaign, r)) {
            data.lastHorrorEvent = now;
            data.eventCooldowns.put(pick.name(), now + pick.cooldown);
            data.addDread(6f);
        }
    }

    private static boolean play(ServerPlayer sp, ServerLevel level, Scare s, CampaignData campaign, RandomSource r) {
        Vec3 look = sp.getLookAngle().multiply(1, 0, 1).normalize();
        float yaw = sp.getYRot();
        switch (s) {
            case SILHOUETTE -> {
                // Off to one side, far enough to doubt.
                double ang = Math.toRadians(yaw + (r.nextBoolean() ? 55 : -55) + 90);
                double d = 24 + r.nextDouble() * 14;
                Vec3 at = ground(level, sp.getX() + Math.cos(ang) * d, sp.getZ() + Math.sin(ang) * d);
                visual(sp, HorrorVisualPayload.SILHOUETTE, at, yaw + 180, 80);
            }
            case FOOTSTEPS -> {
                Vec3 at = sp.position().subtract(look.scale(4));
                visual(sp, HorrorVisualPayload.FOOTSTEPS_BEHIND, at, yaw, 50);
            }
            case WHISPER -> {
                visual(sp, HorrorVisualPayload.WHISPER, sp.getEyePosition(), yaw, 60);
                ModNetwork.say(sp, "entity", "horror.nightmarestorm.whisper." + r.nextInt(8), 50);
            }
            case CORNER_FIGURE -> {
                Vec3 at = sp.position().add(look.scale(8 + r.nextInt(4))).add(look.z * 2, 0, -look.x * 2);
                visual(sp, HorrorVisualPayload.CORNER_FIGURE, at, yaw + 180, 30);
            }
            case FALSE_FRIEND -> {
                List<Friend> lost = new ArrayList<>();
                for (Friend f : Friend.values()) if (!campaign.alive(f)) lost.add(f);
                Friend f = lost.get(r.nextInt(lost.size()));
                double ang = Math.toRadians(yaw + 90 + (r.nextDouble() - 0.5) * 50);
                Vec3 at = ground(level, sp.getX() + Math.cos(ang) * 20, sp.getZ() + Math.sin(ang) * 20);
                ModNetwork.send(sp, new HorrorVisualPayload(HorrorVisualPayload.FALSE_FRIEND + 16 * (f.ordinal() + 1), at.x, at.y, at.z, yaw + 180, 100));
                ModNetwork.say(sp, f.id, "horror.nightmarestorm.false_friend." + f.id, 70);
            }
            case DISTANT_LIGHT -> {
                double ang = Math.toRadians(yaw + 90 + (r.nextDouble() - 0.5) * 70);
                Vec3 at = ground(level, sp.getX() + Math.cos(ang) * 60, sp.getZ() + Math.sin(ang) * 60).add(0, 1.5, 0);
                visual(sp, HorrorVisualPayload.DISTANT_LIGHT, at, 0, 200);
            }
            case KNOCK -> sound(sp, ModSounds.EVT_KNOCK.get(), sp.position().add(r.nextGaussian() * 6, 0, r.nextGaussian() * 6), 1f);
            case DOOR -> sound(sp, ModSounds.EVT_DOOR.get(), sp.position().add(r.nextGaussian() * 8, 0, r.nextGaussian() * 8), 0.9f);
            case STING -> {
                sound(sp, ModSounds.EVT_STING.get(), sp.position(), 1f);
                ModNetwork.fx(sp, ScreenFxPayload.VIGNETTE, 0.6f, 40);
            }
            case SILENCE -> {
                ModNetwork.fx(sp, ScreenFxPayload.SILENCE, 1f, 100);
                sound(sp, ModSounds.EVT_RING.get(), sp.position(), 0.6f);
            }
            case WATCHER -> {
                if (!level.getEntitiesOfClass(Watcher.class, sp.getBoundingBox().inflate(64)).isEmpty()) return false;
                Vec3 at = ground(level, sp.getX() - look.x * 30, sp.getZ() - look.z * 30);
                Watcher w = ModEntities.WATCHER.get().create(level);
                if (w == null) return false;
                w.moveTo(at.x, at.y, at.z, yaw, 0);
                w.finalizeSpawn(level, level.getCurrentDifficultyAt(BlockPos.containing(at)), MobSpawnType.EVENT, null);
                level.addFreshEntity(w);
            }
        }
        return true;
    }

    private static void visual(ServerPlayer sp, int kind, Vec3 at, float yaw, int duration) {
        ModNetwork.send(sp, new HorrorVisualPayload(kind, at.x, at.y, at.z, yaw, duration));
    }

    /** Plays a sound only this player hears. */
    private static void sound(ServerPlayer sp, SoundEvent ev, Vec3 at, float volume) {
        sp.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
                net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(ev), SoundSource.AMBIENT, at.x, at.y, at.z, volume, 0.9f + sp.getRandom().nextFloat() * 0.2f, sp.getRandom().nextLong()));
    }

    private static Vec3 ground(ServerLevel level, double x, double z) {
        int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
        return new Vec3(x, y, z);
    }

    private HorrorDirector() {}
}
