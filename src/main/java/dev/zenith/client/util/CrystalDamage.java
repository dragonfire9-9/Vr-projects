package dev.zenith.client.util;

import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;

/**
 * End-crystal explosion damage estimator. Matches vanilla
 * {@link Explosion#getExposure} for geometry; armor/enchants collapsed into a
 * flat damage-reduction coefficient to keep this independent of the Yarn
 * enchantment-helper signature that drifts between MC patch versions.
 * Returns a conservative lower bound.
 */
public final class CrystalDamage {
    public static final float POWER = 6.0f;
    public static final float RADIUS = POWER * 2.0f;

    public static float calc(LivingEntity target, Vec3d crystalPos, World world) {
        if (target == null || world == null) return 0f;
        double dist = target.getPos().distanceTo(crystalPos);
        if (dist > RADIUS) return 0f;
        double exposure = Explosion.getExposure(crystalPos, target);
        double rel = 1.0 - (dist / RADIUS);
        float base = (float)(((rel * exposure) * (rel * exposure) + (rel * exposure)) * 7.0 * POWER + 1.0);

        // Armor: subtract a fraction derived from armor points.
        float armor = (float) target.getArmor();
        float toughness = (float) target.getAttributeValue(net.minecraft.entity.attribute.EntityAttributes.GENERIC_ARMOR_TOUGHNESS);
        float dmgAfterArmor = base * (1 - Math.min(20f,
                Math.max(armor / 5f, armor - base / (2f + toughness / 4f))) / 25f);

        if (target instanceof PlayerEntity p) {
            dmgAfterArmor = Math.max(0, dmgAfterArmor - p.getAbsorptionAmount());
        }
        return Math.max(0, dmgAfterArmor);
    }

    public static boolean canPlaceCrystal(World world, BlockPos base) {
        BlockState baseState = world.getBlockState(base);
        if (!(baseState.isOf(Blocks.OBSIDIAN) || baseState.isOf(Blocks.BEDROCK))) return false;
        BlockPos up = base.up();
        if (!world.getBlockState(up).isAir()) return false;
        if (!world.getBlockState(up.up()).isAir()) return false;
        Vec3d c = Vec3d.ofCenter(up);
        return world.getOtherEntities(null, new net.minecraft.util.math.Box(c.add(-0.5,0,-0.5), c.add(0.5,2,0.5))).isEmpty();
    }

    public static float yaw(Vec3d from, Vec3d to) {
        double dx = to.x - from.x, dz = to.z - from.z;
        return MathHelper.wrapDegrees((float)(MathHelper.atan2(dz, dx) * (180f / Math.PI)) - 90f);
    }
    public static float pitch(Vec3d from, Vec3d to) {
        double dx = to.x - from.x, dz = to.z - from.z, dy = to.y - from.y;
        double h = Math.sqrt(dx*dx + dz*dz);
        return MathHelper.wrapDegrees((float)(-MathHelper.atan2(dy, h) * (180f / Math.PI)));
    }

    private CrystalDamage() {}
}
