package com.nightmarestorm.item;

import net.minecraft.world.entity.player.Player;

/**
 * Protective talisman. Carried anywhere in the inventory it halves the duration of hexes, and
 * it grows warm (glows) when a Watcher is near — see the "warm" item property on the client.
 */
public class TalismanItem extends LoreItem {
    public TalismanItem(Properties props) { super(props); }

    public static boolean carries(Player p) {
        return p.getInventory().contains(s -> s.getItem() instanceof TalismanItem);
    }
}
