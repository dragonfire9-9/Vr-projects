package com.nightmarestorm.world.feature;

import com.nightmarestorm.core.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/**
 * Tapering rock spires. Variant 0: crimson spikes with glowing veins (Crimson Expanse).
 * Variant 1: storm-basalt pillars capped with storm glass (Eye of the Storm outskirts).
 */
public final class SpireFeature extends Feature<NoneFeatureConfiguration> {
    private final int variant;

    public SpireFeature(int variant) {
        super(NoneFeatureConfiguration.CODEC);
        this.variant = variant;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos base = ctx.origin();
        if (!level.getBlockState(base.below()).isSolid()) return false;
        int height = variant == 0 ? 6 + r.nextInt(14) : 8 + r.nextInt(12);
        double radius = variant == 0 ? 1.5 + r.nextDouble() * 1.8 : 1.2 + r.nextDouble();
        double tiltX = (r.nextDouble() - 0.5) * 0.35, tiltZ = (r.nextDouble() - 0.5) * 0.35;
        for (int y = -2; y < height; y++) {
            double t = Math.max(0, (double) y / height);
            double rad = radius * (1 - t * 0.9);
            int ir = (int) Math.ceil(rad);
            double cx = tiltX * y, cz = tiltZ * y;
            for (int dx = -ir; dx <= ir; dx++)
                for (int dz = -ir; dz <= ir; dz++) {
                    double ddx = dx - cx, ddz = dz - cz;
                    if (ddx * ddx + ddz * ddz > rad * rad + 0.3) continue;
                    BlockPos p = base.offset((int) Math.round(dx), y, (int) Math.round(dz));
                    level.setBlock(p, pick(r, y, height), 2);
                }
        }
        return true;
    }

    private BlockState pick(RandomSource r, int y, int height) {
        if (variant == 0) {
            return r.nextInt(7) == 0 ? ModBlocks.VEINED_CRIMSON_ROCK.get().defaultBlockState() : ModBlocks.CRIMSON_ROCK.get().defaultBlockState();
        }
        if (y >= height - 2) return ModBlocks.STORM_GLASS.get().defaultBlockState();
        return ModBlocks.STORM_BASALT.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS, Direction.Axis.Y);
    }
}
