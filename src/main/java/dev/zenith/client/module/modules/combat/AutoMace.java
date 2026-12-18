package dev.zenith.client.module.modules.combat;

import dev.zenith.client.module.Category;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.BoolSetting;
import dev.zenith.client.module.setting.NumberSetting;
import dev.zenith.client.util.InvUtils;
import dev.zenith.client.util.Rotations;
import dev.zenith.client.util.Targeting;
import net.minecraft.entity.LivingEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractEntityC2SPacket;
import net.minecraft.util.Hand;

/**
 * Mace module.
 *  - Identifies the nearest valid target.
 *  - Detects whether the player has a mace on the hotbar or in-hand.
 *  - Tracks fall-state (velocity.y &lt; 0 and distanceFallen &gt; minFall).
 *  - Swaps to the mace, attacks on predicted landing (distanceTo target &lt; radius AND next-tick y &lt; target.y + epsilon).
 *  - Swaps back to the previous slot once the combo lands.
 */
public final class AutoMace extends Module {
    public final NumberSetting range   = addSetting(new NumberSetting("Range", "Max attack distance", 5, 2, 8, 0.1));
    public final NumberSetting minFall = addSetting(new NumberSetting("MinFall", "Min fall distance to activate", 3, 1, 32, 0.5));
    public final BoolSetting   autoSwap= addSetting(new BoolSetting("AutoSwap", "Swap to mace during fall", true));
    public final BoolSetting   rotate  = addSetting(new BoolSetting("Rotate", "Rotate to target", true));

    public AutoMace() { super("AutoMace", "Attacks a target on landing with a mace", Category.COMBAT); }

    private boolean armed = false;

    @Override protected void onTick() {
        if (mc.player.hasVehicle()) return;
        double vy = mc.player.getVelocity().y;
        boolean falling = vy < -0.3 && mc.player.fallDistance >= minFall.get();

        if (!falling) { armed = true; return; }

        LivingEntity target = Targeting.nearest(range.get(), true, true);
        if (target == null) return;

        double horiz = Math.hypot(target.getX() - mc.player.getX(), target.getZ() - mc.player.getZ());
        if (horiz > range.get()) return;

        boolean landingTick = (mc.player.isOnGround() || mc.player.verticalCollision)
                || (mc.player.getY() + vy) <= target.getY() + 0.3;

        if (landingTick && armed) {
            boolean hadMace = mc.player.getMainHandStack().getItem() == Items.MACE;
            if (!hadMace && autoSwap.get()) InvUtils.pushAndSwap(Items.MACE);
            if (mc.player.getMainHandStack().getItem() == Items.MACE) {
                if (rotate.get()) Rotations.lookSilent(target.getEyePos());
                mc.interactionManager.attackEntity(mc.player, target);
                mc.player.swingHand(Hand.MAIN_HAND);
                // extra packet to ensure crit frame
                mc.player.networkHandler.sendPacket(
                        PlayerInteractEntityC2SPacket.attack(target, mc.player.isSneaking()));
                armed = false;
            }
            InvUtils.popSwap();
        }
    }

    @Override public String getInfo() {
        LivingEntity t = Targeting.nearest(range.get(), true, true);
        return t == null ? null : t.getName().getString();
    }
}
