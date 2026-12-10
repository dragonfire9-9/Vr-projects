package com.nightmarestorm.client.anim;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.nightmarestorm.client.ChaseClient;
import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.item.AncientLanternItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.LanternBlock;

/**
 * First-person hands and held items with weight. Applied on top of vanilla's own first-person transforms:
 * <ul>
 *   <li>breathing, quicker when afraid or hurt;</li>
 *   <li>a walk figure-eight that becomes a pumping run when sprinting (harder in a chase);</li>
 *   <li>look inertia: the hands trail fast turns and spring back with a slight overshoot;</li>
 *   <li>a dip on landing, proportional to the fall;</li>
 *   <li>crouching lowers and steadies them; terror and low health make them shake;</li>
 *   <li>a fractured arm carries its hand low and unsteady;</li>
 *   <li>lanterns hang from the hand as a pendulum, swinging with movement and turning.</li>
 * </ul>
 * Springs are integrated at tick rate and interpolated per frame, so motion is identical at any frame rate.
 */
public final class ViewModel {
    // Look lag (yaw, pitch) and landing dip: value, velocity, previous value (for interpolation).
    private static float lagYaw, lagYawV, oLagYaw, lagPitch, lagPitchV, oLagPitch, dip, dipV, oDip;
    // Lantern pendulum, two axes (forward/back, side to side).
    private static float swingX, swingXV, oSwingX, swingZ, swingZV, oSwingZ;
    private static float lastYaw, lastPitch, lastFall;
    private static double lastVx, lastVz;
    private static boolean wasOnGround = true, primed;

