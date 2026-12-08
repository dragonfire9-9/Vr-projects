package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → listeners: a block of another player's voice, forwarded untouched, tagged with the speaker's entity id. */
public record VoicePayload(int speaker, int seq, byte[] data) implements CustomPacketPayload {
    public static final Type<VoicePayload> TYPE = new Type<>(NightmareStorm.id("voice"));
    public static final StreamCodec<ByteBuf, VoicePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VoicePayload::speaker,
            ByteBufCodecs.VAR_INT, VoicePayload::seq,
            ByteBufCodecs.byteArray(VoiceFramePayload.MAX_BYTES), VoicePayload::data,
            VoicePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
