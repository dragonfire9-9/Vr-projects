using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    public enum ThemeRole { Background, Panel, Panel2, Line, Text, Muted, Accent, Accent2, OnAccent, Danger, Warning, Success }

    [Serializable]
    public class ThemeData
    {
        public string name;
        public Color background, panel, panel2, line, text, muted, accent, accent2;

        public Color Get(ThemeRole r)
        {
            switch (r)
            {
                case ThemeRole.Background: return background;
                case ThemeRole.Panel: return panel;
                case ThemeRole.Panel2: return panel2;
                case ThemeRole.Line: return line;
                case ThemeRole.Text: return text;
                case ThemeRole.Muted: return muted;
                case ThemeRole.Accent: return accent;
                case ThemeRole.Accent2: return accent2;
                case ThemeRole.OnAccent:
                    return accent.grayscale > 0.55f ? new Color(0.03f, 0.06f, 0.09f) : Color.white;
                case ThemeRole.Danger: return new Color(1f, 0.42f, 0.42f);
                case ThemeRole.Warning: return new Color(1f, 0.72f, 0.28f);
                case ThemeRole.Success: return new Color(0.35f, 0.88f, 0.55f);
            }
            return Color.magenta;
        }

        /// <summary>Builds a full theme from an accent colour and a background tint.</summary>
        public static ThemeData FromHSV(string name, float accentHue, float accentSat, float bgHue, float bgValue, float accent2Shift = 0.06f)
        {
            bgValue = Mathf.Clamp(bgValue, 0.03f, 0.22f);
            return new ThemeData
            {
                name = name,
                background = Color.HSVToRGB(bgHue, 0.35f, bgValue),
                panel = Color.HSVToRGB(bgHue, 0.32f, bgValue + 0.045f).WithA(0.94f),
                panel2 = Color.HSVToRGB(bgHue, 0.28f, bgValue + 0.09f),
                line = Color.HSVToRGB(bgHue, 0.30f, bgValue + 0.18f),
                text = Color.HSVToRGB(bgHue, 0.06f, 0.96f),
                muted = Color.HSVToRGB(bgHue, 0.16f, 0.66f),
                accent = Color.HSVToRGB(accentHue, accentSat, 0.92f),
                accent2 = Color.HSVToRGB(Mathf.Repeat(accentHue + accent2Shift, 1f), Mathf.Clamp01(accentSat + 0.1f), 0.82f),
            };
        }
    }

    public static class ThemeManager
    {
        public static readonly List<ThemeData> Presets = new List<ThemeData>
        {
            ThemeData.FromHSV("Soul",     0.495f, 0.66f, 0.64f, 0.07f, 0.06f),
            ThemeData.FromHSV("Ember",    0.075f, 0.80f, 0.03f, 0.07f, -0.04f),
            ThemeData.FromHSV("Amethyst", 0.76f,  0.55f, 0.74f, 0.08f, 0.05f),
            ThemeData.FromHSV("Emerald",  0.38f,  0.62f, 0.45f, 0.06f, 0.05f),
            ThemeData.FromHSV("Crimson",  0.985f, 0.72f, 0.98f, 0.06f, 0.03f),
            ThemeData.FromHSV("Sakura",   0.92f,  0.42f, 0.88f, 0.08f, -0.05f),
            ThemeData.FromHSV("Gold",     0.12f,  0.70f, 0.10f, 0.06f, -0.03f),
            ThemeData.FromHSV("Mono",     0.60f,  0.04f, 0.60f, 0.06f, 0f),
        };

        public static ThemeData Current { get; private set; } = Presets[0];
        public static event Action Changed;

        public static Color Get(ThemeRole r) => Current.Get(r);

        public static void ApplyFromSettings()
        {
            var s = Save.Data.settings;
            if (s.useCustomTheme)
                Current = ThemeData.FromHSV("Custom", s.customAccentHue, s.customAccentSat, s.customBgHue, s.customBgBrightness);
            else
                Current = Presets.Find(p => p.name == s.themeName) ?? Presets[0];
            Changed?.Invoke();
        }
    }

    /// <summary>Keeps a Graphic's colour in sync with the theme, with a smooth cross-fade on change.</summary>
    [RequireComponent(typeof(Graphic))]
    public class Themed : MonoBehaviour
    {
        public ThemeRole role;
        public float alpha = 1f;
        Graphic g;

        public static Themed Add(Graphic graphic, ThemeRole role, float alpha = 1f)
        {
            var t = graphic.gameObject.GetComponent<Themed>() ?? graphic.gameObject.AddComponent<Themed>();
            t.role = role;
            t.alpha = alpha;
            t.g = graphic;
            t.Apply(false);
            return t;
        }

        void OnEnable() { ThemeManager.Changed += OnChanged; Apply(false); }
        void OnDisable() { ThemeManager.Changed -= OnChanged; Tween.Kill(this); }
        void OnChanged() => Apply(true);

        public void Apply(bool animate)
        {
            if (g == null) g = GetComponent<Graphic>();
            var target = ThemeManager.Get(role);
            target.a *= alpha;
            if (!animate || !isActiveAndEnabled) { g.color = target; return; }
            var from = g.color;
            Tween.To(this, 0.35f, t => { if (g) g.color = Color.Lerp(from, target, t); }, Ease.InOutSine);
        }
    }

    public static class ColorExt
    {
        public static Color WithA(this Color c, float a) { c.a = a; return c; }
        public static Color Mul(this Color c, float k) => new Color(c.r * k, c.g * k, c.b * k, c.a);
        public static Color Hex(string hex) { ColorUtility.TryParseHtmlString(hex, out var c); return c; }
    }
}
