package com.nightmarestorm.client;

import com.nightmarestorm.injury.Limb;
import com.nightmarestorm.story.Chapter;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

/** Everything the server has told this client about its own player and the campaign. */
public final class ClientState {
    public static Chapter chapter = Chapter.NOT_STARTED;
    public static String objectiveDim = "minecraft:overworld";
    public static BlockPos objectivePos = BlockPos.ZERO;
    public static String objectiveKey = "";
    public static int friendsAlive = 7;
    public static int[] limbs = new int[Limb.VALUES.length];
    public static float dread;
    public static int cinematicTicks;

    public static void apply(CompoundTag t) {
        int[] l = t.getIntArray("limbs");
        if (l.length == limbs.length) limbs = l;
        dread = t.getFloat("dread");
        cinematicTicks = t.getInt("cine");
        CompoundTag c = t.getCompound("campaign");
        if (!c.isEmpty()) {
            chapter = Chapter.byName(c.getString("chapter"));
            objectiveDim = c.getString("objDim");
            objectivePos = BlockPos.of(c.getLong("objPos"));
            objectiveKey = c.getString("objKey");
            friendsAlive = c.getInt("friends");
        }
    }

    public static boolean severed(Limb limb) { return limbs[limb.ordinal()] > 0; }

    public static boolean friendAlive(int index) { return (friendsAlive & (1 << index)) != 0; }

    /** Counts down limb timers locally between syncs so HUD timers stay smooth. */
    public static void tick() {
        for (int i = 0; i < limbs.length; i++) if (limbs[i] > 0) limbs[i]--;
        if (cinematicTicks > 0) cinematicTicks--;
    }

    public static void reset() {
        chapter = Chapter.NOT_STARTED;
        limbs = new int[Limb.VALUES.length];
        dread = 0;
        cinematicTicks = 0;
    }

    private ClientState() {}
}
