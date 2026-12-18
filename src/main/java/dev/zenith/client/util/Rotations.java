package dev.zenith.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.util.math.Vec3d;

/** Silent server-side rotation via LookAndOnGround packets. Visual yaw/pitch is restored on tick. */
public final class Rotations {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public static void lookSilent(Vec3d target) {
        if (mc.player == null) return;
        Vec3d eye = mc.player.getEyePos();
        float yaw = CrystalDamage.yaw(eye, target);
        float pitch = CrystalDamage.pitch(eye, target);
        mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.LookAndOnGround(yaw, pitch, mc.player.isOnGround(), mc.player.horizontalCollision));
    }

    public static void lookVisible(Vec3d target) {
        if (mc.player == null) return;
        Vec3d eye = mc.player.getEyePos();
        mc.player.setYaw(CrystalDamage.yaw(eye, target));
        mc.player.setPitch(CrystalDamage.pitch(eye, target));
    }

    private Rotations() {}
}
