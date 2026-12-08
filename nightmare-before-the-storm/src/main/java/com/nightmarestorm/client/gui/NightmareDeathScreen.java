package com.nightmarestorm.client.gui;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.config.ClientConfig;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.GenericMessageScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Death during the campaign. For three seconds there is nothing to press: the camera keels over
 * (see {@link #roll}), the dark closes in, and one of the party's candles goes out. Then the
 * choice to rise. If that was the last life, the game-over screen takes over once the player is up.
 * Extends {@link DeathScreen} so vanilla's respawn handling still closes it.
 */
public class NightmareDeathScreen extends DeathScreen {
    private static final float HOLD = 3f;
    private final @Nullable Component cause;
    private final long opened = Util.getMillis();
    private Button rise, leave;
    private boolean risen;
    private static NightmareDeathScreen current;

    public NightmareDeathScreen(@Nullable Component cause) {
        super(cause, false);
        this.cause = cause;
        current = this;
    }

    private float age() { return (Util.getMillis() - opened) / 1000f; }

    /** Camera roll and pitch drift while this screen is up: the body falls, the view tips with it. */
    public static float roll(float partial) {
        if (current == null || !(net.minecraft.client.Minecraft.getInstance().screen instanceof NightmareDeathScreen)) return 0;
        float k = Mth.clamp(current.age() / 1.6f, 0, 1);
        return (1 - (1 - k) * (1 - k)) * 38f * ClientConfig.CAMERA_SHAKE.get().floatValue();
    }

    public static float pitch() {
        if (current == null || !(net.minecraft.client.Minecraft.getInstance().screen instanceof NightmareDeathScreen)) return 0;
        return Mth.clamp(current.age() / 3f, 0, 1) * 12f;
    }

    @Override
    protected void init() {
        rise = addRenderableWidget(Button.builder(Component.translatable(ClientState.gameOver ? "life.nightmarestorm.watch" : "life.nightmarestorm.rise"), b -> {
            minecraft.player.respawn();
            risen = true;
        }).bounds(width / 2 - 100, height / 2 + 40, 200, 20).build());
        leave = addRenderableWidget(Button.builder(Component.translatable("deathScreen.titleScreen"), b -> exitToTitle())
                .bounds(width / 2 - 100, height / 2 + 64, 200, 20).build());
        rise.visible = leave.visible = false;
    }

    private void exitToTitle() {
        if (minecraft.level != null) minecraft.level.disconnect();
        minecraft.disconnect(new GenericMessageScreen(Component.translatable("menu.savingLevel")));
        minecraft.setScreen(new TitleScreen());
    }

    @Override
    public void tick() {
        super.tick();
        boolean ready = age() >= HOLD;
        rise.visible = leave.visible = ready;
        rise.active = ready && !risen;
        rise.setMessage(Component.translatable(ClientState.gameOver ? "life.nightmarestorm.watch" : "life.nightmarestorm.rise"));
        // With no lives left there is nothing to wait for: get up (as a spectator) and see the end.
        if (ClientState.gameOver && age() >= HOLD + 1.5f && !risen) { minecraft.player.respawn(); risen = true; }
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partial) {
        float t = age();
        float close = Mth.clamp(t / 2.5f, 0, 1);
        // the edges go dark and the middle bleeds
        int edge = (int) (230 * close);
        int band = (int) (height * (0.1f + 0.35f * close));
        g.fillGradient(0, 0, width, band, edge << 24, 0);
        g.fillGradient(0, height - band, width, height, 0, edge << 24);
        int pulse = (int) ((40 + 30 * Mth.sin(t * 2.2f)) * close);
        g.fill(0, 0, width, height, pulse << 24 | 0x400000);
        g.fill(0, 0, width, height, (int) (120 * close) << 24);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        renderBackground(g, mouseX, mouseY, partial);
        for (var w : renderables) w.render(g, mouseX, mouseY, partial);
        float t = age();
        int cx = width / 2;
        float s = 3f;
        Candles.draw(g, cx - Candles.width(s) / 2, height / 2 - 100, s, Mth.clamp(t / 0.6f, 0, 1));
        float ta = Mth.clamp((t - 1f) / 0.8f, 0, 1);
        if (ta > 0.02f) {
            int a = (int) (ta * 255) << 24;
            Component head = Component.translatable(ClientState.gameOver ? "life.nightmarestorm.last" : "life.nightmarestorm.lost");
            g.pose().pushPose();
            g.pose().translate(cx, height / 2f - 4, 0);
            g.pose().scale(2f, 2f, 1);
            g.drawCenteredString(font, head, 0, 0, a | 0xD8C8B8);
            g.pose().popPose();
            if (cause != null) g.drawCenteredString(font, cause, cx, height / 2 + 16, a | 0x8C857C);
        }
        float ra = Mth.clamp((t - 1.8f) / 0.8f, 0, 1);
        if (ra > 0.02f && !ClientState.gameOver) {
            g.drawCenteredString(font, Component.translatable(ClientState.lives == 1 ? "life.nightmarestorm.remain_one" : "life.nightmarestorm.remain", ClientState.lives),
                    cx, height / 2 + 28, (int) (ra * 255) << 24 | 0xA04040);
        }
    }

    @Override public boolean shouldCloseOnEsc() { return false; }
}
