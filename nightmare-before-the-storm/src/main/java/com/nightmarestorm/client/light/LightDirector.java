package com.nightmarestorm.client.light;

import com.nightmarestorm.client.fx.Atmosphere;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.entity.boss.HollowKing;
import com.nightmarestorm.entity.boss.NightmareBoss;
import com.nightmarestorm.entity.boss.Stormbringer;
import com.nightmarestorm.entity.boss.Widow;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;

import java.util.Locale;

/**
 * Colour and mood of light, applied to the lightmap (the table that turns block/sky light levels into
 * colour). Layers, blended smoothly: the place (manor by day, moonlight by night, each Otherworld region),
 * a nearby boss, an active chase, and lighting cues inside cinematics. On top ride the live modulators:
 * candle flicker on block light, slow pulses, and lightning flashes that light the sky, the fog and the
 * ground for a moment.
 */
public final class LightDirector {
    // Profile layout: block tint rgb, sky tint rgb, block gain, sky gain, flicker, pulse rate, pulse depth, storm-flash chance.
    private static final int N = 12;
    static final float[] MANOR_DAY   = {1.00f, 0.90f, 0.76f, 1.00f, 1.00f, 1.00f, 1.00f, 1.00f, 0.10f, 0f, 0f, 0f};
    static final float[] MOONLIGHT   = {1.00f, 0.86f, 0.66f, 0.70f, 0.82f, 1.22f, 1.00f, 1.30f, 0.14f, 0f, 0f, 0f};
    static final float[][] REGION = {
            {1.00f, 0.82f, 0.60f, 0.74f, 0.90f, 0.84f, 1.00f, 0.85f, 0.14f, 0.00f, 0.00f, 0.000f}, // forest: amber lanterns, green-grey sky
            {0.84f, 0.96f, 1.02f, 0.60f, 0.85f, 0.92f, 0.92f, 0.80f, 0.08f, 0.02f, 0.06f, 0.000f}, // drowned: cold, the tide breathing
            {1.06f, 0.84f, 0.54f, 0.82f, 0.70f, 1.02f, 1.05f, 0.85f, 0.20f, 0.00f, 0.00f, 0.000f}, // cathedral: gold candlelight, violet glass
            {1.16f, 0.60f, 0.40f, 1.00f, 0.46f, 0.40f, 1.00f, 0.90f, 0.16f, 0.05f, 0.12f, 0.000f}, // crimson: red glare, slow throb
            {0.90f, 0.95f, 1.10f, 0.55f, 0.65f, 1.05f, 0.95f, 0.75f, 0.10f, 0.03f, 0.15f, 0.004f}, // eye of the storm
    };
    static final float[] WIDOW       = {0.95f, 0.74f, 1.16f, 0.70f, 0.55f, 1.00f, 1.00f, 0.80f, 0.12f, 0.08f, 0.20f, 0f};
    static final float[] HOLLOW_KING = {1.22f, 0.70f, 0.34f, 0.90f, 0.62f, 0.50f, 1.05f, 0.80f, 0.32f, 0.04f, 0.10f, 0f};
    static final float[] STORMBRINGER= {0.80f, 0.90f, 1.16f, 0.50f, 0.60f, 1.10f, 0.95f, 0.70f, 0.10f, 0.06f, 0.18f, 0.012f};
    static final float[] CHASE       = {1.25f, 0.55f, 0.45f, 1.05f, 0.55f, 0.55f, 1.00f, 0.85f, 0.25f, 0.22f, 0.30f, 0f};

