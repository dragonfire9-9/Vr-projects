package com.nightmarestorm.client.gui;

import com.nightmarestorm.network.BossInfoPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.util.Mth;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Replaces the vanilla bar for the three bosses with a styled one: ornate frame per boss, phase
 * notches, a ward overlay while the boss is shielded, and a trailing "damage ghost".
 */
public final class BossBars {
    private record Style(int boss, int phase, boolean shielded) {}

    private static final Map<UUID, Style> STYLES = new HashMap<>();
    private static final Map<UUID, Float> GHOST = new HashMap<>();
    private static final int[][] COLORS = {
            {0x6A3FA0, 0xB48CFF, 0x2A1840}, // Widow: violet
            {0xA07A20, 0xE0C060, 0x3A2A10}, // Hollow King: tarnished gold
            {0x2A7FB0, 0x7FD4FF, 0x0E2A40}, // Stormbringer: storm blue
    };
    private static final float[][] NOTCHES = {{0.6f, 0.25f}, {0.66f, 0.33f}, {0.7f, 0.4f, 0.1f}};

    public static void update(BossInfoPayload p) { STYLES.put(p.bar(), new Style(p.boss(), p.phase(), p.shielded())); }

    public static void clear() { STYLES.clear(); GHOST.clear(); }

    public static boolean styled(UUID id) { return STYLES.containsKey(id); }

    /** Draws a styled bar; returns the vertical space used. */
    public static int render(GuiGraphics g, LerpingBossEvent ev, int x, int y) {
        Style s = STYLES.get(ev.getId());
        if (s == null) return 0;
        Minecraft mc = Minecraft.getInstance();
        int[] c = COLORS[Mth.clamp(s.boss(), 0, 2)];
        int w = 220, cx = g.guiWidth() / 2, left = cx - w / 2;
        int top = y + 10;
        float p = ev.getProgress();
        float ghost = GHOST.getOrDefault(ev.getId(), p);
        ghost = ghost > p ? Math.max(p, ghost - 0.004f) : p;
        GHOST.put(ev.getId(), ghost);
        // Name.
        g.drawCenteredString(mc.font, ev.getName(), cx, y, 0xFFE8E0D0);
        // Frame.
        g.fill(left - 3, top - 3, left + w + 3, top + 9, 0xE0000000);
        g.fill(left - 2, top - 2, left + w + 2, top - 1, 0xFF000000 | c[2]);
        g.fill(left - 2, top + 7, left + w + 2, top + 8, 0xFF000000 | c[2]);
        g.fill(left, top, left + w, top + 6, 0xFF0A0A0A);
        g.fill(left, top, left + (int) (w * ghost), top + 6, 0xFF7A1010);
        g.fill(left, top, left + (int) (w * p), top + 6, 0xFF000000 | c[0]);
        g.fill(left, top, left + (int) (w * p), top + 2, 0xFF000000 | c[1]);
        // Phase notches.
        for (float n : NOTCHES[Mth.clamp(s.boss(), 0, 2)]) {
            int nx = left + (int) (w * n);
            g.fill(nx, top - 2, nx + 1, top + 8, 0xFFE8E0D0);
        }
        // Ward: a pulsing chain across the bar while the boss cannot be hurt properly.
        if (s.shielded()) {
            float t = (mc.level == null ? 0 : mc.level.getGameTime()) % 40 / 40f;
            int a = (int) (90 + 60 * Mth.sin(t * Mth.TWO_PI)) << 24;
            for (int i = 0; i < w; i += 6) g.fill(left + i, top + 2, left + i + 3, top + 4, a | 0xCFE8FF);
            g.drawCenteredString(mc.font, net.minecraft.network.chat.Component.translatable("boss.nightmarestorm.warded"), cx, top + 11, 0xFFA0C8E8);
            return 34;
        }
        return 26;
    }

    private BossBars() {}
}
