using System;
using UnityEngine;
using UnityEngine.UI;

namespace SoulCraft
{
    public static partial class Pages
    {
        static IPartyService PartySvc => Party.Service;

        // ================================================================
        // PARTY › PARTY
        // ================================================================
        static RectTransform partySlots, partyActions;
        static Text partyStatus;

        static void BuildParty(RectTransform page)
        {
            var col = UI.VStack(page, 16); col.Fill();
            UI.Section(col, "Party", "Play together. Friends who join appear next to your character.");
            partyStatus = UI.Label(col, "", 18, ThemeRole.Muted);
            partyStatus.Size(-1, 26);
            partySlots = UI.HStack(col, 14, null, "Slots");
            partySlots.Size(-1, 250);
            partySlots.GetComponent<HorizontalLayoutGroup>().childForceExpandWidth = true;
            partySlots.GetComponent<HorizontalLayoutGroup>().childForceExpandHeight = true;
            partyActions = UI.HStack(col, 12, null, "Actions");
            partyActions.Size(-1, 60);
            var note = UI.Card(col, "Note");
            note.Size(-1, 92);
            var nt = UI.Label(note.transform, "<b>Preview:</b> invites are simulated on this headset for now. Real online parties arrive once the Soul Craft party server is live.", 17, ThemeRole.Muted);
            nt.rectTransform.Fill(24, 12, 24, 12);
            PartySvc.Changed += () => LauncherUI.Instance.RefreshCurrent();
        }

        static void RefreshParty()
        {
            if (partySlots == null) return;
            UI.Clear(partySlots);
            UI.Clear(partyActions);

            if (!AccountService.SignedIn)
            {
                partyStatus.text = "Sign in to start a party.";
                UI.Button(partyActions, "Sign in", SignInFlow.Start, BtnKind.Primary);
                for (int i = 0; i < PartySvc.MaxSize; i++) Slot(null, i == 0 ? "You" : "Empty", false);
                return;
            }

            partyStatus.text = PartySvc.InParty ? $"{PartySvc.Members.Count}/{PartySvc.MaxSize} in party" : "You're not in a party yet.";
            var pendingNames = new System.Collections.Generic.List<string>();
            if (PartySvc is LocalPartyService lp)
                foreach (var f in Save.Data.friends) if (lp.IsPending(f.name)) pendingNames.Add(f.name);
            for (int i = 0; i < PartySvc.MaxSize; i++)
            {
                int p = i - PartySvc.Members.Count;
                if (p < 0)
                {
                    var m = PartySvc.Members[i];
                    Slot(m, m.isLocal ? m.name + " (you)" : m.name, true);
                }
                else if (p < pendingNames.Count) Slot(null, pendingNames[p] + "\nwaiting…", false, pending: true);
                else Slot(null, PartySvc.InParty ? "Invite a friend" : "Empty", false, invite: PartySvc.InParty);
            }

            if (!PartySvc.InParty) UI.Button(partyActions, "Start party", PartySvc.StartParty, BtnKind.Primary);
            else
            {
                UI.Button(partyActions, "Invite friends", () => LauncherUI.Instance.ShowSub(1), BtnKind.Primary);
                UI.Button(partyActions, "Leave party", () => Dialog.Show("Leave party?", null, ("Stay", BtnKind.Ghost, null), ("Leave", BtnKind.Danger, PartySvc.Leave)), BtnKind.Danger);
            }
        }

        static void Slot(PartyMember m, string label, bool filled, bool invite = false, bool pending = false)
        {
            var card = UI.Card(partySlots, "Slot");
            var rt = card.rectTransform;
            var face = UI.Panel(rt, filled ? ThemeRole.Accent : ThemeRole.Line, filled ? 0.9f : 0.5f, 0.6f, "Face").rectTransform;
            face.At(new Vector2(.5f, 1), new Vector2(0, -30), new Vector2(96, 96), new Vector2(.5f, 1));
            var initial = UI.Label(face, filled ? m.name.Substring(0, 1).ToUpperInvariant() : pending ? "…" : "+", 46, filled ? ThemeRole.OnAccent : ThemeRole.Muted, TextAnchor.MiddleCenter, FontStyle.Bold);
            initial.rectTransform.Fill();
            var name = UI.Label(rt, label, 20, filled ? ThemeRole.Text : ThemeRole.Muted, TextAnchor.UpperCenter, filled ? FontStyle.Bold : FontStyle.Normal);
            name.rectTransform.Fill(10, 60, 10, 140);
            if (filled && m.isLeader) { var crown = UI.Pill(rt, "Leader", ThemeRole.Warning); crown.rectTransform.At(new Vector2(.5f, 0), new Vector2(0, 18), new Vector2(100, 30), new Vector2(.5f, 0)); }
            if (filled && !m.isLocal && PartySvc.Members.Count > 0 && PartySvc.Members[0].isLocal)
            {
                var kick = UI.Button(rt, "Kick", () => PartySvc.Kick(m), BtnKind.Ghost, 16, 36);
                ((RectTransform)kick.transform).At(new Vector2(.5f, 0), new Vector2(0, 14), new Vector2(90, 36), new Vector2(.5f, 0));
            }
            if (invite)
            {
                var b = card.gameObject.AddComponent<UIButton>();
                var ol = rt.Find("Outline").GetComponent<Image>();
                b.Init(card, ol, name, BtnKind.Ghost, () => LauncherUI.Instance.ShowSub(1));
            }
            if (pending) { card.gameObject.AddComponent<PendingPulse>().Init(face.GetComponent<Image>()); UI.Isolate(face.gameObject, false); }
        }

