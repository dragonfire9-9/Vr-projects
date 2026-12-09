package com.nightmarestorm.client;

import com.nightmarestorm.client.light.LightDirector;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.network.ChasePayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.util.Mth;

/**
 * The feel of a chase on this client: red, throbbing light, the tension score, a heartbeat that quickens as
 * the pack closes, and a field of view that breathes with it. Driven by the server's chase updates; eases
 * back to normal when the chase ends.
 */
public final class ChaseClient {
    private static boolean active;
    private static float target, intensity, progress;
    private static int nextBeat;

    public static void onUpdate(ChasePayload p) {
        boolean was = active;
        active = p.active();
        target = p.active() ? p.intensity() : 0;
        progress = p.progress();
        if (active != was) Minecraft.getInstance().getMusicManager().stopPlaying();   // let the music director re-pick now
    }

    public static boolean active() { return active; }
    public static float intensity() { return intensity; }
    public static float progress() { return progress; }

    public static void tick() {
        intensity += (target - intensity) * (active ? 0.2f : 0.05f);
        if (intensity < 0.005f) intensity = 0;
        LightDirector.setChase(intensity);
        Minecraft mc = Minecraft.getInstance();
        if (intensity > 0.05f && mc.player != null && --nextBeat <= 0) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.AMB_HEARTBEAT.get(), 0.9f + 0.35f * intensity, 0.35f + 0.65f * intensity));
            nextBeat = Math.round(Mth.lerp(intensity, 22, 7));   // ~55 bpm at a distance, ~170 when it's on you
        }
    }

    /** Multiplier on the field of view: a slow tunnel that pulses with the heartbeat. */
    public static float fov(float partial) {
        if (intensity <= 0) return 1f;
        Minecraft mc = Minecraft.getInstance();
        float t = (mc.player == null ? 0 : mc.player.tickCount) + partial;
        return 1f - 0.05f * intensity + 0.015f * intensity * Mth.sin(t * Mth.lerp(intensity, 0.3f, 0.9f));
    }

    public static void reset() { active = false; target = intensity = progress = 0; }

    private ChaseClient() {}
}
