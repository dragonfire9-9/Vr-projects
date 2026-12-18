package dev.zenith.client.module.modules.movement;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.BoolSetting;

public final class Sprint extends Module {
    public final BoolSetting omni = addSetting(new BoolSetting("Omni", "Sprint in any direction", false));
    public final BoolSetting keepOnHit = addSetting(new BoolSetting("KeepOnHit", "Maintain sprint after taking damage", true));

    public Sprint() { super("Sprint", "Always sprint", Category.MOVEMENT); }

    @Override protected void onTick() {
        if (mc.player.isSneaking() || mc.player.horizontalCollision) return;
        if (mc.player.getHungerManager().getFoodLevel() <= 6) return;
        boolean moving = mc.options.forwardKey.isPressed() || (omni.get() &&
                (mc.options.backKey.isPressed() || mc.options.leftKey.isPressed() || mc.options.rightKey.isPressed()));
        if (moving) mc.player.setSprinting(true);
    }
}
