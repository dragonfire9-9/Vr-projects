package com.nightmarestorm.client.gui;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/**
 * Spoken lines as subtitles: speaker name in their colour, typewriter reveal (speed configurable),
 * a soft voice blip per line, up to three stacked lines above the hotbar. Every spoken line is
 * also a subtitle, which is how the game stays playable without voice acting.
 */
public final class Dialogue {
    /** {@code name}, when set, is shown instead of the speaker's translated name (a Mimic wearing someone). */
    private record Line(String speaker, Component name, Component text, int duration, long start) {}

    private static final List<Line> LINES = new ArrayList<>();
    private static long ticks;

    public static int color(String speaker) {
        return switch (speaker) {
            case "mara" -> 0xD9A441;
            case "theo" -> 0x8FB3D9;
            case "iris" -> 0xC77FB8;
            case "widow" -> 0xB48CFF;
            case "hollow_king" -> 0xE0C060;
            case "stormbringer" -> 0x7FD4FF;
            case "entity" -> 0xA02020;
            case "edmund" -> 0xB0A090;
            case "eleanor" -> 0xC0A0C8;
            case "narrator" -> 0xBBBBBB;
            default -> 0xDDDDDD;
        };
    }

    public static void say(String speaker, String key, int duration) {
        if (!ClientConfig.SUBTITLES.get() && !"narrator".equals(speaker)) {
            // Subtitles off: still voice the line, show nothing.
            blip(speaker);
            return;
        }
        LINES.add(new Line(speaker, null, Component.translatable(key), Math.max(20, duration), ticks));
        while (LINES.size() > 3) LINES.remove(0);
        blip(speaker);
    }

    /** A captioned line under an arbitrary name, coloured as {@code speaker}; makes no sound of its own. */
    public static void sayAs(String speaker, Component name, Component text, int duration) {
        if (!ClientConfig.SUBTITLES.get()) return;
        LINES.add(new Line(speaker, name, text, Math.max(20, duration), ticks));
        while (LINES.size() > 3) LINES.remove(0);
    }

    private static void blip(String speaker) {
        SoundEvent s = switch (speaker) {
            case "mara" -> ModSounds.VOICE_MARA.get();
            case "theo" -> ModSounds.VOICE_THEO.get();
            case "iris" -> ModSounds.VOICE_IRIS.get();
            case "narrator" -> null;
            default -> ModSounds.VOICE_ENTITY.get();
        };
        if (s != null) Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(s, 1f, 0.5f));
    }

    public static void tick() {
        ticks++;
        LINES.removeIf(l -> ticks - l.start() > l.duration());
    }

    public static void clear() { LINES.clear(); }

    public static void render(GuiGraphics g, float partial, int bottomOffset) {
        if (LINES.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        float scale = ClientConfig.SUBTITLE_SCALE.get().floatValue();
        int w = g.guiWidth(), h = g.guiHeight();
        int maxW = (int) (Math.min(320, w * 0.7f) / scale);
        int y = (int) ((h - bottomOffset) / scale);
        g.pose().pushPose();
        g.pose().scale(scale, scale, 1);
        for (int i = LINES.size() - 1; i >= 0; i--) {
            Line l = LINES.get(i);
            float age = ticks - l.start() + partial;
            float alpha = Mth.clamp(Math.min(age / 4f, (l.duration() - age) / 8f), 0, 1);
            if (alpha <= 0.02f) continue;
            String full = l.text().getString();
            int shown = (int) Math.min(full.length(), age * ClientConfig.TEXT_SPEED.get() * 1.6f);
            String name = l.name() != null ? l.name().getString() : Component.translatable("speaker.nightmarestorm." + l.speaker()).getString();
            List<FormattedCharSequence> wrapped = mc.font.split(Component.literal(full.substring(0, Math.max(0, shown))), maxW);
            int lineH = 10;
            int blockH = (wrapped.size() + 1) * lineH + 4;
            y -= blockH + 4;
            int cx = (int) (w / scale / 2);
            int a = (int) (alpha * 255) << 24;
            int boxW = maxW + 12;
            g.fill(cx - boxW / 2, y - 3, cx + boxW / 2, y + blockH, (int) (alpha * 150) << 24);
            g.drawCenteredString(mc.font, name, cx, y, a | color(l.speaker()));
            for (int k = 0; k < wrapped.size(); k++) g.drawCenteredString(mc.font, wrapped.get(k), cx, y + (k + 1) * lineH + 2, a | 0xEEEEEE);
        }
        g.pose().popPose();
    }

    private Dialogue() {}
}
