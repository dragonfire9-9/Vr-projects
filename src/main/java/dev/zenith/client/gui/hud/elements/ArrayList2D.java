package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import dev.zenith.client.module.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;

import java.util.Comparator;
import java.util.List;

public final class ArrayList2D extends HudElement {
    public ArrayList2D(int x, int y) { super("array", x, y, 0, 0); }

    @Override public void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        var tr = mc.textRenderer;
        List<Module> enabled = ZenithClient.MODULES.enabled();
        enabled.sort(Comparator.comparingInt((Module m) -> -tr.getWidth(decoratedName(m))));

        int screenW = mc.getWindow().getScaledWidth();
        int yy = 4;
        for (Module m : enabled) {
            if (!m.isDrawn()) continue;
            String s = decoratedName(m);
            int w = tr.getWidth(s);
            int xx = screenW - w - 4;
            ctx.fill(xx - 2, yy, xx + w + 2, yy + 10, 0x80000000);
            ctx.fill(xx + w + 2, yy, xx + w + 3, yy + 10, Theme.ACCENT);
            ctx.drawTextWithShadow(tr, s, xx, yy + 1, Theme.TEXT);
            yy += 10;
        }
    }

    private String decoratedName(Module m) {
        String info = m.getInfo();
        return info == null ? ("§f" + m.getName()) : ("§f" + m.getName() + " §7" + info);
    }
}
