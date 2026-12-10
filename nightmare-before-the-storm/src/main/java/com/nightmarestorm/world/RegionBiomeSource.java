package com.nightmarestorm.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;

import java.util.stream.Stream;

/** Assigns Otherworld biomes from the fixed {@link RegionMap} geography. */
public final class RegionBiomeSource extends BiomeSource {
    public static final MapCodec<RegionBiomeSource> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Biome.CODEC.fieldOf("forest").forGetter(s -> s.forest),
            Biome.CODEC.fieldOf("drowned").forGetter(s -> s.drowned),
            Biome.CODEC.fieldOf("cathedral").forGetter(s -> s.cathedral),
            Biome.CODEC.fieldOf("crimson").forGetter(s -> s.crimson),
            Biome.CODEC.fieldOf("eye").forGetter(s -> s.eye)
    ).apply(i, RegionBiomeSource::new));

    private final Holder<Biome> forest, drowned, cathedral, crimson, eye;

    public RegionBiomeSource(Holder<Biome> forest, Holder<Biome> drowned, Holder<Biome> cathedral, Holder<Biome> crimson, Holder<Biome> eye) {
        this.forest = forest;
        this.drowned = drowned;
        this.cathedral = cathedral;
        this.crimson = crimson;
        this.eye = eye;
    }

    @Override protected MapCodec<? extends BiomeSource> codec() { return CODEC; }

    @Override protected Stream<Holder<Biome>> collectPossibleBiomes() { return Stream.of(forest, drowned, cathedral, crimson, eye); }

    @Override
    public Holder<Biome> getNoiseBiome(int qx, int qy, int qz, Climate.Sampler sampler) {
        return switch (RegionMap.regionAt(qx << 2, qz << 2)) {
            case FOREST -> forest;
            case DROWNED -> drowned;
            case CATHEDRAL -> cathedral;
            case CRIMSON -> crimson;
            case EYE -> eye;
        };
    }
}
