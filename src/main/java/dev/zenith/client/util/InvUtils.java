package dev.zenith.client.util;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;

public final class InvUtils {
    private static final MinecraftClient mc = MinecraftClient.getInstance();

    public static int findHotbarSlot(Item item) {
        if (mc.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            ItemStack s = mc.player.getInventory().getStack(i);
            if (s.getItem() == item) return i;
        }
        return -1;
    }

    public static boolean swapTo(Item item) {
        if (mc.player == null) return false;
        int slot = findHotbarSlot(item);
        if (slot == -1) return false;
        mc.player.getInventory().selectedSlot = slot;
        return true;
    }

    public static int previousSlot = -1;

    public static boolean pushAndSwap(Item item) {
        if (mc.player == null) return false;
        int slot = findHotbarSlot(item);
        if (slot == -1) return false;
        previousSlot = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().selectedSlot = slot;
        return true;
    }
    public static void popSwap() {
        if (mc.player == null || previousSlot == -1) return;
        mc.player.getInventory().selectedSlot = previousSlot;
        previousSlot = -1;
    }

    private InvUtils() {}
}