        // ================================================================
        // PARTY › FRIENDS
        // ================================================================
        static RectTransform friendList;
        static string friendName = "";

        static void BuildFriends(RectTransform page)
        {
            var col = UI.VStack(page, 14); col.Fill();
            UI.Section(col, "Friends", "Add friends by their Java Edition username.");
            var bar = UI.HStack(col, 12, null, "Add");
            bar.Size(-1, 58);
            UITextBox box = null;
            box = UI.TextBox(bar, "Username", friendName, v => friendName = v, -1);
            UIButton add = null;
            add = UI.Button(bar, "Add friend", async () =>
            {
                string n = (friendName ?? "").Trim();
                if (n.Length < 3 || n.Length > 16) { Toast.Show("Usernames are 3–16 characters", ThemeRole.Warning); return; }
                if (Save.Data.friends.Exists(f => string.Equals(f.name, n, StringComparison.OrdinalIgnoreCase))) { Toast.Show($"{n} is already your friend"); return; }
                add.Interactable = false;
                string uuid = null;
                bool checkedOnline = true;
                try { uuid = await SkinService.LookupUuid(n); }
                catch { checkedOnline = false; }
                add.Interactable = true;
                if (checkedOnline && uuid == null && Application.internetReachability != NetworkReachability.NotReachable)
                {
                    Toast.Show($"No Java Edition player called {n}", ThemeRole.Danger);
                    return;
                }
                Save.Data.friends.Add(new Friend { name = n, uuid = uuid, addedUnix = DateTimeOffset.UtcNow.ToUnixTimeSeconds() });
                Save.Write();
                friendName = "";
                box.Set("");
                Toast.Show($"Added {n}", ThemeRole.Success);
                RefreshFriends();
            }, BtnKind.Primary);
            friendList = UI.ScrollList(col, 10);
            friendList.parent.GetComponent<RectTransform>().Size(-1, -1, -1, 1);
        }

        static void RefreshFriends()
        {
            if (friendList == null) return;
            UI.Clear(friendList);
            var friends = Save.Data.friends;
            if (friends.Count == 0)
            {
                UI.Label(friendList, "No friends added yet. Type a username above to add someone.", 19, ThemeRole.Muted).Size(-1, 50);
                return;
            }
            foreach (var fr in friends.ToArray())
            {
                var f = fr;
                bool inParty = false;
                foreach (var m in PartySvc.Members) if (m.name == f.name) inParty = true;
                bool pending = PartySvc is LocalPartyService lp && lp.IsPending(f.name);
                var row = UI.Row(friendList, f.name, inParty ? "In your party" : pending ? "Invite sent…" : f.uuid != null ? "Java Edition player" : "Not verified (added offline)", 80);
                var inv = UI.Button(row, inParty ? "In party" : pending ? "Invited" : "Invite", () =>
                {
                    if (!AccountService.SignedIn) { SignInFlow.Start(); return; }
                    PartySvc.Invite(f);
                    RefreshFriends();
                }, BtnKind.Primary, 18, 48);
                inv.Interactable = !inParty && !pending;
                UI.Button(row, "Remove", () => { Save.Data.friends.Remove(f); Save.Write(); RefreshFriends(); }, BtnKind.Ghost, 17, 48);
            }
        }

        // ================================================================
        // PARTY › INVITES
        // ================================================================
        static RectTransform inviteList;

