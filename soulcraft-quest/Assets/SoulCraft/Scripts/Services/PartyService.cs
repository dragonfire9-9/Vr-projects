using System;
using System.Collections.Generic;
using UnityEngine;

namespace SoulCraft
{
    public class PartyMember
    {
        public string name;
        public bool isLocal;
        public bool isLeader;
    }

    public class PartyInvite
    {
        public string from;
        public float receivedAt;
    }

    /// <summary>
    /// Party backend contract. Online play needs a server (e.g. Unity Gaming Services
    /// Lobby + Friends, or your own). <see cref="LocalPartyService"/> simulates one so the
    /// whole flow (invite → friend accepts → they load in next to you) can be built and tested now.
    /// </summary>
    public interface IPartyService
    {
        bool InParty { get; }
        IReadOnlyList<PartyMember> Members { get; }
        IReadOnlyList<PartyInvite> Invites { get; }
        int MaxSize { get; }
        bool IsOnline { get; }

        event Action Changed;
        event Action<PartyMember> MemberJoined;
        event Action<PartyMember> MemberLeft;
        event Action<string> Notice;

        void StartParty();
        void Invite(Friend friend);
        void Kick(PartyMember m);
        void Leave();
        void Accept(PartyInvite invite);
        void Decline(PartyInvite invite);
        void Tick(float dt);
    }

    public class LocalPartyService : IPartyService
    {
        readonly List<PartyMember> members = new List<PartyMember>();
        readonly List<PartyInvite> invites = new List<PartyInvite>();
        readonly List<(string name, float at)> pending = new List<(string, float)>();
        float clock;

        public bool InParty => members.Count > 0;
        public IReadOnlyList<PartyMember> Members => members;
        public IReadOnlyList<PartyInvite> Invites => invites;
        public int MaxSize => 4;
        public bool IsOnline => false;

        public event Action Changed;
        public event Action<PartyMember> MemberJoined;
        public event Action<PartyMember> MemberLeft;
        public event Action<string> Notice;

        string LocalName => AccountService.Profile?.name ?? "You";

        public void StartParty()
        {
            if (InParty) return;
            members.Add(new PartyMember { name = LocalName, isLocal = true, isLeader = true });
            Notice?.Invoke("Party started");
            Changed?.Invoke();
        }

        public void Invite(Friend friend)
        {
            if (!InParty) StartParty();
            if (members.Count + pending.Count >= MaxSize) { Notice?.Invoke("Your party is full"); return; }
            if (members.Exists(m => m.name == friend.name) || pending.Exists(p => p.name == friend.name)) return;
            pending.Add((friend.name, clock + UnityEngine.Random.Range(1.5f, 3.5f)));
            Notice?.Invoke($"Invite sent to {friend.name}");
            Changed?.Invoke();
        }

        public bool IsPending(string name) => pending.Exists(p => p.name == name);

        public void Kick(PartyMember m)
        {
            if (m.isLocal) return;
            members.Remove(m);
            MemberLeft?.Invoke(m);
            Changed?.Invoke();
        }

        public void Leave()
        {
            foreach (var m in members.ToArray()) if (!m.isLocal) MemberLeft?.Invoke(m);
            members.Clear();
            pending.Clear();
            Notice?.Invoke("You left the party");
            Changed?.Invoke();
        }

        public void Accept(PartyInvite invite)
        {
            invites.Remove(invite);
            if (InParty) Leave();
            members.Add(new PartyMember { name = invite.from, isLeader = true });
            var me = new PartyMember { name = LocalName, isLocal = true };
            members.Add(me);
            MemberJoined?.Invoke(members[0]);
            Changed?.Invoke();
        }

        public void Decline(PartyInvite invite) { invites.Remove(invite); Changed?.Invoke(); }

        /// <summary>Demo helper: pretend a friend invited you.</summary>
        public void SimulateIncomingInvite(string from)
        {
            invites.Add(new PartyInvite { from = from, receivedAt = clock });
            Notice?.Invoke($"{from} invited you to a party");
            Changed?.Invoke();
        }

        public void Tick(float dt)
        {
            clock += dt;
            for (int i = pending.Count - 1; i >= 0; i--)
            {
                if (clock < pending[i].at) continue;
                var name = pending[i].name;
                pending.RemoveAt(i);
                if (!InParty || members.Count >= MaxSize) continue;
                var m = new PartyMember { name = name };
                members.Add(m);
                Notice?.Invoke($"{name} joined the party");
                MemberJoined?.Invoke(m);
                Changed?.Invoke();
            }
        }
    }

    public static class Party
    {
        public static IPartyService Service = new LocalPartyService();
    }
}
