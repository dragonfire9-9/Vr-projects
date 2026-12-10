package com.nightmarestorm.client.anim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.HashMap;
import java.util.Map;

/**
 * Keyframed bone animation. Times are in ticks; rotation in degrees, position in pixels, scale as
 * multipliers. Values are interpolated with a Catmull-Rom spline, which gives the smooth follow-through
 * these creatures need without per-key easing data.
 */
public final class AnimationClip {
    public enum Channel { ROTATION, POSITION, SCALE }

    public record Track(float[] times, float[][] values) {
        public float[] sample(float t, boolean loop, float length) {
            int n = times.length;
            if (n == 1 || t <= times[0]) return values[0];
            if (t >= times[n - 1]) return values[n - 1];
            int i = 0;
            while (i < n - 2 && times[i + 1] <= t) i++;
            float u = (t - times[i]) / Math.max(1e-4f, times[i + 1] - times[i]);
            float[] p0 = values[Math.max(0, i - 1)], p1 = values[i], p2 = values[i + 1], p3 = values[Math.min(n - 1, i + 2)];
            float[] out = new float[3];
            float u2 = u * u, u3 = u2 * u;
            for (int k = 0; k < 3; k++) {
                out[k] = 0.5f * ((2 * p1[k]) + (-p0[k] + p2[k]) * u + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * u2 + (-p0[k] + 3 * p1[k] - 3 * p2[k] + p3[k]) * u3);
            }
            return out;
        }
    }

    public final String name;
    public final float length;
    public final boolean loop;
    /** bone → channel → track */
    public final Map<String, Map<Channel, Track>> bones = new HashMap<>();

    private AnimationClip(String name, float length, boolean loop) {
        this.name = name;
        this.length = length;
        this.loop = loop;
    }

    public static AnimationClip parse(String name, JsonObject o) {
        AnimationClip c = new AnimationClip(name, o.get("length").getAsFloat(), o.has("loop") && o.get("loop").getAsBoolean());
        JsonObject bones = o.getAsJsonObject("bones");
        for (String bone : bones.keySet()) {
            JsonObject ch = bones.getAsJsonObject(bone);
            Map<Channel, Track> tracks = new HashMap<>();
            for (Channel channel : Channel.values()) {
                String key = channel.name().toLowerCase();
                if (!ch.has(key)) continue;
                JsonArray keys = ch.getAsJsonArray(key);
                float[] times = new float[keys.size()];
                float[][] vals = new float[keys.size()][];
                for (int i = 0; i < keys.size(); i++) {
                    JsonArray k = keys.get(i).getAsJsonArray();
                    times[i] = k.get(0).getAsFloat();
                    JsonArray v = k.get(1).getAsJsonArray();
                    vals[i] = new float[]{v.get(0).getAsFloat(), v.get(1).getAsFloat(), v.get(2).getAsFloat()};
                }
                tracks.put(channel, new Track(times, vals));
            }
            c.bones.put(bone, tracks);
        }
        return c;
    }

    public float wrap(float t) {
        if (!loop) return Math.min(t, length);
        return length <= 0 ? 0 : t % length;
    }

    public static Map<String, AnimationClip> parseAll(JsonObject o) {
        Map<String, AnimationClip> out = new HashMap<>();
        for (Map.Entry<String, JsonElement> e : o.entrySet()) out.put(e.getKey(), parse(e.getKey(), e.getValue().getAsJsonObject()));
        return out;
    }
}
