package com.nightmarestorm.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Large chapter / boss titles with a subtitle line ({@code <key>} and {@code <key>.sub}). */
public final class TitleOverlay {
    private static String key;
    private static int duration, age;

    public static void show(String k, int d) { key = k; duration = d; age = 0; }

    public static void tick() { if (key != null && ++age > duration) key = null; }

    public static void render(GuiGraphics g, float partial) {
        if (key == null) return;
        Minecraft mc = Minecraft.getInstance();
        float t = age + partial;
        float a = Mth.clamp(Math.min(t / 15f, (duration - t) / 20f), 0, 1);
        if (a < 0.03f) return;
        int alpha = (int) (a * 255) << 24;
        int cx = g.guiWidth() / 2, cy = g.guiHeight() / 3;
        g.pose().pushPose();
        g.pose().translate(cx, cy, 0);
        g.pose().scale(3f, 3f, 1);
        g.drawCenteredString(mc.font, Component.translatable(key), 0, -5, alpha | 0xE8E0D0);
        g.pose().popPose();
        int lw = (int) (120 * a);
        g.fill(cx - lw, cy + 14, cx + lw, cy + 15, alpha | 0x8A1C1C);
        g.drawCenteredString(mc.font, Component.translatable(key + ".sub"), cx, cy + 20, alpha | 0xA09A90);
    }

    private TitleOverlay() {}
}
