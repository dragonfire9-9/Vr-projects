package com.nightmarestorm.story;

import com.nightmarestorm.NightmareStorm;
import com.nightmarestorm.core.ModWorldgen;
import com.nightmarestorm.world.RegionMap;
import com.nightmarestorm.world.blueprint.CathedralBlueprint;
import com.nightmarestorm.world.blueprint.EyeBlueprint;
import com.nightmarestorm.world.blueprint.ManorBlueprint;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashSet;
import java.util.Set;

/** World-wide campaign state, stored with the overworld. Shared by every player in the world. */
public final class CampaignData extends SavedData {
    private static final String NAME = NightmareStorm.MODID + "_campaign";

    public Chapter chapter = Chapter.NOT_STARTED;
    public BlockPos manorOrigin = null;
    public boolean manorBuilt;
    public boolean buildQueued;
    /** The party's shared lives (see {@link Lives}). */
    public int lives = Lives.MAX;
    public boolean gameOver;
    /** Bumped by each campaign restart so one-shot triggers keyed on it fire again. */
    public int attempt;
    private final boolean[] friendAlive = {true, true, true};
    public final Set<String> flags = new HashSet<>();
    /** The one true entity for each friend; stray copies (from unloaded chunks) remove themselves. */
    public final java.util.UUID[] friendEntity = new java.util.UUID[3];

    public static CampaignData get(ServerLevel anyLevel) {
        ServerLevel overworld = anyLevel.getServer().overworld();
        return overworld.getDataStorage().computeIfAbsent(new Factory<>(CampaignData::new, CampaignData::load, null), NAME);
    }

    public boolean alive(Friend f) { return friendAlive[f.ordinal()]; }

    public void kill(Friend f) {
        friendAlive[f.ordinal()] = false;
        setDirty();
    }

    /** Debug/testing (via {@code /nightmare chapter}) and campaign restarts: brings a friend back. */
    void revive(Friend f) {
        friendAlive[f.ordinal()] = true;
        setDirty();
    }

    public void advance(Chapter to) {
        if (to.ordinal() > chapter.ordinal() || to == Chapter.NOT_STARTED) {
            chapter = to;
            setDirty();
        }
    }

    public void forceChapter(Chapter to) {
        chapter = to;
        setDirty();
    }

    public boolean flag(String f) { return flags.contains(f); }

    /** Sets a flag; returns true the first time (handy for one-shot triggers). */
    public boolean once(String f) {
        if (flags.add(f)) {
            setDirty();
            return true;
        }
        return false;
    }

    /** Which version of "The Guests" painting is shown: one more face clears with each loss. */
    public int paintingStage() {
        int lost = 0;
        for (boolean a : friendAlive) if (!a) lost++;
        return Math.min(3, lost);
    }

    public BlockPos manorWorld(BlockPos local) {
        return manorOrigin == null ? BlockPos.ZERO : manorOrigin.offset(local);
    }

    public static BlockPos mirrorManorWorld(BlockPos local) { return RegionMap.landmark(RegionMap.MIRROR_MANOR).offset(local); }
    public static BlockPos cathedralWorld(BlockPos local) { return RegionMap.landmark(RegionMap.CATHEDRAL).offset(local); }
    public static BlockPos eyeWorld(BlockPos local) { return RegionMap.landmark(RegionMap.EYE).offset(local); }

