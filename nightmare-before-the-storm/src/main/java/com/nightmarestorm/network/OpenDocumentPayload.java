package com.nightmarestorm.network;

import com.nightmarestorm.NightmareStorm;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server-triggered: open the document reader (docId) or play a tape (tape:id). */
public record OpenDocumentPayload(String id) implements CustomPacketPayload {
    public static final Type<OpenDocumentPayload> TYPE = new Type<>(NightmareStorm.id("open_document"));
    public static final StreamCodec<ByteBuf, OpenDocumentPayload> CODEC = ByteBufCodecs.STRING_UTF8.map(OpenDocumentPayload::new, OpenDocumentPayload::id);

    @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
}
