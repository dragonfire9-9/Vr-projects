using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.Events;
using UnityEngine.EventSystems;
using UnityEngine.UI;

namespace SoulCraft
{
    public enum BtnKind { Primary, Secondary, Ghost, Danger, Nav }

    /// <summary>Builds the launcher UI from code: no prefabs, everything themeable.</summary>
    public static class UI
    {
        // ---------------- Assets ----------------
        static Font font;
        public static Font Font
        {
            get
            {
                if (font) return font;
                try { font = Resources.GetBuiltinResource<Font>("LegacyRuntime.ttf"); } catch { }
                if (!font) try { font = Resources.GetBuiltinResource<Font>("Arial.ttf"); } catch { }
                return font;
            }
        }

        static Sprite rounded, outline, circle, glow;
        public static Sprite Rounded => rounded ? rounded : rounded = MakeRounded(64, 22, 0, false);
        public static Sprite Outline => outline ? outline : outline = MakeRounded(64, 22, 3f, false);
        public static Sprite Circle => circle ? circle : circle = MakeRounded(64, 32, 0, false);
        public static Sprite Glow => glow ? glow : glow = MakeRounded(128, 64, 0, true);

        /// <summary>Anti-aliased rounded rectangle, 9-sliced. stroke &gt; 0 gives an outline ring.</summary>
        static Sprite MakeRounded(int size, float radius, float stroke, bool soft)
        {
            var tex = new Texture2D(size, size, TextureFormat.RGBA32, false) { wrapMode = TextureWrapMode.Clamp, filterMode = FilterMode.Bilinear };
            var px = new Color32[size * size];
            for (int y = 0; y < size; y++)
                for (int x = 0; x < size; x++)
                {
                    float a;
                    if (soft)
                    {
                        float d = Vector2.Distance(new Vector2(x + .5f, y + .5f), new Vector2(size / 2f, size / 2f)) / (size / 2f);
                        a = Mathf.Clamp01(1f - d); a = a * a;
                    }
                    else
                    {
                        float half = size / 2f;
                        float qx = Mathf.Abs(x + .5f - half) - (half - radius);
                        float qy = Mathf.Abs(y + .5f - half) - (half - radius);
                        float dist = new Vector2(Mathf.Max(qx, 0), Mathf.Max(qy, 0)).magnitude + Mathf.Min(Mathf.Max(qx, qy), 0) - radius;
                        a = Mathf.Clamp01(0.5f - dist);
                        if (stroke > 0) a *= Mathf.Clamp01(dist + stroke + 0.5f);
                    }
                    px[y * size + x] = new Color32(255, 255, 255, (byte)(a * 255));
                }
            tex.SetPixels32(px);
            tex.Apply();
            float b = soft ? size / 2f - 1 : radius + 2;
            return Sprite.Create(tex, new Rect(0, 0, size, size), new Vector2(.5f, .5f), 100f, 0, SpriteMeshType.FullRect, new Vector4(b, b, b, b));
        }

        // ---------------- Layout helpers ----------------
        public static RectTransform Node(string name, Transform parent)
        {
            var go = new GameObject(name, typeof(RectTransform));
            go.transform.SetParent(parent, false);
            return (RectTransform)go.transform;
        }

        public static RectTransform Fill(this RectTransform rt, float l = 0, float b = 0, float r = 0, float t = 0)
        {
            rt.anchorMin = Vector2.zero; rt.anchorMax = Vector2.one;
            rt.offsetMin = new Vector2(l, b); rt.offsetMax = new Vector2(-r, -t);
            return rt;
        }

        /// <summary>Anchor to a point of the parent (0..1) with a fixed size.</summary>
        public static RectTransform At(this RectTransform rt, Vector2 anchor, Vector2 pos, Vector2 size, Vector2? pivot = null)
        {
            rt.anchorMin = rt.anchorMax = anchor;
            rt.pivot = pivot ?? anchor;
            rt.anchoredPosition = pos;
            rt.sizeDelta = size;
            return rt;
        }

