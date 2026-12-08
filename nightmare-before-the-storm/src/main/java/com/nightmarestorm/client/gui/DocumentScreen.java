package com.nightmarestorm.client.gui;

import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.story.Lorebook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/** Reads a found document: aged paper, handwriting-coloured text, page turning. */
public class DocumentScreen extends Screen {
    private final String id;
    private final int pages;
    private int page;

    public DocumentScreen(String id) {
        super(Component.translatable("document.nightmarestorm." + id + ".title"));
        this.id = id;
        this.pages = Lorebook.pages(id);
    }

    @Override
    protected void init() {
        int cx = width / 2, bottom = height / 2 + 100;
        addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1)).bounds(cx - 90, bottom, 20, 20).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1)).bounds(cx + 70, bottom, 20, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(cx - 40, bottom, 80, 20).build());
    }

    private void turn(int d) {
        int np = Math.max(0, Math.min(pages - 1, page + d));
        if (np != page && minecraft != null) minecraft.getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.PAGE_TURN.get(), 1f));
        page = np;
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        super.render(g, mx, my, partial);
        int w = 200, h = 200, left = width / 2 - w / 2, top = height / 2 - 106;
        // Paper with stained edges.
        g.fill(left - 2, top - 2, left + w + 2, top + h + 2, 0xFF2A2018);
        g.fill(left, top, left + w, top + h, 0xFFD8CBA8);
        g.fill(left, top, left + w, top + 6, 0xFFC2B28A);
        g.fill(left, top + h - 8, left + w, top + h, 0xFFB8A57C);
        cupRing(g, left + w - 26, top + h - 40, id.hashCode());
        g.drawCenteredString(font, title, width / 2, top + 10, 0xFF3A2010);
        List<FormattedCharSequence> lines = font.split(Component.translatable("document.nightmarestorm." + id + ".page." + page), w - 24);
        int y = top + 28;
        for (FormattedCharSequence l : lines) {
            if (y > top + h - 20) break;
            g.drawString(font, l, left + 12, y, 0xFF2B2220, false);
            y += 10;
        }
        g.drawCenteredString(font, (page + 1) + " / " + pages, width / 2, top + h - 14, 0xFF6A5A40);
        // Friends keep talking while you read: their lines sit just above the page.
        Dialogue.render(g, partial, height - top + 6);
    }

    /** A faint, broken tea-ring: an irregular ellipse of soft dots, seeded per document so each page differs. */
    private static void cupRing(GuiGraphics g, int cx, int cy, int seed) {
        java.util.Random r = new java.util.Random(seed);
        double start = r.nextDouble() * Math.PI * 2, gap = 0.6 + r.nextDouble() * 0.8;
        for (int i = 0; i < 90; i++) {
            double a = start + i / 90.0 * (Math.PI * 2 - gap);
            double rad = 10.5 + Math.sin(a * 3 + seed) * 0.8 + r.nextGaussian() * 0.35;
            int x = cx + (int) Math.round(Math.cos(a) * rad), y = cy + (int) Math.round(Math.sin(a) * rad * 0.92);
            int alpha = 0x18 + r.nextInt(0x18);
            g.fill(x, y, x + 1 + r.nextInt(2), y + 1, (alpha << 24) | 0x5A3418);
        }
        for (int i = 0; i < 26; i++) {
            int x = cx + (int) (r.nextGaussian() * 4), y = cy + (int) (r.nextGaussian() * 4);
            g.fill(x, y, x + 1, y + 1, 0x0C5A3418);
        }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0xC0000000);
    }

    @Override public boolean isPauseScreen() { return false; }
}
