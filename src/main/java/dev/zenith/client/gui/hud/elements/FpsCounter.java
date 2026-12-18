package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class FpsCounter extends HudElement {
    public FpsCounter(int x, int y) { super("fps", x, y, 60, 10); }
    @Override public void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        ctx.drawTextWithShadow(mc.textRenderer, "§7FPS §f" + mc.getCurrentFps(), x, y, Theme.TEXT);
    }
}