        public static LayoutElement Size(this Component c, float w = -1, float h = -1, float flexW = -1, float flexH = -1)
        {
            var le = c.GetComponent<LayoutElement>() ?? c.gameObject.AddComponent<LayoutElement>();
            if (w >= 0) le.preferredWidth = w;
            if (h >= 0) { le.preferredHeight = h; le.minHeight = h; }
            if (flexW >= 0) le.flexibleWidth = flexW;
            if (flexH >= 0) le.flexibleHeight = flexH;
            return le;
        }

        public static RectTransform VStack(Transform parent, float spacing = 12, RectOffset pad = null, string name = "VStack")
        {
            var rt = Node(name, parent);
            var g = rt.gameObject.AddComponent<VerticalLayoutGroup>();
            g.spacing = spacing; g.padding = pad ?? new RectOffset();
            g.childControlWidth = true; g.childControlHeight = true;
            g.childForceExpandWidth = true; g.childForceExpandHeight = false;
            return rt;
        }

        public static RectTransform HStack(Transform parent, float spacing = 12, RectOffset pad = null, string name = "HStack", TextAnchor align = TextAnchor.MiddleLeft)
        {
            var rt = Node(name, parent);
            var g = rt.gameObject.AddComponent<HorizontalLayoutGroup>();
            g.spacing = spacing; g.padding = pad ?? new RectOffset();
            g.childControlWidth = true; g.childControlHeight = true;
            g.childForceExpandWidth = false; g.childForceExpandHeight = false;
            g.childAlignment = align;
            return rt;
        }

        /// <summary>Puts continuously animated UI in its own canvas so it doesn't re-batch the whole panel.</summary>
        public static void Isolate(GameObject go, bool raycast)
        {
            if (go.GetComponent<Canvas>() == null) go.AddComponent<Canvas>();
            if (raycast && go.GetComponent<GraphicRaycaster>() == null) go.AddComponent<GraphicRaycaster>();
        }

        public static RectOffset Pad(int all) => new RectOffset(all, all, all, all);
        public static RectOffset Pad(int h, int v) => new RectOffset(h, h, v, v);

        public static void Spacer(Transform parent, float flex = 1)
        {
            var s = Node("Spacer", parent);
            s.gameObject.AddComponent<LayoutElement>().flexibleWidth = flex;
        }

        public static void Clear(Transform t)
        {
            for (int i = t.childCount - 1; i >= 0; i--) UnityEngine.Object.Destroy(t.GetChild(i).gameObject);
        }

        // ---------------- Primitives ----------------
        public static Image Panel(Transform parent, ThemeRole role, float alpha = 1f, float radiusScale = 1f, string name = "Panel")
        {
            var rt = Node(name, parent);
            var img = rt.gameObject.AddComponent<Image>();
            img.sprite = Rounded;
            img.type = Image.Type.Sliced;
            img.pixelsPerUnitMultiplier = 1f / Mathf.Max(0.05f, radiusScale);
            Themed.Add(img, role, alpha);
            return img;
        }

        public static Image Card(Transform parent, string name = "Card", float radius = 1f)
        {
            var img = Panel(parent, ThemeRole.Panel2, 0.75f, radius, name);
            var ol = Panel(img.transform, ThemeRole.Line, 0.7f, radius, "Outline");
            ol.sprite = Outline; ol.raycastTarget = false;
            ol.rectTransform.Fill();
            ol.gameObject.AddComponent<LayoutElement>().ignoreLayout = true;
            return img;
        }

        public static Text Label(Transform parent, string text, int size = 22, ThemeRole role = ThemeRole.Text, TextAnchor align = TextAnchor.MiddleLeft, FontStyle style = FontStyle.Normal, float alpha = 1f)
        {
            var rt = Node("Text", parent);
            var t = rt.gameObject.AddComponent<Text>();
            t.font = Font;
            t.text = text;
            t.fontSize = size;
            t.fontStyle = style;
            t.alignment = align;
            t.horizontalOverflow = HorizontalWrapMode.Wrap;
            t.verticalOverflow = VerticalWrapMode.Overflow;
            t.raycastTarget = false;
            t.supportRichText = true;
            t.lineSpacing = 1.1f;
            Themed.Add(t, role, alpha);
            return t;
        }