    /** Where the Storm Compass points, and in which dimension. */
    public Objective objective() {
        return switch (chapter) {
            case NOT_STARTED, PROLOGUE -> new Objective(Level.OVERWORLD, manorWorld(ManorBlueprint.STUDY), flag("rift_gate_open") ? "objective.nightmarestorm.basement" : "objective.nightmarestorm.manor");
            case RIFT_OPENED -> new Objective(Level.OVERWORLD, manorWorld(ManorBlueprint.PORTAL_CENTER), "objective.nightmarestorm.rift");
            case FOREST -> new Objective(ModWorldgen.OTHERWORLD, flag("mirror_seen") ? mirrorManorWorld(ManorBlueprint.ARENA_CENTER) : mirrorManorWorld(ManorBlueprint.FRONT_DOOR),
                    flag("mirror_seen") ? "objective.nightmarestorm.descend" : "objective.nightmarestorm.mirror_manor");
            case WIDOW_FIGHT -> new Objective(ModWorldgen.OTHERWORLD, mirrorManorWorld(ManorBlueprint.ARENA_CENTER), "objective.nightmarestorm.widow");
            case DROWNED -> flag("village_seen")
                    ? new Objective(ModWorldgen.OTHERWORLD, cathedralWorld(CathedralBlueprint.ENTRANCE), "objective.nightmarestorm.cathedral")
                    : new Objective(ModWorldgen.OTHERWORLD, RegionMap.landmark(RegionMap.DROWNED_VILLAGE).above(3), "objective.nightmarestorm.village");
            case KING_FIGHT -> new Objective(ModWorldgen.OTHERWORLD, cathedralWorld(CathedralBlueprint.THRONE), "objective.nightmarestorm.king");
            case CRIMSON -> flag("wrath_found")
                    ? new Objective(ModWorldgen.OTHERWORLD, eyeWorld(EyeBlueprint.GATE), "objective.nightmarestorm.eye")
                    : new Objective(ModWorldgen.OTHERWORLD, RegionMap.landmark(RegionMap.OBSERVATORY).above(17), "objective.nightmarestorm.observatory");
            case STORM_FIGHT, ENDING -> new Objective(ModWorldgen.OTHERWORLD, eyeWorld(BlockPos.ZERO), "objective.nightmarestorm.storm");
            case COMPLETE -> new Objective(Level.OVERWORLD, manorWorld(ManorBlueprint.HALL), "objective.nightmarestorm.complete");
        };
    }

    public record Objective(ResourceKey<Level> dimension, BlockPos pos, String key) {}

    /** What the client needs: chapter, objective, friends. */
    public CompoundTag clientView(ServerPlayer player) {
        CompoundTag t = new CompoundTag();
        t.putString("chapter", chapter.name());
        Objective o = objective();
        t.putString("objDim", o.dimension().location().toString());
        t.putLong("objPos", o.pos().asLong());
        t.putString("objKey", o.key());
        int bits = 0;
        for (int i = 0; i < 3; i++) if (friendAlive[i]) bits |= 1 << i;
        t.putInt("friends", bits);
        t.putInt("lives", lives);
        t.putBoolean("gameOver", gameOver);
        return t;
    }

    @Override
    public CompoundTag save(CompoundTag t, HolderLookup.Provider provider) {
        t.putString("chapter", chapter.name());
        if (manorOrigin != null) t.putLong("manor", manorOrigin.asLong());
        t.putBoolean("manorBuilt", manorBuilt);
        for (Friend f : Friend.values()) t.putBoolean("alive_" + f.id, friendAlive[f.ordinal()]);
        ListTag l = new ListTag();
        flags.forEach(s -> l.add(StringTag.valueOf(s)));
        t.put("flags", l);
        for (Friend f : Friend.values()) if (friendEntity[f.ordinal()] != null) t.putUUID("entity_" + f.id, friendEntity[f.ordinal()]);
        t.putBoolean("buildQueued", buildQueued);
        t.putInt("lives", lives);
        t.putBoolean("gameOver", gameOver);
        t.putInt("attempt", attempt);
        return t;
    }

    private static CampaignData load(CompoundTag t, HolderLookup.Provider provider) {
        CampaignData d = new CampaignData();
        d.chapter = Chapter.byName(t.getString("chapter"));
        if (t.contains("manor")) d.manorOrigin = BlockPos.of(t.getLong("manor"));
        d.manorBuilt = t.getBoolean("manorBuilt");
        for (Friend f : Friend.values()) d.friendAlive[f.ordinal()] = !t.contains("alive_" + f.id) || t.getBoolean("alive_" + f.id);
        for (Tag e : t.getList("flags", Tag.TAG_STRING)) d.flags.add(e.getAsString());
        for (Friend f : Friend.values()) if (t.hasUUID("entity_" + f.id)) d.friendEntity[f.ordinal()] = t.getUUID("entity_" + f.id);
        d.buildQueued = t.getBoolean("buildQueued") && d.manorBuilt;
        d.lives = t.contains("lives") ? t.getInt("lives") : Lives.MAX;
        d.gameOver = t.getBoolean("gameOver");
        d.attempt = t.getInt("attempt");
        return d;
    }
}
