package com.nightmarestorm.client.fx;

import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.network.ScreenFxPayload;
import net.minecraft.util.Mth;

/**
 * Timed full-screen effects requested by the server, bosses and cinematics. Each effect has an
 * intensity envelope (quick attack, linear release). Accessibility settings are applied here, so
 * every consumer gets already-safe values.
 */
public final class ScreenEffects {
    private static final int N = 11;
    private static final float[] intensity = new float[N];
    private static final int[] remaining = new int[N];
    private static final int[] total = new int[N];

    public static void add(int effect, float strength, int duration) {
        if (effect < 0 || effect >= N) return;
        if (effect == ScreenFxPayload.INVERT_CONTROLS && ClientConfig.DISABLE_CONTROL_INVERSION.get()) return;
        // Take the stronger of the running and new effect.
        if (value(effect, 0) <= strength) {
            intensity[effect] = strength;
            remaining[effect] = duration;
            total[effect] = Math.max(1, duration);
        }
    }

    public static void tick() {
        for (int i = 0; i < N; i++) if (remaining[i] > 0) remaining[i]--;
    }

    public static void clear() {
        for (int i = 0; i < N; i++) remaining[i] = 0;
    }

    /** Current strength 0..1 of an effect, with a short attack and a linear fade. */
    public static float value(int effect, float partial) {
        if (remaining[effect] <= 0) return 0;
        float t = remaining[effect] - partial;
        float life = total[effect];
        float attack = Mth.clamp((life - t) / 3f, 0, 1);
        float release = Mth.clamp(t / Math.min(life, 20f), 0, 1);
        return intensity[effect] * Math.min(attack + (effect == ScreenFxPayload.FLASH_WHITE || effect == ScreenFxPayload.LIGHTNING ? 1 : 0), 1) * release;
    }

    public static float shake(float partial) {
        return value(ScreenFxPayload.SHAKE, partial) * ClientConfig.CAMERA_SHAKE.get().floatValue();
    }

    /** Flashes are capped when "reduce flashing" is on. */
    public static float flash(int effect, float partial) {
        float v = value(effect, partial);
        return ClientConfig.REDUCE_FLASHING.get() ? Math.min(v, 0.2f) : v;
    }

    public static boolean inverted() {
        return remaining[ScreenFxPayload.INVERT_CONTROLS] > 0 && !ClientConfig.DISABLE_CONTROL_INVERSION.get();
    }

    private ScreenEffects() {}
}
