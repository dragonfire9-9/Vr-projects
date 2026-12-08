package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The shared life pool, sent to every player at once so their indicators move together.
 * {@code event}: SYNC (state only), LOST (someone died, a candle goes out), GAME_OVER, RESTARTED.
 */
public record LifePayload(int lives, int event, boolean canRestart, String who) implements CustomPacketPayload {
    public static final int SYNC = 0, LOST = 1, GAME_OVER = 2, RESTARTED = 3;
    public static final Type<LifePayload> TYPE = new Type<>(NightmareStorm.id("lives"));
    public static final StreamCodec<ByteBuf, LifePayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, LifePayload::lives,
            ByteBufCodecs.VAR_INT, LifePayload::event,
            ByteBufCodecs.BOOL, LifePayload::canRestart,
            ByteBufCodecs.STRING_UTF8, LifePayload::who,
            LifePayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
