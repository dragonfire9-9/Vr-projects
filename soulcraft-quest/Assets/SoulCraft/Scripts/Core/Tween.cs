using System;
using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    public enum Ease { Linear, InCubic, OutCubic, InOutCubic, OutQuint, OutBack, InOutSine }

    /// <summary>
    /// Allocation-light tween runner. Every UI and scene animation goes through here,
    /// so the global animation speed / reduce-motion setting applies everywhere.
    /// Starting a tween with the same key cancels the previous one (no fighting animations).
    /// </summary>
    public class Tween : MonoBehaviour
    {
        class Item
        {
            public object key;
            public float duration, delay, t;
            public Action<float> step;
            public Action done;
            public Ease ease;
            public bool dead;
        }

        static Tween instance;
        readonly List<Item> items = new List<Item>(64);
        readonly List<Item> pending = new List<Item>(16);

        /// <summary>Multiplier on animation speed (Settings &gt; Appearance). 0 = instant.</summary>
        public static float SpeedScale = 1f;

        static Tween Inst
        {
            get
            {
                if (instance == null)
                {
                    var go = new GameObject("[Tween]");
                    DontDestroyOnLoad(go);
                    instance = go.AddComponent<Tween>();
                }
                return instance;
            }
        }

        public static void To(object key, float duration, Action<float> step, Ease ease = Ease.OutCubic, Action done = null, float delay = 0f)
        {
            var inst = Inst;
            if (key != null) Kill(key);
            var it = new Item { key = key, duration = Mathf.Max(0.0001f, duration), delay = delay, step = step, done = done, ease = ease };
            if (SpeedScale <= 0.01f)
            {
                step?.Invoke(1f);
                done?.Invoke();
                return;
            }
            inst.pending.Add(it);
        }

        public static void Kill(object key)
        {
            if (instance == null || key == null) return;
            foreach (var it in instance.items) if (Equals(it.key, key)) it.dead = true;
            foreach (var it in instance.pending) if (Equals(it.key, key)) it.dead = true;
        }

        void Update()
        {
            if (pending.Count > 0) { items.AddRange(pending); pending.Clear(); }
            float dt = Time.unscaledDeltaTime * Mathf.Max(0.05f, SpeedScale);
            for (int k = 0; k < items.Count; k++)
            {
                var it = items[k];
                if (it.dead) continue;
                if (it.delay > 0f) { it.delay -= dt; continue; }
                it.t += dt / it.duration;
                float p = Mathf.Clamp01(it.t);
                try { it.step?.Invoke(Evaluate(it.ease, p)); }
                catch (Exception e) { Debug.LogException(e); it.dead = true; continue; }
                if (p >= 1f)
                {
                    it.dead = true;
                    try { it.done?.Invoke(); } catch (Exception e) { Debug.LogException(e); }
                }
            }
            items.RemoveAll(x => x.dead);
        }

        public static float Evaluate(Ease e, float t)
        {
            switch (e)
            {
                case Ease.InCubic: return t * t * t;
                case Ease.OutCubic: { float f = 1f - t; return 1f - f * f * f; }
                case Ease.InOutCubic: return t < .5f ? 4f * t * t * t : 1f - Mathf.Pow(-2f * t + 2f, 3f) / 2f;
                case Ease.OutQuint: { float f = 1f - t; return 1f - f * f * f * f * f; }
                case Ease.OutBack: { const float c1 = 1.70158f, c3 = c1 + 1f; float f = t - 1f; return 1f + c3 * f * f * f + c1 * f * f; }
                case Ease.InOutSine: return -(Mathf.Cos(Mathf.PI * t) - 1f) / 2f;
                default: return t;
            }
        }
    }

    /// <summary>Frame-rate independent smoothing helpers.</summary>
    public static class Smooth
    {
        public static float Damp(float current, float target, float sharpness, float dt)
            => Mathf.Lerp(current, target, 1f - Mathf.Exp(-sharpness * dt));
        public static Vector3 Damp(Vector3 current, Vector3 target, float sharpness, float dt)
            => Vector3.Lerp(current, target, 1f - Mathf.Exp(-sharpness * dt));
        public static Color Damp(Color current, Color target, float sharpness, float dt)
            => Color.Lerp(current, target, 1f - Mathf.Exp(-sharpness * dt));
        public static Quaternion Damp(Quaternion current, Quaternion target, float sharpness, float dt)
            => Quaternion.Slerp(current, target, 1f - Mathf.Exp(-sharpness * dt));
    }
}
