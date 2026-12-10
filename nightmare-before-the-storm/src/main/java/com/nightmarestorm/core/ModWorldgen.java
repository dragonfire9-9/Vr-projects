package com.nightmarestorm.core;

import com.mojang.serialization.MapCodec;
import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.world.*;
import com.nightmarestorm.world.feature.DeadTreeFeature;
import com.nightmarestorm.world.feature.FloatingDebrisFeature;
import com.nightmarestorm.world.feature.SpireFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.util.KeyDispatchDataCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** World generation registries: biome source, terrain function, structures and features. */
public final class ModWorldgen {
    public static final ResourceKey<Level> OTHERWORLD = ResourceKey.create(Registries.DIMENSION, NightmareStorm.id("otherworld"));

    private static final DeferredRegister<MapCodec<? extends BiomeSource>> BIOME_SOURCES = DeferredRegister.create(Registries.BIOME_SOURCE, NightmareStorm.MODID);
    private static final DeferredRegister<MapCodec<? extends DensityFunction>> DENSITY = DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, NightmareStorm.MODID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES = DeferredRegister.create(Registries.STRUCTURE_TYPE, NightmareStorm.MODID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, NightmareStorm.MODID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS = DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, NightmareStorm.MODID);
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, NightmareStorm.MODID);

    public static final DeferredHolder<MapCodec<? extends BiomeSource>, MapCodec<RegionBiomeSource>> REGION_SOURCE =
            BIOME_SOURCES.register("regions", () -> RegionBiomeSource.CODEC);
    public static final DeferredHolder<MapCodec<? extends DensityFunction>, MapCodec<TerrainDensity>> TERRAIN =
            DENSITY.register("otherworld_terrain", () -> TerrainDensity.CODEC.codec());
    public static final DeferredHolder<StructureType<?>, StructureType<BlueprintStructure>> BLUEPRINT_STRUCTURE =
            STRUCTURES.register("blueprint", () -> () -> BlueprintStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> BLUEPRINT_PIECE =
            PIECES.register("blueprint", () -> (StructurePieceType.ContextlessType) (tag) -> new BlueprintPiece(null, tag));
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<FixedPlacement>> FIXED_PLACEMENT =
            PLACEMENTS.register("fixed", () -> () -> FixedPlacement.CODEC);

    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> DEAD_TREE = FEATURES.register("dead_tree", DeadTreeFeature::new);
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> CRIMSON_SPIKE = FEATURES.register("crimson_spike", () -> new SpireFeature(0));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> STORM_PILLAR = FEATURES.register("storm_pillar", () -> new SpireFeature(1));
    public static final DeferredHolder<Feature<?>, Feature<NoneFeatureConfiguration>> FLOATING_DEBRIS = FEATURES.register("floating_debris", FloatingDebrisFeature::new);

    public static void register(IEventBus bus) {
        BIOME_SOURCES.register(bus);
        DENSITY.register(bus);
        STRUCTURES.register(bus);
        PIECES.register(bus);
        PLACEMENTS.register(bus);
        FEATURES.register(bus);
    }

    private ModWorldgen() {}
}
