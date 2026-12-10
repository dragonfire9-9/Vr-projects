using System;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    public static partial class Pages
    {
        static AppSettings S => Save.Data.settings;

        static RectTransform SettingsPage(RectTransform page, string title, string subtitle)
        {
            var list = UI.ScrollList(page, 10);
            ((RectTransform)list.parent).Fill();
            UI.Section(list, title, subtitle);
            return list;
        }

        static void Toggle(RectTransform list, string title, string desc, bool value, Action<bool> set)
        {
            var row = UI.Row(list, title, desc);
            UI.Switch(row, value, v => { set(v); Save.Write(); });
        }

        // ================================================================
        // SETTINGS › APPEARANCE (themes + custom colours)
        // ================================================================
        static RectTransform swatchRow;
        static GameObject customPanel;

        static void BuildAppearance(RectTransform page)
        {
            var list = SettingsPage(page, "Appearance", "Themes, colours and effects.");

            UI.Label(list, "Theme", 20, ThemeRole.Muted, TextAnchor.LowerLeft, FontStyle.Bold).Size(-1, 34);
            var grid = UI.Node("Swatches", list);
            var g = grid.gameObject.AddComponent<GridLayoutGroup>();
            g.cellSize = new Vector2(262, 84); g.spacing = new Vector2(12, 12);
            swatchRow = grid;
            BuildSwatches();

            var custom = UI.Row(list, "Custom colours", "Mix your own theme below");
            UI.Switch(custom, S.useCustomTheme, v => { S.useCustomTheme = v; Save.Write(); ThemeManager.ApplyFromSettings(); customPanel.SetActive(v); BuildSwatches(); });

            var cp = UI.VStack(list, 10, null, "Custom");
            customPanel = cp.gameObject;
            void Hue(string title, Func<float> get, Action<float> set, float min = 0, float max = 1, Func<float, string> fmt = null)
            {
                var r = UI.Row(cp, title, null, 70);
                UI.SliderCtrl(r, min, max, get(), v => { set(v); ThemeManager.ApplyFromSettings(); }, fmt ?? (v => Mathf.RoundToInt(v * 360) + "°"), false, 340);
            }
            Hue("Accent colour", () => S.customAccentHue, v => S.customAccentHue = v);
            Hue("Accent strength", () => S.customAccentSat, v => S.customAccentSat = v, 0.05f, 1f, v => Mathf.RoundToInt(v * 100) + "%");
            Hue("Background tint", () => S.customBgHue, v => S.customBgHue = v);
            Hue("Background brightness", () => S.customBgBrightness, v => S.customBgBrightness = v, 0.03f, 0.22f, v => Mathf.RoundToInt((v - 0.03f) / 0.19f * 100) + "%");
            customPanel.SetActive(S.useCustomTheme);

            UI.Label(list, "Motion & effects", 20, ThemeRole.Muted, TextAnchor.LowerLeft, FontStyle.Bold).Size(-1, 40);
            var speed = UI.Row(list, "Animation speed", "How fast menus and transitions move");
            UI.SliderCtrl(speed, 0.5f, 2f, S.animationSpeed, v => { S.animationSpeed = v; Tween.SpeedScale = S.reduceMotion ? 0f : v; }, v => v.ToString("0.0") + "×", false, 300);
            Toggle(list, "Reduce motion", "Turns off slides and camera drift", S.reduceMotion, v => { S.reduceMotion = v; Tween.SpeedScale = v ? 0f : S.animationSpeed; });
            Toggle(list, "Living background", "The animated world behind the launcher", S.showBackdrop, v => S.showBackdrop = v);
            Toggle(list, "Blood effects", "Dripping blood on your avatar's trophy", S.bloodEffects, v => S.bloodEffects = v);
        }

        static void BuildSwatches()
        {
            UI.Clear(swatchRow);
            foreach (var preset in ThemeManager.Presets)
            {
                var p = preset;
                var b = UI.Button(swatchRow, "   " + p.name, () =>
                {
                    S.themeName = p.name; S.useCustomTheme = false; Save.Write();
                    ThemeManager.ApplyFromSettings();
                    BuildSwatches();
                    if (customPanel) customPanel.SetActive(false);
                }, BtnKind.Secondary, 21, 84);
                b.Selected = !S.useCustomTheme && S.themeName == p.name;
                var dot = UI.Node("Swatch", b.transform).At(new Vector2(0, .5f), new Vector2(18, 0), new Vector2(46, 46), new Vector2(0, .5f));
                var bgDot = dot.gameObject.AddComponent<Image>(); bgDot.sprite = UI.Circle; bgDot.color = p.background; bgDot.raycastTarget = false;
                var acc = UI.Node("Accent", dot).Fill(9, 9, 9, 9).gameObject.AddComponent<Image>(); acc.sprite = UI.Circle; acc.color = p.accent; acc.raycastTarget = false;
                b.label.rectTransform.offsetMin = new Vector2(64, 0);
                b.label.alignment = TextAnchor.MiddleLeft;
            }
        }

        // ================================================================
        // SETTINGS › VR & COMFORT
        // ================================================================
        static void BuildComfort(RectTransform page)
        {
            var list = SettingsPage(page, "VR & Comfort", "How Soul Craft and your games feel in the headset.");
            Toggle(list, "Snap turning", "Turn in steps instead of smoothly (in game)", S.snapTurn, v => S.snapTurn = v);
            var angle = UI.Row(list, "Snap angle", null);
            int[] angles = { 15, 30, 45, 90 };
            UI.Segmented(angle, new[] { "15°", "30°", "45°", "90°" }, Mathf.Max(0, Array.IndexOf(angles, S.snapAngle)), i => { S.snapAngle = angles[i]; Save.Write(); }, 90);
            Toggle(list, "Comfort vignette", "Darkens the edges while moving (in game)", S.comfortVignette, v => S.comfortVignette = v);
            Toggle(list, "Seated mode", "Raises your view for playing sitting down", S.seated, v => S.seated = v);
            Toggle(list, "Left-handed", "Swap the main hand to your left controller", S.leftHanded, v => S.leftHanded = v);
            var dist = UI.Row(list, "Menu distance", "How far away this panel floats");
            UI.SliderCtrl(dist, 0.9f, 2.0f, S.panelDistance, v => S.panelDistance = v, v => v.ToString("0.00") + " m", false, 300);
        }

        // ================================================================
        // SETTINGS › PERFORMANCE
        // ================================================================
        static void BuildPerformance(RectTransform page)
        {
            var list = SettingsPage(page, "Performance", "Higher refresh rates feel smoother; lower ones save battery.");
            int[] rates = { 72, 90, 120 };
            var hz = UI.Row(list, "Refresh rate", "Applied to the headset straight away");
            UI.Segmented(hz, new[] { "72 Hz", "90 Hz", "120 Hz" }, Mathf.Max(0, Array.IndexOf(rates, S.refreshRate)), i => { S.refreshRate = rates[i]; Save.Write(); PerformanceManager.Apply(); Toast.Show($"Refresh rate: {rates[i]} Hz"); }, 110);
            var rs = UI.Row(list, "Render resolution", "Sharper image vs. smoother frame rate");
            UI.SliderCtrl(rs, 0.7f, 1.3f, S.renderScale, v => { S.renderScale = v; PerformanceManager.Apply(); }, v => Mathf.RoundToInt(v * 100) + "%", false, 300);
            var fov = UI.Row(list, "Foveated rendering", "Renders the edges of your view at lower detail");
            UI.Segmented(fov, new[] { "Off", "Low", "Med", "High" }, S.foveation, i => { S.foveation = i; Save.Write(); PerformanceManager.Apply(); }, 86);
            var bq = UI.Row(list, "Background quality", "Resolution of the living background");
            UI.Segmented(bq, new[] { "Low", "Medium", "High" }, S.backdropQuality, i => { S.backdropQuality = i; Save.Write(); BackdropDirector.Instance?.ApplyQuality(); }, 110);
            Toggle(list, "Show FPS", "Frame counter in the corner of the menu", S.showFps, v => S.showFps = v);
        }

        // ================================================================
        // SETTINGS › GAME
        // ================================================================
        static void BuildGameSettings(RectTransform page)
        {
            var list = SettingsPage(page, "Game", "Defaults for new instances and automatic mods.");
            var ram = UI.Row(list, "Default memory", "Used when you create an instance");
            UI.SliderCtrl(ram, 1, 8, S.defaultRamGB, v => S.defaultRamGB = v, v => v.ToString("0.#") + " GB", false, 300);
            var rd = UI.Row(list, "Render distance", "Chunks loaded around you in game");
            UI.SliderCtrl(rd, 2, 16, S.renderDistance, v => S.renderDistance = (int)v, v => v.ToString("0"), true, 300);
            Toggle(list, "Auto-install Sodium", "Faster rendering on Fabric/Quilt when a build exists", S.autoSodium, v => S.autoSodium = v);
            Toggle(list, "Auto-install Fabric API", "Needed by most Fabric mods", S.autoFabricApi, v => S.autoFabricApi = v);
            Toggle(list, "Show snapshots", "List experimental builds in the version picker", S.showSnapshots, v => S.showSnapshots = v);
        }

        // ================================================================
        // SETTINGS › ACCOUNT
        // ================================================================
        static RectTransform accountBox;

        static void BuildAccount(RectTransform page)
        {
            var list = SettingsPage(page, "Account", "Sign in with the Microsoft account that owns Minecraft: Java Edition.");
            accountBox = UI.VStack(list, 12, null, "Account");
        }

        static void RefreshAccount()
        {
            if (accountBox == null) return;
            UI.Clear(accountBox);
            if (AccountService.SignedIn)
            {
                var p = AccountService.Profile;
                var row = UI.Row(accountBox, p.name, AccountService.IsDemo ? "Demo account (offline preview)" : "Microsoft account · Java Edition", 90);
                UI.Button(row, "Sign out", () => Dialog.Show("Sign out?", "Your instances and mods stay on this headset.",
                    ("Cancel", BtnKind.Ghost, null), ("Sign out", BtnKind.Danger, () => SignInFlow.SignOut())), BtnKind.Danger);
            }
            else
            {
                var row = UI.Row(accountBox, "Not signed in", "You'll get a short code to enter on your phone at microsoft.com/link", 90);
                UI.Button(row, "Sign in", SignInFlow.Start, BtnKind.Primary);
            }
            var info = UI.Card(accountBox, "Info");
            info.Size(-1, 120);
            var t = UI.Label(info.transform, "Soul Craft never sees your password. Sign-in happens on Microsoft's own page, and only a sign-in token is stored on this headset so you stay signed in.", 18, ThemeRole.Muted);
            t.rectTransform.Fill(24, 14, 24, 14);
        }
    }

    /// <summary>Writes settings once a slider drag ends instead of every frame.</summary>
    public class SaveOnRelease : MonoBehaviour, UnityEngine.EventSystems.IPointerUpHandler, UnityEngine.EventSystems.IEndDragHandler
    {
        public void OnPointerUp(UnityEngine.EventSystems.PointerEventData e) => Save.Write();
        public void OnEndDrag(UnityEngine.EventSystems.PointerEventData e) => Save.Write();
    }
}
