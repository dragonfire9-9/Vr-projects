using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    public static class CanvasFactory
    {
        /// <summary>World-space canvas where 1 canvas unit = 1 mm.</summary>
        public static Canvas World(string name, Transform parent, Vector2 sizeMm)
        {
            var go = new GameObject(name, typeof(RectTransform));
            go.transform.SetParent(parent, false);
            var c = go.AddComponent<Canvas>();
            c.renderMode = RenderMode.WorldSpace;
            c.worldCamera = LaserInputModule.Instance ? LaserInputModule.Instance.EventCamera : null;
            var scaler = go.AddComponent<CanvasScaler>();
            scaler.dynamicPixelsPerUnit = 2.2f;
            scaler.referencePixelsPerUnit = 100;
            go.AddComponent<GraphicRaycaster>();
            var rt = (RectTransform)go.transform;
            rt.sizeDelta = sizeMm;
            rt.localScale = Vector3.one * 0.001f;
            return c;
        }
    }

    // =====================================================================
    // Modal dialogs + toasts inside the main panel
    // =====================================================================
    public static class Dialog
    {
        public static RectTransform Layer; // set by LauncherUI (full-panel overlay layer)
        static readonly List<RectTransform> open = new List<RectTransform>();

        public class Handle
        {
            public RectTransform root, card, body;
            public Text title, message;
            public RectTransform buttons;
            public void Close() => Dialog.Close(this);
        }

        public static Handle Show(string title, string message, params (string label, BtnKind kind, Action action)[] buttons)
            => Custom(title, message, null, buttons);

        public static Handle Custom(string title, string message, Action<RectTransform> content, params (string label, BtnKind kind, Action action)[] buttons)
        {
            var root = UI.Node("Dialog", Layer).Fill();
            var dim = root.gameObject.AddComponent<Image>();
            dim.color = new Color(0, 0, 0, 0);
            var cg = root.gameObject.AddComponent<CanvasGroup>();

            var card = UI.Panel(root, ThemeRole.Panel, 1f, 1f, "Card").rectTransform;
            card.At(new Vector2(.5f, .5f), Vector2.zero, new Vector2(720, 10));
            var ol = UI.Panel(card, ThemeRole.Line, 1f, 1f, "Outline"); ol.sprite = UI.Outline; ol.rectTransform.Fill();
            ol.gameObject.AddComponent<LayoutElement>().ignoreLayout = true;
            var layout = card.gameObject.AddComponent<VerticalLayoutGroup>();
            layout.padding = UI.Pad(36, 30); layout.spacing = 16;
            layout.childControlHeight = true; layout.childControlWidth = true;
            layout.childForceExpandHeight = false; layout.childForceExpandWidth = true;
            card.gameObject.AddComponent<ContentSizeFitter>().verticalFit = ContentSizeFitter.FitMode.PreferredSize;
            var v = card;

            var h = new Handle { root = root, card = card, body = v };
            h.title = UI.Label(v, title, 30, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold);
            if (!string.IsNullOrEmpty(message)) h.message = UI.Label(v, message, 20, ThemeRole.Muted);
            content?.Invoke(v);
            var row = UI.HStack(v, 12, null, "Buttons", TextAnchor.MiddleRight);
            row.Size(-1, 60);
            UI.Spacer(row);
            h.buttons = row;
            foreach (var b in buttons)
            {
                var action = b.action;
                UI.Button(row, b.label, () => { if (action != null) action(); else h.Close(); }, b.kind);
            }

            open.Add(root);
            cg.alpha = 0;
            card.localScale = Vector3.one * 0.94f;
            Tween.To(root, 0.28f, t =>
            {
                if (!root) return;
                cg.alpha = t;
                dim.color = new Color(0, 0, 0, 0.55f * t);
                card.localScale = Vector3.one * Mathf.Lerp(0.94f, 1f, t);
            }, Ease.OutCubic);
            UISound.Chime();
            return h;
        }

        public static void Close(Handle h)
        {
            if (h?.root == null) return;
            var root = h.root;
            var cg = root.GetComponent<CanvasGroup>();
            cg.blocksRaycasts = false;
            open.Remove(root);
            Tween.To(root, 0.18f, t => { if (root) { cg.alpha = 1 - t; h.card.localScale = Vector3.one * Mathf.Lerp(1f, 0.97f, t); } },
                Ease.OutCubic, () => { if (root) UnityEngine.Object.Destroy(root.gameObject); });
        }

        public static bool AnyOpen => open.Count > 0;
    }

    public static class Toast
    {
        public static RectTransform Layer;
        static RectTransform current;

        public static void Show(string msg, ThemeRole role = ThemeRole.Accent)
        {
            if (Layer == null) { Debug.Log("[Toast] " + msg); return; }
            if (current) { var old = current; Tween.To(old, 0.15f, t => { if (old) old.GetComponent<CanvasGroup>().alpha = 1 - t; }, Ease.Linear, () => { if (old) UnityEngine.Object.Destroy(old.gameObject); }); }
            var pill = UI.Panel(Layer, ThemeRole.Panel2, 1f, 2f, "Toast").rectTransform;
            var ol = UI.Panel(pill, role, 0.8f, 2f, "Outline"); ol.sprite = UI.Outline; ol.rectTransform.Fill();
            var dot = UI.Panel(pill, role, 1f, 2f, "Dot").rectTransform;
            dot.At(new Vector2(0, .5f), new Vector2(22, 0), new Vector2(12, 12), new Vector2(0, .5f));
            var t = UI.Label(pill, msg, 20, ThemeRole.Text, TextAnchor.MiddleLeft);
            t.horizontalOverflow = HorizontalWrapMode.Overflow;
            t.rectTransform.Fill(46, 0, 22, 0);
            float w = Mathf.Min(900, t.preferredWidth + 80);
            pill.At(new Vector2(.5f, 0), new Vector2(0, -60), new Vector2(w, 54), new Vector2(.5f, 0));
            var cg = pill.gameObject.AddComponent<CanvasGroup>();
            cg.blocksRaycasts = false;
            current = pill;
            Tween.To(pill, 0.4f, k => { if (pill) { pill.anchoredPosition = new Vector2(0, Mathf.Lerp(-60, 28, k)); cg.alpha = k; } }, Ease.OutBack);
            Tween.To(pill.GetInstanceID() + "-out", 0.3f, k => { if (pill) { cg.alpha = 1 - k; pill.anchoredPosition = new Vector2(0, 28 - 10 * k); } },
                Ease.InCubic, () => { if (pill) UnityEngine.Object.Destroy(pill.gameObject); }, delay: 2.6f);
        }
    }

    // =====================================================================
    // VR keyboard: a separate panel that slides up below the launcher
    // =====================================================================
    public class VRKeyboard : MonoBehaviour
    {
        static VRKeyboard inst;
        Canvas canvas;
        CanvasGroup cg;
        Text preview;
        RectTransform keysRoot;
        string value = "", placeholder = "";
        bool shift, symbols;
        Action<string> onDone, onChange;
        Transform anchor;

        static readonly string[] Letters = { "1234567890", "qwertyuiop", "asdfghjkl", "zxcvbnm" };
        static readonly string[] Symbols = { "1234567890", "-_./:?=&%", "@#!+~'\"()", "[]{};,*" };

        public static void Build(Transform parent, Transform launcherPanel)
        {
            var go = new GameObject("VR Keyboard");
            go.transform.SetParent(parent, false);
            inst = go.AddComponent<VRKeyboard>();
            inst.anchor = launcherPanel;
            inst.canvas = CanvasFactory.World("Keyboard Canvas", go.transform, new Vector2(1100, 400));
            inst.cg = inst.canvas.gameObject.AddComponent<CanvasGroup>();
            inst.Layout();
            inst.canvas.gameObject.SetActive(false);
        }

        void Layout()
        {
            var root = (RectTransform)canvas.transform;
            var bg = UI.Panel(root, ThemeRole.Background, 0.96f, 1f, "Bg"); bg.rectTransform.Fill();
            var ol = UI.Panel(root, ThemeRole.Line, 1f, 1f, "Outline"); ol.sprite = UI.Outline; ol.rectTransform.Fill();
            var field = UI.Panel(root, ThemeRole.Panel2, 1f, 0.8f, "Field").rectTransform;
            field.At(new Vector2(.5f, 1), new Vector2(0, -16), new Vector2(1060, 56), new Vector2(.5f, 1));
            preview = UI.Label(field, "", 24);
            preview.rectTransform.Fill(18, 0, 18, 0);
            preview.horizontalOverflow = HorizontalWrapMode.Overflow;
            keysRoot = UI.Node("Keys", root);
            keysRoot.Fill(16, 14, 16, 84);
            Rebuild();
        }

        void Rebuild()
        {
            UI.Clear(keysRoot);
            var rows = UI.VStack(keysRoot, 8, null, "Rows");
            rows.Fill();
            var set = symbols ? Symbols : Letters;
            foreach (var line in set)
            {
                var row = UI.HStack(rows, 8, null, "Row", TextAnchor.MiddleCenter);
                row.Size(-1, 54);
                foreach (char ch in line)
                {
                    string key = shift && !symbols ? ch.ToString().ToUpperInvariant() : ch.ToString();
                    var b = UI.Button(row, key, () => Type(key), BtnKind.Secondary, 24, 54);
                    b.Size(90, 54);
                }
            }
            var last = UI.HStack(rows, 8, null, "Row", TextAnchor.MiddleCenter);
            last.Size(-1, 54);
            UI.Button(last, shift ? "SHIFT ●" : "Shift", () => { shift = !shift; Rebuild(); }, shift ? BtnKind.Ghost : BtnKind.Secondary, 20, 54).Size(130, 54);
            UI.Button(last, symbols ? "ABC" : "#+=", () => { symbols = !symbols; Rebuild(); }, BtnKind.Secondary, 20, 54).Size(110, 54);
            UI.Button(last, "Space", () => Type(" "), BtnKind.Secondary, 20, 54).Size(360, 54);
            UI.Button(last, "⌫", Backspace, BtnKind.Secondary, 24, 54).Size(110, 54);
            UI.Button(last, "Clear", () => { value = ""; Changed(); }, BtnKind.Ghost, 20, 54).Size(110, 54);
            UI.Button(last, "Done", Done, BtnKind.Primary, 22, 54).Size(140, 54);
        }

        void Type(string s) { value += s; if (shift) { shift = false; Rebuild(); } Changed(); }
        void Backspace() { if (value.Length > 0) value = value.Substring(0, value.Length - 1); Changed(); }

        void Changed()
        {
            preview.text = string.IsNullOrEmpty(value) ? $"<color=#{ColorUtility.ToHtmlStringRGB(ThemeManager.Get(ThemeRole.Muted))}>{placeholder}</color>" : value + "<color=#" + ColorUtility.ToHtmlStringRGB(ThemeManager.Get(ThemeRole.Accent)) + ">|</color>";
            onChange?.Invoke(value);
        }

        void Done()
        {
            var cb = onDone;
            Hide();
            cb?.Invoke(value);
        }

        public static void Open(string initial, string placeholder, Action<string> done, Action<string> change)
        {
            if (inst == null) return;
            inst.value = initial ?? ""; inst.placeholder = placeholder; inst.onDone = done; inst.onChange = change;
            inst.shift = false; inst.symbols = false;
            inst.Rebuild();
            inst.Changed();
            inst.Show();
        }

        void Show()
        {
            canvas.gameObject.SetActive(true);
            var rt = (RectTransform)canvas.transform;
            Tween.To(this, 0.32f, t =>
            {
                cg.alpha = t;
                rt.localPosition = new Vector3(0, -0.06f * (1 - t), 0);
            }, Ease.OutCubic);
        }

        public static void Hide()
        {
            if (inst == null || !inst.canvas.gameObject.activeSelf) return;
            var k = inst;
            Tween.To(k, 0.18f, t => k.cg.alpha = 1 - t, Ease.Linear, () => k.canvas.gameObject.SetActive(false));
        }

        void LateUpdate()
        {
            if (anchor == null) return;
            // Sit below and in front of the launcher, tilted up towards the player.
            transform.position = anchor.position + anchor.rotation * new Vector3(0, -0.72f, -0.24f);
            transform.rotation = anchor.rotation * Quaternion.Euler(28f, 0, 0);
        }
    }
}
