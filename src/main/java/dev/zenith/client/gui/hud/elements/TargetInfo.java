package dev.zenith.client.gui.hud.elements;

import dev.zenith.client.gui.click.Theme;
import dev.zenith.client.gui.hud.HudElement;
import dev.zenith.client.util.Targeting;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;

public final class TargetInfo extends HudElement {
    public TargetInfo(int x, int y) { super("target", x, y, 100, 30); }
    @Override public void render(DrawContext ctx) {
        var mc = MinecraftClient.getInstance();
        LivingEntity t = Targeting.nearest(8, true, false);
        if (t == null) return;
        int sw = mc.getWindow().getScaledWidth();
        int sh = mc.getWindow().getScaledHeight();
        int xx = sw / 2 - 60;
        int yy = sh / 2 + 24;
        ctx.fill(xx, yy, xx + 120, yy + 24, 0xB0000000);
        ctx.drawTextWithShadow(mc.textRenderer, "§f" + t.getName().getString(), xx + 4, yy + 3, Theme.TEXT);
        int hp = (int) Math.ceil(t.getHealth() + t.getAbsorptionAmount());
        int maxHp = Math.max(1, (int) Math.ceil(t.getMaxHealth()));
        int bar = (int)(112.0 * Math.min(1.0, (double) hp / maxHp));
        ctx.fill(xx + 4, yy + 14, xx + 4 + 112, yy + 18, Theme.DISABLED);
        int color = hp > maxHp * 0.6 ? Theme.ENABLED : (hp > maxHp * 0.3 ? 0xFFF0B429 : 0xFFE24444);
        ctx.fill(xx + 4, yy + 14, xx + 4 + bar, yy + 18, color);
        ctx.drawTextWithShadow(mc.textRenderer, "§7HP §f" + hp + "/" + maxHp, xx + 4, yy + 20, Theme.TEXT_DIM);
    }
}
