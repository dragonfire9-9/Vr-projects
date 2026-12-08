package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Starts a shared cinematic script on the client, anchored at a world position and facing. */
public record CinematicPayload(String script, double x, double y, double z, float yaw) implements CustomPacketPayload {
    public static final Type<CinematicPayload> TYPE = new Type<>(NightmareStorm.id("cinematic"));
    public static final StreamCodec<ByteBuf, CinematicPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, CinematicPayload::script,
            ByteBufCodecs.DOUBLE, CinematicPayload::x,
            ByteBufCodecs.DOUBLE, CinematicPayload::y,
            ByteBufCodecs.DOUBLE, CinematicPayload::z,
            ByteBufCodecs.FLOAT, CinematicPayload::yaw,
            CinematicPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