        public static UIButton Button(Transform parent, string label, Action onClick, BtnKind kind = BtnKind.Secondary, int fontSize = 21, float height = 58)
        {
            var bg = Panel(parent, ThemeRole.Panel2, 1f, 0.8f, "Button: " + label);
            var outlineImg = Panel(bg.transform, ThemeRole.Accent, 1f, 0.8f, "Highlight");
            outlineImg.sprite = Outline; outlineImg.raycastTarget = false;
            outlineImg.rectTransform.Fill(-1, -1, -1, -1);
            var txt = Label(bg.transform, label, fontSize, ThemeRole.Text, TextAnchor.MiddleCenter, kind == BtnKind.Primary ? FontStyle.Bold : FontStyle.Normal);
            txt.rectTransform.Fill(16, 0, 16, 0);
            txt.horizontalOverflow = HorizontalWrapMode.Overflow;
            var b = bg.gameObject.AddComponent<UIButton>();
            b.Init(bg, outlineImg, txt, kind, onClick);
            bg.Size(Mathf.Max(height * 1.6f, label.Length * fontSize * 0.56f + 44f), height);
            return b;
        }

        public static Text Section(Transform parent, string title, string subtitle = null)
        {
            var v = VStack(parent, 4, null, "Header: " + title);
            var t = Label(v, title, 30, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold);
            t.Size(-1, 40);
            if (subtitle != null) Label(v, subtitle, 18, ThemeRole.Muted).Size(-1, 26);
            return t;
        }

        public static Image Pill(Transform parent, string text, ThemeRole role = ThemeRole.Accent)
        {
            var p = Panel(parent, role, 0.16f, 1.5f, "Pill");
            var t = Label(p.transform, text, 16, role, TextAnchor.MiddleCenter, FontStyle.Bold);
            t.rectTransform.Fill(12, 0, 12, 0);
            t.horizontalOverflow = HorizontalWrapMode.Overflow;
            p.Size(text.Length * 9.5f + 30, 30);
            return p;
        }

        /// <summary>Vertical scrolling list. Returns the content transform to add rows to.</summary>
        public static RectTransform ScrollList(Transform parent, float spacing = 10, string name = "Scroll")
        {
            var view = Node(name, parent);
            var img = view.gameObject.AddComponent<Image>();
            img.color = new Color(0, 0, 0, 0); // catches drags between rows
            view.gameObject.AddComponent<RectMask2D>();
            var content = VStack(view, spacing, new RectOffset(2, 14, 2, 18), "Content");
            content.anchorMin = new Vector2(0, 1); content.anchorMax = new Vector2(1, 1);
            content.pivot = new Vector2(.5f, 1);
            content.offsetMin = content.offsetMax = Vector2.zero;
            content.gameObject.AddComponent<ContentSizeFitter>().verticalFit = ContentSizeFitter.FitMode.PreferredSize;
            var sr = view.gameObject.AddComponent<ScrollRect>();
            sr.content = content;
            sr.viewport = view;
            sr.horizontal = false;
            sr.movementType = ScrollRect.MovementType.Elastic;
            sr.elasticity = 0.12f;
            sr.inertia = true;
            sr.decelerationRate = 0.09f;
            sr.scrollSensitivity = 1.2f;
            return content;
        }

        public static UISwitch Switch(Transform parent, bool value, Action<bool> onChange) => UISwitch.Create(parent, value, onChange);

        /// <summary>Row: title + description on the left, a control on the right.</summary>
        public static RectTransform Row(Transform parent, string title, string desc, float height = 76)
        {
            var row = HStack(parent, 16, Pad(18, 8), "Row: " + title);
            row.Size(-1, height);
            var bg = row.gameObject.AddComponent<Image>();
            bg.sprite = Rounded; bg.type = Image.Type.Sliced; bg.pixelsPerUnitMultiplier = 1.3f;
            Themed.Add(bg, ThemeRole.Panel2, 0.55f);
            var texts = VStack(row, 2, null, "Texts");
            texts.GetComponent<VerticalLayoutGroup>().childAlignment = TextAnchor.MiddleLeft;
            texts.Size(-1, -1, 1);
            Label(texts, title, 21).Size(-1, 28);
            if (!string.IsNullOrEmpty(desc)) Label(texts, desc, 16, ThemeRole.Muted).Size(-1, 22);
            return row;
        }

