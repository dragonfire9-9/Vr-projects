package com.nightmarestorm.client.ui;

import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.config.ClientConfig;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;

/**
 * The corrupted "multiplayer" entry hidden in the title screen's bottom-left corner. It is dim
 * and half-broken until the cursor finds it, then it stutters awake. Activated, it hands the
 * frame to {@link TearTransitionScreen}.
 */
public class GlitchButton extends AbstractButton {
    private static final String WORD = "MULTIPLAYER";
    private static final String NOISE = "▒░▓█▌▐■□◊¦#%&?/\\|01";
    private final Runnable onPress;
    private final RandomSource rng = RandomSource.create();
    private float heat;            // 0 idle → 1 hovered, eased
    private boolean wasHovered;
    private long lastFrame = Util.getMillis();
    private long burstUntil;
    private char[] shown = WORD.toCharArray();
    private long nextScramble;

    public GlitchButton(int x, int y, Runnable onPress) {
        super(x, y, Minecraft.getInstance().font.width(WORD) + 14, 12, Component.translatable("lobby.nightmarestorm.button"));
        this.onPress = onPress;
    }

    @Override public void onPress() { onPress.run(); }

    @Override
    public void playDownSound(SoundManager sounds) {
        sounds.play(SimpleSoundInstance.forUI(ModSounds.UI_CLICK.get(), 0.9f + rng.nextFloat() * 0.2f, 0.9f));
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partial) {
        long now = Util.getMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        boolean hot = isHoveredOrFocused();
        if (hot && !wasHovered) {
            Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.UI_HOVER.get(), 0.8f + rng.nextFloat() * 0.4f, 0.6f));
            burstUntil = now + 220;
        }
        wasHovered = hot;
        heat = Mth.approach(heat, hot ? 1f : 0f, dt * (hot ? 6f : 2f));
        boolean calm = ClientConfig.REDUCE_FLASHING.get();

        // Idle: occasional stutters. Hovered: constant unrest, brief full bursts.
        boolean burst = now < burstUntil || (!calm && rng.nextFloat() < 0.004f + heat * 0.02f);
        if (burst && now >= burstUntil) burstUntil = now + 60 + rng.nextInt(140);
        if (now >= nextScramble) {
            shown = WORD.toCharArray();
            float corrupt = 0.18f - heat * 0.12f + (burst ? 0.35f : 0f);
            for (int i = 0; i < shown.length; i++) if (rng.nextFloat() < corrupt) shown[i] = NOISE.charAt(rng.nextInt(NOISE.length()));
            nextScramble = now + (burst ? 40 : 160 + rng.nextInt(500));
        }

        Font font = Minecraft.getInstance().font;
        String text = new String(shown);
        float flicker = calm ? 1f : (rng.nextFloat() < 0.06f ? 0.35f : 1f);
        float alpha = Mth.clamp((0.28f + heat * 0.62f) * flicker, 0.05f, 1f);
        int x = getX() + 4, y = getY() + 2;
        int jitter = burst && !calm ? rng.nextInt(5) - 2 : 0;

        // Static behind the word.
        int w = getWidth(), h = getHeight();
        int specks = (int) (6 + heat * 30 + (burst ? 40 : 0));
        for (int i = 0; i < specks; i++) {
            int sx = getX() + rng.nextInt(w), sy = getY() + rng.nextInt(h);
            int v = 90 + rng.nextInt(120);
            g.fill(sx, sy, sx + 1 + rng.nextInt(2), sy + 1, ((int) (alpha * 110) << 24) | (v << 16) | (v << 8) | v);
        }
        if (heat > 0.05f) g.fill(getX(), getY() + h - 1, getX() + (int) (w * heat), getY() + h, ((int) (heat * 140) << 24) | 0x8A1C1C);

        // Chromatic split: red and cyan ghosts, then the word itself, torn into two bands when bursting.
        int a = (int) (alpha * 255);
        int split = (int) (1 + heat * 1.5f + (burst ? 2 : 0));
        g.drawString(font, text, x - split + jitter, y, ((a / 2) << 24) | 0xC01818, false);
        g.drawString(font, text, x + split + jitter, y, ((a / 3) << 24) | 0x18B0C0, false);
        if (burst && !calm) {
            int cut = y + 2 + rng.nextInt(5);
            g.enableScissor(getX(), getY(), getX() + w, cut);
            g.drawString(font, text, x + jitter + rng.nextInt(7) - 3, y, (a << 24) | 0xD8D0C4, false);
            g.disableScissor();
            g.enableScissor(getX(), cut, getX() + w, getY() + h);
            g.drawString(font, text, x - jitter, y, (a << 24) | 0xD8D0C4, false);
            g.disableScissor();
        } else {
            g.drawString(font, text, x + jitter, y, (a << 24) | 0xD8D0C4, false);
        }
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput out) {
        out.add(NarratedElementType.TITLE, Component.translatable("lobby.nightmarestorm.button.narration"));
    }
}
