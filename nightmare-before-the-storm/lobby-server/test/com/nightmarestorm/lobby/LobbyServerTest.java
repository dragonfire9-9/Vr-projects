package com.nightmarestorm.lobby;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.ServerSocket;
import java.net.Socket;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

/**
 * End-to-end checks for the lobby service: real HTTP, a real relay, a stand-in "game server"
 * that echoes bytes, and a stand-in host agent. Run: {@code ./gradlew lobbyTest}.
 */
public final class LobbyServerTest {
    static final HttpClient HTTP = HttpClient.newHttpClient();
    static String base;
    static int passed, failed;

    public static void main(String[] args) throws Exception {
        int httpPort = free(), control = free(), from = 26600;
        LobbyServer server = new LobbyServer("127.0.0.1", httpPort, control, from, from + 9, null);
        server.start();
        base = "http://127.0.0.1:" + httpPort;
        try {
            run(control);
        } finally {
            server.stop();
        }
        System.out.println("lobby tests: " + passed + " passed, " + failed + " failed");
        if (failed > 0) System.exit(1);
        System.exit(0);
    }

    static void run(int control) throws Exception {
        check("bad names are refused", call("POST", "/v1/session", null, "{\"name\":\"no spaces!\"}").status == 400);
        String host = session("Witness"), guest = session("Wanderer"), stranger = session("Stranger");

        Res created = call("POST", "/v1/lobbies", host, "{\"name\":\"Ashgrave night\",\"visibility\":\"PUBLIC\",\"maxPlayers\":3}");
        check("host can create a lobby", created.status == 200);
        Map<String, Object> c = created.body;
        String code = (String) lobby(c).get("code");
        String hostKey = (String) c.get("hostKey");
        int relayPort = ((Number) c.get("relayPort")).intValue();
        check("lobby code is six characters", code.length() == 6);

        List<?> pub = (List<?>) call("GET", "/v1/lobbies", guest, null).body.get("lobbies");
        check("public lobby is discoverable", pub.stream().anyMatch(o -> code.equals(((Map<?, ?>) o).get("code"))));

        // A stand-in game server on the host machine that echoes each line upper-cased.
        ServerSocket game = new ServerSocket(0);
        Thread.ofVirtual().start(() -> {
            try {
                while (true) {
                    Socket s = game.accept();
                    Thread.ofVirtual().start(() -> {
                        try (s) {
                            BufferedReader r = new BufferedReader(new InputStreamReader(s.getInputStream()));
                            OutputStream o = s.getOutputStream();
                            for (String line; (line = r.readLine()) != null; ) { o.write((line.toUpperCase() + "\n").getBytes()); o.flush(); }
                        } catch (Exception ignored) {}
                    });
                }
            } catch (Exception ignored) {}
        });

        // The host agent: control link, and a data link back for each OPEN.
        Socket ctl = new Socket("127.0.0.1", control);
        ctl.getOutputStream().write(("HOST " + code + " " + hostKey + "\n").getBytes());
        BufferedReader ctlIn = new BufferedReader(new InputStreamReader(ctl.getInputStream()));
        check("relay accepts the host", "OK".equals(ctlIn.readLine()));
        Thread.ofVirtual().start(() -> {
            try {
                for (String line; (line = ctlIn.readLine()) != null; ) {
                    if (!line.startsWith("OPEN ")) continue;
                    Socket data = new Socket("127.0.0.1", control);
                    data.getOutputStream().write(("DATA " + code + " " + line.substring(5) + " " + hostKey + "\n").getBytes());
                    Socket local = new Socket("127.0.0.1", game.getLocalPort());
                    Thread.ofVirtual().start(() -> pump(data, local));
                    Thread.ofVirtual().start(() -> pump(local, data));
                }
            } catch (Exception ignored) {}
        });

        Res joined = call("POST", "/v1/lobbies/" + code + "/join", guest, "{}");
        check("guest can join by code", joined.status == 200 && ((Number) joined.body.get("relayPort")).intValue() == relayPort);

        try (Socket player = new Socket("127.0.0.1", relayPort)) {
            player.setSoTimeout(5000);
            player.getOutputStream().write("through the storm\n".getBytes());
            String echoed = new BufferedReader(new InputStreamReader(player.getInputStream())).readLine();
            check("bytes travel joiner -> relay -> host -> back", "THROUGH THE STORM".equals(echoed));
        }

        Res beat = call("POST", "/v1/lobbies/" + code + "/heartbeat", host, "{\"hostKey\":\"" + hostKey + "\",\"online\":[\"Witness\",\"Wanderer\"],\"chapter\":\"FOREST\"}");
        check("host heartbeat marks guest connected", memberState(beat.body, "Wanderer").equals("CONNECTED"));
        check("forged host key is refused", call("POST", "/v1/lobbies/" + code + "/heartbeat", host, "{\"hostKey\":\"nope\"}").status == 403);
        check("guest can't change settings", call("POST", "/v1/lobbies/" + code + "/settings", guest, "{\"locked\":true}").status == 403);

        call("POST", "/v1/lobbies/" + code + "/settings", host, "{\"inviteOnly\":true}");
        check("invite-only blocks strangers", call("POST", "/v1/lobbies/" + code + "/join", stranger, "{}").status == 403);
        check("host can invite", call("POST", "/v1/lobbies/" + code + "/invite", host, "{\"name\":\"Stranger\"}").status == 200);
        List<?> inv = (List<?>) call("GET", "/v1/invites", stranger, null).body.get("invites");
        check("invitee sees the invitation", inv.size() == 1);
        check("invited player can join", call("POST", "/v1/lobbies/" + code + "/join", stranger, "{}").status == 200);
        String late = session("Latecomer");
        call("POST", "/v1/lobbies/" + code + "/invite", host, "{\"name\":\"Latecomer\"}");
        check("full lobby refuses a fourth", call("POST", "/v1/lobbies/" + code + "/join", late, "{}").status == 409);

        check("guest can't kick", call("POST", "/v1/lobbies/" + code + "/kick", guest, "{\"name\":\"Stranger\"}").status == 403);
        call("POST", "/v1/lobbies/" + code + "/role", host, "{\"name\":\"Wanderer\",\"role\":\"COHOST\"}");
        check("co-host can kick a member", call("POST", "/v1/lobbies/" + code + "/kick", guest, "{\"name\":\"Stranger\"}").status == 200);
        check("kicked player can't rejoin", call("POST", "/v1/lobbies/" + code + "/join", stranger, "{}").status == 403);
        check("member can leave and rejoin", call("POST", "/v1/lobbies/" + code + "/leave", guest, "{}").status == 200
                && call("POST", "/v1/lobbies/" + code + "/join", guest, "{}").status == 403);   // invite-only, guest wasn't invited
        call("POST", "/v1/lobbies/" + code + "/invite", host, "{\"name\":\"Wanderer\"}");
        check("re-invited member rejoins", call("POST", "/v1/lobbies/" + code + "/join", guest, "{}").status == 200);

        call("POST", "/v1/lobbies/" + code + "/settings", host, "{\"visibility\":\"PRIVATE\"}");
        List<?> pub2 = (List<?>) call("GET", "/v1/lobbies", guest, null).body.get("lobbies");
        check("private lobby is hidden from discovery", pub2.stream().noneMatch(o -> code.equals(((Map<?, ?>) o).get("code"))));

        check("host can close", call("POST", "/v1/lobbies/" + code + "/close", host, "{}").status == 200);
        check("closed lobby is gone", call("GET", "/v1/lobbies/" + code, guest, null).status == 404);
        ctl.close();
        game.close();

        // Host loss and recovery, on a fake clock.
        long[] now = {0};
        Lobbies l = new Lobbies(() -> now[0], new Lobbies.PortPool() { public int allocate(Lobbies.Lobby x) { return 1; } public void release(Lobbies.Lobby x) {} });
        Lobbies.Session h = l.openSession("Hostess");
        Lobbies.Lobby lob = l.create(h.token, "x", Lobbies.Visibility.PUBLIC, false, 4, "");
        now[0] += Lobbies.HOST_BEAT_MS + 1; l.sweep();
        check("silent host -> HOST_LOST", lob.state() == Lobbies.LobbyState.HOST_LOST);
        l.heartbeat(h.token, lob.code, List.of("Hostess"), null, lob.hostKey);
        check("host heartbeat recovers the lobby", lob.state() == Lobbies.LobbyState.OPEN);
        now[0] += Lobbies.HOST_BEAT_MS + 1; l.sweep();
        now[0] += Lobbies.HOST_GRACE_MS + 1; l.sweep();
        check("lobby closes after the grace period", l.lobbyCount() == 0);
    }