        public static Slider SliderCtrl(Transform parent, float min, float max, float value, Action<float> onChange, Func<float, string> format, bool whole = false, float width = 330)
        {
            var wrap = HStack(parent, 14, null, "Slider");
            wrap.Size(width + 90, 44);
            var root = Node("Track", wrap);
            root.Size(width, 44);
            var bg = Panel(root, ThemeRole.Line, 0.9f, 2f, "Bg");
            bg.rectTransform.anchorMin = new Vector2(0, .5f); bg.rectTransform.anchorMax = new Vector2(1, .5f);
            bg.rectTransform.sizeDelta = new Vector2(0, 10);
            var fillArea = Node("Fill Area", root); fillArea.Fill(0, 17, 0, 17);
            var fill = Panel(fillArea, ThemeRole.Accent, 1f, 2f, "Fill");
            fill.rectTransform.sizeDelta = Vector2.zero;
            var handleArea = Node("Handle Area", root); handleArea.Fill(12, 0, 12, 0);
            var handle = Node("Handle", handleArea);
            handle.sizeDelta = new Vector2(30, 30);
            var hImg = handle.gameObject.AddComponent<Image>(); hImg.sprite = Circle;
            Themed.Add(hImg, ThemeRole.Text);
            var ring = Node("Ring", handle).Fill(-4, -4, -4, -4).gameObject.AddComponent<Image>();
            ring.sprite = Circle; ring.raycastTarget = false; Themed.Add(ring, ThemeRole.Accent, 0.35f);
            ring.transform.SetAsFirstSibling();

            root.gameObject.AddComponent<SaveOnRelease>();
            var s = root.gameObject.AddComponent<Slider>();
            s.fillRect = fill.rectTransform;
            s.handleRect = handle;
            s.targetGraphic = hImg;
            s.transition = Selectable.Transition.None;
            s.minValue = min; s.maxValue = max; s.wholeNumbers = whole;
            s.value = value;
            var val = Label(wrap, format(value), 19, ThemeRole.Text, TextAnchor.MiddleRight, FontStyle.Bold);
            val.Size(76, 44);
            s.onValueChanged.AddListener(v => { val.text = format(v); onChange?.Invoke(v); });
            var nav = s.navigation; nav.mode = Navigation.Mode.None; s.navigation = nav;
            return s;
        }

        public static UISegmented Segmented(Transform parent, string[] options, int selected, Action<int> onChange, float itemWidth = 110)
            => UISegmented.Create(parent, options, selected, onChange, itemWidth);

        public static UITextBox TextBox(Transform parent, string placeholder, string value, Action<string> onChange, float width = 420)
            => UITextBox.Create(parent, placeholder, value, onChange, width);
    }

    // =====================================================================
    // Button with smooth hover highlight, press squash and selected state
    // =====================================================================
    public class UIButton : MonoBehaviour, IPointerEnterHandler, IPointerExitHandler, IPointerDownHandler, IPointerUpHandler, IPointerClickHandler
    {
        public Image bg, outline;
        public Text label;
        BtnKind kindValue;
        public BtnKind kind { get => kindValue; set { kindValue = value; themeDirty = true; } }
        public UnityEvent onClick = new UnityEvent();
        bool hover, down, selected, interactable = true;
        float h, d, s, i = 1f;
        Themed bgTheme, labelTheme, outlineTheme;
        Action action;

        public void Init(Image bg, Image outline, Text label, BtnKind kind, Action onClick)
        {
            this.bg = bg; this.outline = outline; this.label = label; this.kind = kind; action = onClick;
            bgTheme = bg.GetComponent<Themed>(); labelTheme = label.GetComponent<Themed>(); outlineTheme = outline.GetComponent<Themed>();
            if (bgTheme) Destroy(bgTheme);
            if (labelTheme) Destroy(labelTheme);
            if (outlineTheme) Destroy(outlineTheme);
            ApplyColors();
        }