        static void BuildInvites(RectTransform page)
        {
            var col = UI.VStack(page, 14); col.Fill();
            UI.Section(col, "Invites", "Party invites from your friends show up here.");
            var bar = UI.HStack(col, 12, null, "Demo"); bar.Size(-1, 58);
            UI.Button(bar, "Simulate an invite (demo)", () =>
            {
                var fs = Save.Data.friends;
                string from = fs.Count > 0 ? fs[UnityEngine.Random.Range(0, fs.Count)].name : "Notch_Fan_42";
                (PartySvc as LocalPartyService)?.SimulateIncomingInvite(from);
            }, BtnKind.Ghost);
            inviteList = UI.ScrollList(col, 10);
            inviteList.parent.GetComponent<RectTransform>().Size(-1, -1, -1, 1);
        }

        static void RefreshInvites()
        {
            if (inviteList == null) return;
            UI.Clear(inviteList);
            if (PartySvc.Invites.Count == 0) { UI.Label(inviteList, "No invites right now.", 19, ThemeRole.Muted).Size(-1, 44); return; }
            foreach (var i in PartySvc.Invites)
            {
                var inv = i;
                var row = UI.Row(inviteList, inv.from + " invited you", "Join their party", 80);
                UI.Button(row, "Accept", () =>
                {
                    if (!AccountService.SignedIn) { SignInFlow.Start(); return; }
                    PartySvc.Accept(inv);
                    LauncherUI.Instance.ShowSub(0);
                }, BtnKind.Primary, 18, 48);
                UI.Button(row, "Decline", () => PartySvc.Decline(inv), BtnKind.Ghost, 17, 48);
            }
        }

        // ================================================================
        // SHOP (coming soon)
        // ================================================================
        static void BuildShop(RectTransform page)
        {
            var hero = UI.Card(page, "Coming Soon", 1.4f);
            hero.rectTransform.Fill(0, 330, 0, 0);
            var glow = UI.Node("Glow", hero.rectTransform).Fill(80, -60, 80, -60).gameObject.AddComponent<Image>();
            glow.sprite = UI.Glow; glow.type = Image.Type.Sliced; glow.raycastTarget = false; Themed.Add(glow, ThemeRole.Accent, 0.16f);
            var big = UI.Label(hero.rectTransform, "COMING SOON", 76, ThemeRole.Text, TextAnchor.MiddleCenter, FontStyle.Bold);
            big.rectTransform.Fill(0, 60, 0, 0);
            var sub = UI.Label(hero.rectTransform, "The Soul Craft Shop is being forged. Capes, themes and emotes are on the way.", 21, ThemeRole.Muted, TextAnchor.MiddleCenter);
            sub.rectTransform.Fill(60, 30, 60, 170);
            hero.gameObject.AddComponent<Shimmer>().Init(big);
            UI.Isolate(big.gameObject, false);

            var row = UI.HStack(page, 16, null, "Teasers");
            row.anchorMin = Vector2.zero; row.anchorMax = new Vector2(1, 0); row.pivot = new Vector2(.5f, 0);
            row.offsetMin = Vector2.zero; row.offsetMax = new Vector2(0, 310);
            var hl = row.GetComponent<HorizontalLayoutGroup>(); hl.childForceExpandWidth = true; hl.childForceExpandHeight = true;
            foreach (var (title, desc) in new[] { ("Capes", "Soul-fire capes for your avatar"), ("Themes", "Hand-made launcher themes"), ("Emotes", "Wave, bow and taunt in parties") })
            {
                var c = UI.Card(row, title);
                var v = UI.VStack(c.transform, 8, UI.Pad(24, 24)); v.Fill();
                var lockPill = UI.Pill(v, "LOCKED", ThemeRole.Muted);
                UI.Label(v, title, 30, ThemeRole.Text, TextAnchor.MiddleLeft, FontStyle.Bold).Size(-1, 44);
                UI.Label(v, desc, 19, ThemeRole.Muted).Size(-1, 60);
            }
        }
    }

    public class Shimmer : MonoBehaviour
    {
        Text t;
        public void Init(Text text) { t = text; }
        void Update()
        {
            float k = 0.5f + 0.5f * Mathf.Sin(Time.unscaledTime * 1.6f);
            t.color = Color.Lerp(ThemeManager.Get(ThemeRole.Text), ThemeManager.Get(ThemeRole.Accent), k * 0.7f);
        }
    }

    public class PendingPulse : MonoBehaviour
    {
        Image img;
        public void Init(Image i) { img = i; Destroy(i.GetComponent<Themed>()); }
        void Update() { img.color = ThemeManager.Get(ThemeRole.Accent).WithA(0.25f + 0.25f * Mathf.Sin(Time.unscaledTime * 4f)); }
    }
}
