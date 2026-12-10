package com.nightmarestorm.block;

import com.mojang.serialization.MapCodec;
import com.nightmarestorm.core.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.BushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Otherworld flora (gloomcaps, wraithgrass, ember blooms). Some shed faint motes. */
public class GroundPlantBlock extends BushBlock {
    public static final MapCodec<GroundPlantBlock> CODEC = simpleCodec(p -> new GroundPlantBlock(p, 0));
    private static final VoxelShape SHAPE = Block.box(3, 0, 3, 13, 12, 13);
    private final int moteType;

    /** @param moteType 0 = none, 1 = ethereal motes, 2 = embers */
    public GroundPlantBlock(Properties props, int moteType) {
        super(props);
        this.moteType = moteType;
    }

    @Override protected MapCodec<? extends BushBlock> codec() { return CODEC; }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
        Vec3 off = state.getOffset(level, pos);
        return SHAPE.move(off.x, off.y, off.z);
    }

    @Override
    protected boolean mayPlaceOn(BlockState state, BlockGetter level, BlockPos pos) {
        return state.is(BlockTags.DIRT) || state.getBlock() instanceof Block b && (b.builtInRegistryHolder().key().location().getNamespace().equals("nightmarestorm") && state.isSolidRender(level, pos));
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (moteType == 0 || r.nextInt(14) != 0) return;
        SimpleParticleType type = moteType == 1 ? ModParticles.ETHEREAL_MOTE.get() : ModParticles.EMBER.get();
        level.addParticle(type, pos.getX() + 0.5 + (r.nextDouble() - 0.5) * 0.6, pos.getY() + 0.6, pos.getZ() + 0.5 + (r.nextDouble() - 0.5) * 0.6, 0, 0.01, 0);
    }
}
