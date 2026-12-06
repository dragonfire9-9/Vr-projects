using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    /// <summary>
    /// The launcher panel: top tabs (Home, Mods, Party, Shop, Settings, About) each with
    /// their own subsections in a side rail, smooth page transitions, account chip,
    /// Credits button (coming soon) and the notebook tab on the right edge.
    /// </summary>
    public class LauncherUI : MonoBehaviour
    {
        public static LauncherUI Instance { get; private set; }

        public class Sub
        {
            public string name;
            public Action<RectTransform> build;
            public Action refresh;
            public RectTransform page;
            public UIButton nav;
        }

        public class Tab
        {
            public string name;
            public List<Sub> subs = new List<Sub>();
            public UIButton button;
            public int lastSub;
            public float panelOffset = 0.28f;
        }

        public Canvas Canvas { get; private set; }
        public RectTransform Root { get; private set; }
        readonly List<Tab> tabs = new List<Tab>();
        RectTransform tabIndicator, subnav, subIndicator, content;
        UIButton accountBtn;
        Text fpsText, versionText;
        int tabIndex = -1, subIndex = -1;
        float panelX = 0.28f, panelXTarget = 0.28f;
        CanvasGroup rootGroup;

        public const float Width = 1560, Height = 900;

        public static LauncherUI Build(Transform parent)
        {
            var go = new GameObject("Launcher UI");
            go.transform.SetParent(parent, false);
            var ui = go.AddComponent<LauncherUI>();
            Instance = ui;
            ui.Construct();
            return ui;
        }

        public Tab AddTab(string name, float panelOffset = 0.28f)
        {
            var t = new Tab { name = name, panelOffset = panelOffset };
            tabs.Add(t);
            return t;
        }

        public static void AddSub(Tab t, string name, Action<RectTransform> build, Action refresh = null)
            => t.subs.Add(new Sub { name = name, build = build, refresh = refresh });

        void Construct()
        {
            Canvas = CanvasFactory.World("Launcher Canvas", transform, new Vector2(Width, Height));
            Root = (RectTransform)Canvas.transform;
            rootGroup = Canvas.gameObject.AddComponent<CanvasGroup>();

            // Soft shadow + glass background
            var shadow = UI.Node("Shadow", Root).Fill(-60, -70, -60, -40).gameObject.AddComponent<Image>();
            shadow.sprite = UI.Glow; shadow.type = Image.Type.Sliced; shadow.color = new Color(0, 0, 0, 0.55f); shadow.raycastTarget = false;
            var bg = UI.Panel(Root, ThemeRole.Background, 0.93f, 1.4f, "Background"); bg.rectTransform.Fill();
            var bgOutline = UI.Panel(Root, ThemeRole.Line, 0.9f, 1.4f, "Outline"); bgOutline.sprite = UI.Outline; bgOutline.raycastTarget = false; bgOutline.rectTransform.Fill();
            var accentGlow = UI.Node("Accent Glow", Root).At(new Vector2(.5f, 1), new Vector2(0, 40), new Vector2(1100, 260)).gameObject.AddComponent<Image>();
            accentGlow.sprite = UI.Glow; accentGlow.type = Image.Type.Sliced; accentGlow.raycastTarget = false; Themed.Add(accentGlow, ThemeRole.Accent, 0.08f);

            BuildTopBar();

            var body = UI.Node("Body", Root).Fill(0, 0, 0, 92);
            var rail = UI.Panel(body, ThemeRole.Panel, 0.6f, 1f, "Sub Rail").rectTransform;
            rail.anchorMin = new Vector2(0, 0); rail.anchorMax = new Vector2(0, 1);
            rail.pivot = new Vector2(0, .5f);
            rail.offsetMin = new Vector2(20, 20); rail.offsetMax = new Vector2(20 + 270, -8);
            subIndicator = UI.Panel(rail, ThemeRole.Accent, 1f, 2f, "Sub Indicator").rectTransform;
            subIndicator.anchorMin = subIndicator.anchorMax = new Vector2(0, 1);
            subIndicator.pivot = new Vector2(0, 1);
            subIndicator.sizeDelta = new Vector2(5, 40);
            subnav = UI.VStack(rail, 6, new RectOffset(14, 14, 16, 16), "Sub Nav");
            subnav.anchorMin = new Vector2(0, 1); subnav.anchorMax = new Vector2(1, 1); subnav.pivot = new Vector2(.5f, 1);
            subnav.offsetMin = new Vector2(0, -600); subnav.offsetMax = Vector2.zero;

            fpsText = UI.Label(rail, "", 16, ThemeRole.Muted, TextAnchor.LowerLeft);
            fpsText.rectTransform.Fill(20, 16, 20, 0);
            versionText = UI.Label(rail, "Soul Craft " + Application.version + " · preview", 15, ThemeRole.Muted, TextAnchor.LowerLeft, FontStyle.Normal, 0.7f);
            versionText.rectTransform.Fill(20, 40, 20, 0);

            content = UI.Node("Content", body).Fill(310, 20, 28, 8);

            // Overlay layers
            Dialog.Layer = UI.Node("Dialog Layer", Root).Fill();
            Toast.Layer = UI.Node("Toast Layer", Root).Fill();

            BuildNotebookTab();
        }

        void BuildTopBar()
        {
            var bar = UI.Node("Top Bar", Root);
            bar.anchorMin = new Vector2(0, 1); bar.anchorMax = new Vector2(1, 1); bar.pivot = new Vector2(.5f, 1);
            bar.offsetMin = new Vector2(20, -88); bar.offsetMax = new Vector2(-20, -10);

            // Logo: soul flame mark + wordmark
            var logo = UI.Node("Logo", bar).At(new Vector2(0, .5f), new Vector2(8, 0), new Vector2(300, 64), new Vector2(0, .5f));
            var mark = UI.Panel(logo, ThemeRole.Accent, 1f, 0.6f, "Mark").rectTransform;
            mark.At(new Vector2(0, .5f), Vector2.zero, new Vector2(52, 52), new Vector2(0, .5f));
            var markGlow = UI.Node("Glow", mark).Fill(-18, -18, -18, -18).gameObject.AddComponent<Image>();
            markGlow.sprite = UI.Glow; markGlow.type = Image.Type.Sliced; markGlow.raycastTarget = false; Themed.Add(markGlow, ThemeRole.Accent, 0.45f);
            markGlow.transform.SetAsFirstSibling();
            FlameIcon(mark);
            var word = UI.Label(logo, "SOUL CRAFT", 28, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold);
            word.rectTransform.Fill(66, 14, 0, 0);
            word.horizontalOverflow = HorizontalWrapMode.Overflow;
            var sub = UI.Label(logo, "VR LAUNCHER", 13, ThemeRole.Accent, TextAnchor.MiddleLeft, FontStyle.Bold);
            sub.rectTransform.Fill(68, 0, 0, 40);

            // Tabs (filled in Finish once all tabs are registered)
            var tabRow = UI.HStack(bar, 4, null, "Tabs", TextAnchor.MiddleCenter);
            tabRow.At(new Vector2(.5f, .5f), new Vector2(-40, 0), new Vector2(760, 64));
            tabRow.name = "Tabs";
            tabIndicator = UI.Panel(bar, ThemeRole.Accent, 1f, 2f, "Tab Indicator").rectTransform;
            tabIndicator.anchorMin = tabIndicator.anchorMax = new Vector2(.5f, 0);
            tabIndicator.pivot = new Vector2(.5f, .5f);
            tabIndicator.sizeDelta = new Vector2(80, 4);
            tabIndicator.anchoredPosition = new Vector2(0, 2);

            // Right: Credits (coming soon) + account
            var right = UI.HStack(bar, 10, null, "Right", TextAnchor.MiddleRight);
            right.At(new Vector2(1, .5f), new Vector2(-4, 0), new Vector2(420, 64), new Vector2(1, .5f));
            UI.Spacer(right);
            UI.Button(right, "Credits", () => Dialog.Show("Credits", "Coming soon! The people who make Soul Craft will be listed here.", ("OK", BtnKind.Primary, null)), BtnKind.Ghost, 19, 50);
            accountBtn = UI.Button(right, "Sign in", OnAccountPressed, BtnKind.Secondary, 19, 50);
            accountBtn.Size(200, 50);
        }

        static void FlameIcon(RectTransform parent)
        {
            // A little stepped "soul flame" drawn from blocks
            var c = ThemeRole.OnAccent;
            void B(float x, float y, float w, float h) { var i = UI.Panel(parent, c, 0.9f, 4f, "px").rectTransform; i.At(new Vector2(.5f, .5f), new Vector2(x, y), new Vector2(w, h)); i.GetComponent<Image>().raycastTarget = false; }
            B(0, -10, 22, 8); B(-3, -2, 16, 8); B(2, 6, 10, 8); B(-1, 13, 6, 6);
        }

        void BuildNotebookTab()
        {
            var tab = UI.Node("Notebook Tab", Root);
            tab.At(new Vector2(1, .5f), new Vector2(-6, 40), new Vector2(62, 220), new Vector2(0, .5f));
            var img = tab.gameObject.AddComponent<Image>(); img.sprite = UI.Rounded; img.type = Image.Type.Sliced; img.pixelsPerUnitMultiplier = 1.5f;
            img.color = new Color(0.47f, 0.3f, 0.16f);
            var hl = UI.Panel(tab, ThemeRole.Accent, 1f, 1.5f, "Highlight"); hl.sprite = UI.Outline; hl.rectTransform.Fill(-1, -1, -1, -1);
            for (int i = 0; i < 6; i++)
            {
                var ring = UI.Node("Ring", tab).At(new Vector2(0, 1), new Vector2(6, -22 - i * 18), new Vector2(20, 8), new Vector2(.5f, .5f)).gameObject.AddComponent<Image>();
                ring.sprite = UI.Circle; ring.type = Image.Type.Sliced; ring.color = new Color(0.8f, 0.8f, 0.84f); ring.raycastTarget = false;
            }
            var label = UI.Label(tab, "NOTEBOOK", 16, ThemeRole.Text, TextAnchor.MiddleCenter, FontStyle.Bold);
            label.color = new Color(0.96f, 0.92f, 0.82f);
            Destroy(label.GetComponent<Themed>());
            label.rectTransform.At(new Vector2(.5f, .5f), new Vector2(2, -40), new Vector2(140, 30));
            label.rectTransform.localRotation = Quaternion.Euler(0, 0, -90);
            var b = tab.gameObject.AddComponent<UIButton>();
            var ghostLabel = UI.Label(tab, "", 1); // UIButton needs a label; the vertical text keeps its own colours
            b.Init(img, hl, ghostLabel, BtnKind.Ghost, OpenNotebook);
            b.enabled = true;
            tab.gameObject.AddComponent<NotebookTabColors>().Init(img, hl);
            UI.Isolate(tab.gameObject, true);
        }

        public void OpenNotebook()
        {
            int about = tabs.FindIndex(t => t.name == "About");
            if (about < 0) return;
            int nb = tabs[about].subs.FindIndex(s => s.name == "Notebook");
            ShowTab(about, Mathf.Max(0, nb));
        }

        /// <summary>Call after all tabs are registered.</summary>
        public void Finish()
        {
            var row = Root.Find("Top Bar/Tabs");
            for (int i = 0; i < tabs.Count; i++)
            {
                int idx = i;
                tabs[i].button = UI.Button(row, tabs[i].name, () => ShowTab(idx), BtnKind.Nav, 21, 56);
                tabs[i].button.outline.enabled = false;
            }
            ShowTab(0);
            RefreshAccount();
        }

        // ---------------- Navigation ----------------
        public void ShowTab(int index, int sub = -1)
        {
            if (index < 0 || index >= tabs.Count) return;
            bool changed = index != tabIndex;
            tabIndex = index;
            var tab = tabs[index];
            for (int i = 0; i < tabs.Count; i++) tabs[i].button.Selected = i == index;
            panelXTarget = tab.panelOffset;

            // Glide the underline to the selected tab
            Canvas.ForceUpdateCanvases();
            var btnRt = (RectTransform)tab.button.transform;
            var bar = (RectTransform)tabIndicator.parent;
            Vector3 local = bar.InverseTransformPoint(btnRt.TransformPoint(btnRt.rect.center));
            float toX = local.x - (bar.rect.center.x), toW = Mathf.Max(48, btnRt.rect.width - 40);
            float fromX = tabIndicator.anchoredPosition.x, fromW = tabIndicator.sizeDelta.x;
            Tween.To(tabIndicator, 0.38f, t =>
            {
                tabIndicator.anchoredPosition = new Vector2(Mathf.Lerp(fromX, toX, t), 2);
                float stretch = Mathf.Sin(t * Mathf.PI) * 30f;
                tabIndicator.sizeDelta = new Vector2(Mathf.Lerp(fromW, toW, t) + stretch, 4);
            }, Ease.OutQuint);

            if (changed)
            {
                UI.Clear(subnav);
                for (int i = 0; i < tab.subs.Count; i++)
                {
                    int idx = i;
                    var b = UI.Button(subnav, tab.subs[i].name, () => ShowSub(idx), BtnKind.Nav, 21, 54);
                    b.label.alignment = TextAnchor.MiddleLeft;
                    b.outline.enabled = false;
                    tab.subs[i].nav = b;
                    // Stagger the rail items in
                    var cg = b.gameObject.AddComponent<CanvasGroup>();
                    cg.alpha = 0;
                    var lrt = b.label.rectTransform;
                    Tween.To(cg, 0.3f, t => { if (cg) { cg.alpha = t; lrt.offsetMin = new Vector2(16 + 14 * (1 - t), 0); } }, Ease.OutCubic, delay: i * 0.04f);
                }
                subIndex = -1;
            }
            VRKeyboard.Hide();
            ShowSub(sub >= 0 ? sub : tab.lastSub);
        }

        public void ShowSub(int index)
        {
            var tab = tabs[tabIndex];
            if (index < 0 || index >= tab.subs.Count) index = 0;
            if (index == subIndex && tab.subs[index].page != null && tab.subs[index].page.gameObject.activeSelf) { tab.subs[index].refresh?.Invoke(); return; }
            subIndex = index;
            tab.lastSub = index;

            for (int i = 0; i < tab.subs.Count; i++) if (tab.subs[i].nav) tab.subs[i].nav.Selected = i == index;

            // Slide the rail indicator
            float y = -16 - index * 60f - 7f;
            float fromY = subIndicator.anchoredPosition.y;
            Tween.To(subIndicator, 0.34f, t => subIndicator.anchoredPosition = new Vector2(8, Mathf.Lerp(fromY, y, t)), Ease.OutQuint);

            // Fade out whatever page is showing
            foreach (Transform child in content)
            {
                if (!child.gameObject.activeSelf) continue;
                var old = child;
                var ocg = old.GetComponent<CanvasGroup>();
                ocg.blocksRaycasts = false;
                Tween.To(old, 0.14f, t => { if (old) ocg.alpha = 1 - t; }, Ease.Linear, () => { if (old) old.gameObject.SetActive(false); });
            }

            var s = tab.subs[index];
            if (s.page == null)
            {
                s.page = UI.Node(tab.name + "/" + s.name, content).Fill();
                s.page.gameObject.AddComponent<CanvasGroup>();
                s.build(s.page);
            }
            s.page.gameObject.SetActive(true);
            s.page.SetAsLastSibling();
            s.refresh?.Invoke();
            var cg = s.page.GetComponent<CanvasGroup>();
            cg.blocksRaycasts = true;
            cg.alpha = 0;
            var page = s.page;
            Tween.To(page, 0.34f, t => { if (page) { cg.alpha = t; page.anchoredPosition = new Vector2(0, -22f * (1 - t)); } }, Ease.OutCubic, delay: 0.06f);
        }

        public void RefreshCurrent()
        {
            if (tabIndex < 0 || subIndex < 0) return;
            tabs[tabIndex].subs[subIndex].refresh?.Invoke();
        }

        public bool IsShowing(string tab) => tabIndex >= 0 && tabs[tabIndex].name == tab;

        // ---------------- Account chip ----------------
        void OnAccountPressed()
        {
            if (AccountService.SignedIn)
            {
                int s = tabs.FindIndex(t => t.name == "Settings");
                ShowTab(s, tabs[s].subs.FindIndex(x => x.name == "Account"));
            }
            else SignInFlow.Start();
        }

        public void RefreshAccount()
        {
            if (accountBtn == null) return;
            accountBtn.Text = AccountService.SignedIn ? "● " + AccountService.Profile.name : "Sign in";
            accountBtn.kind = AccountService.SignedIn ? BtnKind.Secondary : BtnKind.Primary;
        }

        // ---------------- Placement ----------------
        void LateUpdate()
        {
            var s = Save.Data.settings;
            float dt = Time.unscaledDeltaTime;
            panelX = Smooth.Damp(panelX, panelXTarget, 5f, dt * Mathf.Max(0.3f, Tween.SpeedScale));
            var rig = XRRig.Instance;
            var space = rig != null ? rig.transform : transform.parent;
            var pos = space.TransformPoint(new Vector3(panelX, 1.32f, s.panelDistance));
            var rot = space.rotation * Quaternion.Euler(4f, panelX * 14f, 0);
            if ((Root.position - pos).sqrMagnitude > 1e-8f || Quaternion.Angle(Root.rotation, rot) > 0.01f)
                Root.SetPositionAndRotation(pos, rot);

            fpsText.text = s.showFps ? $"{PerformanceManager.Fps:0} fps" : "";
        }
    }

    /// <summary>Keeps the notebook tab's leather colour while still showing the hover highlight.</summary>
    public class NotebookTabColors : MonoBehaviour
    {
        Image bg, hl;
        float lastK = -1f;
        public void Init(Image bg, Image hl) { this.bg = bg; this.hl = hl; }
        void LateUpdate()
        {
            var b = GetComponent<UIButton>();
            float k = b.outline.color.a;
            if (Mathf.Abs(k - lastK) < 0.001f) return;
            lastK = k;
            bg.color = Color.Lerp(new Color(0.47f, 0.3f, 0.16f), new Color(0.58f, 0.38f, 0.2f), k * 2f);
            hl.color = ThemeManager.Get(ThemeRole.Accent).WithA(k);
        }
    }
}
