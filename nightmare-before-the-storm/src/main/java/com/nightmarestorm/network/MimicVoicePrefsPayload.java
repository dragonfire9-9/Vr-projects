package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: whether this player allows Mimics to imitate them with a synthetic voice, and the two
 * numbers that shape that voice. This is all that is ever sent for voice imitation: no audio, no recording.
 */
public record MimicVoicePrefsPayload(boolean optIn, float pitch, float timbre) implements CustomPacketPayload {
    public static final Type<MimicVoicePrefsPayload> TYPE = new Type<>(NightmareStorm.id("mimic_voice_prefs"));
    public static final StreamCodec<ByteBuf, MimicVoicePrefsPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, MimicVoicePrefsPayload::optIn,
            ByteBufCodecs.FLOAT, MimicVoicePrefsPayload::pitch,
            ByteBufCodecs.FLOAT, MimicVoicePrefsPayload::timbre,
            MimicVoicePrefsPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
