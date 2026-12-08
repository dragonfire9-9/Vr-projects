package com.nightmarestorm.client.fx;

import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModParticles;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

/**
 * Every custom particle is one class driven by a {@link Style}: lifetime, size, colour ramp,
 * gravity, drag, drift, emissive or not. A global budget (scaled by quality and density options)
 * caps how many live at once; spawns over budget are dropped, oldest effects keep playing.
 */
public final class NightmareParticles {
    private static int live;

    public record Style(int life, int lifeVar, float size, float sizeEnd, int rgbStart, int rgbEnd, float alpha,
                        float gravity, float drag, float drift, boolean glow, boolean animated, float spin) {}

    private static Style style(SimpleParticleType t) {
        if (t == ModParticles.ETHEREAL_MOTE.get()) return new Style(80, 40, 0.06f, 0.0f, 0xC8E0FF, 0x6080C0, 0.8f, -0.002f, 0.96f, 0.01f, true, false, 0);
        if (t == ModParticles.SPIRIT_DUST.get()) return new Style(60, 30, 0.05f, 0.02f, 0xE8F0FF, 0x8098C0, 0.7f, -0.004f, 0.94f, 0.008f, true, false, 0);
        if (t == ModParticles.MIST.get()) return new Style(120, 60, 0.6f, 1.2f, 0xA0A8B0, 0x606870, 0.18f, 0f, 0.98f, 0.004f, false, false, 0.002f);
        if (t == ModParticles.CRIMSON_ENERGY.get()) return new Style(30, 10, 0.12f, 0.0f, 0xFF4040, 0x600000, 0.9f, -0.01f, 0.9f, 0.02f, true, false, 0);
        if (t == ModParticles.CORRUPTED_SMOKE.get()) return new Style(50, 20, 0.25f, 0.6f, 0x302030, 0x100810, 0.6f, -0.006f, 0.95f, 0.01f, false, true, 0.02f);
        if (t == ModParticles.EMBER.get()) return new Style(50, 30, 0.05f, 0.0f, 0xFFC060, 0xC02000, 1f, -0.008f, 0.96f, 0.012f, true, false, 0);
        if (t == ModParticles.DISTORTED_LIGHT.get()) return new Style(24, 10, 0.18f, 0.0f, 0xE0D0FF, 0x6040A0, 0.85f, 0f, 0.85f, 0.03f, true, true, 0.1f);
        if (t == ModParticles.GHOST_TRAIL.get()) return new Style(30, 10, 0.2f, 0.0f, 0xB0C8E0, 0x405070, 0.45f, -0.002f, 0.9f, 0.004f, true, false, 0);
        if (t == ModParticles.RESIDUE.get()) return new Style(70, 30, 0.04f, 0.04f, 0x9070C0, 0x302040, 0.8f, 0.002f, 0.97f, 0.005f, true, false, 0);
        if (t == ModParticles.PORTAL_WARP.get()) return new Style(40, 20, 0.14f, 0.0f, 0xC080FF, 0x400080, 0.9f, 0f, 0.92f, 0.02f, true, true, 0.15f);
        if (t == ModParticles.SPARK.get()) return new Style(12, 8, 0.06f, 0.0f, 0xFFFFFF, 0x60C0FF, 1f, 0.02f, 0.9f, 0.03f, true, false, 0);
        if (t == ModParticles.DEBRIS.get()) return new Style(40, 20, 0.1f, 0.1f, 0x606060, 0x303030, 1f, 0.06f, 0.96f, 0f, false, true, 0.2f);
        if (t == ModParticles.FOOTPRINT.get()) return new Style(400, 0, 0.25f, 0.25f, 0x201818, 0x201818, 0.6f, 0f, 0f, 0f, false, false, 0);
        if (t == ModParticles.RUNE.get()) return new Style(40, 20, 0.14f, 0.05f, 0xFFD080, 0xA06020, 1f, -0.01f, 0.92f, 0.005f, true, true, 0);
        if (t == ModParticles.ENERGY_BURST.get()) return new Style(16, 6, 0.3f, 0.0f, 0xFFFFFF, 0x8080FF, 0.9f, 0f, 0.8f, 0f, true, true, 0);
        if (t == ModParticles.STORM_STREAK.get()) return new Style(18, 8, 0.08f, 0.02f, 0xD0F0FF, 0x4080C0, 0.8f, 0f, 0.98f, 0.0f, true, false, 0);
        if (t == ModParticles.BLOOD_MIST.get()) return new Style(30, 10, 0.12f, 0.2f, 0x700808, 0x300000, 0.6f, 0.01f, 0.9f, 0.005f, false, false, 0);
        return new Style(60, 40, 0.04f, 0.02f, 0x808080, 0x303030, 0.8f, 0.004f, 0.98f, 0.01f, false, false, 0); // ash
    }

