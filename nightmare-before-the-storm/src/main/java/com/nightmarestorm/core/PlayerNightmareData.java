package com.nightmarestorm.core;

import com.nightmarestorm.injury.Limb;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.neoforged.neoforge.common.util.INBTSerializable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Per-player persistent state: spectral limbs, dread, horror-event cooldowns, collected lore
 * and cinematic lock. Attached via {@link ModAttachments#PLAYER}; survives death.
 */
public final class PlayerNightmareData implements INBTSerializable<CompoundTag> {
    /** Remaining ticks until a severed limb recovers by itself (0 = intact). */
    public final int[] limbTimers = new int[Limb.VALUES.length];
    /** 0..100 — rises in darkness, near creatures and after scares; drives the horror director and music. */
    public float dread;
    public final Map<String, Long> eventCooldowns = new HashMap<>();
    public long lastHorrorEvent;
    public final Set<String> lore = new HashSet<>();
    /** Campaign items held through a death (see {@code KeptItems}); returned on respawn. */
    public final java.util.List<net.minecraft.world.item.ItemStack> kept = new java.util.ArrayList<>();
    /** Ticks remaining in a server-driven cinematic (player is frozen and invulnerable). */
    public int cinematicTicks;
    public boolean dirty = true;

    public boolean isSevered(Limb limb) { return limbTimers[limb.ordinal()] > 0; }

    public void sever(Limb limb, int ticks) {
        limbTimers[limb.ordinal()] = Math.max(limbTimers[limb.ordinal()], ticks);
        dirty = true;
    }

    public void restore(Limb limb) {
        limbTimers[limb.ordinal()] = 0;
        dirty = true;
    }

    public boolean anySevered() {
        for (int t : limbTimers) if (t > 0) return true;
        return false;
    }

    public void addDread(float amount) {
        float before = dread;
        dread = Math.max(0, Math.min(100, dread + amount));
        if ((int) before / 5 != (int) dread / 5) dirty = true;
    }

    /** Compact client view (only what HUD/animation code needs). */
    public CompoundTag syncTag() {
        CompoundTag t = new CompoundTag();
        t.putIntArray("limbs", limbTimers.clone());
        t.putFloat("dread", dread);
        t.putInt("cine", cinematicTicks);
        return t;
    }

    @Override
    public CompoundTag serializeNBT(HolderLookup.Provider provider) {
        CompoundTag t = syncTag();
        CompoundTag cd = new CompoundTag();
        eventCooldowns.forEach(cd::putLong);
        t.put("cooldowns", cd);
        t.putLong("lastEvent", lastHorrorEvent);
        ListTag l = new ListTag();
        lore.forEach(s -> l.add(StringTag.valueOf(s)));
        t.put("lore", l);
        ListTag k = new ListTag();
        for (net.minecraft.world.item.ItemStack st : kept) if (!st.isEmpty()) k.add(st.save(provider));
        t.put("kept", k);
        return t;
    }

    @Override
    public void deserializeNBT(HolderLookup.Provider provider, CompoundTag t) {
        int[] limbs = t.getIntArray("limbs");
        System.arraycopy(limbs, 0, limbTimers, 0, Math.min(limbs.length, limbTimers.length));
        dread = t.getFloat("dread");
        cinematicTicks = t.getInt("cine");
        eventCooldowns.clear();
        CompoundTag cd = t.getCompound("cooldowns");
        for (String k : cd.getAllKeys()) eventCooldowns.put(k, cd.getLong(k));
        lastHorrorEvent = t.getLong("lastEvent");
        lore.clear();
        for (Tag e : t.getList("lore", Tag.TAG_STRING)) lore.add(e.getAsString());
        kept.clear();
        for (Tag e : t.getList("kept", Tag.TAG_COMPOUND)) net.minecraft.world.item.ItemStack.parse(provider, e).ifPresent(kept::add);
        dirty = true;
    }
}
