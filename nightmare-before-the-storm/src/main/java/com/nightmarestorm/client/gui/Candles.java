package com.nightmarestorm.client.gui;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.story.Lives;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/**
 * The life indicator: three candles, one per shared life. Losing a life gutters a flame and leaves
 * a curl of smoke; a restart relights them. Animation state lives here so the HUD, the death
 * screen and the game-over screen all show the same candles at the same moment.
 */
public final class Candles {
    private static final float[] flame = {1, 1, 1};
    private static final long[] snuffedAt = new long[Lives.MAX];
    private static final long[] litAt = new long[Lives.MAX];

    private Candles() {}

    /** Called when the life count changes; animates whichever candles changed. */
    public static void lives(int lives, boolean animate) {
        long now = Util.getMillis();
        for (int i = 0; i < Lives.MAX; i++) {
            boolean lit = i < lives;
            boolean was = flame[i] > 0.5f;
            if (!animate) { flame[i] = lit ? 1 : 0; continue; }
            if (was && !lit) snuffedAt[i] = now;
            if (!was && lit) litAt[i] = now + i * 250L;
        }
    }

    private static long lastTick = Util.getMillis();

    private static void tick() {
        long now = Util.getMillis();
        float dt = Math.min(0.1f, (now - lastTick) / 1000f);
        lastTick = now;
        for (int i = 0; i < Lives.MAX; i++) {
            boolean lit = i < ClientState.lives;
            if (lit) { if (now >= litAt[i]) flame[i] = Math.min(1, flame[i] + dt * 1.5f); }
            else flame[i] = Math.max(0, flame[i] - dt * 1.4f);    // gutters out over ~0.7 s
        }
    }

    /** Draws the row of candles with its top-left at (x, y); {@code s} scales them (1 = HUD size). */
    public static void draw(GuiGraphics g, int x, int y, float s, float alpha) {
        tick();
        long now = Util.getMillis();
        float t = now / 1000f;
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(s, s, 1);
        int a = (int) (alpha * 255) << 24;
        for (int i = 0; i < Lives.MAX; i++) {
            int cx = 3 + i * 12;
            boolean lit = flame[i] > 0.01f;
            // wax: pale, with a shadowed side and drips; burnt down once out
            int top = 10 + (lit ? 0 : 2);
            g.fill(cx - 3, top, cx + 3, 26, a | (lit ? 0xE8DCC4 : 0x8C8476));
            g.fill(cx + 1, top, cx + 3, 26, a | (lit ? 0xBFAF96 : 0x6A6358));
            g.fill(cx - 3, top, cx - 2, top + 3 + (i % 2) * 2, a | (lit ? 0xF4EAD6 : 0x9A9284));
            g.fill(cx - 5, 26, cx + 5, 28, a | 0x3A2E26);                    // holder
            g.fill(cx, top - 2, cx + 1, top, a | 0x201810);                   // wick
            if (lit) {
                float f = flame[i];
                float flick = 0.85f + 0.15f * Mth.sin(t * 11 + i * 2.1f) * Mth.sin(t * 7.3f + i);
                float h = 7 * f * flick, w = 2.2f * f;
                int sway = Math.round(Mth.sin(t * 3 + i) * 0.6f * f);
                int fy = top - 2;
                // glow, outer flame, hot core
                // a soft halo: stacked, shrinking rounded layers so it fades out from the flame
                for (int r = 6; r >= 2; r--) {
                    int glowA = (int) (alpha * 14 * f);
                    int cy = fy - 4;
                    g.fill(cx - r + 1 + sway, cy - r, cx + r + sway, cy + r + 1, glowA << 24 | 0xFF9030);
                    g.fill(cx - r + sway, cy - r + 1, cx - r + 1 + sway, cy + r, glowA << 24 | 0xFF9030);
                    g.fill(cx + r + sway, cy - r + 1, cx + r + 1 + sway, cy + r, glowA << 24 | 0xFF9030);
                }
                g.fill(cx - Math.round(w) + sway, fy - Math.round(h), cx + 1 + Math.round(w) + sway, fy, a | 0xF08A28);
                g.fill(cx + sway, fy - Math.round(h * 0.6f), cx + 1 + sway, fy, a | 0xFFE8A0);
            }
            // smoke after a candle goes out: a few wisps curling up and thinning
            float since = (now - snuffedAt[i]) / 1000f;
            if (snuffedAt[i] > 0 && since < 3.5f) {
                for (int k = 0; k < 6; k++) {
                    float p = (since * 0.9f + k * 0.17f) % 1f;
                    float sx = cx + Mth.sin(p * 9 + k) * (1 + p * 3);
                    float sy = top - 3 - p * 18;
                    int sa = (int) (alpha * 140 * (1 - p) * Mth.clamp(3.5f - since, 0, 1));
                    g.fill(Math.round(sx), Math.round(sy), Math.round(sx) + 1 + (p > 0.5f ? 1 : 0), Math.round(sy) + 1, sa << 24 | 0x8A8A8A);
                }
            }
        }
        g.pose().popPose();
    }

    public static int width(float s) { return Math.round(Lives.MAX * 12 * s); }
}
