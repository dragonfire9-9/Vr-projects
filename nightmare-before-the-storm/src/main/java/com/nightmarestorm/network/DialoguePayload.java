package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A subtitled line. {@code speaker} is a Speaker id; {@code key} a translation key. */
public record DialoguePayload(String speaker, String key, int duration) implements CustomPacketPayload {
    public static final Type<DialoguePayload> TYPE = new Type<>(NightmareStorm.id("dialogue"));
    public static final StreamCodec<ByteBuf, DialoguePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, DialoguePayload::speaker,
            ByteBufCodecs.STRING_UTF8, DialoguePayload::key,
            ByteBufCodecs.VAR_INT, DialoguePayload::duration,
            DialoguePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