    /** Cinematic lighting cues, by name (see {@code CinematicScript#light}). */
    public enum Cue {
        DARK   (new float[]{0.95f, 0.88f, 0.80f, 0.75f, 0.80f, 0.95f, 0.45f, 0.40f, 0.10f, 0f, 0f, 0f}),
        CANDLE (new float[]{1.12f, 0.80f, 0.50f, 0.65f, 0.65f, 0.80f, 1.05f, 0.55f, 0.40f, 0f, 0f, 0f}),
        BLOOD  (new float[]{1.30f, 0.45f, 0.38f, 1.10f, 0.40f, 0.40f, 1.00f, 0.80f, 0.15f, 0.12f, 0.35f, 0f}),
        STORM  (new float[]{0.80f, 0.90f, 1.16f, 0.50f, 0.62f, 1.15f, 0.90f, 0.70f, 0.08f, 0f, 0f, 0.05f}),
        COLD   (new float[]{0.80f, 0.92f, 1.10f, 0.62f, 0.78f, 1.20f, 0.90f, 0.90f, 0.05f, 0f, 0f, 0f}),
        DAWN   (new float[]{1.10f, 0.95f, 0.80f, 1.12f, 0.98f, 0.86f, 1.10f, 1.20f, 0.04f, 0f, 0f, 0f});

        final float[] profile;
        Cue(float[] profile) { this.profile = profile; }

        public static Cue byName(String s) {
            try { return valueOf(s.toUpperCase(Locale.ROOT)); } catch (IllegalArgumentException e) { return DARK; }
        }
    }

    private static final float[] current = MANOR_DAY.clone();
    private static final float[] target = new float[N];
    private static final RandomSource RNG = RandomSource.create();
    private static Cue cue;
    private static int cueLeft, cueLength;
    private static float cueStrength, chase, flash, flicker = 1f, flickerNoise, pulse = 1f;
    private static long time;
    private static final float[] BRIGHT = new float[16];
    static { for (int i = 0; i < 16; i++) { float f = i / 15f; BRIGHT[i] = f / (4f - 3f * f); } }

    /** A lighting cue for {@code ticks}: fades in, holds, fades out. Ending a cinematic drops it. */
    public static void cue(String name, float strength, int ticks) {
        cue = Cue.byName(name);
        cueStrength = Mth.clamp(strength, 0, 1);
        cueLeft = cueLength = Math.max(1, ticks);
    }

    /** 0..1 how hard a chase is on; set every tick by the chase director. */
    public static void setChase(float intensity) { chase = Mth.clamp(intensity, 0, 1); }

    /** A lightning flash: strength 1 is a strike nearby. Reduced-flashing caps it. */
    public static void flash(float strength) {
        float cap = ClientConfig.REDUCE_FLASHING.get() ? 0.3f : 1f;
        flash = Math.max(flash, Math.min(cap, strength));
    }

    public static float flash() { return flash; }

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        time++;
        // Place.
        float[] base;
        if (Atmosphere.inOtherworld()) base = REGION[Atmosphere.region().ordinal()];
        else {
            float night = nightAmount(mc);
            base = mix(MANOR_DAY, MOONLIGHT, night);
        }
        System.arraycopy(base, 0, target, 0, N);
        // A boss nearby takes over most of the mood; deeper phases push it harder.
        NightmareBoss boss = nearestBoss(mc);
        if (boss != null) {
            float[] bp = boss instanceof Widow ? WIDOW : boss instanceof HollowKing ? HOLLOW_KING : boss instanceof Stormbringer ? STORMBRINGER : null;
            if (bp != null) {
                blendInto(target, bp, 0.85f);
                target[10] += 0.05f * boss.phase();
                target[9] += 0.02f * boss.phase();
            }
        }
        if (chase > 0) blendInto(target, CHASE, chase * 0.9f);
        if (cue != null) {
            int fade = Math.min(20, cueLength / 4 + 1);
            float w = cueLeft <= 0 ? 0 : Math.min(1, Math.min((cueLength - cueLeft + 1) / (float) fade, cueLeft / (float) fade));
            blendInto(target, cue.profile, w * cueStrength);
            if (--cueLeft <= 0) cue = null;
        }
        float rate = cue != null || chase > 0 ? 0.15f : 0.04f;
        for (int i = 0; i < N; i++) current[i] += (target[i] - current[i]) * rate;

