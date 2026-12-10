package com.nightmarestorm.item;

import com.nightmarestorm.core.ClientBridge;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModDataComponents;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/** A collectible manuscript. Opens the document reader; the text lives in the language file. */
public class DocumentItem extends LoreItem {
    public DocumentItem(Properties props) { super(props); }

    public static String id(ItemStack stack) {
        String id = stack.get(ModDataComponents.DOCUMENT.get());
        return id == null ? "torn_page" : id;
    }

    @Override
    public Component getName(ItemStack stack) {
        return Component.translatable("document.nightmarestorm." + id(stack) + ".title");
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        level.playSound(player, player.blockPosition(), ModSounds.PAGE_TURN.get(), SoundSource.PLAYERS, 0.8f, 1f);
        if (level.isClientSide) ClientBridge.get().openDocument(id(stack));
        else ModAttachments.of(player).lore.add("doc:" + id(stack));
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext ctx, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("document.nightmarestorm." + id(stack) + ".author").withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        super.appendHoverText(stack, ctx, tooltip, flag);
    }
}
