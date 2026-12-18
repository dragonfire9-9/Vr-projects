package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

public final class Watermark extends HudElement {
    public Watermark(int x, int y) { super("watermark", x, y, 80, 10); }
    @Override public void render(DrawContext ctx) {
        var tr = MinecraftClient.getInstance().textRenderer;
        String s = "§bZenith §7" + ZenithClient.VERSION;
        ctx.drawTextWithShadow(tr, s, x, y, Theme.TEXT);
    }
}
