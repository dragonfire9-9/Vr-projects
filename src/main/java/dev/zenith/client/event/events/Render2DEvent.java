package dev.zenith.client.event.events;

import net.minecraft.client.gui.DrawContext;

public final class Render2DEvent {
    public final DrawContext ctx;
    public final float tickDelta;
    public Render2DEvent(DrawContext ctx, float tickDelta) { this.ctx = ctx; this.tickDelta = tickDelta; }
}
