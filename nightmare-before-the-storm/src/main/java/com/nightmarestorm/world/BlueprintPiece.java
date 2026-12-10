package com.nightmarestorm.world;

import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.world.blueprint.Blueprint;
import com.nightmarestorm.world.blueprint.Blueprints;
import com.nightmarestorm.world.blueprint.ChunkBuildContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;

/** One blueprint instance. postProcess re-runs the blueprint clipped to each chunk it touches. */
public final class BlueprintPiece extends StructurePiece {
    private final String blueprint;
    private final BlockPos origin;
    private final long seed;

    public BlueprintPiece(String blueprint, BlockPos origin, long seed) {
        super(ModWorldgen.BLUEPRINT_PIECE.get(), 0, boundsOf(blueprint, origin));
        this.blueprint = blueprint;
        this.origin = origin;
        this.seed = seed;
    }

    public BlueprintPiece(StructurePieceSerializationContext ctx, CompoundTag tag) {
        super(ModWorldgen.BLUEPRINT_PIECE.get(), tag);
        this.blueprint = tag.getString("bp");
        this.origin = BlockPos.of(tag.getLong("origin"));
        this.seed = tag.getLong("seed");
    }

    private static BoundingBox boundsOf(String id, BlockPos o) {
        Blueprint bp = Blueprints.get(id);
        int[] b = bp == null ? new int[]{0, 0, 0, 0, 0, 0} : bp.bounds();
        return new BoundingBox(o.getX() + b[0], o.getY() + b[1], o.getZ() + b[2], o.getX() + b[3], o.getY() + b[4], o.getZ() + b[5]);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext ctx, CompoundTag tag) {
        tag.putString("bp", blueprint);
        tag.putLong("origin", origin.asLong());
        tag.putLong("seed", seed);
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager mgr, ChunkGenerator gen, RandomSource random, BoundingBox chunkBox, ChunkPos chunkPos, BlockPos pivot) {
        Blueprint bp = Blueprints.get(blueprint);
        if (bp != null) bp.build(new ChunkBuildContext(level, chunkBox, origin, seed));
    }
}
