package com.nightmarestorm.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.world.blueprint.Blueprint;
import com.nightmarestorm.world.blueprint.Blueprints;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;

import java.util.Optional;

/**
 * A structure generated from a code {@link Blueprint}. With {@code landmark=true} the origin
 * snaps to the landmark platform height from {@link RegionMap}, so story code can find it exactly.
 */
public final class BlueprintStructure extends Structure {
    public static final MapCodec<BlueprintStructure> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            settingsCodec(i),
            Codec.STRING.fieldOf("blueprint").forGetter(s -> s.blueprint),
            Codec.BOOL.optionalFieldOf("landmark", false).forGetter(s -> s.landmark),
            Codec.INT.optionalFieldOf("y_offset", 0).forGetter(s -> s.yOffset)
    ).apply(i, BlueprintStructure::new));

    private final String blueprint;
    private final boolean landmark;
    private final int yOffset;

    public BlueprintStructure(StructureSettings settings, String blueprint, boolean landmark, int yOffset) {
        super(settings);
        this.blueprint = blueprint;
        this.landmark = landmark;
        this.yOffset = yOffset;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext ctx) {
        Blueprint bp = Blueprints.get(blueprint);
        if (bp == null) return Optional.empty();
        BlockPos pos;
        if (landmark) {
            BlockPos lm = Blueprints.landmarkFor(blueprint);
            pos = RegionMap.landmark(lm);
        } else {
            int x = ctx.chunkPos().getMiddleBlockX(), z = ctx.chunkPos().getMiddleBlockZ();
            int y = ctx.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, ctx.heightAccessor(), ctx.randomState());
            if (y <= RegionMap.SEA_LEVEL - 2 && !blueprint.startsWith("drowned")) return Optional.empty();
            pos = new BlockPos(x, Math.max(y, RegionMap.SEA_LEVEL - 1), z);
        }
        BlockPos origin = pos.above(yOffset);
        return Optional.of(new GenerationStub(origin, builder -> builder.addPiece(new BlueprintPiece(blueprint, origin, ctx.seed() ^ origin.asLong()))));
    }

    @Override public StructureType<?> type() { return ModWorldgen.BLUEPRINT_STRUCTURE.get(); }
}
