package com.nightmarestorm.item;

import com.nightmarestorm.core.ModAttachments;
import com.nightmarestorm.core.ModSounds;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * The Ashgrave Signet. Kept in the hotbar it lends strength — and makes you visible to every
 * creature in the Otherworld (they detect you from twice as far, and dread builds faster).
 */
public class CorruptedRelicItem extends LoreItem {
    public CorruptedRelicItem(Properties props) { super(props, true); }

    public static boolean active(Player p) {
        for (int i = 0; i < Inventory.getSelectionSize(); i++) if (p.getInventory().getItem(i).getItem() instanceof CorruptedRelicItem) return true;
        return false;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean selected) {
        if (level.isClientSide || !(entity instanceof Player p) || slot >= Inventory.getSelectionSize()) return;
        if (p.tickCount % 80 == 0) {
            p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 100, 0, true, false, true));
            ModAttachments.of(p).addDread(0.6f);
            if (level.random.nextInt(4) == 0) level.playSound(null, p.blockPosition(), ModSounds.RELIC_PULSE.get(), SoundSource.PLAYERS, 0.5f, 0.8f);
        }
    }
}
