package com.nightmarestorm.story;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * A camera cinematic shared by server and client. Positions are in the anchor's local frame:
 * x = right, y = up, z = forward (the anchor's facing). The client samples the path with
 * Catmull-Rom interpolation and runs cues (dialogue, screen effects, sounds) locally; the server
 * only needs the duration to keep the player safe while it plays.
 */
public final class CinematicScript {
    public record Key(int tick, Vec3 pos, Vec3 look, float fov, float roll) {}

    public enum CueType { SAY, FX, SOUND, TITLE, LIGHT }

    public record Cue(int tick, CueType type, String a, String b, float f, int d) {}

    public final String id;
    public final List<Key> keys = new ArrayList<>();
    public final List<Cue> cues = new ArrayList<>();
    public int duration;
    public boolean letterbox = true;
    /** Ticks of fade-from-black at the start and fade-to-black at the end (0 = none). */
    public int fadeIn = 20, fadeOut = 20;

    public CinematicScript(String id) { this.id = id; }

    // ------------------------------------------------------------ authoring

    public CinematicScript key(int tick, double x, double y, double z, double lx, double ly, double lz) {
        return key(tick, x, y, z, lx, ly, lz, 70f, 0f);
    }

    public CinematicScript key(int tick, double x, double y, double z, double lx, double ly, double lz, float fov, float roll) {
        keys.add(new Key(tick, new Vec3(x, y, z), new Vec3(lx, ly, lz), fov, roll));
        keys.sort(Comparator.comparingInt(Key::tick));
        duration = Math.max(duration, tick);
        return this;
    }

    public CinematicScript say(int tick, String speaker, String key, int duration) {
        addCue(new Cue(tick, CueType.SAY, speaker, key, 0, duration));
        return this;
    }

    public CinematicScript fx(int tick, int effect, float intensity, int duration) {
        addCue(new Cue(tick, CueType.FX, Integer.toString(effect), "", intensity, duration));
        return this;
    }

    /** {@code sound} is a sound event id without namespace (e.g. "event.sting"), or a full id. */
    public CinematicScript sound(int tick, String sound, float volume, float pitch) {
        addCue(new Cue(tick, CueType.SOUND, sound, Float.toString(pitch), volume, 0));
        return this;
    }

    public CinematicScript title(int tick, String key, int duration) {
        addCue(new Cue(tick, CueType.TITLE, key, "", 0, duration));
        return this;
    }

    /** A lighting mood for {@code duration} ticks (0 = to the end of the scene): dark, candle, blood, storm, cold or dawn (client LightDirector.Cue). */
    public CinematicScript light(int tick, String mood, float strength, int duration) {
        addCue(new Cue(tick, CueType.LIGHT, mood, "", strength, duration));
        return this;
    }

    /** Keeps cues in time order however they were authored (stable for cues on the same tick). */
    private void addCue(Cue c) {
        int i = cues.size();
        while (i > 0 && cues.get(i - 1).tick() > c.tick()) i--;
        cues.add(i, c);
    }

    public CinematicScript length(int ticks) { duration = Math.max(duration, ticks); return this; }
    public CinematicScript fades(int in, int out) { fadeIn = in; fadeOut = out; return this; }
    public CinematicScript noLetterbox() { letterbox = false; return this; }

    // ------------------------------------------------------------ sampling

    /** Camera state at a (fractional) tick, in local space. */
    public Key sample(float t) {
        if (keys.isEmpty()) return new Key(0, Vec3.ZERO, new Vec3(0, 0, 1), 70, 0);
        if (keys.size() == 1 || t <= keys.get(0).tick()) return keys.get(0);
        Key last = keys.get(keys.size() - 1);
        if (t >= last.tick()) return last;
        int i = 0;
        while (i < keys.size() - 2 && keys.get(i + 1).tick() <= t) i++;
        Key k0 = keys.get(Math.max(0, i - 1)), k1 = keys.get(i), k2 = keys.get(i + 1), k3 = keys.get(Math.min(keys.size() - 1, i + 2));
        float u = (t - k1.tick()) / Math.max(1f, k2.tick() - k1.tick());
        u = smooth(u);
        return new Key((int) t, catmull(k0.pos(), k1.pos(), k2.pos(), k3.pos(), u), catmull(k0.look(), k1.look(), k2.look(), k3.look(), u),
                lerp(k1.fov(), k2.fov(), u), lerp(k1.roll(), k2.roll(), u));
    }

    private static float smooth(float u) { return u * u * (3 - 2 * u) * 0.35f + u * 0.65f; }
    private static float lerp(float a, float b, float u) { return a + (b - a) * u; }

    private static Vec3 catmull(Vec3 p0, Vec3 p1, Vec3 p2, Vec3 p3, double t) {
        double t2 = t * t, t3 = t2 * t;
        return new Vec3(cm(p0.x, p1.x, p2.x, p3.x, t, t2, t3), cm(p0.y, p1.y, p2.y, p3.y, t, t2, t3), cm(p0.z, p1.z, p2.z, p3.z, t, t2, t3));
    }

    private static double cm(double a, double b, double c, double d, double t, double t2, double t3) {
        return 0.5 * ((2 * b) + (-a + c) * t + (2 * a - 5 * b + 4 * c - d) * t2 + (-a + 3 * b - 3 * c + d) * t3);
    }

    /** Converts a local-space point to world space for an anchor at {@code origin} facing {@code yaw}. */
    public static Vec3 toWorld(Vec3 origin, float yaw, Vec3 local) {
        double r = Math.toRadians(yaw);
        double fx = -Math.sin(r), fz = Math.cos(r);   // forward
        double rx = -Math.cos(r), rz = -Math.sin(r);  // right
        return new Vec3(origin.x + rx * local.x + fx * local.z, origin.y + local.y, origin.z + rz * local.x + fz * local.z);
    }
}