    // ------------------------------------------------------------------ helpers

    record Res(int status, Map<String, Object> body) {}

    static Res call(String method, String path, String token, String json) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base + path));
        if (token != null) b.header("X-Session", token);
        b.method(method, json == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(json));
        HttpResponse<String> r = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        return new Res(r.statusCode(), Json.object(r.body()));
    }

    static String session(String name) throws Exception { return (String) call("POST", "/v1/session", null, "{\"name\":\"" + name + "\"}").body.get("token"); }

    @SuppressWarnings("unchecked") static Map<String, Object> lobby(Map<String, Object> m) { return (Map<String, Object>) m.get("lobby"); }

    static String memberState(Map<String, Object> m, String name) {
        for (Object o : (List<?>) lobby(m).get("members")) { Map<?, ?> e = (Map<?, ?>) o; if (name.equals(e.get("name"))) return (String) e.get("state"); }
        return "MISSING";
    }

    static void pump(Socket a, Socket b) { try { a.getInputStream().transferTo(b.getOutputStream()); } catch (Exception ignored) {} }

    static int free() throws Exception { try (ServerSocket s = new ServerSocket(0)) { return s.getLocalPort(); } }

    static void check(String what, boolean ok) {
        if (ok) passed++; else failed++;
        System.out.println((ok ? "  PASS  " : "  FAIL  ") + what);
    }
}
