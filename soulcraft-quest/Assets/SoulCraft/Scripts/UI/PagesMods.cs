using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    public static partial class Pages
    {
        // ================================================================
        // MODS › INSTALLED
        // ================================================================
        static RectTransform installedList;
        static Text installedHeader;
        static RectTransform installedActions;

        static void BuildInstalled(RectTransform page)
        {
            var col = UI.VStack(page, 14); col.Fill();
            installedHeader = UI.Section(col, "Installed mods", "Turn mods on or off for the selected instance.");
            installedActions = UI.HStack(col, 12, null, "Actions");
            installedActions.Size(-1, 58);
            installedList = UI.ScrollList(col, 10);
            installedList.parent.GetComponent<RectTransform>().Size(-1, -1, -1, 1);
            ModService.ModsChanged += _ => { if (installedList && installedList.gameObject.activeInHierarchy) RefreshInstalled(); };
        }

        static void RefreshInstalled()
        {
            if (installedList == null) return;
            var inst = Cur;
            installedHeader.text = $"Installed mods · {inst.name}";
            UI.Clear(installedActions);
            UI.Clear(installedList);

            if (!ModService.SupportsMods(inst))
            {
                UI.Label(installedList, $"<b>{inst.name}</b> is Vanilla, so it can't load mods. Switch it to a mod loader to add mods.", 20, ThemeRole.Muted).Size(-1, 60);
                if (VersionService.LoaderAvailable(Loaders.Fabric, inst.version))
                    UI.Button(installedActions, "Switch to Fabric", () => { inst.loader = Loaders.Fabric; inst.installed = false; Save.Write(); RefreshInstalled(); }, BtnKind.Primary);
                return;
            }

            if (inst.loader == Loaders.Fabric || inst.loader == Loaders.Quilt)
                UI.Button(installedActions, "Add Sodium + Fabric API", async () =>
                {
                    Toast.Show("Checking for Sodium and Fabric API…");
                    await ModService.EnsureAutoMods(inst);
                    Toast.Show(inst.mods.Exists(m => m.autoManaged) ? "Recommended mods are installed" : $"No builds for {inst.version} yet", ThemeRole.Success);
                    RefreshInstalled();
                }, BtnKind.Secondary);
            UI.Button(installedActions, "Browse mods", () => LauncherUI.Instance.ShowSub(1), BtnKind.Ghost);
            UI.Button(installedActions, "Add your own", () => LauncherUI.Instance.ShowSub(2), BtnKind.Ghost);

            if (inst.mods.Count == 0)
            {
                UI.Label(installedList, "No mods yet. Sodium and Fabric API are added automatically the first time you press Play.", 19, ThemeRole.Muted).Size(-1, 60);
                return;
            }
            foreach (var mod in inst.mods.ToArray())
            {
                var m = mod;
                var row = UI.Row(installedList, m.displayName, m.fileName, 84);
                string badge = m.autoManaged ? "Auto" : m.source == "modrinth" ? "Modrinth" : m.source == "import" ? "Imported" : m.source == "url" ? "Link" : m.source;
                UI.Pill(row, badge, m.autoManaged ? ThemeRole.Accent : ThemeRole.Muted);
                UI.Switch(row, m.enabled, on => ModService.SetEnabled(inst, m, on));
                UI.Button(row, "Remove", () => Dialog.Show("Remove mod?", $"{m.displayName} will be deleted from {inst.name}.",
                    ("Cancel", BtnKind.Ghost, null), ("Remove", BtnKind.Danger, () => { ModService.Remove(inst, m); })), BtnKind.Ghost, 17, 46);
            }
        }

        // ================================================================
        // MODS › BROWSE (Modrinth)
        // ================================================================
        static RectTransform browseList;
        static UITextBox searchBox;
        static Text browseInfo;
        static string lastQuery = "";

        static void BuildBrowse(RectTransform page)
        {
            var col = UI.VStack(page, 14); col.Fill();
            UI.Section(col, "Browse mods", "Search Modrinth for mods that match this instance's version and loader.");
            var bar = UI.HStack(col, 12, null, "Search");
            bar.Size(-1, 58);
            searchBox = UI.TextBox(bar, "Search mods (e.g. minimap, shaders)", lastQuery, q => { lastQuery = q; DoSearch(); }, -1);
            UI.Button(bar, "Search", DoSearch, BtnKind.Primary);
            browseInfo = UI.Label(col, "", 17, ThemeRole.Muted);
            browseInfo.Size(-1, 24);
            browseList = UI.ScrollList(col, 10);
            browseList.parent.GetComponent<RectTransform>().Size(-1, -1, -1, 1);
        }

        static void RefreshBrowse()
        {
            if (browseList == null) return;
            var inst = Cur;
            browseInfo.text = ModService.SupportsMods(inst) ? $"Showing mods for {inst.version} · {inst.loader}" : "Vanilla instances can't use mods. Pick a loader on the Play page.";
            if (browseList.childCount == 0 && ModService.SupportsMods(inst)) DoSearch();
        }

        static async void DoSearch()
        {
            var inst = Cur;
            if (!ModService.SupportsMods(inst)) return;
            UI.Clear(browseList);
            UI.Label(browseList, "Searching…", 19, ThemeRole.Muted).Size(-1, 40);
            List<ModSearchHit> hits;
            try { hits = await ModService.Search(inst, lastQuery); }
            catch (Exception e)
            {
                UI.Clear(browseList);
                UI.Label(browseList, "Couldn't reach Modrinth: " + e.Message, 19, ThemeRole.Danger).Size(-1, 50);
                return;
            }
            if (browseList == null) return;
            UI.Clear(browseList);
            if (hits.Count == 0) { UI.Label(browseList, "No mods found for this version.", 19, ThemeRole.Muted).Size(-1, 40); return; }
            foreach (var hit in hits)
            {
                var h = hit;
                string desc = h.description ?? "";
                if (desc.Length > 90) desc = desc.Substring(0, 88) + "…";
                var row = UI.Row(browseList, h.title, $"by {h.author} · {FormatCount(h.downloads)} downloads · {desc}", 92);
                bool installed = inst.mods.Exists(m => m.projectId == h.projectId);
                UIButton btn = null;
                btn = UI.Button(row, installed ? "Installed" : "Install", async () =>
                {
                    btn.Interactable = false; btn.Text = "Installing…";
                    try
                    {
                        await ModService.InstallProject(inst, h.projectId, h.title);
                        btn.Text = "Installed";
                        Toast.Show($"{h.title} installed", ThemeRole.Success);
                    }
                    catch (Exception e)
                    {
                        btn.Interactable = true; btn.Text = "Install";
                        Toast.Show(e.Message, ThemeRole.Danger);
                    }
                }, installed ? BtnKind.Ghost : BtnKind.Primary, 18, 48);
                btn.Interactable = !installed;
            }
        }

        static string FormatCount(long n) => n >= 1_000_000 ? (n / 1_000_000f).ToString("0.#") + "M" : n >= 1000 ? (n / 1000f).ToString("0.#") + "K" : n.ToString();

        // ================================================================
        // MODS › IMPORT (your own mods)
        // ================================================================
        static Text importInfo;
        static string importUrl = "";

        static void BuildImport(RectTransform page)
        {
            var scroll = UI.ScrollList(page, 16);
            ((RectTransform)scroll.parent).Fill();
            UI.Section(scroll, "Add your own mods", "Bring any .jar mod: from your PC, or straight from a download link.");

            var c1 = UI.Card(scroll, "Folder");
            c1.Size(-1, 300);
            var v1 = UI.VStack(c1.transform, 10, UI.Pad(26, 22)); v1.Fill();
            UI.Label(v1, "1 · From your computer", 24, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 32);
            UI.Label(v1, "Connect your headset to a PC with a USB cable (or use SideQuest's file manager), then copy .jar files into this folder:", 18, ThemeRole.Muted).Size(-1, 50);
            var path = UI.Panel(v1, ThemeRole.Background, 0.8f, 0.8f, "Path");
            path.Size(-1, 50);
            var pt = UI.Label(path.transform, "", 17, ThemeRole.Accent);
            pt.rectTransform.Fill(16, 0, 16, 0);
            pt.text = "Android/data/" + Application.identifier + "/files/Import";
            var r1 = UI.HStack(v1, 12, null, "Buttons"); r1.Size(-1, 58);
            UI.Button(r1, "Scan import folder", () =>
            {
                int n = ModService.ImportFromFolder(Cur);
                Toast.Show(n > 0 ? $"Added {n} mod{(n == 1 ? "" : "s")} to {Cur.name}" : "No .jar files found in the Import folder", n > 0 ? ThemeRole.Success : ThemeRole.Warning);
                RefreshImport();
            }, BtnKind.Primary);
            importInfo = UI.Label(r1, "", 17, ThemeRole.Muted);
            importInfo.Size(420, 58);

            var c2 = UI.Card(scroll, "Link");
            c2.Size(-1, 230);
            var v2 = UI.VStack(c2.transform, 10, UI.Pad(26, 22)); v2.Fill();
            UI.Label(v2, "2 · From a download link", 24, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 32);
            UI.Label(v2, "Paste or type a direct https:// link to a .jar file.", 18, ThemeRole.Muted).Size(-1, 26);
            var r2 = UI.HStack(v2, 12, null, "Row"); r2.Size(-1, 58);
            UI.TextBox(r2, "https://example.com/mymod.jar", importUrl, v => importUrl = v, -1);
            UIButton dl = null;
            dl = UI.Button(r2, "Download", async () =>
            {
                if (!ModService.SupportsMods(Cur)) { Toast.Show("Pick a mod loader for this instance first", ThemeRole.Warning); return; }
                dl.Interactable = false;
                try { var name = await ModService.DownloadFromUrl(Cur, importUrl); Toast.Show($"Added {name}", ThemeRole.Success); }
                catch (Exception e) { Toast.Show(e.Message, ThemeRole.Danger); }
                dl.Interactable = true;
            }, BtnKind.Primary);

            var tip = UI.Card(scroll, "Tip");
            tip.Size(-1, 110);
            var tl = UI.Label(tip.transform, "<b>Tip:</b> mods must match the instance's loader and game version. A mod made for Fabric 1.20.1 won't load on Forge or on 1.21.", 18, ThemeRole.Muted);
            tl.rectTransform.Fill(26, 16, 26, 16);
        }

        static void RefreshImport()
        {
            if (importInfo == null) return;
            int waiting = 0;
            try { waiting = System.IO.Directory.GetFiles(AppPaths.Import, "*.jar").Length; } catch { }
            importInfo.text = waiting > 0 ? $"{waiting} file{(waiting == 1 ? "" : "s")} waiting to import" : $"Imports go into “{Cur.name}”";
        }
    }
}
