package com.nightmarestorm.client.anim;

import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;

import java.util.Map;

/**
 * Per-entity animation state: a looping base layer that cross-fades between locomotion clips,
 * and a one-shot action layer (attacks, gestures) that blends in over the base and back out.
 */
public final class Animator {
    private static final float BASE_FADE = 6f, ACTION_IN = 3f, ACTION_OUT = 5f;

    private String base = "idle", prevBase = null;
    private float baseStart, prevBaseStart, fadeStart = -100;
    private String action;
    private float actionStart;
    private int lastSeq = -1;

    /** Feed the synced action word ((seq << 8) | index); starts the clip when the sequence changes. */
    public void syncAction(int data, String[] names, Map<String, AnimationClip> clips, float now) {
        int seq = data >>> 8;
        if (lastSeq == -1) { lastSeq = seq; return; }   // first sight: don't replay an old action
        if (seq == lastSeq) return;
        lastSeq = seq;
        int idx = data & 0xFF;
        if (idx < names.length && clips.containsKey(names[idx])) {
            action = names[idx];
            actionStart = now;
        }
    }

    public void playAction(String name, float now) { action = name; actionStart = now; }

    public void setBase(String name, Map<String, AnimationClip> clips, float now) {
        if (!clips.containsKey(name)) name = clips.containsKey("idle") ? "idle" : name;
        if (name.equals(base)) return;
        prevBase = base;
        prevBaseStart = baseStart;
        base = name;
        baseStart = now;
        fadeStart = now;
    }

    public boolean actionPlaying(Map<String, AnimationClip> clips, float now) {
        AnimationClip a = action == null ? null : clips.get(action);
        return a != null && now - actionStart < a.length;
    }

    /** Resets the parts, then applies base and action layers. */
    public void apply(Map<String, ModelPart> parts, Map<String, AnimationClip> clips, float now) {
        for (ModelPart p : parts.values()) p.resetPose();
        AnimationClip cur = clips.get(base);
        AnimationClip prev = prevBase == null ? null : clips.get(prevBase);
        float fade = Mth.clamp((now - fadeStart) / BASE_FADE, 0, 1);
        AnimationClip act = action == null ? null : clips.get(action);
        float actT = now - actionStart;
        float actW = 0;
        if (act != null) {
            if (actT >= act.length) action = null;
            else actW = Math.min(Mth.clamp(actT / ACTION_IN, 0, 1), Mth.clamp((act.length - actT) / ACTION_OUT, 0, 1));
        }
        for (Map.Entry<String, ModelPart> e : parts.entrySet()) {
            String bone = e.getKey();
            float[][] b = sample(cur, bone, now - baseStart);
            if (prev != null && fade < 1) b = mix(sample(prev, bone, now - prevBaseStart), b, fade);
            if (actW > 0) {
                float[][] a = sample(act, bone, actT);
                if (a != null) b = mix(b, a, actW);
            }
            if (b != null) applyTo(e.getValue(), b);
        }
    }

    private static float[][] sample(AnimationClip clip, String bone, float t) {
        if (clip == null) return null;
        Map<AnimationClip.Channel, AnimationClip.Track> tracks = clip.bones.get(bone);
        if (tracks == null) return null;
        float tt = clip.wrap(t);
        float[][] out = {{0, 0, 0}, {0, 0, 0}, {1, 1, 1}};
        AnimationClip.Track r = tracks.get(AnimationClip.Channel.ROTATION), p = tracks.get(AnimationClip.Channel.POSITION), s = tracks.get(AnimationClip.Channel.SCALE);
        if (r != null) out[0] = r.sample(tt, clip.loop, clip.length);
        if (p != null) out[1] = p.sample(tt, clip.loop, clip.length);
        if (s != null) out[2] = s.sample(tt, clip.loop, clip.length);
        return out;
    }

    private static float[][] mix(float[][] a, float[][] b, float w) {
        if (a == null && b == null) return null;
        if (a == null) a = new float[][]{{0, 0, 0}, {0, 0, 0}, {1, 1, 1}};
        if (b == null) b = new float[][]{{0, 0, 0}, {0, 0, 0}, {1, 1, 1}};
        float[][] o = new float[3][3];
        for (int i = 0; i < 3; i++) for (int k = 0; k < 3; k++) o[i][k] = a[i][k] + (b[i][k] - a[i][k]) * w;
        return o;
    }

    private static void applyTo(ModelPart part, float[][] v) {
        part.xRot += v[0][0] * Mth.DEG_TO_RAD;
        part.yRot += v[0][1] * Mth.DEG_TO_RAD;
        part.zRot += v[0][2] * Mth.DEG_TO_RAD;
        // Clips are authored y-up; model space is y-down.
        part.x += v[1][0];
        part.y -= v[1][1];
        part.z += v[1][2];
        part.xScale = v[2][0];
        part.yScale = v[2][1];
        part.zScale = v[2][2];
    }
}
