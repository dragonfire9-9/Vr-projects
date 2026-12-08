package com.nightmarestorm.world.feature;

import com.nightmarestorm.core.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Enormous leafless trees: a thick leaning trunk (2x2 for the giants) that forks into
 * gnarled branches which droop at the tips. Recursion is bounded; all writes stay near origin.
 */
public final class DeadTreeFeature extends Feature<NoneFeatureConfiguration> {
    public DeadTreeFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        BlockPos base = ctx.origin();
        RandomSource r = ctx.random();
        BlockState below = level.getBlockState(base.below());
        if (!below.is(ModBlocks.PALE_SOIL.get()) && !below.is(ModBlocks.ASHEN_DIRT.get()) && !below.is(ModBlocks.SILT.get())) return false;
        boolean giant = r.nextInt(4) == 0;
        int height = giant ? 16 + r.nextInt(10) : 7 + r.nextInt(7);
        double leanX = (r.nextDouble() - 0.5) * 0.5, leanZ = (r.nextDouble() - 0.5) * 0.5;
        double x = base.getX() + 0.5, z = base.getZ() + 0.5;
        int y = base.getY();
        // roots
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (r.nextInt(3) > 0) {
                BlockPos rp = base.relative(d, giant ? 2 : 1);
                for (int i = 0; i < 2; i++) if (level.getBlockState(rp.below(i)).canBeReplaced()) set(level, rp.below(i), log(Direction.Axis.Y));
            }
        }
        for (int i = 0; i < height; i++) {
            BlockPos p = BlockPos.containing(x, y + i, z);
            set(level, p, log(Direction.Axis.Y));
            if (giant) {
                set(level, p.east(), log(Direction.Axis.Y));
                set(level, p.south(), log(Direction.Axis.Y));
                set(level, p.south().east(), log(Direction.Axis.Y));
            }
            x += leanX * (i > height / 3 ? 1 : 0.2);
            z += leanZ * (i > height / 3 ? 1 : 0.2);
            if (i > height / 2 && r.nextInt(4) == 0) branch(level, r, new double[]{x, y + i, z}, r.nextDouble() * Math.PI * 2, giant ? 7 : 4, 2);
        }
        BlockPos top = BlockPos.containing(x, y + height, z);
        int forks = giant ? 4 : 2 + r.nextInt(2);
        for (int f = 0; f < forks; f++) branch(level, r, new double[]{top.getX() + 0.5, top.getY(), top.getZ() + 0.5}, r.nextDouble() * Math.PI * 2, giant ? 9 : 5, 2);
        return true;
    }

    private void branch(WorldGenLevel level, RandomSource r, double[] start, double yaw, int length, int depth) {
        double x = start[0], y = start[1], z = start[2];
        double pitch = 0.5 + r.nextDouble() * 0.5;
        for (int i = 0; i < length; i++) {
            x += Math.cos(yaw) * 0.9;
            z += Math.sin(yaw) * 0.9;
            y += Math.sin(pitch) * 0.8;
            pitch -= 0.18; // tips droop
            yaw += (r.nextDouble() - 0.5) * 0.6;
            BlockPos p = BlockPos.containing(x, y, z);
            if (Math.abs(p.getX() - start[0]) > 14 || Math.abs(p.getZ() - start[2]) > 14) return;
            Direction.Axis axis = Math.abs(Math.cos(yaw)) > Math.abs(Math.sin(yaw)) ? Direction.Axis.X : Direction.Axis.Z;
            set(level, p, log(Mth.abs((float) pitch) > 0.7 ? Direction.Axis.Y : axis));
            if (depth > 0 && i > 1 && r.nextInt(4) == 0) branch(level, r, new double[]{x, y, z}, yaw + (r.nextBoolean() ? 0.9 : -0.9), length / 2, depth - 1);
        }
    }

    private static BlockState log(Direction.Axis axis) {
        return ModBlocks.DEADWOOD_LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    private static void set(WorldGenLevel level, BlockPos p, BlockState s) {
        BlockState cur = level.getBlockState(p);
        if (cur.isAir() || cur.canBeReplaced()) level.setBlock(p, s, 2);
    }
}
