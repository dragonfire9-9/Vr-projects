package dev.zenith.client.event.events;

import net.minecraft.client.util.math.MatrixStack;

public final class Render3DEvent {
    public final MatrixStack matrices;
    public final float tickDelta;
    public Render3DEvent(MatrixStack matrices, float tickDelta) { this.matrices = matrices; this.tickDelta = tickDelta; }
}
