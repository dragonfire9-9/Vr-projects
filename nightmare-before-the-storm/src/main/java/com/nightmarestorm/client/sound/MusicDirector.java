package com.nightmarestorm.client.sound;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.client.fx.Atmosphere;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.entity.boss.HollowKing;
import com.nightmarestorm.entity.boss.NightmareBoss;
import com.nightmarestorm.entity.boss.Stormbringer;
import com.nightmarestorm.entity.boss.Widow;
import com.nightmarestorm.story.Chapter;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.Music;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.client.event.SelectMusicEvent;

/**
 * Chooses the soundtrack: boss themes override everything while a boss is near; otherwise the
 * region theme in the Otherworld, the mansion theme during the prologue, and a tension cue when
 * dread is high. Vanilla's music manager handles crossfading and scheduling.
 */
public final class MusicDirector {
    private static Music music(SoundEvent e, boolean replace) {
        Holder<SoundEvent> h = BuiltInRegistries.SOUND_EVENT.wrapAsHolder(e);
        return new Music(h, 20, 200, replace);
    }

    public static void select(SelectMusicEvent e) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) {
            e.setMusic(music(ModSounds.MUSIC_TITLE.get(), true));
            return;
        }
        if (TapePlayer.playing()) { e.setMusic(null); return; }
        NightmareBoss boss = null;
        for (NightmareBoss b : mc.level.getEntitiesOfClass(NightmareBoss.class, mc.player.getBoundingBox().inflate(64))) {
            if (b.isAlive()) { boss = b; break; }
        }
        if (boss != null) {
            SoundEvent s = boss instanceof Widow ? ModSounds.MUSIC_WIDOW.get()
                    : boss instanceof HollowKing ? ModSounds.MUSIC_KING.get()
                    : boss instanceof Stormbringer ? ModSounds.MUSIC_STORM.get() : ModSounds.MUSIC_TENSION.get();
            e.overrideMusic(music(s, true));
            return;
        }
        if (com.nightmarestorm.client.ChaseClient.active()) { e.overrideMusic(music(ModSounds.MUSIC_TENSION.get(), true)); return; }
        if (ClientState.chapter == Chapter.ENDING || ClientState.chapter == Chapter.COMPLETE) {
            e.setMusic(music(ModSounds.MUSIC_ENDING.get(), false));
            return;
        }
        if (ClientState.dread > 0.75f) { e.setMusic(music(ModSounds.MUSIC_TENSION.get(), true)); return; }
        if (Atmosphere.inOtherworld()) {
            SoundEvent s = switch (Atmosphere.region()) {
                case FOREST -> ModSounds.MUSIC_FOREST.get();
                case DROWNED -> ModSounds.MUSIC_DROWNED.get();
                case CATHEDRAL -> ModSounds.MUSIC_CATHEDRAL.get();
                case CRIMSON -> ModSounds.MUSIC_CRIMSON.get();
                case EYE -> ModSounds.MUSIC_EYE.get();
            };
            e.setMusic(music(s, false));
            return;
        }
        if (ClientState.chapter == Chapter.PROLOGUE) e.setMusic(music(ModSounds.MUSIC_MANSION.get(), false));
    }

    private MusicDirector() {}
}
