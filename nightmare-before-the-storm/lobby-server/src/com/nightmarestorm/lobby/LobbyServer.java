package com.nightmarestorm.lobby;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

/**
 * The central lobby service for The Nightmare Before the Storm.
 *
 * <pre>
 * java -jar nightmare-lobby.jar [--bind 0.0.0.0] [--http 25580] [--control 25581]
 *                               [--ports 25600-25699] [--public-host lobby.example.com]
 * </pre>
 *
 * HTTP API (JSON bodies; the session token goes in the {@code X-Session} header):
 * <pre>
 * POST /v1/session                    {name}                       → {token,name}
 * GET  /v1/lobbies                                                 → {lobbies:[…]}       public, open, unlocked
 * POST /v1/lobbies                    {name,visibility,inviteOnly,maxPlayers,chapter} → {lobby,hostKey,relayHost,relayPort,controlPort}
 * GET  /v1/lobbies/{code}                                          → {lobby}             full roster
 * POST /v1/lobbies/{code}/join                                     → {lobby,relayHost,relayPort}
 * POST /v1/lobbies/{code}/leave
 * POST /v1/lobbies/{code}/heartbeat   {online?,chapter?,hostKey?}  → {lobby,hostLinked}
 * POST /v1/lobbies/{code}/settings    {visibility?,inviteOnly?,locked?,maxPlayers?,name?}
 * POST /v1/lobbies/{code}/kick        {name}
 * POST /v1/lobbies/{code}/role        {name,role}
 * POST /v1/lobbies/{code}/invite      {name}
 * POST /v1/lobbies/{code}/close
 * GET  /v1/invites                                                 → {invites:[…]}
 * POST /v1/invites/{id}/dismiss
 * GET  /v1/health
 * </pre>
 */
public final class LobbyServer {
    private static final Logger LOG = Logger.getLogger("lobby");
    private final Lobbies lobbies;
    private final Relay relay;
    private final HttpServer http;
    private final String publicHost;
    private final int controlPort;

    public LobbyServer(String bind, int httpPort, int controlPort, int portFrom, int portTo, String publicHost) throws IOException {
        this.relay = new Relay(bind, controlPort, portFrom, portTo);
        this.lobbies = new Lobbies(System::currentTimeMillis, relay);
        relay.attach(lobbies);
        this.publicHost = publicHost;
        this.controlPort = controlPort;
        http = HttpServer.create(new InetSocketAddress(bind, httpPort), 64);
        http.setExecutor(Executors.newVirtualThreadPerTaskExecutor());
        http.createContext("/v1/", this::handle);
    }

    public void start() throws IOException {
        relay.start();
        http.start();
        Executors.newSingleThreadScheduledExecutor().scheduleAtFixedRate(lobbies::sweep, 5, 5, TimeUnit.SECONDS);
        LOG.info("Lobby service on http " + http.getAddress() + ", relay control " + controlPort);
    }

    public void stop() throws IOException { http.stop(0); relay.stop(); }

    public Lobbies lobbies() { return lobbies; }

    private void handle(HttpExchange ex) throws IOException {
        int status = 200;
        Object body;
        try {
            body = route(ex);
        } catch (Lobbies.Failure f) {
            status = f.status;
            body = Map.of("error", f.getMessage());
        } catch (IllegalArgumentException | ClassCastException | IndexOutOfBoundsException bad) {
            status = 400;
            body = Map.of("error", "Bad request");
        } catch (RuntimeException e) {
            LOG.warning("internal error: " + e);
            status = 500;
            body = Map.of("error", "Internal error");
        }
        byte[] out = Json.write(body).getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=utf-8");
        ex.sendResponseHeaders(status, out.length);
        ex.getResponseBody().write(out);
        ex.close();
    }

