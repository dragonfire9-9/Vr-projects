package com.nightmarestorm.client.anim;

import com.nightmarestorm.ai.BrainState;
import com.nightmarestorm.entity.boss.NightmareBoss;
import com.nightmarestorm.entity.boss.Stormbringer;
import com.nightmarestorm.entity.creature.GloamCrawler;
import com.nightmarestorm.entity.creature.NightmareMonster;
import net.minecraft.world.entity.Mob;

import java.util.Map;
import java.util.function.BiFunction;

/** Chooses each creature's looping base clip from movement and synced AI state. */
public final class Bases {
    private static String first(Map<String, AnimationClip> clips, String... names) {
        for (String n : names) if (clips.containsKey(n)) return n;
        return "idle";
    }

    public static <T extends Mob> BiFunction<T, Float, String> locomotion(String id) {
        return (e, amt) -> {
            Map<String, AnimationClip> c = AnimationLibrary.clips(id);
            if (e instanceof GloamCrawler gc && gc.isClimbing()) return first(c, "climb", "walk");
            if (e instanceof NightmareMonster m) {
                BrainState s = m.syncedState();
                if (amt > 0.05f) {
                    if (s == BrainState.STALKING || s == BrainState.SEARCHING) return first(c, "stalk", "walk");
                    if (amt > 0.55f || s == BrainState.HUNTING) return first(c, "run", "walk");
                    return first(c, "walk");
                }
                if (s == BrainState.OBSERVING) return first(c, "observe", "idle");
                if (s == BrainState.HUNTING || s == BrainState.ATTACKING) return first(c, "combat_idle", "idle");
                if (s == BrainState.DORMANT) return first(c, "dormant", "idle");
                return "idle";
            }
            if (amt > 0.6f) return first(c, "run", "walk");
            if (amt > 0.05f) return first(c, "walk");
            return "idle";
        };
    }

    public static <T extends Mob> BiFunction<T, Float, String> flying(String id) {
        return (e, amt) -> first(AnimationLibrary.clips(id), "fly", "idle");
    }

    public static <T extends NightmareBoss> BiFunction<T, Float, String> boss(String id) {
        return (e, amt) -> {
            Map<String, AnimationClip> c = AnimationLibrary.clips(id);
            if (e instanceof Stormbringer) return first(c, "fly_form" + e.form(), "fly_p" + e.phase(), "fly", "idle");
            if (amt > 0.05f) return first(c, amt > 0.5f ? "run" : "walk", "walk_p" + e.phase(), "walk");
            return first(c, "idle_p" + e.phase(), "idle");
        };
    }

    private Bases() {}
}
