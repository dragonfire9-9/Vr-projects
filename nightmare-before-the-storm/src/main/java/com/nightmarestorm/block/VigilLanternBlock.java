package com.nightmarestorm.block;

import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A lantern on an iron post that someone keeps lit. Using it makes it your respawn point in the Otherworld. */
public class VigilLanternBlock extends Block {
    private static final VoxelShape SHAPE = Block.box(5, 0, 5, 11, 16, 11);

    public VigilLanternBlock(Properties props) { super(props); }

    @Override protected VoxelShape getShape(BlockState s, BlockGetter l, BlockPos p, CollisionContext c) { return SHAPE; }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer sp) {
            sp.setRespawnPosition(level.dimension(), pos.above(), sp.getYRot(), true, false);
            level.playSound(null, pos, ModSounds.CANDLE_IGNITE.get(), SoundSource.BLOCKS, 1f, 0.6f);
            sp.displayClientMessage(Component.translatable("block.nightmarestorm.vigil_lantern.bound").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(5) == 0) level.addParticle(ModParticles.EMBER.get(), pos.getX() + 0.5, pos.getY() + 0.9, pos.getZ() + 0.5, 0, 0.02, 0);
    }
}
