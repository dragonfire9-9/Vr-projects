package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** One-shot screen effect: flash, shake, distortion pulse, silence, fade, etc. */
public record ScreenFxPayload(int effect, float intensity, int duration) implements CustomPacketPayload {
    public static final int SHAKE = 0, FLASH_WHITE = 1, FLASH_RED = 2, DISTORT = 3, SILENCE = 4, FADE_BLACK = 5,
            CHROMATIC = 6, INVERT_CONTROLS = 7, VIGNETTE = 8, LIGHTNING = 9, BLUR_HURT = 10;

    public static final Type<ScreenFxPayload> TYPE = new Type<>(NightmareStorm.id("screen_fx"));
    public static final StreamCodec<ByteBuf, ScreenFxPayload> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, ScreenFxPayload::effect,
            ByteBufCodecs.FLOAT, ScreenFxPayload::intensity,
            ByteBufCodecs.VAR_INT, ScreenFxPayload::duration,
            ScreenFxPayload::new);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
