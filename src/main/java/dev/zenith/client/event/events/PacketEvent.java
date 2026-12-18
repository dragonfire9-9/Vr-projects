package dev.zenith.client.event.events;

import dev.zenith.client.event.Cancellable;
import net.minecraft.network.packet.Packet;

public final class PacketEvent {
    public static final class Receive extends Cancellable {
        public final Packet<?> packet;
        public Receive(Packet<?> packet) { this.packet = packet; }
    }
    public static final class Send extends Cancellable {
        public final Packet<?> packet;
        public Send(Packet<?> packet) { this.packet = packet; }
    }
}
