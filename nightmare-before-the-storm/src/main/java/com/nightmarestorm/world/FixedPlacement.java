package com.nightmarestorm.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightmarestorm.core.ModWorldgen;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;

import java.util.Optional;

/** Places a structure in exactly one chunk — used for the campaign's landmarks. */
public final class FixedPlacement extends StructurePlacement {
    public static final MapCodec<FixedPlacement> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.INT.fieldOf("block_x").forGetter(p -> p.blockX),
            Codec.INT.fieldOf("block_z").forGetter(p -> p.blockZ),
            Codec.INT.optionalFieldOf("salt", 0).forGetter(p -> p.salt())
    ).apply(i, FixedPlacement::new));

    private final int blockX, blockZ;

    public FixedPlacement(int blockX, int blockZ, int salt) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1f, salt, Optional.empty());
        this.blockX = blockX;
        this.blockZ = blockZ;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int chunkX, int chunkZ) {
        return chunkX == (blockX >> 4) && chunkZ == (blockZ >> 4);
    }

    @Override public StructurePlacementType<?> type() { return ModWorldgen.FIXED_PLACEMENT.get(); }
}
