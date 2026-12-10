using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    /// <summary>All launcher pages. Each tab's subsections are registered in <see cref="Register"/>.</summary>
    public static partial class Pages
    {
        static GameInstance Cur => Save.Data.Current;

        public static void Register(LauncherUI ui)
        {
            var home = ui.AddTab("Home");
            LauncherUI.AddSub(home, "Play", BuildPlay, RefreshPlay);
            LauncherUI.AddSub(home, "Instances", BuildInstances, RefreshInstances);
            LauncherUI.AddSub(home, "News", BuildNews);

            var mods = ui.AddTab("Mods");
            LauncherUI.AddSub(mods, "Installed", BuildInstalled, RefreshInstalled);
            LauncherUI.AddSub(mods, "Browse", BuildBrowse, RefreshBrowse);
            LauncherUI.AddSub(mods, "Import", BuildImport, RefreshImport);

            var party = ui.AddTab("Party", 0.82f); // slides the panel aside so you can see your party
            LauncherUI.AddSub(party, "Party", BuildParty, RefreshParty);
            LauncherUI.AddSub(party, "Friends", BuildFriends, RefreshFriends);
            LauncherUI.AddSub(party, "Invites", BuildInvites, RefreshInvites);

            var shop = ui.AddTab("Shop");
            LauncherUI.AddSub(shop, "Coming Soon", BuildShop);

            var settings = ui.AddTab("Settings");
            LauncherUI.AddSub(settings, "Appearance", BuildAppearance);
            LauncherUI.AddSub(settings, "VR & Comfort", BuildComfort);
            LauncherUI.AddSub(settings, "Performance", BuildPerformance);
            LauncherUI.AddSub(settings, "Game", BuildGameSettings);
            LauncherUI.AddSub(settings, "Account", BuildAccount, RefreshAccount);

            var about = ui.AddTab("About");
            LauncherUI.AddSub(about, "Soul Craft", BuildAboutMain);
            LauncherUI.AddSub(about, "Notebook", BuildNotebook);
            LauncherUI.AddSub(about, "Legal", BuildLegal);
        }

        // ================================================================
        // HOME › PLAY
        // ================================================================
        static Text heroName, heroStatus;
        static RectTransform heroPills, progressBar, progressFill;
        static Image heroStripe, playGlow;
        static UIButton playBtn, versionBtn;
        static UISegmented loaderSeg;
        static Slider ramSlider;
        static bool busy;

        static void BuildPlay(RectTransform page)
        {
            var col = UI.VStack(page, 18, null, "Play");
            col.Fill();

            // Hero card
            var hero = UI.Card(col.transform, "Hero", 1.2f);
            hero.Size(-1, 300);
            var hrt = hero.rectTransform;
            heroStripe = UI.Panel(hrt, ThemeRole.Accent, 0.22f, 1.2f, "Stripe");
            heroStripe.rectTransform.Fill(0, 0, 640, 0);
            heroStripe.raycastTarget = false;
            var heroGlow = UI.Node("Glow", hrt).At(new Vector2(0, .5f), new Vector2(-60, 0), new Vector2(600, 420), new Vector2(0, .5f)).gameObject.AddComponent<Image>();
            heroGlow.sprite = UI.Glow; heroGlow.type = Image.Type.Sliced; heroGlow.raycastTarget = false; Themed.Add(heroGlow, ThemeRole.Accent, 0.12f);

            var info = UI.VStack(hrt, 8, null, "Info");
            info.At(new Vector2(0, 1), new Vector2(40, -36), new Vector2(640, 220), new Vector2(0, 1));
            UI.Label(info, "SELECTED INSTANCE", 16, ThemeRole.Accent, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 22);
            heroName = UI.Label(info, "", 46, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold);
            heroName.Size(-1, 62);
            heroPills = UI.HStack(info, 10, null, "Pills");
            heroPills.Size(-1, 34);
            heroStatus = UI.Label(info, "", 18, ThemeRole.Muted);
            heroStatus.Size(-1, 52);

            // PLAY with a breathing glow
            var playWrap = UI.Node("Play Wrap", hrt).At(new Vector2(1, .5f), new Vector2(-46, 10), new Vector2(300, 104), new Vector2(1, .5f));
            playGlow = UI.Node("Glow", playWrap).Fill(-50, -50, -50, -50).gameObject.AddComponent<Image>();
            playGlow.sprite = UI.Glow; playGlow.type = Image.Type.Sliced; playGlow.raycastTarget = false;
            playBtn = UI.Button(playWrap, "PLAY", () => LaunchFlow.Play(Cur), BtnKind.Primary, 40, 104);
            ((RectTransform)playBtn.transform).Fill();
            playWrap.gameObject.AddComponent<GlowPulse>().Init(playGlow);
            UI.Isolate(playGlow.gameObject, false);

            // Progress
            progressBar = UI.Panel(hrt, ThemeRole.Line, 0.8f, 3f, "Progress").rectTransform;
            progressBar.anchorMin = new Vector2(0, 0); progressBar.anchorMax = new Vector2(1, 0);
            progressBar.offsetMin = new Vector2(40, 26); progressBar.offsetMax = new Vector2(-40, 36);
            progressFill = UI.Panel(progressBar, ThemeRole.Accent, 1f, 3f, "Fill").rectTransform;
            progressFill.anchorMin = Vector2.zero; progressFill.anchorMax = new Vector2(0, 1);
            progressFill.offsetMin = progressFill.offsetMax = Vector2.zero;
            progressBar.gameObject.SetActive(false);

            // Cards row
            var row = UI.HStack(col, 18, null, "Cards");
            row.Size(-1, 320);
            row.GetComponent<HorizontalLayoutGroup>().childForceExpandWidth = true;
            row.GetComponent<HorizontalLayoutGroup>().childForceExpandHeight = true;

            var vcard = UI.Card(row, "Version Card");
            var v = UI.VStack(vcard.transform, 14, UI.Pad(26, 22));
            v.Fill();
            UI.Label(v, "Version & Loader", 24, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 32);
            UI.Label(v, "Every Java Edition release from 1.8 to 26.x", 17, ThemeRole.Muted).Size(-1, 24);
            versionBtn = UI.Button(v, "1.21.4", () => VersionPicker.Open(Cur.version, id =>
            {
                Cur.version = id;
                if (!VersionService.LoaderAvailable(Cur.loader, id))
                {
                    Cur.loader = VersionService.LoaderAvailable(Loaders.Fabric, id) ? Loaders.Fabric : Loaders.Forge;
                    Toast.Show($"Switched to {Cur.loader}: the old loader isn't available on {id}", ThemeRole.Warning);
                }
                Cur.installed = false;
                Save.Write();
                RefreshPlay();
            }), BtnKind.Secondary, 24, 60);
            loaderSeg = UI.Segmented(v, Loaders.All, 0, i =>
            {
                Cur.loader = Loaders.All[i];
                Cur.installed = false;
                Save.Write();
                RefreshPlay();
                if (Cur.loader == Loaders.Fabric || Cur.loader == Loaders.Quilt) Toast.Show("Sodium + Fabric API will be added automatically");
            }, 106);

            var qcard = UI.Card(row, "Quick Card");
            var q = UI.VStack(qcard.transform, 12, UI.Pad(26, 22));
            q.Fill();
            UI.Label(q, "Quick Settings", 24, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 32);
            UI.Label(q, "Memory for this instance", 17, ThemeRole.Muted).Size(-1, 24);
            ramSlider = UI.SliderCtrl(q, 1, 8, 4, val => { Cur.ramGB = val; RefreshHeroText(); }, val => val.ToString("0.#") + " GB", false, 360);
            UI.Label(q, "Render distance (all instances)", 17, ThemeRole.Muted).Size(-1, 24);
            UI.SliderCtrl(q, 2, 16, Save.Data.settings.renderDistance, val => { Save.Data.settings.renderDistance = (int)val; RefreshHeroText(); }, val => val.ToString("0"), true, 360);
        }

        static void RefreshPlay()
        {
            if (heroName == null || Cur == null) return;
            var i = Cur;
            heroName.text = i.name;
            heroStripe.color = Color.HSVToRGB(i.hue, 0.6f, 0.8f).WithA(0.2f);
            UI.Clear(heroPills);
            UI.Pill(heroPills, i.version);
            UI.Pill(heroPills, i.loader, ThemeRole.Accent2);
            if (i.installed) UI.Pill(heroPills, "Installed", ThemeRole.Success);
            if (i.mods.Count > 0) UI.Pill(heroPills, i.mods.Count + " mods", ThemeRole.Muted);
            versionBtn.Text = "Version  " + i.version + "   ▾";
            for (int k = 0; k < Loaders.All.Length; k++) loaderSeg.SetEnabled(k, VersionService.LoaderAvailable(Loaders.All[k], i.version));
            loaderSeg.Select(Array.IndexOf(Loaders.All, i.loader), false);
            ramSlider.SetValueWithoutNotify(i.ramGB);
            ramSlider.onValueChanged.Invoke(i.ramGB);
            RefreshHeroText();
        }

        static void RefreshHeroText()
        {
            if (heroStatus == null || busy) return;
            var i = Cur;
            string acct = AccountService.SignedIn ? (AccountService.IsDemo ? "Demo account" : "Signed in as " + AccountService.Profile.name) : "Not signed in";
            heroStatus.text = $"{i.ramGB:0.#} GB memory · {Save.Data.settings.renderDistance} chunks · {acct}";
        }

        public static void SetProgress(string status, float p)
        {
            busy = p >= 0f && p < 1f;
            if (progressBar == null) return;
            progressBar.gameObject.SetActive(p >= 0f);
            playBtn.Interactable = !busy;
            playBtn.Text = busy ? "…" : "PLAY";
            if (p >= 0f) progressFill.anchorMax = new Vector2(Mathf.Clamp01(p), 1);
            if (status != null) heroStatus.text = status;
            if (!busy) RefreshHeroText();
        }

        // ================================================================
        // HOME › INSTANCES
        // ================================================================
        static RectTransform instGrid;

        static void BuildInstances(RectTransform page)
        {
            var col = UI.VStack(page, 16);
            col.Fill();
            UI.Section(col, "Instances", "Each instance keeps its own version, loader, mods and worlds.");
            var scroll = UI.ScrollList(col, 0);
            scroll.parent.GetComponent<RectTransform>().Size(-1, -1, -1, 1);
            var gridHost = UI.Node("Grid", scroll);
            var grid = gridHost.gameObject.AddComponent<GridLayoutGroup>();
            grid.cellSize = new Vector2(370, 200);
            grid.spacing = new Vector2(18, 18);
            instGrid = gridHost;
        }

        static void RefreshInstances()
        {
            if (instGrid == null) return;
            UI.Clear(instGrid);
            var d = Save.Data;
            for (int k = 0; k < d.instances.Count; k++)
            {
                int idx = k;
                var inst = d.instances[k];
                var card = UI.Button(instGrid, "", () => { d.selected = idx; Save.Write(); RefreshInstances(); Toast.Show($"Selected {inst.name}"); }, BtnKind.Secondary, 20, 200);
                card.Selected = idx == d.selected;
                var thumb = UI.Panel(card.transform, ThemeRole.Accent, 1f, 0.8f, "Thumb");
                UnityEngine.Object.Destroy(thumb.GetComponent<Themed>());
                thumb.color = Color.HSVToRGB(inst.hue, 0.55f, 0.55f);
                thumb.raycastTarget = false;
                thumb.rectTransform.anchorMin = new Vector2(0, 1); thumb.rectTransform.anchorMax = new Vector2(1, 1);
                thumb.rectTransform.offsetMin = new Vector2(14, -96); thumb.rectTransform.offsetMax = new Vector2(-14, -14);
                var name = UI.Label(card.transform, $"<b>{inst.name}</b>", 22);
                name.rectTransform.Fill(18, 54, 18, 104);
                var meta = UI.Label(card.transform, $"{inst.version} · {inst.loader}{(inst.installed ? " · installed" : "")}", 17, ThemeRole.Muted);
                meta.rectTransform.Fill(18, 22, 120, 140);
                var del = UI.Button(card.transform, "Delete", () => Dialog.Show("Delete instance?", $"“{inst.name}” and its mods will be removed from this headset.",
                    ("Cancel", BtnKind.Ghost, null),
                    ("Delete", BtnKind.Danger, () => { DeleteInstance(inst); })), BtnKind.Ghost, 16, 38);
                ((RectTransform)del.transform).At(new Vector2(1, 0), new Vector2(-12, 12), new Vector2(92, 38), new Vector2(1, 0));
            }
            var add = UI.Button(instGrid, "+  New instance", NewInstanceDialog, BtnKind.Ghost, 22, 200);
            add.Selected = false;
        }

        static void DeleteInstance(GameInstance inst)
        {
            var d = Save.Data;
            if (d.instances.Count <= 1) { Toast.Show("You need at least one instance", ThemeRole.Warning); return; }
            try { System.IO.Directory.Delete(AppPaths.Instance(inst), true); } catch { }
            d.instances.Remove(inst);
            d.selected = Mathf.Clamp(d.selected, 0, d.instances.Count - 1);
            Save.Write();
            LauncherUI.Instance.RefreshCurrent();
            Toast.Show("Instance deleted");
        }

        static void NewInstanceDialog()
        {
            string name = "New World", version = VersionService.Visible(false)[0].id, loader = Loaders.Fabric;
            UIButton verBtn = null;
            UISegmented seg = null;
            Dialog.Handle h = null;
            h = Dialog.Custom("New instance", null, body =>
            {
                UI.Label(body, "Name", 18, ThemeRole.Muted).Size(-1, 24);
                UI.TextBox(body, "Instance name", name, v => name = v, -1);
                UI.Label(body, "Version", 18, ThemeRole.Muted).Size(-1, 24);
                verBtn = UI.Button(body, "Version  " + version + "   ▾", () => VersionPicker.Open(version, id =>
                {
                    version = id;
                    verBtn.Text = "Version  " + id + "   ▾";
                    for (int k = 0; k < Loaders.All.Length; k++) seg.SetEnabled(k, VersionService.LoaderAvailable(Loaders.All[k], id));
                    if (!VersionService.LoaderAvailable(loader, id)) { loader = Loaders.Forge; seg.Select(Array.IndexOf(Loaders.All, loader), false); }
                }), BtnKind.Secondary, 22, 58);
                UI.Label(body, "Mod loader", 18, ThemeRole.Muted).Size(-1, 24);
                seg = UI.Segmented(body, Loaders.All, Array.IndexOf(Loaders.All, loader), i => loader = Loaders.All[i], 126);
            },
            ("Cancel", BtnKind.Ghost, null),
            ("Create", BtnKind.Primary, () =>
            {
                var inst = Save.NewInstance(string.IsNullOrWhiteSpace(name) ? "New World" : name.Trim(), version, loader, UnityEngine.Random.value);
                Save.Data.instances.Add(inst);
                Save.Data.selected = Save.Data.instances.Count - 1;
                Save.Write();
                h.Close();
                LauncherUI.Instance.RefreshCurrent();
                Toast.Show($"Created {inst.name}");
            }));
        }

        // ================================================================
        // HOME › NEWS
        // ================================================================
        static void BuildNews(RectTransform page)
        {
            var col = UI.VStack(page, 16); col.Fill();
            UI.Section(col, "News", "What's new in Soul Craft");
            var list = UI.ScrollList(col, 14);
            list.parent.GetComponent<RectTransform>().Size(-1, -1, -1, 1);
            void Item(string tag, string title, string body)
            {
                var c = UI.Card(list, "News");
                var v = UI.VStack(c.transform, 6, UI.Pad(26, 20)); v.Fill();
                c.Size(-1, 150);
                UI.Label(v, tag, 15, ThemeRole.Accent, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 20);
                UI.Label(v, title, 24, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 32);
                UI.Label(v, body, 18, ThemeRole.Muted).Size(-1, 50);
            }
            Item("PREVIEW", "Welcome to Soul Craft", "A VR launcher that aims to run every Java Edition release from 1.8 up to 26.x on your headset, no PC needed.");
            Item("NEW", "Parties", "Add friends, start a party and watch them load in next to you. Online invites are coming with the party server.");
            Item("NEW", "Faster by default", "Fabric instances get Sodium and Fabric API automatically when they exist for your version.");
            Item("NEW", "Make it yours", "Pick a theme or mix your own colours in Settings › Appearance.");
            Item("SOON", "Shop", "Capes, themes and emotes. Coming soon!");
        }
    }

    /// <summary>Slow breathing glow behind the PLAY button.</summary>
    public class GlowPulse : MonoBehaviour
    {
        Image img;
        public void Init(Image i) { img = i; }
        void Update()
        {
            float k = 0.25f + 0.2f * (0.5f + 0.5f * Mathf.Sin(Time.unscaledTime * 2.2f));
            img.color = ThemeManager.Get(ThemeRole.Accent).WithA(k);
        }
    }
}