        public bool Selected { get => selected; set { selected = value; } }
        public bool Interactable { get => interactable; set { interactable = value; } }
        public string Text { get => label.text; set => label.text = value; }

        bool themeDirty = true;
        void OnEnable() { ThemeManager.Changed += MarkDirty; themeDirty = true; }
        void OnDisable() { ThemeManager.Changed -= MarkDirty; }
        void MarkDirty() => themeDirty = true;

        public void OnPointerEnter(PointerEventData e) { hover = true; }
        public void OnPointerExit(PointerEventData e) { hover = false; down = false; }
        public void OnPointerDown(PointerEventData e) { if (interactable) down = true; }
        public void OnPointerUp(PointerEventData e) { down = false; }
        public void OnPointerClick(PointerEventData e)
        {
            if (!interactable) return;
            UISound.Click();
            action?.Invoke();
            onClick.Invoke();
        }

        void Update()
        {
            float dt = Time.unscaledDeltaTime * Mathf.Max(0.3f, Tween.SpeedScale);
            float th = hover && interactable ? 1f : 0f, td = down ? 1f : 0f, ts = selected ? 1f : 0f, ti = interactable ? 1f : 0.4f;
            bool settled = Mathf.Abs(h - th) < 0.002f && Mathf.Abs(d - td) < 0.002f && Mathf.Abs(s - ts) < 0.002f && Mathf.Abs(i - ti) < 0.002f;
            if (settled && !themeDirty) return; // nothing changes: don't dirty the canvas
            if (settled) { h = th; d = td; s = ts; i = ti; }
            else
            {
                h = Smooth.Damp(h, th, 16f, dt);
                d = Smooth.Damp(d, td, 26f, dt);
                s = Smooth.Damp(s, ts, 14f, dt);
                i = Smooth.Damp(i, ti, 12f, dt);
            }
            themeDirty = false;
            transform.localScale = Vector3.one * (1f + h * 0.018f - d * 0.035f);
            ApplyColors();
        }

        void ApplyColors()
        {
            var T = ThemeManager.Current;
            Color bgc, txt, ol;
            switch (kind)
            {
                case BtnKind.Primary:
                    bgc = Color.Lerp(T.accent, Color.Lerp(T.accent, Color.white, 0.25f), h);
                    txt = T.Get(ThemeRole.OnAccent);
                    ol = Color.white.WithA(0.5f * h);
                    break;
                case BtnKind.Danger:
                    var dc = T.Get(ThemeRole.Danger);
                    bgc = dc.WithA(0.14f + 0.12f * h); txt = dc; ol = dc.WithA(0.6f * h);
                    break;
                case BtnKind.Ghost:
                case BtnKind.Nav:
                    bgc = Color.Lerp(T.panel2.WithA(0.7f * h), T.accent.WithA(0.16f + 0.06f * h), s);
                    txt = Color.Lerp(Color.Lerp(T.muted, T.text, h), T.text, s);
                    ol = T.accent.WithA(Mathf.Max(0.5f * s, 0.35f * h));
                    break;
                default:
                    bgc = Color.Lerp(T.panel2, Color.Lerp(T.panel2, T.line, 0.8f), h);
                    bgc = Color.Lerp(bgc, T.accent.WithA(0.2f), s);
                    txt = T.text;
                    ol = T.accent.WithA(Mathf.Max(0.75f * s, 0.6f * h));
                    break;
            }
            bgc.a *= Mathf.Lerp(0.5f, 1f, i);
            txt.a *= i;
            bg.color = bgc; label.color = txt; outline.color = ol;
        }
    }

    // =====================================================================
    // Toggle switch with sliding knob
    // =====================================================================
    public class UISwitch : MonoBehaviour, IPointerClickHandler, IPointerEnterHandler, IPointerExitHandler
    {
        Image track, knob, glow;
        bool value, hover, lastHover;
        float v;
        ThemeData lastTheme;
        Action<bool> onChange;

