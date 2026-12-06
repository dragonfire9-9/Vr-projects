using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    public static partial class Pages
    {
        // ================================================================
        // ABOUT › SOUL CRAFT
        // ================================================================
        static void BuildAboutMain(RectTransform page)
        {
            var list = UI.ScrollList(page, 14);
            ((RectTransform)list.parent).Fill();
            var hero = UI.Card(list, "Hero", 1.3f);
            hero.Size(-1, 250);
            var glow = UI.Node("Glow", hero.rectTransform).Fill(-40, -60, 300, -60).gameObject.AddComponent<Image>();
            glow.sprite = UI.Glow; glow.type = Image.Type.Sliced; glow.raycastTarget = false; Themed.Add(glow, ThemeRole.Accent, 0.14f);
            var v = UI.VStack(hero.transform, 8, UI.Pad(36, 30)); v.Fill();
            UI.Label(v, "SOUL CRAFT", 60, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 74);
            UI.Label(v, "More versions. More worlds. No PC needed.", 24, ThemeRole.Accent).Size(-1, 34);
            UI.Label(v, $"Version {Application.version} · preview", 18, ThemeRole.Muted).Size(-1, 26);

            void Para(string title, string body, float h = 140)
            {
                var c = UI.Card(list, title);
                c.Size(-1, h);
                var cv = UI.VStack(c.transform, 6, UI.Pad(26, 20)); cv.Fill();
                UI.Label(cv, title, 23, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 30);
                UI.Label(cv, body, 18, ThemeRole.Muted).Size(-1, h - 70);
            }
            Para("Why Soul Craft?", "Standalone-VR Java Edition has been stuck on older versions, and players without a PC couldn't reach the newer ones. Soul Craft aims to support every release from 1.8.x through 26.x right on your headset.");
            Para("What's inside", "Instances with their own versions and mod loaders (Fabric, Forge, NeoForge, Quilt), Sodium and Fabric API set up automatically, your own mods from a folder or link, parties with friends, and themes you can make yours.", 160);
            Para("Read the notebook", "Tap the brown notebook on the right edge of this panel for where Soul Craft comes from.", 120);
        }

        // ================================================================
        // ABOUT › NOTEBOOK
        // ================================================================
        static readonly string[][] NotebookPages =
        {
            new[] { "Soul Craft", "A VR launcher for Minecraft: Java Edition, built so players without a PC can play more versions in their headset: from 1.8.x all the way to 26.x.\n\n— the Soul Craft team" },
            new[] { "Inspired by QuestCraft", "Soul Craft is inspired by QuestCraft, which first brought Java Edition to standalone VR. We wanted to build on that idea and support many more versions.\n\nSoul Craft is a separate project and isn't made by or affiliated with the QuestCraft team." },
            new[] { "Not affiliated with Mojang", "NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT.\n\nMinecraft is a trademark of Mojang Studios. You need your own copy of Minecraft: Java Edition and a Microsoft account to play." },
            new[] { "Thanks for playing!", "This is an early preview. Things will change, break and get better.\n\nHave fun, and stay comfy in VR. ✦" },
        };

        static void BuildNotebook(RectTransform page)
        {
            Color paper = new Color(0.96f, 0.92f, 0.82f), ink = new Color(0.23f, 0.18f, 0.12f), leather = new Color(0.42f, 0.27f, 0.14f);
            var cover = UI.Node("Cover", page).Fill(30, 10, 30, 10).gameObject.AddComponent<Image>();
            cover.sprite = UI.Rounded; cover.type = Image.Type.Sliced; cover.color = leather;
            var book = UI.Node("Book", cover.transform).Fill(16, 16, 16, 16);

            Image MakePage(string name, Vector2 aMin, Vector2 aMax)
            {
                var p = UI.Node(name, book);
                p.anchorMin = aMin; p.anchorMax = aMax; p.offsetMin = Vector2.zero; p.offsetMax = Vector2.zero;
                var img = p.gameObject.AddComponent<Image>(); img.sprite = UI.Rounded; img.type = Image.Type.Sliced; img.pixelsPerUnitMultiplier = 3f; img.color = paper;
                for (int l = 0; l < 17; l++)
                {
                    var line = UI.Node("Line", p);
                    line.anchorMin = new Vector2(0, 1); line.anchorMax = new Vector2(1, 1);
                    line.offsetMin = new Vector2(20, -96 - l * 34); line.offsetMax = new Vector2(-20, -95 - l * 34);
                    var li = line.gameObject.AddComponent<Image>(); li.color = new Color(0.45f, 0.6f, 0.85f, 0.28f); li.raycastTarget = false;
                }
                return img;
            }
            var left = MakePage("Left Page", new Vector2(0, 0), new Vector2(.5f, 1));
            var right = MakePage("Right Page", new Vector2(.5f, 0), new Vector2(1, 1));
            var margin = UI.Node("Margin", left.transform); margin.anchorMin = new Vector2(0, 0); margin.anchorMax = new Vector2(0, 1);
            margin.offsetMin = new Vector2(52, 0); margin.offsetMax = new Vector2(54, 0);
            margin.gameObject.AddComponent<Image>().color = new Color(0.8f, 0.25f, 0.25f, 0.4f);
            var spine = UI.Node("Spine", book).At(new Vector2(.5f, .5f), Vector2.zero, new Vector2(28, 0));
            spine.anchorMin = new Vector2(.5f, 0); spine.anchorMax = new Vector2(.5f, 1); spine.sizeDelta = new Vector2(28, 0);
            var sp = spine.gameObject.AddComponent<Image>(); sp.sprite = UI.Glow; sp.type = Image.Type.Sliced; sp.color = new Color(0, 0, 0, 0.25f); sp.raycastTarget = false;

            Text Title(Image p) { var t = UI.Label(p.transform, "", 34, ThemeRole.Text, TextAnchor.UpperLeft, FontStyle.Bold); Object.Destroy(t.GetComponent<Themed>()); t.color = ink; t.rectTransform.Fill(70, 0, 30, 40); return t; }
            Text Body(Image p) { var t = UI.Label(p.transform, "", 22, ThemeRole.Text, TextAnchor.UpperLeft); Object.Destroy(t.GetComponent<Themed>()); t.color = ink; t.lineSpacing = 1.28f; t.rectTransform.Fill(70, 70, 34, 104); return t; }
            var lt = Title(left); var lb = Body(left);
            var rt = Title(right); var rb = Body(right);
            rt.rectTransform.offsetMin = new Vector2(44, rt.rectTransform.offsetMin.y);
            rb.rectTransform.offsetMin = new Vector2(44, rb.rectTransform.offsetMin.y);

            int spread = 0;
            UIButton prev = null, next = null;
            void Render()
            {
                lt.text = NotebookPages[spread][0]; lb.text = NotebookPages[spread][1];
                bool hasRight = spread + 1 < NotebookPages.Length;
                rt.text = hasRight ? NotebookPages[spread + 1][0] : ""; rb.text = hasRight ? NotebookPages[spread + 1][1] : "";
                prev.Interactable = spread > 0;
                next.Interactable = spread + 2 < NotebookPages.Length;
            }
            void Flip(int dir)
            {
                var pg = dir > 0 ? right.rectTransform : left.rectTransform;
                pg.pivot = new Vector2(dir > 0 ? 0 : 1, .5f);
                pg.anchoredPosition = Vector2.zero;
                Tween.To(pg, 0.42f, t =>
                {
                    // Page turns over the spine: squash to zero, swap text at the midpoint, open again
                    float k = t < .5f ? 1f - t * 2f : t * 2f - 1f;
                    pg.localScale = new Vector3(Mathf.Max(0.001f, k), 1, 1);
                    if (t >= .5f && pg.localScale.x < 0.06f) { spread += dir * 2; Render(); }
                }, Ease.InOutSine, () => { pg.localScale = Vector3.one; });
                UISound.Click();
            }
            var pager = UI.HStack(right.transform, 10, null, "Pager", TextAnchor.MiddleRight);
            pager.At(new Vector2(1, 0), new Vector2(-24, 20), new Vector2(300, 50), new Vector2(1, 0));
            prev = UI.Button(pager, "◀  Prev", () => { if (spread > 0) Flip(-1); }, BtnKind.Secondary, 18, 46);
            next = UI.Button(pager, "Next  ▶", () => { if (spread + 2 < NotebookPages.Length) Flip(1); }, BtnKind.Secondary, 18, 46);
            Render();
        }

        // ================================================================
        // ABOUT › LEGAL
        // ================================================================
        static void BuildLegal(RectTransform page)
        {
            var list = UI.ScrollList(page, 14);
            ((RectTransform)list.parent).Fill();
            UI.Section(list, "Legal", null);
            void Block(string title, string body, float h)
            {
                var c = UI.Card(list, title); c.Size(-1, h);
                var v = UI.VStack(c.transform, 6, UI.Pad(26, 20)); v.Fill();
                UI.Label(v, title, 22, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 30);
                UI.Label(v, body, 18, ThemeRole.Muted).Size(-1, h - 70);
            }
            Block("Minecraft", "NOT AN OFFICIAL MINECRAFT PRODUCT. NOT APPROVED BY OR ASSOCIATED WITH MOJANG OR MICROSOFT. Minecraft is a trademark of Mojang Studios. Game files are downloaded from Mojang's servers for accounts that own Java Edition.", 150);
            Block("QuestCraft", "Soul Craft is inspired by QuestCraft but is an independent project, not affiliated with or endorsed by the QuestCraft team.", 120);
            Block("Services", "Mod search and downloads: Modrinth API. Loader installs: Fabric and Quilt meta services. Skins: Mojang's public profile service.", 130);
            Block("Your data", "Settings, instances and your friends list are stored only on this headset. Sign-in tokens never leave the device except to Microsoft, Xbox Live and Minecraft services.", 140);
        }
    }
}
