package dev.zenith.client.mixin;

import dev.zenith.client.ZenithClient;
import dev.zenith.client.event.events.PacketEvent;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.Packet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayNetworkHandler.class)
public abstract class ClientPlayNetworkHandlerMixin {

    @Inject(method = "sendPacket", at = @At("HEAD"), cancellable = true)
    private void zenith$sendPacket(Packet<?> packet, CallbackInfo ci) {
        PacketEvent.Send e = new PacketEvent.Send(packet);
        ZenithClient.EVENT_BUS.post(e);
        if (e.isCancelled()) ci.cancel();
    }
}
