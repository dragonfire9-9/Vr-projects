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
 * Black ritual candle. When lit it wards an 8-block radius: lesser creatures refuse to enter,
 * and the warmth slowly clears Distortion from players standing nearby (see injury.InjuryEvents).
 */
public class RitualCandleBlock extends Block {
    public static final BooleanProperty LIT = BlockStateProperties.LIT;
    public static final int WARD_RADIUS = 8;
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 9, 11);

    public RitualCandleBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(LIT, true));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(LIT); }
    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            boolean lit = !state.getValue(LIT);
            level.setBlock(pos, state.setValue(LIT, lit), 3);
            level.playSound(null, pos, lit ? ModSounds.CANDLE_IGNITE.get() : net.minecraft.sounds.SoundEvents.CANDLE_EXTINGUISH, SoundSource.BLOCKS, 0.7f, 1.0f);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (!state.getValue(LIT)) return;
        if (r.nextInt(2) == 0) level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5, 0, 0, 0);
        if (r.nextInt(6) == 0) {
            double a = r.nextDouble() * Math.PI * 2, d = 1 + r.nextDouble() * 2.5;
            level.addParticle(ModParticles.RUNE.get(), pos.getX() + 0.5 + Math.cos(a) * d, pos.getY() + 0.1, pos.getZ() + 0.5 + Math.sin(a) * d, 0, 0.015, 0);
        }
    }

    /** True if a lit ritual candle is within the ward radius of {@code pos}. Cheap bounded scan. */
    public static boolean isWarded(Level level, BlockPos pos) {
        for (BlockPos p : BlockPos.betweenClosed(pos.offset(-WARD_RADIUS, -3, -WARD_RADIUS), pos.offset(WARD_RADIUS, 3, WARD_RADIUS))) {
            BlockState s = level.getBlockState(p);
            if (s.getBlock() instanceof RitualCandleBlock && s.getValue(LIT)) return true;
        }
        return false;
    }
}
