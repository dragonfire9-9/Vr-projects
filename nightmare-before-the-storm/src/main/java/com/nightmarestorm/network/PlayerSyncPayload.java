package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Syncs a player's nightmare state (limbs, dread, cinematic lock) plus the campaign objective. */
public record PlayerSyncPayload(CompoundTag data) implements CustomPacketPayload {
    public static final Type<PlayerSyncPayload> TYPE = new Type<>(NightmareStorm.id("player_sync"));
    public static final StreamCodec<ByteBuf, PlayerSyncPayload> CODEC = ByteBufCodecs.COMPOUND_TAG.map(PlayerSyncPayload::new, PlayerSyncPayload::data);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
