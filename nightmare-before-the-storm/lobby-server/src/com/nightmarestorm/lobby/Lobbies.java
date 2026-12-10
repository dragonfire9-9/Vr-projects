package com.nightmarestorm.lobby;

import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * All lobby state, held in memory. Every public method is synchronized: the service is small and
 * contention is negligible next to network time. Nothing here simulates the game; a lobby is a
 * name, a code, a roster and a relay port.
 */
public final class Lobbies {
    public enum Visibility { PUBLIC, PRIVATE }
    public enum Role { HOST, COHOST, MEMBER }
    public enum MemberState { JOINING, CONNECTED, AWAY }
    public enum LobbyState { OPEN, HOST_LOST, CLOSED }

    public static final long SESSION_IDLE_MS = 10 * 60_000;
    public static final long HOST_BEAT_MS = 20_000;       // host silent this long → HOST_LOST
    public static final long HOST_GRACE_MS = 90_000;      // HOST_LOST this long → CLOSED
    public static final long MEMBER_AWAY_MS = 30_000;
    public static final long INVITE_TTL_MS = 15 * 60_000;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_]{3,16}");
    private static final char[] CODE_CHARS = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();

    public static final class Session { public final String token, name; long lastSeen; Session(String t, String n) { token = t; name = n; } }
    public static final class Member { public final String name; Role role; MemberState state = MemberState.JOINING; long lastSeen; Member(String n, Role r) { name = n; role = r; } }
    public static final class Invite { public final String id, code, from, to; final long created; Invite(String i, String c, String f, String t, long now) { id = i; code = c; from = f; to = t; created = now; } }

    public static final class Lobby {
        public final String code, hostKey;
        String name, hostName, chapter = "";
        Visibility visibility;
        boolean inviteOnly, locked;
        int maxPlayers;
        public int relayPort;
        final long created;
        long lastHostBeat, stateSince;
        LobbyState state = LobbyState.OPEN;
        final Map<String, Member> members = new LinkedHashMap<>();
        final Set<String> banned = new HashSet<>(), invited = new HashSet<>();
        Lobby(String code, String hostKey, long now) { this.code = code; this.hostKey = hostKey; created = now; lastHostBeat = now; stateSince = now; }
        public LobbyState state() { return state; }
    }

    public static final class Failure extends RuntimeException { public final int status; Failure(int s, String m) { super(m); status = s; } }

    private final SecureRandom rnd = new SecureRandom();
    private final Map<String, Session> sessions = new HashMap<>();
    private final Map<String, Lobby> lobbies = new LinkedHashMap<>();
    private final List<Invite> invites = new ArrayList<>();
    private final Clock clock;
    private final PortPool ports;

    public interface Clock { long now(); }
    public interface PortPool { int allocate(Lobby l); void release(Lobby l); }

    public Lobbies(Clock clock, PortPool ports) { this.clock = clock; this.ports = ports; }

    // ------------------------------------------------------------------ sessions

    /** A session is just a display name and an unguessable token; nothing else about the player is stored. */
    public synchronized Session openSession(String name) {
        if (name == null || !NAME.matcher(name).matches()) throw new Failure(400, "Names are 3-16 letters, digits or _");
        Session s = new Session(token(24), name);
        s.lastSeen = clock.now();
        sessions.put(s.token, s);
        return s;
    }

    public synchronized Session session(String token) {
        Session s = token == null ? null : sessions.get(token);
        if (s == null) throw new Failure(401, "Unknown or expired session");
        s.lastSeen = clock.now();
        return s;
    }

    // ------------------------------------------------------------------ lobbies

    public synchronized Lobby create(String token, String name, Visibility vis, boolean inviteOnly, int max, String chapter) {
        Session s = session(token);
        for (Lobby l : lobbies.values()) if (l.state != LobbyState.CLOSED && l.hostName.equals(s.name)) close(l);
        String code;
        do { code = code(); } while (lobbies.containsKey(code));
        Lobby l = new Lobby(code, token(24), clock.now());
        l.name = clean(name, 32, s.name + "'s lobby");
        l.hostName = s.name;
        l.visibility = vis;
        l.inviteOnly = inviteOnly;
        l.maxPlayers = Math.max(2, Math.min(16, max));
        l.chapter = clean(chapter, 24, "");
        Member host = new Member(s.name, Role.HOST);
        host.state = MemberState.CONNECTED;
        host.lastSeen = clock.now();
        l.members.put(s.name, host);
        l.relayPort = ports.allocate(l);
        if (l.relayPort <= 0) throw new Failure(503, "No relay ports free; try again shortly");
        lobbies.put(code, l);
        return l;
    }

    public synchronized Lobby lobby(String code) {
        Lobby l = code == null ? null : lobbies.get(code.toUpperCase());
        if (l == null || l.state == LobbyState.CLOSED) throw new Failure(404, "No such lobby");
        return l;
    }

    public synchronized List<Lobby> publicLobbies() {
        List<Lobby> out = new ArrayList<>();
        for (Lobby l : lobbies.values())
            if (l.state == LobbyState.OPEN && l.visibility == Visibility.PUBLIC && !l.locked) out.add(l);
        return out;
    }

    /** Joining reserves a place on the roster; the player then connects through the relay. */
    public synchronized Lobby join(String token, String code) {
        Session s = session(token);
        Lobby l = lobby(code);
        if (l.banned.contains(s.name)) throw new Failure(403, "You were removed from this lobby");
        Member existing = l.members.get(s.name);
        if (existing == null) {
            if (l.state == LobbyState.HOST_LOST) throw new Failure(409, "The host has lost connection; try again shortly");
            if (l.locked) throw new Failure(403, "This lobby is locked");
            if (l.inviteOnly && !l.invited.contains(s.name)) throw new Failure(403, "This lobby is invitation-only");
            if (l.members.size() >= l.maxPlayers) throw new Failure(409, "This lobby is full");
            existing = new Member(s.name, Role.MEMBER);
            l.members.put(s.name, existing);
        }
        existing.state = MemberState.JOINING;
        existing.lastSeen = clock.now();
        return l;
    }

    public synchronized void leave(String token, String code) {
        Session s = session(token);
        Lobby l = lobby(code);
        if (l.hostName.equals(s.name)) { close(l); return; }
        l.members.remove(s.name);
    }

    /** Members report they are still in the game; the host additionally reports who its server actually has online. */
    public synchronized Lobby heartbeat(String token, String code, List<String> online, String chapter, String hostKey) {
        Session s = session(token);
        Lobby l = lobby(code);
        long now = clock.now();
        Member me = l.members.get(s.name);
        if (me == null) throw new Failure(403, "Not in this lobby");
        me.lastSeen = now;
        if (me.role == Role.HOST) {
            if (hostKey == null || !hostKey.equals(l.hostKey)) throw new Failure(403, "Host key mismatch");
            l.lastHostBeat = now;
            if (l.state == LobbyState.HOST_LOST) { l.state = LobbyState.OPEN; l.stateSince = now; }
            if (chapter != null) l.chapter = clean(chapter, 24, l.chapter);
            if (online != null) {
                Set<String> on = new HashSet<>(online);
                for (Member m : l.members.values()) {
                    if (m.role == Role.HOST) continue;
                    if (on.contains(m.name)) { m.state = MemberState.CONNECTED; m.lastSeen = now; }
                    else if (m.state == MemberState.CONNECTED) m.state = MemberState.AWAY;
                }
            }
        }
        return l;
    }

    public synchronized Lobby settings(String token, String code, Visibility vis, Boolean inviteOnly, Boolean locked, Integer max, String name) {
        Lobby l = lobby(code);
        require(l, session(token), true);
        if (vis != null) l.visibility = vis;
        if (inviteOnly != null) l.inviteOnly = inviteOnly;
        if (locked != null) l.locked = locked;
        if (max != null) l.maxPlayers = Math.max(Math.max(2, l.members.size()), Math.min(16, max));
        if (name != null) l.name = clean(name, 32, l.name);
        return l;
    }

    public synchronized Lobby kick(String token, String code, String who) {
        Lobby l = lobby(code);
        Session s = session(token);
        Member actor = require(l, s, false);
        Member target = l.members.get(who);
        if (target == null) throw new Failure(404, "No such member");
        if (target.role == Role.HOST || (target.role == Role.COHOST && actor.role != Role.HOST)) throw new Failure(403, "You can't remove them");
        l.members.remove(who);
        l.banned.add(who);
        l.invited.remove(who);
        return l;
    }

    public synchronized Lobby role(String token, String code, String who, Role role) {
        Lobby l = lobby(code);
        require(l, session(token), true);
        Member target = l.members.get(who);
        if (target == null || target.role == Role.HOST || role == Role.HOST) throw new Failure(400, "Can't change that role");
        target.role = role;
        return l;
    }

    public synchronized Invite invite(String token, String code, String to) {
        Lobby l = lobby(code);
        Session s = session(token);
        require(l, s, false);
        if (to == null || !NAME.matcher(to).matches()) throw new Failure(400, "Bad player name");
        l.invited.add(to);
        l.banned.remove(to);
        Invite inv = new Invite(token(8), l.code, s.name, to, clock.now());
        invites.removeIf(i -> i.code.equals(l.code) && i.to.equals(to));
        invites.add(inv);
        return inv;
    }

    public synchronized List<Invite> invitesFor(String token) {
        Session s = session(token);
        List<Invite> out = new ArrayList<>();
        for (Invite i : invites) {
            Lobby l = lobbies.get(i.code);
            if (i.to.equals(s.name) && l != null && l.state != LobbyState.CLOSED) out.add(i);
        }
        return out;
    }

    public synchronized void dismissInvite(String token, String id) {
        Session s = session(token);
        invites.removeIf(i -> i.id.equals(id) && i.to.equals(s.name));
    }

    public synchronized void closeByHost(String token, String code) {
        Lobby l = lobby(code);
        require(l, session(token), true);
        close(l);
    }

    /** Validates the relay control handshake. */
    public synchronized Lobby lobbyForHostKey(String code, String hostKey) {
        Lobby l = lobbies.get(code);
        return l != null && l.state != LobbyState.CLOSED && l.hostKey.equals(hostKey) ? l : null;
    }

    // ------------------------------------------------------------------ housekeeping

    /** Expire idle sessions, mark silent hosts as lost, close lobbies past their grace period. */
    public synchronized void sweep() {
        long now = clock.now();
        sessions.values().removeIf(s -> now - s.lastSeen > SESSION_IDLE_MS);
        for (Lobby l : List.copyOf(lobbies.values())) {
            if (l.state == LobbyState.OPEN && now - l.lastHostBeat > HOST_BEAT_MS) { l.state = LobbyState.HOST_LOST; l.stateSince = now; }
            if (l.state == LobbyState.HOST_LOST && now - l.stateSince > HOST_GRACE_MS) close(l);
            for (Member m : l.members.values())
                if (m.role != Role.HOST && m.state != MemberState.AWAY && now - m.lastSeen > MEMBER_AWAY_MS) m.state = MemberState.AWAY;
            if (l.state == LobbyState.CLOSED) lobbies.remove(l.code);
        }
        invites.removeIf(i -> now - i.created > INVITE_TTL_MS || !lobbies.containsKey(i.code));
    }

    public synchronized int lobbyCount() { return lobbies.size(); }

    private void close(Lobby l) {
        if (l.state == LobbyState.CLOSED) return;
        l.state = LobbyState.CLOSED;
        ports.release(l);
        lobbies.remove(l.code);
    }

    private Member require(Lobby l, Session s, boolean hostOnly) {
        Member m = l.members.get(s.name);
        if (m == null || (hostOnly ? m.role != Role.HOST : m.role == Role.MEMBER)) throw new Failure(403, "Only the host can do that");
        return m;
    }

    // ------------------------------------------------------------------ views

    public synchronized Map<String, Object> view(Lobby l, boolean full) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("code", l.code);
        m.put("name", l.name);
        m.put("host", l.hostName);
        m.put("visibility", l.visibility.name());
        m.put("inviteOnly", l.inviteOnly);
        m.put("locked", l.locked);
        m.put("maxPlayers", l.maxPlayers);
        m.put("players", l.members.size());
        m.put("chapter", l.chapter);
        m.put("state", l.state.name());
        if (full) {
            List<Object> ms = new ArrayList<>();
            for (Member mem : l.members.values()) {
                Map<String, Object> e = new LinkedHashMap<>();
                e.put("name", mem.name);
                e.put("role", mem.role.name());
                e.put("state", mem.state.name());
                ms.add(e);
            }
            m.put("members", ms);
            m.put("relayPort", l.relayPort);
        }
        return m;
    }

    public synchronized boolean isAllowed(String code, String player) {
        Lobby l = lobbies.get(code);
        return l != null && l.members.containsKey(player) && !l.banned.contains(player);
    }

    private static String clean(String s, int max, String def) {
        if (s == null) return def;
        s = s.replaceAll("[\\p{Cntrl}§]", "").strip();
        if (s.isEmpty()) return def;
        return s.length() > max ? s.substring(0, max) : s;
    }

    private String code() {
        char[] c = new char[6];
        for (int i = 0; i < c.length; i++) c[i] = CODE_CHARS[rnd.nextInt(CODE_CHARS.length)];
        return new String(c);
    }

    private String token(int bytes) {
        byte[] b = new byte[bytes];
        rnd.nextBytes(b);
        return java.util.HexFormat.of().formatHex(b);
    }
}
