package com.nightmarestorm.story;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.PlayerNightmareData;
import com.nightmarestorm.item.AncientLanternItem;
import com.nightmarestorm.item.DocumentItem;
import com.nightmarestorm.item.KeyItem;
import com.nightmarestorm.item.MemoryItem;
import com.nightmarestorm.item.SpiritBoxItem;
import com.nightmarestorm.item.StormCompassItem;
import com.nightmarestorm.item.StormFragmentItem;
import com.nightmarestorm.item.TapeItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Dying must never cost the campaign: keys, storm fragments, the lantern, the compass and everything
 * you have read or heard stay with you through death. Weapons, medicine and loot still drop.
 * The items ride in the player's data attachment (which is copied on death and saved), so a server
 * restart between death and respawn loses nothing.
 */
@EventBusSubscriber(modid = NightmareStorm.MODID)
public final class KeptItems {

    public static boolean isKept(ItemStack stack) {
        Item i = stack.getItem();
        return i instanceof KeyItem || i instanceof StormFragmentItem || i instanceof AncientLanternItem || i instanceof StormCompassItem
                || i instanceof SpiritBoxItem || i instanceof DocumentItem || i instanceof TapeItem || i instanceof MemoryItem;
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void onDeath(LivingDeathEvent e) {
        if (e.isCanceled() || !(e.getEntity() instanceof ServerPlayer sp)) return;
        if (sp.serverLevel().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY) || sp.isSpectator()) return;
        PlayerNightmareData data = ModAttachments.of(sp);
        Inventory inv = sp.getInventory();
        for (int slot = 0; slot < inv.getContainerSize(); slot++) {
            ItemStack st = inv.getItem(slot);
            if (!st.isEmpty() && isKept(st)) {
                data.kept.add(st.copy());
                inv.setItem(slot, ItemStack.EMPTY);
            }
        }
    }

    @SubscribeEvent
    public static void onRespawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.isEndConquered() || !(e.getEntity() instanceof ServerPlayer sp)) return;
        PlayerNightmareData data = ModAttachments.of(sp);
        if (data.kept.isEmpty()) return;
        for (ItemStack st : data.kept) sp.getInventory().placeItemBackInInventory(st);
        data.kept.clear();
    }

    private KeptItems() {}
}
