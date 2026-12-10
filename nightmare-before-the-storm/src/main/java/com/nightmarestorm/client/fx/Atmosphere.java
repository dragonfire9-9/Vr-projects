package com.nightmarestorm.client.fx;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.client.cine.CinematicPlayer;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.world.Region;
import com.nightmarestorm.world.RegionMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;

/**
 * Smoothly-blended per-region atmosphere: fog distance and colour, sky gradient, colour grade.
 * Values ease towards their targets so walking from forest into the crimson glare is a slow turn.
 */
public final class Atmosphere {
    /** Per region: fog start fraction, fog end fraction (of render distance), fog RGB, sky top RGB, grade tint RGB, desaturation. */
    private static final float[][] PROFILE = {
            {0.02f, 0.38f, 0.17f, 0.18f, 0.20f, 0.06f, 0.07f, 0.09f, 0.92f, 0.96f, 1.00f, 0.35f}, // forest
            {0.00f, 0.28f, 0.15f, 0.20f, 0.22f, 0.05f, 0.08f, 0.10f, 0.88f, 0.98f, 1.02f, 0.40f}, // drowned: thick sea fog
            {0.05f, 0.45f, 0.18f, 0.16f, 0.21f, 0.08f, 0.06f, 0.11f, 0.97f, 0.92f, 1.04f, 0.30f}, // cathedral
            {0.05f, 0.50f, 0.26f, 0.08f, 0.07f, 0.16f, 0.03f, 0.03f, 1.10f, 0.88f, 0.84f, 0.15f}, // crimson
            {0.08f, 0.60f, 0.12f, 0.15f, 0.22f, 0.04f, 0.07f, 0.13f, 0.90f, 0.97f, 1.08f, 0.45f}, // eye
    };
    private static final float[] current = PROFILE[0].clone();
    private static boolean inOtherworld;
    private static Region region = Region.FOREST;

    public static void tick() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        inOtherworld = p != null && p.level().dimension() == ModWorldgen.OTHERWORLD;
        if (!inOtherworld) return;
        region = RegionMap.regionAt(p.getX(), p.getZ());
        float[] target = PROFILE[region.ordinal()];
        for (int i = 0; i < current.length; i++) current[i] += (target[i] - current[i]) * 0.02f;
    }

    public static boolean inOtherworld() { return inOtherworld; }
    public static Region region() { return region; }

    public static float fogStart() { return current[0]; }

    /** Fog end as a fraction of render distance, scaled by the fog-density option and dread. */
    public static float fogEnd() {
        float density = ClientConfig.FOG_DENSITY.get().floatValue();
        float dread = ClientState.dread / 100f;
        return Mth.clamp(current[1] / Math.max(0.2f, density) * (1f - dread * 0.25f), 0.08f, 1f);
    }

    public static float[] fogColor() { return new float[]{current[2], current[3], current[4]}; }
    public static float[] skyTop() { return new float[]{current[5], current[6], current[7]}; }

    /** Uniform values for the post shader, all already scaled by options. */
    public static float[] grade(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        float dread = ClientState.dread / 100f;
        boolean distorted = p != null && p.hasEffect(ModEffects.DISTORTED);
        boolean terror = p != null && p.hasEffect(ModEffects.TERROR);
        float vignette = (inOtherworld ? 0.45f : 0.15f) + dread * 0.4f;
        float grain = ClientConfig.FILM_GRAIN.get() ? (inOtherworld ? 0.7f : 0.35f) + dread * 0.4f : 0f;
        float chroma = ClientConfig.CHROMATIC.get() ? ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.CHROMATIC, partial) + (distorted ? 0.4f : 0) + dread * 0.2f : 0f;
        float distort = ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.DISTORT, partial) + (distorted ? 0.5f : 0);
        float desat = (inOtherworld ? current[11] : 0.1f) + (terror ? 0.2f : 0);
        float tr = inOtherworld ? current[8] : 1f, tg = inOtherworld ? current[9] : 1f, tb = inOtherworld ? current[10] : 1f;
        boolean low = ClientConfig.QUALITY.get() == ClientConfig.Quality.LOW;
        float bloom = ClientConfig.BLOOM.get() && !low ? (inOtherworld ? 0.55f : 0.25f) : 0f;
        float blur = low ? 0 : ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.BLUR_HURT, partial);
        if (CinematicPlayer.active()) { grain += 0.2f; vignette += 0.2f; }
        float chase = com.nightmarestorm.client.ChaseClient.intensity();
        if (chase > 0) { vignette += 0.35f * chase; chroma += ClientConfig.CHROMATIC.get() ? 0.15f * chase : 0; }
        return new float[]{vignette, grain, chroma, distort, desat, tr, tg, tb, bloom, blur};
    }

    /** The post pass only runs where it matters (or while an effect is playing). */
    public static boolean postActive() {
        if (!ClientConfig.POST_EFFECTS.get()) return false;
        return inOtherworld || CinematicPlayer.active() || ClientState.dread > 5 || com.nightmarestorm.client.ChaseClient.intensity() > 0
                || ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.DISTORT, 0) > 0
                || ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.CHROMATIC, 0) > 0
                || ScreenEffects.value(com.nightmarestorm.network.ScreenFxPayload.BLUR_HURT, 0) > 0;
    }

    private Atmosphere() {}
}
