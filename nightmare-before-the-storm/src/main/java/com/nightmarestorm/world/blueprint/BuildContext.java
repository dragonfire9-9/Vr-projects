package com.nightmarestorm.world.blueprint;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;

import java.util.List;

/**
 * Drawing surface for {@link Blueprint}s in local coordinates (origin = centre of the ground floor).
 * Implementations either clip to a worldgen chunk or queue blocks for tick-batched placement.
 * The random source is seeded from the structure origin, so every chunk sees identical decisions.
 */
public abstract class BuildContext {
    public final RandomSource random;
    protected final BlockPos origin;

    protected BuildContext(BlockPos origin, long seed) {
        this.origin = origin;
        this.random = RandomSource.create(seed);
    }

    // ---- primitives implemented per backend ----
    protected abstract void place(BlockPos worldPos, BlockState state);
    protected abstract BlockState read(BlockPos worldPos);
    protected abstract void placeChest(BlockPos worldPos, BlockState state, ResourceKey<LootTable> loot, List<ItemStack> items);
    protected abstract void spawn(BlockPos worldPos, String kind);

    public BlockPos world(int x, int y, int z) { return origin.offset(x, y, z); }

    public void set(int x, int y, int z, BlockState s) { place(world(x, y, z), s); }
    public void set(int x, int y, int z, Block b) { set(x, y, z, b.defaultBlockState()); }
    public BlockState get(int x, int y, int z) { return read(world(x, y, z)); }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        for (int x = Math.min(x1, x2); x <= Math.max(x1, x2); x++)
            for (int y = Math.min(y1, y2); y <= Math.max(y1, y2); y++)
                for (int z = Math.min(z1, z2); z <= Math.max(z1, z2); z++) set(x, y, z, s);
    }

    public void fill(int x1, int y1, int z1, int x2, int y2, int z2, Block b) { fill(x1, y1, z1, x2, y2, z2, b.defaultBlockState()); }

    public void air(int x1, int y1, int z1, int x2, int y2, int z2) { fill(x1, y1, z1, x2, y2, z2, Blocks.AIR); }

    /** Outer walls of a box (no floor/ceiling). */
    public void walls(int x1, int y1, int z1, int x2, int y2, int z2, BlockState s) {
        fill(x1, y1, z1, x2, y2, z1, s);
        fill(x1, y1, z2, x2, y2, z2, s);
        fill(x1, y1, z1, x1, y2, z2, s);
        fill(x2, y1, z1, x2, y2, z2, s);
    }

    /** Fills a ring/disc in the XZ plane. */
    public void disc(int cx, int y, int cz, double rOuter, double rInner, BlockState s) {
        int r = (int) Math.ceil(rOuter);
        for (int x = -r; x <= r; x++)
            for (int z = -r; z <= r; z++) {
                double d = Math.sqrt(x * x + z * z);
                if (d <= rOuter && d >= rInner) set(cx + x, y, cz + z, s);
            }
    }

    public void cylinder(int cx, int y1, int cz, int y2, double rOuter, double rInner, BlockState s) {
        for (int y = y1; y <= y2; y++) disc(cx, y, cz, rOuter, rInner, s);
    }

    /** Extends a foundation pillar downwards from y until it meets solid ground (max 24 blocks). */
    public void foundation(int x, int y, int z, BlockState s) {
        for (int i = 0; i < 24; i++) {
            BlockState here = get(x, y - i, z);
            if (i > 0 && here.isSolid() && !here.is(Blocks.WATER)) return;
            set(x, y - i, z, s);
        }
    }

    public void foundationArea(int x1, int z1, int x2, int z2, int y, BlockState s) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) foundation(x, y, z, s);
    }

    /** Randomly removes blocks in a region (ruin / decay pass). */
    public void decay(int x1, int y1, int z1, int x2, int y2, int z2, float chance, BlockState replacement) {
        for (int x = x1; x <= x2; x++)
            for (int y = y1; y <= y2; y++)
                for (int z = z1; z <= z2; z++)
                    if (random.nextFloat() < chance && decayable(get(x, y, z))) set(x, y, z, replacement);
    }

    /** Weathering never eats what the player needs to use: ladders, doors, containers and the like. */
    private static boolean decayable(BlockState s) {
        if (s.isAir() || s.hasBlockEntity()) return false;
        if (s.is(net.minecraft.tags.BlockTags.CLIMBABLE) || s.is(net.minecraft.tags.BlockTags.DOORS)
                || s.is(net.minecraft.tags.BlockTags.TRAPDOORS) || s.is(net.minecraft.tags.BlockTags.BEDS)) return false;
        return !(s.getBlock() instanceof com.nightmarestorm.block.VigilLanternBlock);
    }

    public void stairs(int x, int y, int z, Block stair, Direction facing, boolean upsideDown) {
        set(x, y, z, stair.defaultBlockState().setValue(StairBlock.FACING, facing).setValue(StairBlock.HALF, upsideDown ? Half.TOP : Half.BOTTOM));
    }

    public void slab(int x, int y, int z, Block slab, boolean top) {
        set(x, y, z, slab.defaultBlockState().setValue(SlabBlock.TYPE, top ? SlabType.TOP : SlabType.BOTTOM));
    }

    public void facing(int x, int y, int z, Block b, Direction d) {
        BlockState s = b.defaultBlockState();
        if (s.hasProperty(HorizontalDirectionalBlock.FACING)) s = s.setValue(HorizontalDirectionalBlock.FACING, d);
        set(x, y, z, s);
    }

    public void door(int x, int y, int z, Block door, Direction facing) {
        BlockState s = door.defaultBlockState().setValue(DoorBlock.FACING, facing);
        set(x, y, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER));
        set(x, y + 1, z, s.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER));
    }

    /** Bed whose head points toward {@code facing}. */
    public void bed(int x, int y, int z, Block bed, Direction facing) {
        BlockState s = bed.defaultBlockState().setValue(BedBlock.FACING, facing);
        set(x, y, z, s.setValue(BedBlock.PART, BedPart.FOOT));
        set(x + facing.getStepX(), y, z + facing.getStepZ(), s.setValue(BedBlock.PART, BedPart.HEAD));
    }

    public void chest(int x, int y, int z, Direction facing, ResourceKey<LootTable> loot) {
        placeChest(world(x, y, z), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), loot, List.of());
    }

    public void chestWith(int x, int y, int z, Direction facing, List<ItemStack> items) {
        placeChest(world(x, y, z), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing), null, items);
    }

    public void barrel(int x, int y, int z, ResourceKey<LootTable> loot) {
        placeChest(world(x, y, z), Blocks.BARREL.defaultBlockState(), loot, List.of());
    }

    public void entity(int x, int y, int z, String kind) { spawn(world(x, y, z), kind); }

    public boolean chance(float p) { return random.nextFloat() < p; }
    public float random() { return random.nextFloat(); }

    public <T> T pick(List<T> options) { return options.get(random.nextInt(options.size())); }
}
