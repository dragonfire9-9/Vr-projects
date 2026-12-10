package com.nightmarestorm.client.gui;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.client.cine.CinematicPlayer;
import com.nightmarestorm.client.fx.ScreenEffects;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.entity.Supernatural;
import com.nightmarestorm.injury.Limb;
import com.nightmarestorm.item.SpiritBoxItem;
import com.nightmarestorm.item.StormCompassItem;
import com.nightmarestorm.network.ScreenFxPayload;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** The mod's HUD layers. Each method is registered as its own GUI layer. */
public final class Hud {

    /** Vignette, flashes, lightning, fades and the cinematic letterbox. Drawn above the world, below other HUD. */
    public static void screenFx(GuiGraphics g, DeltaTracker dt) {
        float partial = dt.getGameTimeDeltaPartialTick(false);
        int w = g.guiWidth(), h = g.guiHeight();
        // Dread and injury vignette.
        float vig = Math.max(ScreenEffects.value(ScreenFxPayload.VIGNETTE, partial), ClientState.dread / 160f);
        LocalPlayer p = Minecraft.getInstance().player;
        if (p != null && p.getHealth() < 6) vig = Math.max(vig, (6 - p.getHealth()) / 8f);
        if (vig > 0.01f) vignette(g, w, h, vig, 0x000000);
        float red = ScreenEffects.flash(ScreenFxPayload.FLASH_RED, partial);
        if (p != null && p.hasEffect(ModEffects.BLEEDING)) red = Math.max(red, 0.08f + 0.05f * Mth.sin((p.tickCount + partial) * 0.25f));
        if (red > 0.01f) vignette(g, w, h, red, 0x6A0000);
        float white = Math.max(ScreenEffects.flash(ScreenFxPayload.FLASH_WHITE, partial), ScreenEffects.flash(ScreenFxPayload.LIGHTNING, partial) * 0.7f);
        if (white > 0.01f) g.fill(0, 0, w, h, ((int) (white * 255) << 24) | 0xF0F4FF);
        float black = Math.max(ScreenEffects.value(ScreenFxPayload.FADE_BLACK, partial), CinematicPlayer.fade(partial));
        float bars = CinematicPlayer.letterbox(partial);
        if (bars > 0 && ClientConfig.LETTERBOX.get()) {
            int bh = (int) (h * 0.12f * bars);
            g.fill(0, 0, w, bh, 0xFF000000);
            g.fill(0, h - bh, w, h, 0xFF000000);
        }
        if (black > 0.01f) g.fill(0, 0, w, h, ((int) (Math.min(1, black) * 255) << 24));
        TitleOverlay.render(g, partial);
    }

    private static void vignette(GuiGraphics g, int w, int h, float strength, int rgb) {
        // Concentric frames, denser at the edges.
        int steps = 12;
        for (int i = 0; i < steps; i++) {
            float t = (float) i / steps;
            int a = (int) (strength * 150 * (1 - t) * (1 - t));
            if (a <= 0) continue;
            int inset = (int) (t * Math.min(w, h) * 0.32f);
            int col = (a << 24) | rgb;
            int band = Math.max(1, (int) (Math.min(w, h) * 0.32f / steps));
            g.fill(inset, inset, w - inset, inset + band, col);
            g.fill(inset, h - inset - band, w - inset, h - inset, col);
            g.fill(inset, inset + band, inset + band, h - inset - band, col);
            g.fill(w - inset - band, inset + band, w - inset, h - inset - band, col);
        }
    }

    /** Subtitles and dialogue. */
    public static void dialogue(GuiGraphics g, DeltaTracker dt) {
        // Document and credits screens draw the dialogue themselves, above their own backdrop.
        if (Minecraft.getInstance().screen instanceof DocumentScreen || Minecraft.getInstance().screen instanceof CreditsScreen) return;
        int bottom = CinematicPlayer.active() ? (int) (g.guiHeight() * 0.13f) + 6 : 64;
        Dialogue.render(g, dt.getGameTimeDeltaPartialTick(false), bottom);
    }

