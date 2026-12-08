package com.nightmarestorm.client;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.client.gui.Dialogue;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.network.MimicCallPayload;
import com.nightmarestorm.network.MimicVoicePrefsPayload;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The client half of Mimic voices.
 *
 * <p>Consent: this client tells the server whether its player allows synthetic imitation, and the two numbers
 * that shape it (pitch, breathiness), when joining a world and whenever those settings change. Nothing from the
 * microphone is involved; turning the setting off withdraws consent at once.
 *
 * <p>Playback: a call is synthesised here from two pre-made babble layers of the same line, a voiced one and a
 * breathed one, mixed by breathiness and pitched by pitch. Without consent there is no voice at all: the
 * Mimic only beckons.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID, value = Dist.CLIENT)
public final class MimicClient {

    @SubscribeEvent
    public static void onLogin(ClientPlayerNetworkEvent.LoggingIn e) { sendPrefs(); }

    /** Sends this player's current choice. Safe to call any time; does nothing outside a world. */
    public static void sendPrefs() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.getConnection() == null) return;
        try {
            PacketDistributor.sendToServer(new MimicVoicePrefsPayload(ClientConfig.MIMIC_VOICE_OPT_IN.get(),
                    ClientConfig.MIMIC_VOICE_PITCH.get().floatValue(), ClientConfig.MIMIC_VOICE_TIMBRE.get().floatValue()));
        } catch (RuntimeException ex) {
            // a server without this mod has no channel for it; there is nothing to consent to there
            NightmareStorm.LOG.debug("Could not send mimic voice preferences: {}", ex.toString());
        }
    }

    public static void onCall(MimicCallPayload p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(p.entityId());
        int line = Math.floorMod(p.line(), MimicCallPayload.LINES);
        boolean friend = p.name().startsWith("@");
        String speaker = friend ? p.name().substring(1) : "player";
        Component name = friend ? Component.translatable("speaker.nightmarestorm." + speaker) : Component.literal(p.name());
        if (p.voiced() && e != null) {
            float pitch = 0.7f + 0.6f * p.pitch();
            float clear = 0.15f + 0.85f * (1 - p.timbre()), breath = 0.2f + 0.9f * p.timbre();
            play(e, "entity.mimic.call." + line, clear, pitch);
            play(e, "entity.mimic.breath." + line, breath, pitch);
            Dialogue.sayAs(speaker, name, Component.translatable("mimic.nightmarestorm.call." + line), 60);
        } else {
            Dialogue.sayAs(speaker, name, Component.translatable("mimic.nightmarestorm.beckon").withStyle(ChatFormatting.ITALIC), 50);
        }
    }

    private static void play(Entity e, String event, float volume, float pitch) {
        SoundEvent s = SoundEvent.createVariableRangeEvent(NightmareStorm.id(event));
        Minecraft.getInstance().getSoundManager().play(new EntityBoundSoundInstance(s, SoundSource.HOSTILE, volume, pitch, e, e.getId() * 31L + event.hashCode()));
    }

    private MimicClient() {}
}
