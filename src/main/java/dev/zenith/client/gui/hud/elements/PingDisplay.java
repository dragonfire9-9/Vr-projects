package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class PingDisplay extends HudElement {
    public PingDisplay(int x, int y) { super("ping", x, y, 60, 10); }
    @Override public void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null || mc.getNetworkHandler() == null) return;
        var e = mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
        int ping = e == null ? -1 : e.getLatency();
        ctx.drawTextWithShadow(mc.textRenderer, "§7Ping §f" + ping + "ms", x, y, Theme.TEXT);
    }
}