    private Object route(HttpExchange ex) throws IOException {
        String method = ex.getRequestMethod();
        String[] p = ex.getRequestURI().getPath().replaceAll("/+$", "").split("/");   // "", "v1", …
        byte[] raw = ex.getRequestBody().readNBytes(16 * 1024);
        Map<String, Object> in = Json.object(new String(raw, StandardCharsets.UTF_8));
        String token = ex.getRequestHeaders().getFirst("X-Session");
        String seg = p.length > 2 ? p[2] : "";

        if (seg.equals("health")) return Map.of("ok", true, "lobbies", lobbies.lobbyCount());
        if (seg.equals("session") && method.equals("POST")) {
            Lobbies.Session s = lobbies.openSession(Json.str(in, "name", null));
            return Map.of("token", s.token, "name", s.name);
        }
        if (seg.equals("invites")) {
            if (p.length == 5 && p[4].equals("dismiss")) { lobbies.dismissInvite(token, p[3]); return Map.of("ok", true); }
            List<Object> list = new ArrayList<>();
            for (Lobbies.Invite i : lobbies.invitesFor(token)) {
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("id", i.id); m.put("code", i.code); m.put("from", i.from);
                m.put("lobby", lobbies.view(lobbies.lobby(i.code), false));
                list.add(m);
            }
            return Map.of("invites", list);
        }
        if (!seg.equals("lobbies")) throw new Lobbies.Failure(404, "Not found");

        if (p.length == 3) {
            if (method.equals("GET")) {
                List<Object> list = new ArrayList<>();
                for (Lobbies.Lobby l : lobbies.publicLobbies()) list.add(lobbies.view(l, false));
                return Map.of("lobbies", list);
            }
            Lobbies.Lobby l = lobbies.create(token, Json.str(in, "name", null),
                    Lobbies.Visibility.valueOf(Json.str(in, "visibility", "PUBLIC").toUpperCase()),
                    Json.bool(in, "inviteOnly", false), Json.num(in, "maxPlayers", 4), Json.str(in, "chapter", ""));
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("lobby", lobbies.view(l, true));
            m.put("hostKey", l.hostKey);
            m.put("relayHost", relayHost(ex));
            m.put("relayPort", l.relayPort);
            m.put("controlPort", controlPort);
            return m;
        }
        String code = p[3].toUpperCase();
        String action = p.length > 4 ? p[4] : "";
        switch (action) {
            case "" -> { return Map.of("lobby", lobbies.view(lobbies.lobby(code), true), "hostLinked", relay.hostConnected(code)); }
            case "join" -> {
                Lobbies.Lobby l = lobbies.join(token, code);
                Map<String, Object> m = new LinkedHashMap<>();
                m.put("lobby", lobbies.view(l, true));
                m.put("relayHost", relayHost(ex));
                m.put("relayPort", l.relayPort);
                return m;
            }
            case "leave" -> { lobbies.leave(token, code); return Map.of("ok", true); }
            case "heartbeat" -> {
                @SuppressWarnings("unchecked") List<Object> on = (List<Object>) in.get("online");
                List<String> online = null;
                if (on != null) { online = new ArrayList<>(); for (Object o : on) online.add(String.valueOf(o)); }
                Lobbies.Lobby l = lobbies.heartbeat(token, code, online, Json.str(in, "chapter", null), Json.str(in, "hostKey", null));
                return Map.of("lobby", lobbies.view(l, true), "hostLinked", relay.hostConnected(code));
            }
            case "settings" -> {
                String v = Json.str(in, "visibility", null);
                Lobbies.Lobby l = lobbies.settings(token, code, v == null ? null : Lobbies.Visibility.valueOf(v.toUpperCase()),
                        (Boolean) in.get("inviteOnly"), (Boolean) in.get("locked"),
                        in.get("maxPlayers") instanceof Number n ? n.intValue() : null, Json.str(in, "name", null));
                return Map.of("lobby", lobbies.view(l, true));
            }
            case "kick" -> { return Map.of("lobby", lobbies.view(lobbies.kick(token, code, Json.str(in, "name", "")), true)); }
            case "role" -> {
                return Map.of("lobby", lobbies.view(lobbies.role(token, code, Json.str(in, "name", ""),
                        Lobbies.Role.valueOf(Json.str(in, "role", "MEMBER").toUpperCase())), true));
            }
            case "invite" -> { Lobbies.Invite i = lobbies.invite(token, code, Json.str(in, "name", null)); return Map.of("id", i.id, "to", i.to); }
            case "close" -> { lobbies.closeByHost(token, code); return Map.of("ok", true); }
            default -> throw new Lobbies.Failure(404, "Not found");
        }
    }

    private String relayHost(HttpExchange ex) {
        if (publicHost != null) return publicHost;
        String h = ex.getRequestHeaders().getFirst("Host");
        if (h == null) return ex.getLocalAddress().getHostString();
        int colon = h.lastIndexOf(':');
        return colon > 0 && !h.endsWith("]") ? h.substring(0, colon) : h;
    }

    public static void main(String[] args) throws IOException {
        Map<String, String> a = new LinkedHashMap<>();
        for (int i = 0; i + 1 < args.length; i += 2) a.put(args[i].replaceFirst("^--", ""), args[i + 1]);
        String[] range = a.getOrDefault("ports", "25600-25699").split("-");
        new LobbyServer(a.getOrDefault("bind", "0.0.0.0"), Integer.parseInt(a.getOrDefault("http", "25580")),
                Integer.parseInt(a.getOrDefault("control", "25581")), Integer.parseInt(range[0]), Integer.parseInt(range[1]),
                a.get("public-host")).start();
    }
}
