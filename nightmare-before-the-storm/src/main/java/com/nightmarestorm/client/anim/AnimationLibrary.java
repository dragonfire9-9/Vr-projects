package com.nightmarestorm.client.anim;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.nightmarestorm.NightmareStorm;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.SimplePreparableReloadListener;
import net.minecraft.util.profiling.ProfilerFiller;

import java.io.Reader;
import java.util.HashMap;
import java.util.Map;

/** Loads every skeleton and animation set from resources; reloads with F3+T. */
public final class AnimationLibrary extends SimplePreparableReloadListener<AnimationLibrary.Data> {
    public static final AnimationLibrary INSTANCE = new AnimationLibrary();

    public record Data(Map<String, SkeletonDef> skeletons, Map<String, Map<String, AnimationClip>> animations) {}

    private volatile Data data = new Data(Map.of(), Map.of());
    private int generation;

    public static SkeletonDef skeleton(String id) { return INSTANCE.data.skeletons().get(id); }

    public static Map<String, AnimationClip> clips(String id) { return INSTANCE.data.animations().getOrDefault(id, Map.of()); }

    /** Bumped every reload, so renderers know to re-bake their models. */
    public static int generation() { return INSTANCE.generation; }

    @Override
    protected Data prepare(ResourceManager rm, ProfilerFiller profiler) {
        Map<String, SkeletonDef> sk = new HashMap<>();
        Map<String, Map<String, AnimationClip>> an = new HashMap<>();
        for (Map.Entry<ResourceLocation, Resource> e : rm.listResources("skeletons", p -> p.getPath().endsWith(".json")).entrySet()) {
            if (!e.getKey().getNamespace().equals(NightmareStorm.MODID)) continue;
            try (Reader r = e.getValue().openAsReader()) {
                sk.put(stem(e.getKey()), SkeletonDef.parse(JsonParser.parseReader(r).getAsJsonObject()));
            } catch (Exception ex) {
                NightmareStorm.LOG.error("Bad skeleton {}", e.getKey(), ex);
            }
        }
        for (Map.Entry<ResourceLocation, Resource> e : rm.listResources("animations", p -> p.getPath().endsWith(".json")).entrySet()) {
            if (!e.getKey().getNamespace().equals(NightmareStorm.MODID)) continue;
            try (Reader r = e.getValue().openAsReader()) {
                JsonObject o = JsonParser.parseReader(r).getAsJsonObject();
                an.put(stem(e.getKey()), AnimationClip.parseAll(o));
            } catch (Exception ex) {
                NightmareStorm.LOG.error("Bad animation set {}", e.getKey(), ex);
            }
        }
        return new Data(sk, an);
    }

    private static String stem(ResourceLocation rl) {
        String p = rl.getPath();
        return p.substring(p.lastIndexOf('/') + 1, p.length() - 5);
    }

    @Override
    protected void apply(Data d, ResourceManager rm, ProfilerFiller profiler) {
        data = d;
        generation++;
        NightmareStorm.LOG.info("Loaded {} skeletons and {} animation sets", d.skeletons().size(), d.animations().size());
    }
}
