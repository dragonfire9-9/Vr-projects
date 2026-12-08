package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client → server: "begin the campaign again" from the game-over screen. The server checks who may. */
public record RestartCampaignPayload() implements CustomPacketPayload {
    public static final Type<RestartCampaignPayload> TYPE = new Type<>(NightmareStorm.id("restart_campaign"));
    public static final StreamCodec<ByteBuf, RestartCampaignPayload> CODEC = StreamCodec.unit(new RestartCampaignPayload());

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