    /** Objective line while the Storm Compass is held. */
    public static void objective(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || CinematicPlayer.active() || ClientState.objectiveKey.isEmpty()) return;
        if (!(p.getMainHandItem().getItem() instanceof StormCompassItem) && !(p.getOffhandItem().getItem() instanceof StormCompassItem)) return;
        Component text = Component.translatable(ClientState.objectiveKey);
        String dim = p.level().dimension().location().toString();
        String dist;
        String arrow = "";
        if (dim.equals(ClientState.objectiveDim)) {
            Vec3 to = Vec3.atCenterOf(ClientState.objectivePos).subtract(p.position());
            dist = (int) to.horizontalDistance() + "m";
            float target = (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90f;
            float rel = Mth.wrapDegrees(target - p.getYRot());
            String[] arrows = {"↑", "↗", "→", "↘", "↓", "↙", "←", "↖"};
            arrow = arrows[Math.floorMod(Math.round(rel / 45f), 8)] + " ";
        } else {
            dist = Component.translatable("objective.nightmarestorm.elsewhere").getString();
        }
        int x = 8, y = 8;
        objectiveShownAt = p.tickCount;
        g.fill(x - 4, y - 4, x + mc.font.width(text) + 70, y + 22, 0x90000000);
        g.drawString(mc.font, Component.translatable("objective.nightmarestorm.header"), x, y, 0xFFB08A50);
        g.drawString(mc.font, Component.literal(arrow).append(text).append("  " + dist), x, y + 11, 0xFFE8E0D0);
    }

    private static int objectiveShownAt = -100;

    /** The party's shared lives as candles, top-left (below the objective when it is showing). */
    public static void lives(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || CinematicPlayer.active() || mc.options.hideGui || !ClientState.livesCount()
                || mc.screen instanceof NightmareDeathScreen || mc.screen instanceof GameOverScreen) return;   // they draw their own
        int y = Math.abs(p.tickCount - objectiveShownAt) <= 1 ? 34 : 6;
        Candles.draw(g, 6, y, 1f, 0.9f);
    }

    /** Injuries beside the hotbar and the Spirit Box meter. */
    public static void injuries(GuiGraphics g, DeltaTracker dt) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || CinematicPlayer.active() || mc.options.hideGui) return;
        int x = g.guiWidth() / 2 + 96, y = g.guiHeight() - 20;
        int i = 0;
        i = status(g, mc, x, y, i, p.hasEffect(ModEffects.BLEEDING), "bleeding", 0xFFB01818);
        i = status(g, mc, x, y, i, p.hasEffect(ModEffects.FRACTURED), "fractured", 0xFFD8D0B0);
        i = status(g, mc, x, y, i, p.hasEffect(ModEffects.HEXED), "hexed", 0xFF8040C0);
        i = status(g, mc, x, y, i, p.hasEffect(ModEffects.SEALED), "sealed", 0xFF6080C0);
        i = status(g, mc, x, y, i, p.hasEffect(ModEffects.STATIC), "static", 0xFF80D8FF);
        for (Limb l : Limb.VALUES) i = status(g, mc, x, y, i, ClientState.severed(l), "severed_" + l.name().toLowerCase(), 0xFFA0C8E8);

        if (p.getMainHandItem().getItem() instanceof SpiritBoxItem || p.getOffhandItem().getItem() instanceof SpiritBoxItem) {
            double best = 32;
            for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(32), e -> e instanceof Supernatural)) {
                best = Math.min(best, e.distanceTo(p));
            }
            float signal = (float) (1 - best / 32);
            int mx = g.guiWidth() / 2 - 50, my = g.guiHeight() - 60;
            g.fill(mx - 2, my - 12, mx + 102, my + 8, 0xA0000000);
            g.drawString(mc.font, Component.translatable("hud.nightmarestorm.spirit_box"), mx, my - 10, 0xFFA0E0A0);
            float jitter = signal > 0 ? (p.getRandom().nextFloat() - 0.5f) * 0.12f : 0;
            int fill = (int) (100 * Mth.clamp(signal + jitter, 0, 1));
            for (int b = 0; b < 20; b++) {
                int col = b * 5 < fill ? (b < 12 ? 0xFF60C060 : b < 17 ? 0xFFE0C040 : 0xFFE04040) : 0xFF202020;
                g.fill(mx + b * 5, my, mx + b * 5 + 4, my + 6, col);
            }
        }
    }

    private static int status(GuiGraphics g, Minecraft mc, int x, int y, int i, boolean on, String key, int color) {
        if (!on) return i;
        Component t = Component.translatable("hud.nightmarestorm." + key);
        g.drawString(mc.font, t, x, y - i * 10, color);
        return i + 1;
    }

    private Hud() {}
}
