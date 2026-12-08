package com.nightmarestorm.client.sound;

import com.nightmarestorm.client.gui.Dialogue;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.story.Lorebook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;

import java.util.List;

/** Plays a cassette: tape hiss, then each recorded line as a subtitle at its time. */
public final class TapePlayer {
    private static String tape;
    private static int t, next;

    public static void play(String id) {
        List<Lorebook.TapeLine> lines = Lorebook.TAPES.get(id);
        if (lines == null) return;
        tape = id;
        t = 0;
        next = 0;
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(ModSounds.TAPE_PLAY.get(), 1f, 0.6f));
    }

    public static boolean playing() { return tape != null; }

    public static void tick() {
        if (tape == null) return;
        List<Lorebook.TapeLine> lines = Lorebook.TAPES.get(tape);
        while (next < lines.size() && lines.get(next).at() <= t) {
            Lorebook.TapeLine l = lines.get(next);
            Dialogue.say(l.speaker(), "tape.nightmarestorm." + tape + ".line." + next, l.duration());
            next++;
        }
        if (++t > Lorebook.tapeLength(tape)) tape = null;
    }

    private TapePlayer() {}
}
