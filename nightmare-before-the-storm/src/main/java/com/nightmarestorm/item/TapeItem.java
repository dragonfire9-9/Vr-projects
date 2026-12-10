package com.nightmarestorm.item;

import com.nightmarestorm.core.ClientBridge;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** One of Theo's cassette tapes. Plays a subtitled recording (with tape hiss) on use. */
public class TapeItem extends LoreItem {
    public TapeItem(Properties props) { super(props); }

    public static String id(ItemStack stack) {
        String id = stack.get(ModDataComponents.TAPE.get());
        return id == null ? "theo_tape_1" : id;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("tape.nightmarestorm." + id(stack) + ".title");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) ClientBridge.get().playTape(id(stack));
        else ModAttachments.of(player).lore.add("tape:" + id(stack));
        player.getCooldowns().addCooldown(this, 20 * 10);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tape.nightmarestorm." + id(stack) + ".label").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, ctx, tooltip, flag);
    }
}