        public static UISwitch Create(Transform parent, bool value, Action<bool> onChange)
        {
            var root = UI.Node("Switch", parent);
            root.Size(78, 42);
            var t = root.gameObject.AddComponent<Image>(); t.sprite = UI.Circle; t.type = Image.Type.Sliced; t.pixelsPerUnitMultiplier = 1.5f;
            var g = UI.Node("Glow", root).Fill(-6, -6, -6, -6).gameObject.AddComponent<Image>(); g.sprite = UI.Glow; g.type = Image.Type.Sliced; g.raycastTarget = false;
            g.transform.SetAsFirstSibling();
            var k = UI.Node("Knob", root);
            k.anchorMin = k.anchorMax = new Vector2(0, .5f); k.sizeDelta = new Vector2(32, 32);
            var ki = k.gameObject.AddComponent<Image>(); ki.sprite = UI.Circle; ki.raycastTarget = false;
            var s = root.gameObject.AddComponent<UISwitch>();
            s.track = t; s.knob = ki; s.glow = g; s.value = value; s.v = value ? 1 : 0; s.onChange = onChange;
            s.Paint();
            return s;
        }

        public bool Value { get => value; set { this.value = value; } }

        public void OnPointerClick(PointerEventData e)
        {
            value = !value;
            UISound.Click();
            onChange?.Invoke(value);
        }
        public void OnPointerEnter(PointerEventData e) => hover = true;
        public void OnPointerExit(PointerEventData e) => hover = false;

        void Update()
        {
            float target = value ? 1f : 0f;
            bool themeChanged = lastTheme != ThemeManager.Current;
            if (Mathf.Abs(v - target) < 0.002f && hover == lastHover && !themeChanged) return;
            v = Mathf.Abs(v - target) < 0.002f ? target : Smooth.Damp(v, target, 18f, Time.unscaledDeltaTime * Mathf.Max(0.3f, Tween.SpeedScale));
            lastHover = hover; lastTheme = ThemeManager.Current;
            Paint();
        }

        void Paint()
        {
            var T = ThemeManager.Current;
            track.color = Color.Lerp(T.line, T.accent, v);
            knob.color = Color.Lerp(T.muted, Color.white, v);
            knob.rectTransform.anchoredPosition = new Vector2(Mathf.Lerp(21, 57, v), 0);
            knob.rectTransform.localScale = Vector3.one * (hover ? 1.08f : 1f);
            glow.color = T.accent.WithA(0.35f * v);
        }
    }

    // =====================================================================
    // Segmented control with a highlight that glides between options
    // =====================================================================
    public class UISegmented : MonoBehaviour
    {
        RectTransform highlight;
        readonly List<UIButton> items = new List<UIButton>();
        readonly List<bool> enabledItems = new List<bool>();
        float itemW;
        int selected;
        Action<int> onChange;

        public static UISegmented Create(Transform parent, string[] options, int selected, Action<int> onChange, float itemWidth)
        {
            var bg = UI.Panel(parent, ThemeRole.Panel2, 0.9f, 0.8f, "Segmented");
            var rt = bg.rectTransform;
            float w = options.Length * itemWidth + 8;
            bg.Size(w, 54);
            var seg = bg.gameObject.AddComponent<UISegmented>();
            seg.itemW = itemWidth; seg.selected = selected; seg.onChange = onChange;
            var hl = UI.Panel(rt, ThemeRole.Accent, 0.22f, 0.7f, "Glide");
            seg.highlight = hl.rectTransform;
            seg.highlight.anchorMin = seg.highlight.anchorMax = new Vector2(0, .5f);
            seg.highlight.pivot = new Vector2(0, .5f);
            seg.highlight.sizeDelta = new Vector2(itemWidth, 46);
            var hlOutline = UI.Panel(seg.highlight, ThemeRole.Accent, 0.8f, 0.7f, "Outline"); hlOutline.sprite = UI.Outline; hlOutline.rectTransform.Fill();
            for (int i = 0; i < options.Length; i++)
            {
                int idx = i;
                var b = UI.Button(rt, options[i], () => seg.Select(idx, true), BtnKind.Ghost, 19, 46);
                var brt = (RectTransform)b.transform;
                brt.anchorMin = brt.anchorMax = new Vector2(0, .5f); brt.pivot = new Vector2(0, .5f);
                brt.sizeDelta = new Vector2(itemWidth, 46);
                brt.anchoredPosition = new Vector2(4 + i * itemWidth, 0);
                b.outline.enabled = false;
                seg.items.Add(b);
                seg.enabledItems.Add(true);
            }
            seg.Select(selected, false);
            return seg;
        }

