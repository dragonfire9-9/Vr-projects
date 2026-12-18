package dev.zenith.client.module.modules.player;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.NumberSetting;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

public final class NoFall extends Module {
    public final NumberSetting trigger = addSetting(new NumberSetting("Trigger", "Min fall distance to send groundspoof", 2.0, 0.5, 20, 0.5));

    public NoFall() { super("NoFall", "Spoof OnGround during falls", Category.PLAYER); }

    @Override protected void onTick() {
        if (mc.player.fallDistance > trigger.get() && !mc.player.isOnGround()) {
            mc.player.networkHandler.sendPacket(new PlayerMoveC2SPacket.OnGroundOnly(true, mc.player.horizontalCollision));
        }
    }
}
