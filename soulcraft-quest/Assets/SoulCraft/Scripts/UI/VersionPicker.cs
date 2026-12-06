using System;
using System.Collections.Generic;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    /// <summary>Grouped version list (26.x, 1.21.x … 1.8.x, Snapshots) in a dialog.</summary>
    public static class VersionPicker
    {
        public static void Open(string current, Action<string> picked)
        {
            bool snaps = Save.Data.settings.showSnapshots;
            RectTransform list = null;
            Dialog.Handle h = null;

            void Fill()
            {
                UI.Clear(list);
                string group = null;
                RectTransform row = null;
                int inRow = 0;
                foreach (var v in VersionService.Visible(snaps))
                {
                    if (v.Group != group)
                    {
                        group = v.Group;
                        UI.Label(list, group, 18, ThemeRole.Accent, TextAnchor.LowerLeft, FontStyle.Bold).Size(-1, 34);
                        row = null;
                    }
                    if (row == null || inRow == 5)
                    {
                        row = UI.HStack(list, 8, null, "Row");
                        row.Size(-1, 52);
                        inRow = 0;
                    }
                    string id = v.id;
                    var b = UI.Button(row, id, () => { picked(id); h.Close(); }, BtnKind.Secondary, 19, 52);
                    b.Size(118, 52);
                    b.Selected = id == current;
                    inRow++;
                }
            }

            h = Dialog.Custom("Choose a version", VersionService.IsLive ? "Live list from Mojang" : "Offline list (connect to Wi-Fi for the latest versions)", body =>
            {
                var top = UI.HStack(body, 12, null, "Options");
                top.Size(-1, 46);
                UI.Label(top, "Show snapshots", 19).Size(200, 46);
                UI.Switch(top, snaps, on => { snaps = on; Save.Data.settings.showSnapshots = on; Save.Write(); Fill(); });
                var holder = UI.Node("List Holder", body);
                holder.Size(-1, 470);
                list = UI.ScrollList(holder, 6);
                ((RectTransform)list.parent).Fill();
                Fill();
            }, ("Close", BtnKind.Ghost, null));
            h.card.sizeDelta = new Vector2(720, h.card.sizeDelta.y);
        }
    }
}
