package com.nightmarestorm.block;

import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Tall standing candelabra. In the Widow's arena these are the core mechanic:
 * the Widow can only be harmed while she stands in candlelight, and her scream snuffs them.
 */
public class CandelabraBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    private static final VoxelShape SHAPE = Block.box(4, 0, 4, 12, 16, 12);

    public CandelabraBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, false));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!state.getValue(LIT)) {
            if (!level.isClientSide) setLit(level, pos, state, true);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return InteractionResult.PASS;
    }

    public static void setLit(Level level, BlockPos pos, BlockState state, boolean lit) {
        level.setBlock(pos, state.setValue(LIT, lit), 3);
        level.playSound(null, pos, lit ? ModSounds.CANDLE_IGNITE.get() : net.minecraft.sounds.SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.8f, 0.9f + level.random.nextFloat() * 0.2f);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LIT)) return;
        double[][] wicks = {{0.5, 1.05, 0.5}, {0.22, 0.9, 0.5}, {0.78, 0.9, 0.5}};
        for (double[] w : wicks) {
            if (r.nextInt(3) == 0) level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + w[0], pos.getY() + w[1], pos.getZ() + w[2], 0, 0, 0);
        }
        if (r.nextInt(12) == 0) level.addParticle(ModParticles.EMBER.get(), pos.getX() + 0.5, pos.getY() + 1.1, pos.getZ() + 0.5, 0, 0.01, 0);
    }
}
