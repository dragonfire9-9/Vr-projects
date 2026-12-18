package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class DirectionIndicator extends HudElement {
    public DirectionIndicator(int x, int y) { super("direction", x, y, 60, 10); }
    @Override public void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        if (mc.player == null) return;
        float yaw = (mc.player.getYaw() % 360 + 360) % 360;
        String dir;
        if (yaw < 22.5 || yaw >= 337.5) dir = "S";
        else if (yaw < 67.5) dir = "SW";
        else if (yaw < 112.5) dir = "W";
        else if (yaw < 157.5) dir = "NW";
        else if (yaw < 202.5) dir = "N";
        else if (yaw < 247.5) dir = "NE";
        else if (yaw < 292.5) dir = "E";
        else dir = "SE";
        int sw = mc.getWindow().getScaledWidth();
        String s = "§7Facing §f" + dir;
        int w = mc.textRenderer.getWidth(s);
        ctx.drawTextWithShadow(mc.textRenderer, s, sw - w - 4, mc.getWindow().getScaledHeight() - 20, Theme.TEXT);
    }
}
