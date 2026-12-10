package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client → server: one 40 ms block of the sender's microphone, already ADPCM-compressed on the client.
 * The server never decodes, stores or inspects it; it only forwards it to players in earshot.
 */
public record VoiceFramePayload(int seq, byte[] data) implements CustomPacketPayload {
    public static final int MAX_BYTES = 640;
    public static final Type<VoiceFramePayload> TYPE = new Type<>(NightmareStorm.id("voice_frame"));
    public static final StreamCodec<ByteBuf, VoiceFramePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, VoiceFramePayload::seq,
            ByteBufCodecs.byteArray(MAX_BYTES), VoiceFramePayload::data,
            VoiceFramePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
