package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Coordinates extends HudElement {
    public Coordinates(int x, int y) { super("coords", x, y, 100, 10); }
    @Override public void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        String s = String.format("§7XYZ §f%.1f §7%.1f §f%.1f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
        ctx.drawTextWithShadow(mc.textRenderer, s, x, y, Theme.TEXT);
    }
}
