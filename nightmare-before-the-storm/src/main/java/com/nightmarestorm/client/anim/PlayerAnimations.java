package com.nightmarestorm.client.anim;

import com.nightmarestorm.client.ClientState;
import com.nightmarestorm.config.ClientConfig;
import com.nightmarestorm.core.ModEffects;
import com.nightmarestorm.injury.Limb;
import com.nightmarestorm.item.AncientLanternItem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Procedural micro-animation layered onto the vanilla player pose: breathing, glancing when
 * afraid, a limp when fractured, trembling hands under terror, a raised lantern, and the hanging,
 * spectral stillness of a severed arm (hidden from the model; spectral wisps are drawn elsewhere).
 */
public final class PlayerAnimations {
    public static void apply(HumanoidModel<?> m, LivingEntity e, float limbSwing, float limbAmount, float age) {
        if (!(e instanceof Player p)) return;
        boolean self = p == Minecraft.getInstance().player;

        // Breathing: faster when frightened or hurt.
        float dread = self ? ClientState.dread / 100f : 0f;
        float rate = 0.08f + dread * 0.08f + (p.getHealth() < 6 ? 0.06f : 0);
        float breath = Mth.sin(age * rate);
        m.body.xRot += breath * 0.015f;
        m.head.xRot += breath * 0.02f;
        m.rightArm.zRot += breath * 0.02f;
        m.leftArm.zRot -= breath * 0.02f;

        // Fracture: a limp on the right leg and a lean.
        if (p.hasEffect(ModEffects.FRACTURED)) {
            float step = Mth.cos(limbSwing * 0.6662f);
            m.rightLeg.xRot *= 0.45f;
            m.body.zRot += step * limbAmount * 0.08f;
            m.head.zRot += step * limbAmount * 0.05f;
        }

        // Terror: shaking hands and quick glances over the shoulder.
        if (p.hasEffect(ModEffects.TERROR)) {
            float jitter = Mth.sin(age * 2.3f) * 0.035f + Mth.sin(age * 3.7f) * 0.02f;
            m.rightArm.xRot += jitter;
            m.leftArm.xRot -= jitter;
            m.head.yRot += Mth.sin(age * 0.05f) > 0.92f ? 0.6f : 0f;
        }

        // Bleeding: hold the wound.
        if (p.hasEffect(ModEffects.BLEEDING) && !p.isUsingItem() && p.getMainHandItem().isEmpty()) {
            m.leftArm.xRot = -0.9f;
            m.leftArm.yRot = 0.6f;
        }

        // Lantern: raised high in the right hand when held up.
        if (AncientLanternItem.isRaised(p)) {
            m.rightArm.xRot = -2.0f + breath * 0.03f;
            m.rightArm.zRot = -0.15f;
        } else if (AncientLanternItem.isCarrying(p) && p.getMainHandItem().getItem() instanceof AncientLanternItem) {
            m.rightArm.xRot = m.rightArm.xRot * 0.5f - 0.35f;
        }

        // Severed limbs (only known for the local player): the arm hangs out of view.
        if (self) {
            if (ClientState.severed(Limb.RIGHT_ARM)) m.rightArm.visible = false;
            if (ClientState.severed(Limb.LEFT_ARM)) m.leftArm.visible = false;
            if (ClientState.severed(Limb.LEGS)) {
                m.rightLeg.xRot *= 0.3f;
                m.leftLeg.xRot *= 0.3f;
                m.body.xRot += 0.25f;
            }
        }

        // Head bob reduction: keep the look stable if the player turned head bob off.
        if (!ClientConfig.HEAD_BOB.get()) m.head.zRot = 0;
        m.hat.copyFrom(m.head);
    }

    /** Called before setupAnim so the visibility flags from last frame never stick. */
    public static void reset(HumanoidModel<?> m) {
        m.rightArm.visible = true;
        m.leftArm.visible = true;
    }

    private PlayerAnimations() {}
}
