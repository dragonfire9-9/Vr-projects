package com.nightmarestorm.world.feature;

import com.nightmarestorm.core.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Chunks of earth hanging in the air — reality coming apart near the Storm. */
public final class FloatingDebrisFeature extends Feature<NoneFeatureConfiguration> {
    public FloatingDebrisFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> ctx) {
        WorldGenLevel level = ctx.level();
        RandomSource r = ctx.random();
        BlockPos c = ctx.origin().above(8 + r.nextInt(22));
        double rad = 1.5 + r.nextDouble() * 2.5;
        int ir = (int) Math.ceil(rad);
        boolean crimson = level.getBiome(c).unwrapKey().map(k -> k.location().getPath().contains("crimson")).orElse(false);
        BlockState top = crimson ? ModBlocks.CRIMSON_CRUST.get().defaultBlockState() : ModBlocks.ASHEN_DIRT.get().defaultBlockState();
        BlockState body = crimson ? ModBlocks.CRIMSON_ROCK.get().defaultBlockState() : ModBlocks.STORM_BASALT.get().defaultBlockState();
        for (int dx = -ir; dx <= ir; dx++)
            for (int dz = -ir; dz <= ir; dz++)
                for (int dy = -ir * 2; dy <= 0; dy++) {
                    // inverted cone: wide on top, pointed underneath
                    double allowed = rad * (1 + dy / (rad * 2.2));
                    if (dx * dx + dz * dz > allowed * allowed) continue;
                    level.setBlock(c.offset(dx, dy, dz), dy == 0 ? top : body, 2);
                }
        return true;
    }
}
