package com.nightmarestorm.world.blueprint;

import com.nightmarestorm.core.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BaseContainerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.*;

/**
 * Runtime backend: records the blueprint into an ordered queue, then places it a few thousand
 * blocks per tick (see BuildJobs) so building Ashgrave Manor never stalls the server.
 */
public final class QueuedBuildContext extends BuildContext {
    private final ServerLevel level;
    /** Latest write wins; insertion order is preserved so later passes overwrite earlier ones. */
    private final LinkedHashMap<BlockPos, BlockState> blocks = new LinkedHashMap<>();
    private final List<Runnable> afterBlocks = new ArrayList<>();

    public QueuedBuildContext(ServerLevel level, BlockPos origin, long seed) {
        super(origin, seed);
        this.level = level;
    }

    @Override
    protected void place(BlockPos p, BlockState state) {
        BlockPos key = p.immutable();
        blocks.remove(key);
        blocks.put(key, state);
    }

    @Override
    protected BlockState read(BlockPos p) {
        BlockState queued = blocks.get(p);
        return queued != null ? queued : level.getBlockState(p);
    }

    @Override
    protected void placeChest(BlockPos p, BlockState state, ResourceKey<LootTable> loot, List<ItemStack> items) {
        BlockPos key = p.immutable();
        place(key, state);
        afterBlocks.add(() -> {
            if (!level.getBlockState(key).is(state.getBlock())) level.setBlock(key, state, 2);
            if (loot != null) RandomizableContainer.setBlockEntityLootTable(level, random, key, loot);
            BlockEntity be = level.getBlockEntity(key);
            if (be instanceof BaseContainerBlockEntity c) for (int i = 0; i < items.size(); i++) c.setItem(i * 2 + 1, items.get(i).copy());
        });
    }

    @Override
    protected void spawn(BlockPos p, String kind) {
        BlockPos key = p.immutable();
        afterBlocks.add(() -> {
            EntityType<?> type = ModEntities.byStructureKind(kind);
            if (type == null) return;
            var e = type.create(level);
            if (e == null) return;
            e.moveTo(key.getX() + 0.5, key.getY(), key.getZ() + 0.5, random.nextFloat() * 360f, 0);
            if (e instanceof Mob mob) {
                mob.finalizeSpawn(level, level.getCurrentDifficultyAt(key), MobSpawnType.STRUCTURE, null);
                mob.setPersistenceRequired();
            }
            level.addFreshEntity(e);
        });
    }

    /** Converts the recording into a job; solid blocks first, then attachments (torches, doors), then extras. */
    public BuildJob toJob() {
        List<Map.Entry<BlockPos, BlockState>> solid = new ArrayList<>(), attached = new ArrayList<>();
        for (var e : blocks.entrySet()) {
            BlockState s = e.getValue();
            if (s.isAir() || s.isCollisionShapeFullBlock(level, e.getKey()) || s.is(Blocks.WATER)) solid.add(e);
            else attached.add(e);
        }
        solid.addAll(attached);
        return new BuildJob(level, solid, afterBlocks);
    }

    public static final class BuildJob {
        private final ServerLevel level;
        private final List<Map.Entry<BlockPos, BlockState>> ops;
        private final List<Runnable> after;
        private int cursor;
        private Runnable onComplete = () -> {};

        BuildJob(ServerLevel level, List<Map.Entry<BlockPos, BlockState>> ops, List<Runnable> after) {
            this.level = level;
            this.ops = ops;
            this.after = after;
        }

        public BuildJob onComplete(Runnable r) { this.onComplete = r; return this; }
        public ServerLevel level() { return level; }
        public float progress() { return ops.isEmpty() ? 1f : (float) cursor / ops.size(); }

        /** @return true when finished */
        public boolean step(int budget) {
            int end = Math.min(ops.size(), cursor + budget);
            for (; cursor < end; cursor++) {
                var e = ops.get(cursor);
                level.setBlock(e.getKey(), e.getValue(), 2 | 16);
            }
            if (cursor >= ops.size()) {
                after.forEach(Runnable::run);
                onComplete.run();
                return true;
            }
            return false;
        }

        /** Places everything immediately (used by GameTests). */
        public void finishNow() { while (!step(100_000)) { } }
    }
}
