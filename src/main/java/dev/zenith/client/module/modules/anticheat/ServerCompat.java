package dev.zenith.client.module.modules.anticheat;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.event.events.PacketEvent;
import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.BoolSetting;
import dev.zenith.client.module.setting.EnumSetting;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;

import java.util.concurrent.ConcurrentLinkedDeque;
import java.util.function.Consumer;

/**
 * Server compatibility / diagnostic framework.
 *
 * This is NOT a claimed-working bypass. It is a diagnostic layer that:
 *  - Classifies the server (vanilla, Grim-like, NCP-like, Verus-like) from telltale rejection patterns.
 *  - Tracks latency windows so timing-sensitive modules can space their actions correctly.
 *  - Logs rejected or corrected client actions (teleport-back / setback packets) so you can see
 *    which modules tripped validation.
 *
 * Other modules may consult {@link #getProfile()} and {@link #getAverageLatencyMs()}.
 */
public final class ServerCompat extends Module {
    public enum Profile { Unknown, Vanilla, GrimLike, NCPLike, VerusLike }

    public final BoolSetting log = addSetting(new BoolSetting("Log", "Log setbacks and rejections to chat", true));
    public final BoolSetting latencyCompensate = addSetting(new BoolSetting("LatencyCompensate", "Offer latency to other modules", true));
    public final EnumSetting<Profile> forceProfile = addSetting(new EnumSetting<>("ForceProfile", "Override auto-detect", Profile.Unknown));

    private final ConcurrentLinkedDeque<Long> setbacks = new ConcurrentLinkedDeque<>();
    private volatile Profile profile = Profile.Unknown;
    private volatile long lastPing;
    private volatile long avgPing = 50;

    private final Consumer<PacketEvent.Receive> onRecv = e -> {
        if (e.packet instanceof PlayerPositionLookS2CPacket) {
            long now = System.currentTimeMillis();
            setbacks.addFirst(now);
            while (setbacks.size() > 32) setbacks.pollLast();
            if (log.get() && mc.inGameHud != null && mc.player != null) {
                mc.inGameHud.getChatHud().addMessage(
                        net.minecraft.text.Text.literal("§c[Zenith] §7setback from server (profile=" + profile + ")"));
            }
            classify();
        }
    };

    public ServerCompat() {
        super("ServerCompat", "Diagnostics for server-side validation", Category.MISC);
    }

    @Override protected void onEnable() {
        super.onEnable();
        ZenithClient.EVENT_BUS.subscribe(PacketEvent.Receive.class, onRecv);
    }
    @Override protected void onDisable() {
        super.onDisable();
        ZenithClient.EVENT_BUS.unsubscribe(PacketEvent.Receive.class, onRecv);
    }

    @Override protected void onTick() {
        if (mc.getNetworkHandler() != null && mc.player != null) {
            var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (e != null) avgPing = Math.max(1, e.getLatency());
            lastPing = System.currentTimeMillis();
        }
    }

    private void classify() {
        if (forceProfile.get() != Profile.Unknown) { profile = forceProfile.get(); return; }
        long now = System.currentTimeMillis();
        int recent = 0;
        for (Long t : setbacks) if (now - t < 10_000) recent++;
        // Heuristic — not claimed to be reliable.
        if (recent >= 6) profile = Profile.GrimLike;
        else if (recent >= 3) profile = Profile.NCPLike;
        else if (recent >= 1) profile = Profile.VerusLike;
        else profile = Profile.Vanilla;
    }

    public Profile getProfile() { return forceProfile.get() != Profile.Unknown ? forceProfile.get() : profile; }
    public long getAverageLatencyMs() { return latencyCompensate.get() ? avgPing : 0; }

    @Override public String getInfo() { return getProfile() + " " + avgPing + "ms"; }
}
