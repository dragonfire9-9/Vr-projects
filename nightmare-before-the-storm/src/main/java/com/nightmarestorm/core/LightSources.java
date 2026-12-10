package com.nightmarestorm.core;

import com.nightmarestorm.entity.projectile.LumenBolt;
import com.nightmarestorm.item.AncientLanternItem;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * What gives off light while it moves: held lanterns, torches, candles and other glowing blocks, burning
 * entities, dropped light items and Lumen bolts. Shared by the client's dynamic lights (which draw it) and
 * creature AI (which flinches from it), so what a player sees lit is what a light-fearing creature avoids.
 */
public final class LightSources {
    /** Light level (0–15) an item gives off when carried. Any block that glows when placed glows when held. */
    public static int emitted(ItemStack stack) {
        if (stack.isEmpty()) return 0;
        if (stack.getItem() instanceof AncientLanternItem) return 15;
        if (stack.is(Items.LAVA_BUCKET)) return 14;
        if (stack.is(Items.GLOW_BERRIES) || stack.is(Items.GLOW_INK_SAC)) return 6;
        if (stack.is(Items.BLAZE_ROD)) return 9;
        if (stack.getItem() instanceof BlockItem bi) {
            BlockState s = bi.getBlock().defaultBlockState();
            // Candles and campfires count as lit when carried.
            if (s.hasProperty(BlockStateProperties.LIT)) s = s.setValue(BlockStateProperties.LIT, true);
            return s.getLightEmission();
        }
        return 0;
    }

    /** The brighter of the two hands; a raised Ancient Lantern is the brightest thing in the dark. */
    public static int handLight(LivingEntity e) {
        int l = Math.max(emitted(e.getMainHandItem()), emitted(e.getOffhandItem()));
        if (e instanceof Player p && AncientLanternItem.isRaised(p)) l = 15;
        return l;
    }

    public static int entityLight(Entity e) {
        int l = e.isOnFire() ? 14 : 0;
        if (e instanceof LivingEntity le) l = Math.max(l, handLight(le));
        else if (e instanceof ItemEntity ie) l = Math.max(l, emitted(ie.getItem()));
        else if (e instanceof LumenBolt) l = Math.max(l, 12);
        return l;
    }

    /** How far, in blocks, a light this strong makes light-fearing creatures back off. */
    public static double fearRadius(int light) {
        return light <= 6 ? 0 : (light - 6) * 1.0;
    }

    private LightSources() {}
}