        public int Selected => selected;

        public void SetEnabled(int i, bool on)
        {
            enabledItems[i] = on;
            items[i].Interactable = on;
        }

        public void Select(int i, bool notify)
        {
            if (!enabledItems[i]) return;
            selected = i;
            for (int k = 0; k < items.Count; k++) items[k].Selected = k == i;
            var from = highlight.anchoredPosition.x;
            float to = 4 + i * itemW;
            if (notify)
            {
                Tween.To(highlight, 0.32f, t => { if (highlight) highlight.anchoredPosition = new Vector2(Mathf.Lerp(from, to, t), 0); }, Ease.OutQuint);
                onChange?.Invoke(i);
            }
            else highlight.anchoredPosition = new Vector2(to, 0);
        }
    }

    // =====================================================================
    // Text box: shows text, opens the VR keyboard when pressed
    // =====================================================================
    public class UITextBox : MonoBehaviour
    {
        public string Value { get; private set; }
        Text text; string placeholder; Action<string> onChange;
        UIButton btn;

        public static UITextBox Create(Transform parent, string placeholder, string value, Action<string> onChange, float width)
        {
            var b = UI.Button(parent, "", null, BtnKind.Secondary, 20, 56);
            b.Size(width, 56).flexibleWidth = width < 0 ? 1 : -1;
            var tb = b.gameObject.AddComponent<UITextBox>();
            tb.btn = b; tb.text = b.label; tb.placeholder = placeholder; tb.onChange = onChange;
            b.label.alignment = TextAnchor.MiddleLeft;
            b.label.horizontalOverflow = HorizontalWrapMode.Wrap;
            b.onClick.AddListener(tb.Open);
            tb.Set(value);
            return tb;
        }

        public void Set(string v)
        {
            Value = v ?? "";
            text.text = string.IsNullOrEmpty(Value) ? $"<color=#{ColorUtility.ToHtmlStringRGB(ThemeManager.Get(ThemeRole.Muted))}>{placeholder}</color>" : Value;
        }

        void Open()
        {
            VRKeyboard.Open(Value, placeholder, v => { Set(v); onChange?.Invoke(v); }, v => Set(v));
        }
    }

    /// <summary>Tiny procedural UI sounds (no audio assets needed).</summary>
    public static class UISound
    {
        static AudioSource src;
        static AudioClip click, chime;

        public static void Click() => Play(ref click, 0.035f, 1650f, 0.18f);
        public static void Chime() => Play(ref chime, 0.32f, 880f, 0.16f, true);

        static void Play(ref AudioClip clip, float len, float freq, float vol, bool bell = false)
        {
            if (src == null)
            {
                var go = new GameObject("[UI Sound]");
                UnityEngine.Object.DontDestroyOnLoad(go);
                src = go.AddComponent<AudioSource>();
                src.spatialBlend = 0f;
            }
            if (clip == null)
            {
                int rate = 44100, n = (int)(rate * len);
                var data = new float[n];
                for (int k = 0; k < n; k++)
                {
                    float t = k / (float)rate, env = Mathf.Exp(-t * (bell ? 9f : 140f));
                    data[k] = env * (Mathf.Sin(2 * Mathf.PI * freq * t) + (bell ? 0.5f * Mathf.Sin(2 * Mathf.PI * freq * 1.5f * t) : 0f)) * 0.5f;
                }
                clip = AudioClip.Create("ui", n, 1, rate, false);
                clip.SetData(data, 0);
            }
            src.PlayOneShot(clip, vol);
        }
    }
}
