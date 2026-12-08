package com.nightmarestorm.core;

import com.nightmarestorm.NightmareStorm;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Every sound event in the mod. Matching entries live in assets/nightmarestorm/sounds.json (generated). */
public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(Registries.SOUND_EVENT, NightmareStorm.MODID);

    // Ambience
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_WIND = reg("ambient.wind");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_WIND_GUST = reg("ambient.wind_gust");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_MANSION = reg("ambient.mansion");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_CREAK = reg("ambient.creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_FOREST = reg("ambient.forest");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_WHISPER = reg("ambient.whisper");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_DRIP = reg("ambient.drip");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_WATER = reg("ambient.water");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_CHOIR = reg("ambient.choir");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_RUMBLE = reg("ambient.rumble");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_STORM = reg("ambient.storm");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_THUNDER = reg("ambient.thunder");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_FOOTSTEPS = reg("ambient.footsteps");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_HEARTBEAT = reg("ambient.heartbeat");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_CLOCK = reg("ambient.clock");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_MUSIC_BOX = reg("ambient.music_box");
    public static final DeferredHolder<SoundEvent, SoundEvent> AMB_HUM = reg("ambient.hum");
    // Horror events
    public static final DeferredHolder<SoundEvent, SoundEvent> EVT_DOOR = reg("event.door_creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVT_KNOCK = reg("event.knock");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVT_STING = reg("event.sting");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVT_RING = reg("event.silence_ring");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVT_WHISPER_CLOSE = reg("event.whisper_close");
    public static final DeferredHolder<SoundEvent, SoundEvent> EVT_DISTORT = reg("event.distort");
    // Creatures
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHER_BREATH = reg("entity.watcher.breath");
    public static final DeferredHolder<SoundEvent, SoundEvent> WATCHER_VANISH = reg("entity.watcher.vanish");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_GROAN = reg("entity.hollow.groan");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_HURT = reg("entity.hollow.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOLLOW_DEATH = reg("entity.hollow.death");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAWLER_CLICK = reg("entity.crawler.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> CRAWLER_SCREECH = reg("entity.crawler.screech");
    public static final DeferredHolder<SoundEvent, SoundEvent> SHADE_WAIL = reg("entity.shade.wail");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_GROWL = reg("entity.hound.growl");
    public static final DeferredHolder<SoundEvent, SoundEvent> HOUND_BARK = reg("entity.hound.bark");
    public static final DeferredHolder<SoundEvent, SoundEvent> SQUIRE_CLANK = reg("entity.squire.clank");
    public static final DeferredHolder<SoundEvent, SoundEvent> WRAITH_HOWL = reg("entity.wraith.howl");
    public static final DeferredHolder<SoundEvent, SoundEvent> CREATURE_DEATH = reg("entity.creature.death");
    // Bosses
    public static final DeferredHolder<SoundEvent, SoundEvent> WIDOW_LAUGH = reg("entity.widow.laugh");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIDOW_SCREAM = reg("entity.widow.scream");
    public static final DeferredHolder<SoundEvent, SoundEvent> WIDOW_HURT = reg("entity.widow.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_ROAR = reg("entity.king.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_SLAM = reg("entity.king.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_BELL = reg("entity.king.bell");
    public static final DeferredHolder<SoundEvent, SoundEvent> KING_HURT = reg("entity.king.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_ROAR = reg("entity.storm.roar");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_CRACK = reg("entity.storm.crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> STORM_HURT = reg("entity.storm.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> BOSS_DEATH = reg("entity.boss.death");
    // Items, blocks, injuries
    public static final DeferredHolder<SoundEvent, SoundEvent> LANTERN_SWING = reg("item.lantern.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> COMPASS_TICK = reg("item.compass.tick");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPIRIT_BOX = reg("item.spirit_box.static");
    public static final DeferredHolder<SoundEvent, SoundEvent> BANDAGE = reg("item.bandage");
    public static final DeferredHolder<SoundEvent, SoundEvent> DRINK = reg("item.drink");
    public static final DeferredHolder<SoundEvent, SoundEvent> BLADE_SWING = reg("item.blade.swing");
    public static final DeferredHolder<SoundEvent, SoundEvent> HAMMER_SLAM = reg("item.hammer.slam");
    public static final DeferredHolder<SoundEvent, SoundEvent> REPEATER_FIRE = reg("item.repeater.fire");
    public static final DeferredHolder<SoundEvent, SoundEvent> TAPE_PLAY = reg("item.tape.play");
    public static final DeferredHolder<SoundEvent, SoundEvent> PAGE_TURN = reg("item.page_turn");
    public static final DeferredHolder<SoundEvent, SoundEvent> RELIC_PULSE = reg("item.relic.pulse");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_HUM = reg("block.portal.hum");
    public static final DeferredHolder<SoundEvent, SoundEvent> PORTAL_OPEN = reg("block.portal.open");
    public static final DeferredHolder<SoundEvent, SoundEvent> GATE_UNSEAL = reg("block.gate.unseal");
    public static final DeferredHolder<SoundEvent, SoundEvent> CANDLE_IGNITE = reg("block.candle.ignite");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLOOR_CREAK = reg("block.floor.creak");
    public static final DeferredHolder<SoundEvent, SoundEvent> INJURY_BLEED = reg("injury.bleed");
    public static final DeferredHolder<SoundEvent, SoundEvent> INJURY_FRACTURE = reg("injury.fracture");
    public static final DeferredHolder<SoundEvent, SoundEvent> INJURY_SEVER = reg("injury.sever");
    public static final DeferredHolder<SoundEvent, SoundEvent> INJURY_HEAL = reg("injury.heal");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_MARA = reg("voice.mara");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_THEO = reg("voice.theo");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_IRIS = reg("voice.iris");
    public static final DeferredHolder<SoundEvent, SoundEvent> VOICE_ENTITY = reg("voice.entity");
    // Interface
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_GLITCH = reg("ui.glitch");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_HOVER = reg("ui.hover");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_CLICK = reg("ui.click");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_PAPER_TEAR = reg("ui.paper_tear");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_PAPER_RUSTLE = reg("ui.paper_rustle");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_GLASS_CRACK = reg("ui.glass_crack");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_GLASS_SHATTER = reg("ui.glass_shatter");
    public static final DeferredHolder<SoundEvent, SoundEvent> UI_FINAL_TOLL = reg("ui.final_toll");
    // Lives
    public static final DeferredHolder<SoundEvent, SoundEvent> LIFE_LOST = reg("life.lost");
    public static final DeferredHolder<SoundEvent, SoundEvent> GAME_OVER = reg("life.game_over");
    // Mimics
    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_VOICE = reg("entity.mimic.voice");
    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_REVEAL = reg("entity.mimic.reveal");
    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_CONSUME = reg("entity.mimic.consume");
    public static final DeferredHolder<SoundEvent, SoundEvent> MIMIC_STEP = reg("entity.mimic.step");
    // Music (streamed)
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_MANSION = reg("music.mansion");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_FOREST = reg("music.forest");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_DROWNED = reg("music.drowned");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_CATHEDRAL = reg("music.cathedral");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_CRIMSON = reg("music.crimson");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_EYE = reg("music.eye");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_TENSION = reg("music.tension");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_WIDOW = reg("music.boss_widow");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_KING = reg("music.boss_king");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_STORM = reg("music.boss_storm");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_ENDING = reg("music.ending");
    public static final DeferredHolder<SoundEvent, SoundEvent> MUSIC_TITLE = reg("music.title");

    private static DeferredHolder<SoundEvent, SoundEvent> reg(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(NightmareStorm.id(name)));
    }

    private ModSounds() {}
}