        // Live modulators.
        flickerNoise += (RNG.nextFloat() - flickerNoise) * 0.45f;
        float dip = RNG.nextFloat() < 0.03f ? 0.6f : 0f;   // now and then a flame gutters
        flicker = 1f - current[8] * (flickerNoise * 0.6f + dip);
        pulse = 1f - current[10] * (0.5f + 0.5f * Mth.sin(time * current[9] * Mth.TWO_PI));
        float scripted = com.nightmarestorm.client.fx.ScreenEffects.flash(com.nightmarestorm.network.ScreenFxPayload.LIGHTNING, 0);
        if (scripted > 0) flash(scripted * 0.8f);
        if (current[11] > 0 && RNG.nextFloat() < current[11]) flash(0.4f + RNG.nextFloat() * 0.5f);
        flash *= flash > 0.3f && RNG.nextFloat() < 0.25f ? 0.55f : 0.8f;   // a stutter, like a real strike
        if (flash < 0.01f) flash = 0;
    }

    /** Called by the lightmap for each (block, sky) cell, with the vanilla colour in ABGR. */
    public static int grade(int block, int sky, int abgr) {
        if (!ClientConfig.LIGHT_GRADING.get() || Minecraft.getInstance().level == null) return abgr;
        float r = (abgr & 0xFF) / 255f, g = (abgr >> 8 & 0xFF) / 255f, b = (abgr >> 16 & 0xFF) / 255f;
        float bw = BRIGHT[block] * current[6] * flicker, sw = BRIGHT[sky] * current[7];
        float t = bw / (bw + sw + 1e-3f);
        float gain = Mth.lerp(t, current[7], current[6] * flicker) * pulse;
        r = r * Mth.lerp(t, current[3], current[0]) * gain;
        g = g * Mth.lerp(t, current[4], current[1]) * gain;
        b = b * Mth.lerp(t, current[5], current[2]) * gain;
        if (flash > 0) {
            float f = flash * (0.25f + 0.75f * BRIGHT[sky]);
            r += f * 0.55f; g += f * 0.6f; b += f * 0.75f;
        }
        return 0xFF000000 | to8(b) << 16 | to8(g) << 8 | to8(r);
    }

    /** Fog picks up the flash and a little of the sky's tint. */
    public static float[] tintFog(float[] rgb) {
        float f = flash * 0.9f;
        return new float[]{
                Math.min(1, rgb[0] * (0.85f + 0.15f * current[3]) + f * 0.55f),
                Math.min(1, rgb[1] * (0.85f + 0.15f * current[4]) + f * 0.6f),
                Math.min(1, rgb[2] * (0.85f + 0.15f * current[5]) + f * 0.75f)};
    }

    private static int to8(float v) { return (int) (Mth.clamp(v, 0, 1) * 255); }

    private static float nightAmount(Minecraft mc) {
        float sun = mc.level.getSunAngle(1f);
        float c = Mth.cos(sun);   // 1 at noon, -1 at midnight
        return Mth.clamp(0.5f - c * 1.5f, 0, 1);
    }

    private static NightmareBoss nearestBoss(Minecraft mc) {
        NightmareBoss best = null;
        double bd = 64 * 64;
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof NightmareBoss b && b.isAlive()) {
                double d = b.distanceToSqr(mc.player);
                if (d < bd) { bd = d; best = b; }
            }
        }
        return best;
    }

    private static float[] mix(float[] a, float[] b, float t) {
        float[] o = new float[N];
        for (int i = 0; i < N; i++) o[i] = Mth.lerp(t, a[i], b[i]);
        return o;
    }

    private static void blendInto(float[] into, float[] p, float w) {
        for (int i = 0; i < N; i++) into[i] = Mth.lerp(w, into[i], p[i]);
    }

    /** For tests and debugging: the profile currently in effect. */
    public static float[] current() { return current.clone(); }

    private LightDirector() {}
}
