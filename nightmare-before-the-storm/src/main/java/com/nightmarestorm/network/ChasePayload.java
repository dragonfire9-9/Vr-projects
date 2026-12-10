package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server → chase participants: whether a chase is on, how far to safety (0..1), and how close the pursuit is (0..1). */
public record ChasePayload(boolean active, float progress, float intensity) implements CustomPacketPayload {
    public static final Type<ChasePayload> TYPE = new Type<>(NightmareStorm.id("chase"));
    public static final StreamCodec<ByteBuf, ChasePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, ChasePayload::active,
            ByteBufCodecs.FLOAT, ChasePayload::progress,
            ByteBufCodecs.FLOAT, ChasePayload::intensity,
            ChasePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
