package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

import java.util.UUID;

/** Styling info for a boss bar: which boss, current phase and whether it is warded. */
public record BossInfoPayload(UUID bar, int boss, int phase, boolean shielded) implements CustomPacketPayload {
    public static final Type<BossInfoPayload> TYPE = new Type<>(NightmareStorm.id("boss_info"));
    public static final StreamCodec<ByteBuf, BossInfoPayload> CODEC = StreamCodec.composite(
            UUIDUtil.STREAM_CODEC, BossInfoPayload::bar,
            ByteBufCodecs.VAR_INT, BossInfoPayload::boss,
            ByteBufCodecs.VAR_INT, BossInfoPayload::phase,
            ByteBufCodecs.BOOL, BossInfoPayload::shielded,
            BossInfoPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
