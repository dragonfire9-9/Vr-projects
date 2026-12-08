package com.nightmarestorm.client.fx;

import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.world.Region;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;

/**
 * Client-only ambience: region-specific particle weather around the camera (ash flurries, sea mist,
 * cathedral dust, crimson embers, storm streaks) and sparse positional one-shots (creaks, drips,
 * whispers, distant thunder). Density scales with quality and stays under the particle budget.
 */
public final class AmbientDirector {
    private static int soundCooldown = 100;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        ClientLevel level = mc.level;
        if (p == null || level == null || mc.isPaused()) return;
        RandomSource r = level.random;
        float scale = ClientConfig.particleScale();
        if (Atmosphere.inOtherworld()) {
            Region region = Atmosphere.region();
            int count = Math.round(switch (region) {
                case FOREST -> 3; case DROWNED -> 4; case CATHEDRAL -> 2; case CRIMSON -> 5; case EYE -> 6;
            } * scale);
            if (NightmareParticles.live() > NightmareParticles.budget() * 0.7) count = Math.min(count, 1);
            for (int i = 0; i < count; i++) {
                double x = p.getX() + (r.nextDouble() - 0.5) * 32, y = p.getY() + r.nextDouble() * 12 - 3, z = p.getZ() + (r.nextDouble() - 0.5) * 32;
                ParticleOptions type = pick(region, r);
                double dx = 0, dy = 0, dz = 0;
                if (region == Region.EYE) { dx = 0.25 + r.nextDouble() * 0.2; dy = -0.05; }   // wind toward the eye
                if (region == Region.CRIMSON) dy = 0.01;
                level.addParticle(type, x, y, z, dx, dy, dz);
            }
            if (--soundCooldown <= 0) {
                soundCooldown = 120 + r.nextInt(260);
                SoundEvent s = switch (region) {
                    case FOREST -> r.nextBoolean() ? ModSounds.AMB_CREAK.get() : ModSounds.AMB_WHISPER.get();
                    case DROWNED -> r.nextBoolean() ? ModSounds.AMB_DRIP.get() : ModSounds.AMB_WATER.get();
                    case CATHEDRAL -> r.nextBoolean() ? ModSounds.AMB_CHOIR.get() : ModSounds.AMB_CREAK.get();
                    case CRIMSON -> ModSounds.AMB_RUMBLE.get();
                    case EYE -> ModSounds.AMB_THUNDER.get();
                };
                float vol = 0.6f * ClientConfig.AMBIENCE_VOLUME.get().floatValue();
                double a = r.nextDouble() * Math.PI * 2, d = 8 + r.nextDouble() * 14;
                level.playLocalSound(p.getX() + Math.cos(a) * d, p.getY() + r.nextInt(5) - 1, p.getZ() + Math.sin(a) * d, s, SoundSource.AMBIENT, vol, 0.85f + r.nextFloat() * 0.3f, false);
            }
        } else if (level.isThundering() && r.nextInt(3) == 0 && scale > 0.3f) {
            // Overworld storm: drifting ash-grey motes around the manor grounds.
            level.addParticle(ModParticles.ASH.get(), p.getX() + (r.nextDouble() - 0.5) * 24, p.getY() + r.nextDouble() * 8, p.getZ() + (r.nextDouble() - 0.5) * 24, 0.04, -0.02, 0.02);
        }
    }

    private static ParticleOptions pick(Region region, RandomSource r) {
        return switch (region) {
            case FOREST -> r.nextInt(4) == 0 ? ModParticles.ETHEREAL_MOTE.get() : r.nextInt(3) == 0 ? ModParticles.MIST.get() : ModParticles.ASH.get();
            case DROWNED -> r.nextInt(3) == 0 ? ModParticles.SPIRIT_DUST.get() : ModParticles.MIST.get();
            case CATHEDRAL -> r.nextInt(3) == 0 ? ModParticles.RUNE.get() : ModParticles.SPIRIT_DUST.get();
            case CRIMSON -> r.nextInt(3) == 0 ? ModParticles.CRIMSON_ENERGY.get() : ModParticles.EMBER.get();
            case EYE -> r.nextInt(3) == 0 ? ModParticles.DISTORTED_LIGHT.get() : ModParticles.STORM_STREAK.get();
        };
    }

    private AmbientDirector() {}
}
