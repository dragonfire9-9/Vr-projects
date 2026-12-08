package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.core.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;

/** Worldgen backend: only writes inside the chunk currently being decorated. */
public final class ChunkBuildContext extends BuildContext {
    private final WorldGenLevel level;
    private final BoundingBox clip;

    public ChunkBuildContext(WorldGenLevel level, BoundingBox clip, BlockPos origin, long seed) {
        super(origin, seed);
        this.level = level;
        this.clip = clip;
    }

    @Override
    protected void place(BlockPos p, BlockState state) {
        if (clip.isInside(p)) level.setBlock(p, state, 2);
    }

    @Override
    protected BlockState read(BlockPos p) {
        return level.getBlockState(p);
    }

    @Override
    protected void placeChest(BlockPos p, BlockState state, ResourceKey<LootTable> loot, List<ItemStack> items) {
        if (!clip.isInside(p)) return;
        level.setBlock(p, state, 2);
        if (loot != null) RandomizableContainer.setBlockEntityLootTable(level, random, p, loot);
        BlockEntity be = level.getBlockEntity(p);
        if (be instanceof BaseContainerBlockEntity c) for (int i = 0; i < items.size(); i++) c.setItem(i * 2 + 1, items.get(i).copy());
    }

    @Override
    protected void spawn(BlockPos p, String kind) {
        if (!clip.isInside(p)) return;
        EntityType<?> type = ModEntities.byStructureKind(kind);
        if (type == null) return;
        var e = type.create(level.getLevel());
        if (e == null) return;
        e.moveTo(p.getX() + 0.5, p.getY(), p.getZ() + 0.5, random.nextFloat() * 360f, 0);
        if (e instanceof Mob mob) {
            mob.finalizeSpawn(level, level.getCurrentDifficultyAt(p), MobSpawnType.STRUCTURE, null);
            mob.setPersistenceRequired();
        }
        level.addFreshEntityWithPassengers(e);
    }
}
