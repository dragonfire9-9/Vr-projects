package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A client-only apparition / phantom sound that exists for one player only. */
public record HorrorVisualPayload(int kind, double x, double y, double z, float yaw, int duration) implements CustomPacketPayload {
    public static final int SILHOUETTE = 0, FOOTSTEPS_BEHIND = 1, WHISPER = 2, CORNER_FIGURE = 3, FALSE_FRIEND = 4, DISTANT_LIGHT = 5;

    public static final Type<HorrorVisualPayload> TYPE = new Type<>(NightmareStorm.id("horror_visual"));
    public static final StreamCodec<ByteBuf, HorrorVisualPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, HorrorVisualPayload::kind,
            ByteBufCodecs.DOUBLE, HorrorVisualPayload::x,
            ByteBufCodecs.DOUBLE, HorrorVisualPayload::y,
            ByteBufCodecs.DOUBLE, HorrorVisualPayload::z,
            ByteBufCodecs.FLOAT, HorrorVisualPayload::yaw,
            ByteBufCodecs.VAR_INT, HorrorVisualPayload::duration,
            HorrorVisualPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
