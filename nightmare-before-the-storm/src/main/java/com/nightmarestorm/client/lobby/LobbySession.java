package com.nightmarestorm.client.lobby;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.ClientState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.HttpUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * The player's standing with the lobby service: their session, the lobby they're in, and, when
 * they host, the relay agent that lets others reach their world. Everything here is touched on
 * the render thread only; network replies hop back through {@link Minecraft#execute}.
 */
public final class LobbySession {
    public record Invite(String id, String code, String from, LobbyInfo lobby) {}

    private static String token;
    private static String tokenName;
    private static LobbyInfo current;
    private static boolean hosting;
    private static String hostKey;
    private static String relayHost;
    private static int relayPort;
    private static int controlPort;
    private static HostAgent agent;
    private static boolean pendingPublish;
    private static boolean hostLinked;
    private static List<Invite> invites = List.of();
    private static String notice;
    private static int clock;
    private static boolean beatInFlight;

    private LobbySession() {}

    public static LobbyInfo current() { return current; }
    public static boolean hosting() { return hosting; }
    public static boolean hostLinked() { return hosting ? agent != null && agent.linked() : hostLinked; }
    public static boolean publishing() { return agent != null; }
    public static List<Invite> invites() { return invites; }
    public static String myName() { return Minecraft.getInstance().getUser().getName(); }
    public static LobbyInfo.Member me() { return current == null ? null : current.member(myName()); }
    public static String relayAddress() { return relayHost + ":" + relayPort; }

    /** A one-shot message for the lobby screen (kicked, lobby closed, …). */
    public static String takeNotice() { String n = notice; notice = null; return n; }

    // ------------------------------------------------------------------ calls

    private static CompletableFuture<String> session() {
        String name = myName();
        if (token != null && name.equals(tokenName)) return CompletableFuture.completedFuture(token);
        return LobbyApi.call("POST", "/v1/session", null, LobbyApi.obj("name", name)).thenApply(o -> {
            token = o.get("token").getAsString();
            tokenName = name;
            return token;
        });
    }

    /** A call with the session token, renewing an expired session once. */
    static CompletableFuture<JsonObject> call(String method, String path, JsonObject body) {
        return session().thenCompose(t -> LobbyApi.call(method, path, t, body)).exceptionallyCompose(err -> {
            Throwable c = err.getCause() != null ? err.getCause() : err;
            if (c instanceof LobbyApi.LobbyError e && e.status == 401) {
                token = null;
                return session().thenCompose(t -> LobbyApi.call(method, path, t, body));
            }
            return CompletableFuture.failedFuture(c);
        });
    }

    /** Runs {@code ok} or {@code fail} on the render thread. */
    static void then(CompletableFuture<JsonObject> f, Consumer<JsonObject> ok, Consumer<String> fail) {
        Minecraft mc = Minecraft.getInstance();
        f.whenComplete((o, err) -> mc.execute(() -> {
            if (err != null) { if (fail != null) fail.accept(LobbyApi.message(err)); }
            else if (ok != null) ok.accept(o);
        }));
    }

    public static void browse(Consumer<List<LobbyInfo>> ok, Consumer<String> fail) {
        then(call("GET", "/v1/lobbies", null), o -> {
            List<LobbyInfo> list = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("lobbies")) list.add(LobbyInfo.of(e.getAsJsonObject()));
            ok.accept(list);
        }, fail);
    }

    /** Registers a lobby. The world is published once the player is inside it (see {@link #onWorldJoined}). */
    public static void host(String name, boolean isPublic, boolean inviteOnly, int max, Runnable ok, Consumer<String> fail) {
        leaveQuietly();
        then(call("POST", "/v1/lobbies", LobbyApi.obj("name", name, "visibility", isPublic ? "PUBLIC" : "PRIVATE",
                "inviteOnly", inviteOnly, "maxPlayers", max, "chapter", ClientState.chapter.name())), o -> {
            current = LobbyInfo.of(o.getAsJsonObject("lobby"));
            hosting = true;
            hostKey = o.get("hostKey").getAsString();
            relayHost = o.get("relayHost").getAsString();
            relayPort = o.get("relayPort").getAsInt();
            controlPort = o.get("controlPort").getAsInt();
            pendingPublish = true;
            if (Minecraft.getInstance().getSingleplayerServer() != null) onWorldJoined();
            ok.run();
        }, fail);
    }

    public static void join(String code, Screen parent, Consumer<String> fail) {
        String c = code.trim().toUpperCase();
        then(call("POST", "/v1/lobbies/" + c + "/join", new JsonObject()), o -> {
            if (hosting) stopHosting();
            current = LobbyInfo.of(o.getAsJsonObject("lobby"));
            hosting = false;
            relayHost = o.get("relayHost").getAsString();
            relayPort = o.get("relayPort").getAsInt();
            connect(parent);
        }, fail);
    }

    /** Connects (or reconnects) to the current lobby's world through the relay. */
    public static void connect(Screen parent) {
        if (current == null || hosting) return;
        Minecraft mc = Minecraft.getInstance();
        ServerAddress addr = new ServerAddress(relayHost, relayPort);
        ServerData data = new ServerData(current.name(), relayAddress(), ServerData.Type.OTHER);
        ConnectScreen.startConnecting(parent, mc, addr, data, false, null);
    }

    public static void leave(Runnable done) {
        if (current == null) { done.run(); return; }
        String code = current.code();
        boolean wasHost = hosting;
        if (wasHost) stopHosting();
        clear();
        then(call("POST", "/v1/lobbies/" + code + (wasHost ? "/close" : "/leave"), new JsonObject()), o -> done.run(), m -> done.run());
    }

    private static void leaveQuietly() { if (current != null) leave(() -> {}); }

    private static void clear() {
        current = null; hosting = false; hostKey = null; pendingPublish = false; hostLinked = false;
    }

    public static void settings(JsonObject body, Consumer<String> fail) {
        if (current == null) return;
        then(call("POST", "/v1/lobbies/" + current.code() + "/settings", body), o -> current = LobbyInfo.of(o.getAsJsonObject("lobby")), fail);
    }

    public static void kick(String name, Consumer<String> fail) {
        if (current == null) return;
        then(call("POST", "/v1/lobbies/" + current.code() + "/kick", LobbyApi.obj("name", name)), o -> {
            current = LobbyInfo.of(o.getAsJsonObject("lobby"));
            dropFromWorld(name, Component.translatable("lobby.nightmarestorm.kicked"));
        }, fail);
    }

    public static void setRole(String name, String role, Consumer<String> fail) {
        if (current == null) return;
        then(call("POST", "/v1/lobbies/" + current.code() + "/role", LobbyApi.obj("name", name, "role", role)),
                o -> current = LobbyInfo.of(o.getAsJsonObject("lobby")), fail);
    }

    public static void invite(String name, Runnable ok, Consumer<String> fail) {
        if (current == null) return;
        then(call("POST", "/v1/lobbies/" + current.code() + "/invite", LobbyApi.obj("name", name)), o -> ok.run(), fail);
    }

    public static void dismissInvite(Invite i) {
        invites = invites.stream().filter(x -> !x.id().equals(i.id())).toList();
        then(call("POST", "/v1/invites/" + i.id() + "/dismiss", new JsonObject()), null, null);
    }

    public static void refreshInvites() {
        then(call("GET", "/v1/invites", null), o -> {
            List<Invite> list = new ArrayList<>();
            for (JsonElement e : o.getAsJsonArray("invites")) {
                JsonObject i = e.getAsJsonObject();
                list.add(new Invite(i.get("id").getAsString(), i.get("code").getAsString(), i.get("from").getAsString(), LobbyInfo.of(i.getAsJsonObject("lobby"))));
            }
            invites = list;
        }, null);
    }

    // ------------------------------------------------------------------ hosting

    /** Called once the local player is in a single-player world; publishes it if a lobby is waiting. */
    public static void onWorldJoined() {
        Minecraft mc = Minecraft.getInstance();
        IntegratedServer server = mc.getSingleplayerServer();
        if (!pendingPublish || !hosting || server == null || current == null) return;
        pendingPublish = false;
        int port = server.isPublished() ? server.getPort() : HttpUtil.getAvailablePort();
        if (!server.isPublished() && !server.publishServer(null, false, port)) {
            notice = "The world could not be opened to the lobby.";
            leave(() -> {});
            return;
        }
        // Dev workspaces use offline accounts that can't reach Mojang's session servers. Release builds keep
        // authentication on: the lobby trusts the game server to have verified each player's name.
        if (!net.neoforged.fml.loading.FMLEnvironment.production) server.setUsesAuthentication(false);
        agent = new HostAgent(relayHost, controlPort, current.code(), hostKey, port);
        NightmareStorm.LOG.info("Hosting lobby {} through the relay", current.code());
        if (mc.player != null) mc.player.displayClientMessage(Component.translatable("lobby.nightmarestorm.hosting", current.code()), false);
    }

    /** The host left their world: the lobby closes and everyone is told. */
    public static void onWorldLeft() {
        if (hosting) {
            String code = current == null ? null : current.code();
            stopHosting();
            clear();
            if (code != null) then(call("POST", "/v1/lobbies/" + code + "/close", new JsonObject()), null, null);
        }
    }

    private static void stopHosting() {
        if (agent != null) { agent.stop(); agent = null; }
    }

    private static void dropFromWorld(String name, Component reason) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || !hosting) return;
        server.execute(() -> {
            ServerPlayer p = server.getPlayerList().getPlayerByName(name);
            if (p != null) p.connection.disconnect(reason);
        });
    }

    /** Server thread: anyone the lobby doesn't list is turned away. */
    public static void vetLogin(ServerPlayer player) {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null || player.getServer() != server || !hosting || current == null) return;
        String name = player.getGameProfile().getName();
        if (name.equals(myName())) return;
        String code = current.code();
        call("GET", "/v1/lobbies/" + code, null).whenComplete((o, err) -> {
            boolean ok = err == null && LobbyInfo.of(o.getAsJsonObject("lobby")).member(name) != null;
            if (!ok) server.execute(() -> {
                ServerPlayer p = server.getPlayerList().getPlayerByName(name);
                if (p != null) p.connection.disconnect(Component.translatable("lobby.nightmarestorm.not_member"));
            });
        });
    }

    // ------------------------------------------------------------------ heartbeat

    public static void tick() {
        clock++;
        if (clock % 200 == 0 && token != null) refreshInvites();
        if (current == null || beatInFlight || clock % 100 != 0) return;
        Minecraft mc = Minecraft.getInstance();
        JsonObject body = new JsonObject();
        if (hosting) {
            IntegratedServer server = mc.getSingleplayerServer();
            if (agent == null || server == null) return;   // still loading the world: the 90 s host grace covers it
            JsonArray online = new JsonArray();
            for (ServerPlayer p : server.getPlayerList().getPlayers()) online.add(p.getGameProfile().getName());
            body.add("online", online);
            body.addProperty("hostKey", hostKey);
            body.addProperty("chapter", ClientState.chapter.name());
        }
        String code = current.code();
        beatInFlight = true;
        then(call("POST", "/v1/lobbies/" + code + "/heartbeat", body), o -> {
            beatInFlight = false;
            if (current == null || !current.code().equals(code)) return;
            current = LobbyInfo.of(o.getAsJsonObject("lobby"));
            hostLinked = o.has("hostLinked") && o.get("hostLinked").getAsBoolean();
        }, err -> {
            beatInFlight = false;
            if (current == null || !current.code().equals(code)) return;
            if (err.contains("Not in this lobby") || err.contains("No such lobby") || err.contains("closed")) {
                notice = hosting ? "Your lobby was closed." : "You are no longer in lobby " + code + ".";
                if (hosting) stopHosting();
                clear();
            }
        });
    }
}
