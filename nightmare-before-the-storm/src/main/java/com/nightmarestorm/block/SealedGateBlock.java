package com.nightmarestorm.block;

import com.nightmarestorm.core.ModParticles;
import com.nightmarestorm.core.ModSounds;
import com.nightmarestorm.item.KeyItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Set;

/**
 * Wrought-iron and sigil seal. Unbreakable; dissolves (with every connected seal of the same key)
 * when the matching {@link KeyItem} is used on it. This is how the campaign gates progress.
 */
public class SealedGateBlock extends Block {
    public static final EnumProperty<GateKey> KEY = EnumProperty.create("key", GateKey.class);

    public SealedGateBlock(Properties props) {
        super(props);
        registerDefaultState(stateDefinition.any().setValue(KEY, GateKey.ASHGRAVE));
    }

    @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> b) { b.add(KEY); }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (stack.getItem() instanceof KeyItem key && key.opens() == state.getValue(KEY)) {
            if (!level.isClientSide) unseal((ServerLevel) level, pos, state.getValue(KEY));
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            player.displayClientMessage(Component.translatable("block.nightmarestorm.sealed_gate.locked." + state.getValue(KEY).getSerializedName())
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Flood-fills connected seals of the same key (bounded to 256 blocks) and dissolves them. */
    public static int unseal(ServerLevel level, BlockPos origin, GateKey key) {
        Set<BlockPos> seen = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        queue.add(origin.immutable());
        int removed = 0;
        while (!queue.isEmpty() && seen.size() < 256) {
            BlockPos p = queue.poll();
            if (!seen.add(p)) continue;
            BlockState s = level.getBlockState(p);
            if (!(s.getBlock() instanceof SealedGateBlock) || s.getValue(KEY) != key) continue;
            level.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            level.sendParticles(ModParticles.RUNE.get(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 6, 0.3, 0.3, 0.3, 0.02);
            level.sendParticles(ModParticles.CORRUPTED_SMOKE.get(), p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, 3, 0.3, 0.3, 0.3, 0.01);
            removed++;
            for (Direction d : Direction.values()) queue.add(p.relative(d));
        }
        level.playSound(null, origin, ModSounds.GATE_UNSEAL.get(), SoundSource.BLOCKS, 1.5f, 0.9f);
        if (removed > 0) com.nightmarestorm.story.CampaignDirector.onGateUnsealed(level, origin, key);
        return removed;
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource r) {
        if (r.nextInt(10) == 0) level.addParticle(ModParticles.RESIDUE.get(), pos.getX() + r.nextDouble(), pos.getY() + r.nextDouble(), pos.getZ() + r.nextDouble(), 0, 0.01, 0);
    }
}
