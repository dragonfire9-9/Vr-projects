package com.nightmarestorm.client.lobby;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nightmarestorm.config.ClientConfig;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;

/**
 * Thin asynchronous client for the central lobby service (see {@code lobby-server/}). All calls
 * run off the render thread; callers hop back with {@code Minecraft.execute}. The only identity
 * sent is the in-game player name.
 */
public final class LobbyApi {
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();

    /** A failed call: an HTTP status and the service's message, or status 0 if it was unreachable. */
    public static final class LobbyError extends RuntimeException {
        public final int status;
        public LobbyError(int status, String message) { super(message); this.status = status; }
    }

    private LobbyApi() {}

    public static String base() {
        String b = ClientConfig.LOBBY_SERVICE.get().trim();
        return b.endsWith("/") ? b.substring(0, b.length() - 1) : b;
    }

    public static CompletableFuture<JsonObject> call(String method, String path, String token, JsonObject body) {
        HttpRequest.Builder b;
        try {
            b = HttpRequest.newBuilder(URI.create(base() + path)).timeout(Duration.ofSeconds(8)).header("Content-Type", "application/json");
        } catch (IllegalArgumentException bad) {
            return CompletableFuture.failedFuture(new LobbyError(0, "The lobby service address is not valid"));
        }
        if (token != null) b.header("X-Session", token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body.toString()));
        return HTTP.sendAsync(b.build(), HttpResponse.BodyHandlers.ofString()).handle((r, err) -> {
            if (err != null) throw new LobbyError(0, "The lobby service can't be reached");
            JsonObject o;
            try { o = JsonParser.parseString(r.body()).getAsJsonObject(); }
            catch (RuntimeException e) { throw new LobbyError(r.statusCode(), "Unexpected reply from the lobby service"); }
            if (r.statusCode() != 200) throw new LobbyError(r.statusCode(), o.has("error") ? o.get("error").getAsString() : "Request failed");
            return o;
        });
    }

    public static String message(Throwable t) {
        Throwable c = t instanceof CompletionException && t.getCause() != null ? t.getCause() : t;
        return c instanceof LobbyError e ? e.getMessage() : "Something went wrong";
    }

    public static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            Object v = kv[i + 1];
            String k = (String) kv[i];
            if (v == null) continue;
            if (v instanceof String s) o.addProperty(k, s);
            else if (v instanceof Number n) o.addProperty(k, n);
            else if (v instanceof Boolean bo) o.addProperty(k, bo);
            else if (v instanceof List<?> l) { JsonArray a = new JsonArray(); l.forEach(x -> a.add(String.valueOf(x))); o.add(k, a); }
            else if (v instanceof JsonElement e) o.add(k, e);
        }
        return o;
    }
}
