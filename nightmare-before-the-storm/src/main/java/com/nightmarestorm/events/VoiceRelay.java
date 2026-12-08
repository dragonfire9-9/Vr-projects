package com.nightmarestorm.events;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.config.ServerConfig;
import com.nightmarestorm.network.ModNetwork;
import com.nightmarestorm.network.VoiceFramePayload;
import com.nightmarestorm.network.VoicePayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Proximity voice relay. The server is a forwarder only: it never decodes, records or keeps voice data, and
 * nothing else in the mod (Mimics included) can read it. Each block goes to the players in the same dimension
 * within {@code maxRange}; players in spectator mode (out of lives) can only hear each other.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class VoiceRelay {
    /** Blocks are 40 ms, so 25 a second is real time; the bucket allows a short burst after a hitch. */
    static final double RATE = 30, BURST = 45;
    private static final Map<UUID, double[]> BUCKETS = new ConcurrentHashMap<>();

    public static void onFrame(ServerPlayer sender, VoiceFramePayload p) {
        if (!ServerConfig.VOICE_CHAT.get() || p.data().length == 0 || !allow(sender.getUUID(), System.nanoTime())) return;
        VoicePayload out = new VoicePayload(sender.getId(), p.seq(), p.data());
        for (ServerPlayer l : recipients(sender, sender.serverLevel().players(), ServerConfig.VOICE_MAX_RANGE.get())) ModNetwork.send(l, out);
    }

    /** Who hears {@code sender}: same level, within range, not themselves; the out-of-lives only hear each other. */
    public static List<ServerPlayer> recipients(ServerPlayer sender, List<ServerPlayer> candidates, double range) {
        List<ServerPlayer> out = new ArrayList<>();
        boolean ghost = sender.isSpectator();
        for (ServerPlayer l : candidates) {
            if (l == sender || l.level() != sender.level() || ghost && !l.isSpectator()) continue;
            if (l.distanceToSqr(sender) <= range * range) out.add(l);
        }
        return out;
    }

    /** Token bucket per speaker; a flooding or tampered client is simply dropped, never disconnected. */
    public static boolean allow(UUID id, long nanos) {
        double[] b = BUCKETS.computeIfAbsent(id, k -> new double[]{BURST, nanos});
        synchronized (b) {
            b[0] = Math.min(BURST, b[0] + (nanos - b[1]) / 1e9 * RATE);
            b[1] = nanos;
            if (b[0] < 1) return false;
            b[0] -= 1;
            return true;
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent e) { BUCKETS.remove(e.getEntity().getUUID()); }

    private VoiceRelay() {}
}
