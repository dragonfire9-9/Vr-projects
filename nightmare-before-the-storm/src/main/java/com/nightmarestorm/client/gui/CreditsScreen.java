package com.nightmarestorm.client.gui;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Slow-scrolling end credits over black; Esc or 50 seconds hands over to the {@link CompletionScreen}. */
public class CreditsScreen extends Screen {
    private static final int LINES = 24;
    private float scroll;

    public CreditsScreen() { super(Component.translatable("credits.nightmarestorm.title")); }

    @Override
    public void render(GuiGraphics g, int mx, int my, float partial) {
        g.fill(0, 0, width, height, 0xFF000000);
        scroll += partial * 0.5f;
        int y = (int) (height - scroll);
        g.pose().pushPose();
        g.pose().translate(width / 2f, y, 0);
        g.pose().scale(2f, 2f, 1);
        g.drawCenteredString(font, title, 0, 0, 0xFFE8E0D0);
        g.pose().popPose();
        y += 40;
        for (int i = 0; i < LINES; i++) {
            Component line = Component.translatable("credits.nightmarestorm.line." + i);
            boolean heading = line.getString().startsWith("#");
            String text = heading ? line.getString().substring(1) : line.getString();
            g.drawCenteredString(font, text, width / 2, y, heading ? 0xFFB08A50 : 0xFFBBBBBB);
            y += heading ? 22 : 14;
        }
        if (y < -20 || scroll > 1000) onClose();
    }

    /** The credits never just close: the completion screen breaks the night apart and takes the player home. */
    @Override
    public void onClose() {
        if (closing) return;
        closing = true;
        minecraft.setScreen(new CompletionScreen());
    }

    private boolean closing;

    @Override public boolean isPauseScreen() { return false; }
}
