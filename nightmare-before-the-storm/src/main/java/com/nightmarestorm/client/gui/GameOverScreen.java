package com.nightmarestorm.client.gui;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.network.RestartCampaignPayload;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * All three lives are gone. GAME OVER, three dead candles, and the choice: begin the campaign again
 * (host or operator only, everyone else waits on them), keep watching as a spectator, or leave.
 */
public class GameOverScreen extends Screen {
    private final long opened = Util.getMillis();
    private final RandomSource rng = RandomSource.create();
    private boolean requested;

    /** Set when the player chose to keep watching, so the screen doesn't keep reopening. */
    public static boolean dismissed;

    public GameOverScreen() { super(Component.translatable("life.nightmarestorm.game_over")); }

    private float age() { return (Util.getMillis() - opened) / 1000f; }

    @Override
    protected void init() {
        int y = height / 2 + 30;
        if (ClientState.canRestart) {
            addRenderableWidget(Button.builder(Component.translatable("life.nightmarestorm.restart"), b -> {
                requested = true;
                b.active = false;
                PacketDistributor.sendToServer(new RestartCampaignPayload());
            }).bounds(width / 2 - 100, y, 200, 20).build());
            y += 24;
        }
        addRenderableWidget(Button.builder(Component.translatable("life.nightmarestorm.spectate"), b -> { dismissed = true; onClose(); })
                .bounds(width / 2 - 100, y, 98, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("deathScreen.titleScreen"), b -> {
            if (minecraft.level != null) minecraft.level.disconnect();
            minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
            minecraft.setScreen(new TitleScreen());
        }).bounds(width / 2 + 2, y, 98, 20).build());
    }

    @Override
    public void tick() {
        if (!ClientState.gameOver) onClose();    // someone restarted the campaign
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float k = Mth.clamp(age() / 1.5f, 0, 1);
        g.fill(0, 0, width, height, (int) (200 * k) << 24 | 0x050000);
        g.fillGradient(0, height / 2 - 60, width, height / 2 + 20, 0, (int) (90 * k) << 24 | 0x500000);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        float t = age();
        boolean calm = ClientConfig.REDUCE_FLASHING.get();
        float a = Mth.clamp((t - 0.4f) / 1.2f, 0, 1);
        int alpha = (int) (a * 255) << 24;
        g.pose().pushPose();
        g.pose().translate(width / 2f, height / 2f - 40, 0);
        g.pose().scale(4f, 4f, 1);
        int jx = !calm && rng.nextFloat() < 0.05f ? rng.nextInt(3) - 1 : 0;
        g.drawCenteredString(font, title, jx - 1, -4, (alpha >>> 1 & 0xFF000000) | 0xA01010);
        g.drawCenteredString(font, title, jx, -4, alpha | 0xE8DCD0);
        g.pose().popPose();
        Candles.draw(g, width / 2 - Candles.width(1.5f) / 2, height / 2 - 4 - 46 - 50, 1.5f, a);
        Component sub = Component.translatable(requested ? "life.nightmarestorm.rewinding"
                : ClientState.canRestart ? "life.nightmarestorm.over_host" : "life.nightmarestorm.over_wait");
        g.drawCenteredString(font, sub, width / 2, height / 2 + 12, alpha | 0x8C857C);
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public boolean isPauseScreen() { return false; }
}