    public static void register(RegisterParticleProvidersEvent e) {
        for (var holder : new java.util.ArrayList<>(ModParticles.PARTICLES.getEntries())) {
            @SuppressWarnings("unchecked")
            SimpleParticleType type = (SimpleParticleType) holder.get();
            e.registerSpriteSet(type, sprites -> new Provider(sprites, style(type)));
        }
    }

    public static int budget() {
        return (int) (ClientConfig.PARTICLE_BUDGET.get() * Math.max(0.25f, ClientConfig.particleScale()));
    }

    public static int live() { return live; }

    private record Provider(SpriteSet sprites, Style s) implements ParticleProvider<SimpleParticleType> {
        @Override
        public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z, double dx, double dy, double dz) {
            if (live >= budget()) return null;
            return new P(level, x, y, z, dx, dy, dz, sprites, s);
        }
    }

    private static final class P extends TextureSheetParticle {
        private final SpriteSet sprites;
        private final Style s;
        private final float baseSize;
        private float spin;

        P(ClientLevel level, double x, double y, double z, double dx, double dy, double dz, SpriteSet sprites, Style s) {
            super(level, x, y, z, 0, 0, 0);
            this.sprites = sprites;
            this.s = s;
            this.xd = dx + (random.nextFloat() - 0.5f) * s.drift();
            this.yd = dy + (random.nextFloat() - 0.5f) * s.drift();
            this.zd = dz + (random.nextFloat() - 0.5f) * s.drift();
            this.lifetime = s.life() + (s.lifeVar() > 0 ? random.nextInt(s.lifeVar()) : 0);
            this.gravity = s.gravity();
            this.friction = s.drag();
            this.hasPhysics = s.gravity() > 0.02f;
            this.baseSize = s.size() * (0.8f + random.nextFloat() * 0.4f);
            this.quadSize = baseSize;
            this.spin = (random.nextFloat() - 0.5f) * s.spin();
            this.roll = random.nextFloat() * Mth.TWO_PI;
            this.oRoll = roll;
            setColorAt(0);
            this.alpha = s.alpha();
            if (s.animated()) setSpriteFromAge(sprites); else pickSprite(sprites);
            live++;
        }

        private void setColorAt(float t) {
            int a = s.rgbStart(), b = s.rgbEnd();
            rCol = Mth.lerp(t, (a >> 16 & 255), (b >> 16 & 255)) / 255f;
            gCol = Mth.lerp(t, (a >> 8 & 255), (b >> 8 & 255)) / 255f;
            bCol = Mth.lerp(t, (a & 255), (b & 255)) / 255f;
        }

        @Override
        public void tick() {
            super.tick();
            float t = (float) age / lifetime;
            setColorAt(t);
            quadSize = Mth.lerp(t, baseSize, baseSize * (s.sizeEnd() / Math.max(0.0001f, s.size())));
            alpha = s.alpha() * Math.min(1f, Math.min(age / 4f, (lifetime - age) / 8f));
            oRoll = roll;
            roll += spin;
            if (s.animated()) setSpriteFromAge(sprites);
        }

        @Override
        public void remove() {
            if (!removed) live--;
            super.remove();
        }

        @Override
        protected int getLightColor(float partial) {
            return s.glow() ? 0xF000F0 : super.getLightColor(partial);
        }

        @Override
        public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }

    private NightmareParticles() {}
}
