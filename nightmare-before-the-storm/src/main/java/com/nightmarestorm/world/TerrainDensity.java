package com.nightmarestorm.world;

import com.mojang.serialization.MapCodec;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.world.level.levelgen.DensityFunction;

/** Density function exposing {@link RegionMap#density} to the noise router ("nightmarestorm:otherworld_terrain"). */
public final class TerrainDensity implements DensityFunction.SimpleFunction {
    public static final TerrainDensity INSTANCE = new TerrainDensity();
    public static final KeyDispatchDataCodec<TerrainDensity> CODEC = KeyDispatchDataCodec.of(MapCodec.unit(INSTANCE));

    @Override public double compute(FunctionContext ctx) { return RegionMap.density(ctx.blockX(), ctx.blockY(), ctx.blockZ()); }
    @Override public double minValue() { return -1.5; }
    @Override public double maxValue() { return 5.5; }
    @Override public KeyDispatchDataCodec<? extends DensityFunction> codec() { return CODEC; }
}