    public static void tick() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) { primed = false; return; }
        oLagYaw = lagYaw; oLagPitch = lagPitch; oDip = dip; oSwingX = swingX; oSwingZ = swingZ;
        if (!primed) { lastYaw = p.getYRot(); lastPitch = p.getXRot(); primed = true; }
        float dYaw = Mth.wrapDegrees(p.getYRot() - lastYaw), dPitch = p.getXRot() - lastPitch;
        lastYaw = p.getYRot(); lastPitch = p.getXRot();

        // Look lag: a damped spring chasing a target pushed by how fast the view turns.
        float tYaw = Mth.clamp(-dYaw * 0.9f, -14, 14), tPitch = Mth.clamp(-dPitch * 0.7f, -10, 10);
        lagYawV += (tYaw - lagYaw) * 0.35f; lagYawV *= 0.62f; lagYaw += lagYawV;
        lagPitchV += (tPitch - lagPitch) * 0.35f; lagPitchV *= 0.62f; lagPitch += lagPitchV;

        // Landing: an impulse on touchdown, then a spring back to rest.
        if (p.onGround() && !wasOnGround && lastFall > 0.6f) dipV -= Math.min(0.28f, lastFall * 0.035f);
        wasOnGround = p.onGround();
        lastFall = p.fallDistance;
        dipV += -dip * 0.3f; dipV *= 0.7f; dip += dipV;

        // Pendulum: driven by the hand's acceleration in view space and by turning; gravity pulls it home.
        float yawR = p.getYRot() * Mth.DEG_TO_RAD;
        double vx = p.getX() - p.xo, vz = p.getZ() - p.zo;
        double ax = vx - lastVx, az = vz - lastVz;
        lastVx = vx; lastVz = vz;
        float fwd = (float) (-ax * Mth.sin(yawR) + az * Mth.cos(yawR));
        float side = (float) (-ax * Mth.cos(yawR) - az * Mth.sin(yawR));
        swingXV += -fwd * 90f - swingX * 0.22f + dPitch * 0.25f;
        swingZV += side * 90f - swingZ * 0.22f + dYaw * 0.35f;
        float step = p.walkDist * 1.0f;
        if (p.onGround()) swingZV += Mth.sin(step * Mth.PI) * (float) Math.sqrt(vx * vx + vz * vz) * 3f;
        swingXV *= 0.86f; swingZV *= 0.86f;
        swingX = Mth.clamp(swingX + swingXV, -35, 35);
        swingZ = Mth.clamp(swingZ + swingZV, -35, 35);
    }

    /** Called just inside vanilla's per-hand push; everything here is popped with it. */
    public static void apply(PoseStack pose, AbstractClientPlayer player, InteractionHand hand, ItemStack stack, float partial) {
        if (!ClientConfig.VIEW_MODEL_MOTION.get() || player != Minecraft.getInstance().player) return;
        HumanoidArm arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        float s = arm == HumanoidArm.RIGHT ? 1 : -1;
        float t = player.tickCount + partial;

        // Breathing.
        float fear = ClientState.dread / 100f;
        boolean hurt = player.getHealth() < 6;
        float breathRate = 0.07f + fear * 0.07f + (hurt ? 0.05f : 0);
        float breath = Mth.sin(t * breathRate);
        float x = 0, y = breath * 0.006f, z = 0, roll = 0, pitch = breath * 0.6f;

        // Walk / run: a figure-eight driven by distance walked, so it stops the moment you stop.
        float walk = Mth.lerp(partial, player.walkDistO, player.walkDist);
        float amount = Mth.lerp(partial, player.oBob, player.bob);
        boolean running = player.isSprinting();
        float chase = ChaseClient.intensity();
        float amp = amount * (running ? 1.6f + chase * 0.8f : 1f);
        x += Mth.sin(walk * Mth.PI) * 0.05f * amp * s;
        y += -Math.abs(Mth.cos(walk * Mth.PI)) * 0.06f * amp;
        roll += Mth.sin(walk * Mth.PI) * 2.5f * amp;
        if (running) { pitch += 6f * amount; z += 0.04f * amount; y -= 0.03f * amount; }

        // Look lag and landing dip.
        float ly = Mth.lerp(partial, oLagYaw, lagYaw), lp = Mth.lerp(partial, oLagPitch, lagPitch);
        x += ly * 0.004f;
        y += lp * 0.004f + Mth.lerp(partial, oDip, dip);
        roll += ly * 0.35f;

        // Crouching: lower, closer, steadier.
        if (player.isCrouching()) { y -= 0.04f; z += 0.03f; }

        // Shaking hands: terror, low health, the Distorted.
        float shake = (player.hasEffect(ModEffects.TERROR) ? 0.6f : 0) + (hurt ? 0.4f : 0) + fear * 0.3f;
        // A fractured arm hangs low and trembles more.
        if (player.hasEffect(ModEffects.FRACTURED) && hand == InteractionHand.MAIN_HAND) {
            y -= 0.08f; pitch -= 8f; shake += 0.5f;
        }
        if (shake > 0) {
            x += (Mth.sin(t * 2.3f) + Mth.sin(t * 3.7f)) * 0.0018f * shake;
            y += (Mth.cos(t * 2.9f) + Mth.sin(t * 4.1f)) * 0.0018f * shake;
        }

        // A raised Ancient Lantern is held up and out, into the dark.
        if (stack.getItem() instanceof AncientLanternItem && AncientLanternItem.isRaised(player)) {
            float up = Math.min(1, player.getTicksUsingItem() / 6f + partial / 6f);
            y += 0.16f * up; z -= 0.12f * up; x -= 0.05f * up * s;
        }

        pose.translate(x, y, z);
        pose.mulPose(Axis.ZP.rotationDegrees(roll));
        pose.mulPose(Axis.XP.rotationDegrees(pitch * 0.4f));
    }

    /** Just before the item itself is drawn (after the arm transforms): lanterns swing from the hand. */
    public static void beforeItem(PoseStack pose, ItemStack stack, float partial) {
        if (!ClientConfig.VIEW_MODEL_MOTION.get() || !hangs(stack)) return;
        float sx = Mth.lerp(partial, oSwingX, swingX), sz = Mth.lerp(partial, oSwingZ, swingZ);
        pose.translate(0, 0.1f, 0);   // pivot at the handle, above the grip
        pose.mulPose(Axis.XP.rotationDegrees(sx));
        pose.mulPose(Axis.ZP.rotationDegrees(sz));
        pose.translate(0, -0.1f, 0);
    }

    private static boolean hangs(ItemStack stack) {
        return stack.getItem() instanceof AncientLanternItem
                || stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof LanternBlock;
    }

    private ViewModel() {}
}
