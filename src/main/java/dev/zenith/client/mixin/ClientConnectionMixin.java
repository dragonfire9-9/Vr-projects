package dev.zenith.client.mixin;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.event.events.PacketEvent;
import net.minecraft.network.ClientConnection;
import net.minecraft.network.listener.PacketListener;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientConnection.class)
public abstract class ClientConnectionMixin {
    @Inject(method = "handlePacket", at = @At("HEAD"), cancellable = true)
    private static <T extends PacketListener> void zenith$handlePacket(Packet<T> packet, T listener, CallbackInfo ci) {
        PacketEvent.Receive e = new PacketEvent.Receive(packet);
        ZenithClient.EVENT_BUS.post(e);
        if (e.isCancelled()) ci.cancel();
    }
}
