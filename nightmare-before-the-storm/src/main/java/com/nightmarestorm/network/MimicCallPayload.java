package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server → nearby clients: a Mimic calls out. Clients synthesise the call locally from {@code pitch} and
 * {@code timbre} (the imitated player's own opt-in settings, or a fictional friend's), captioned with the
 * name it is wearing. {@code voiced} false means a wordless beckon only: no voice is imitated.
 */
public record MimicCallPayload(int entityId, int line, float pitch, float timbre, String name, boolean voiced) implements CustomPacketPayload {
    public static final int LINES = 6;
    public static final Type<MimicCallPayload> TYPE = new Type<>(NightmareStorm.id("mimic_call"));
    public static final StreamCodec<ByteBuf, MimicCallPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MimicCallPayload::entityId,
            ByteBufCodecs.VAR_INT, MimicCallPayload::line,
            ByteBufCodecs.FLOAT, MimicCallPayload::pitch,
            ByteBufCodecs.FLOAT, MimicCallPayload::timbre,
            ByteBufCodecs.STRING_UTF8, MimicCallPayload::name,
            ByteBufCodecs.BOOL, MimicCallPayload::voiced,
            MimicCallPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
