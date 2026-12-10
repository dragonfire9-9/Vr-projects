package com.nightmarestorm.client.anim;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * A skeleton loaded from {@code assets/nightmarestorm/skeletons/<id>.json}.
 * Coordinates follow the vanilla Java model convention (pixels, y down, y=24 is the ground).
 * Each bone has an absolute pivot; cube {@code from} is relative to the bone pivot.
 */
public final class SkeletonDef {
    public record Cube(float[] from, float[] size, int u, int v, float inflate, boolean mirror) {}
    public record Bone(String name, String parent, float[] pivot, float[] rotation, List<Cube> cubes) {}

    public final int texW, texH;
    public final Map<String, Bone> bones = new LinkedHashMap<>();
    /** Uniform scale applied when rendering (bosses are authored at a convenient size then scaled). */
    public final float scale;
    /** Extra shadow radius for the renderer. */
    public final float shadow;

    private SkeletonDef(int w, int h, float scale, float shadow) {
        this.texW = w;
        this.texH = h;
        this.scale = scale;
        this.shadow = shadow;
    }

    public static SkeletonDef parse(JsonObject o) {
        JsonArray ts = o.getAsJsonArray("texture_size");
        SkeletonDef d = new SkeletonDef(ts.get(0).getAsInt(), ts.get(1).getAsInt(),
                o.has("scale") ? o.get("scale").getAsFloat() : 1f, o.has("shadow") ? o.get("shadow").getAsFloat() : 0.5f);
        for (JsonElement e : o.getAsJsonArray("bones")) {
            JsonObject b = e.getAsJsonObject();
            List<Cube> cubes = new ArrayList<>();
            if (b.has("cubes")) for (JsonElement ce : b.getAsJsonArray("cubes")) {
                JsonObject c = ce.getAsJsonObject();
                JsonArray uv = c.getAsJsonArray("uv");
                cubes.add(new Cube(floats(c.getAsJsonArray("from")), floats(c.getAsJsonArray("size")), uv.get(0).getAsInt(), uv.get(1).getAsInt(),
                        c.has("inflate") ? c.get("inflate").getAsFloat() : 0f, c.has("mirror") && c.get("mirror").getAsBoolean()));
            }
            String parent = b.has("parent") && !b.get("parent").isJsonNull() ? b.get("parent").getAsString() : null;
            d.bones.put(b.get("name").getAsString(), new Bone(b.get("name").getAsString(), parent, floats(b.getAsJsonArray("pivot")),
                    b.has("rotation") ? floats(b.getAsJsonArray("rotation")) : new float[3], cubes));
        }
        return d;
    }

    private static float[] floats(JsonArray a) {
        float[] f = new float[a.size()];
        for (int i = 0; i < f.length; i++) f[i] = a.get(i).getAsFloat();
        return f;
    }

    /** Bakes into vanilla model parts, returning root plus a name lookup. */
    public Baked bake() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        Map<String, PartDefinition> defs = new HashMap<>();
        // Parents are declared before children by the generator, but resolve defensively.
        List<Bone> pending = new ArrayList<>(bones.values());
        int guard = 0;
        while (!pending.isEmpty() && guard++ < 64) {
            for (var it = pending.iterator(); it.hasNext(); ) {
                Bone b = it.next();
                PartDefinition parentDef = b.parent() == null ? root : defs.get(b.parent());
                if (parentDef == null) continue;
                float[] pp = b.parent() == null ? new float[3] : bones.get(b.parent()).pivot();
                CubeListBuilder cl = CubeListBuilder.create();
                for (Cube c : b.cubes()) {
                    cl.texOffs(c.u(), c.v()).mirror(c.mirror())
                            .addBox(c.from()[0], c.from()[1], c.from()[2], c.size()[0], c.size()[1], c.size()[2], new CubeDeformation(c.inflate()));
                }
                PartPose pose = PartPose.offsetAndRotation(b.pivot()[0] - pp[0], b.pivot()[1] - pp[1], b.pivot()[2] - pp[2],
                        (float) Math.toRadians(b.rotation()[0]), (float) Math.toRadians(b.rotation()[1]), (float) Math.toRadians(b.rotation()[2]));
                defs.put(b.name(), parentDef.addOrReplaceChild(b.name(), cl, pose));
                it.remove();
            }
        }
        ModelPart bakedRoot = LayerDefinition.create(mesh, texW, texH).bakeRoot();
        Map<String, ModelPart> parts = new HashMap<>();
        collect(bakedRoot, parts);
        return new Baked(bakedRoot, parts);
    }

    private void collect(ModelPart part, Map<String, ModelPart> out) {
        for (String name : bones.keySet()) {
            if (part.hasChild(name)) {
                ModelPart child = part.getChild(name);
                out.put(name, child);
                collect(child, out);
            }
        }
    }

    public record Baked(ModelPart root, Map<String, ModelPart> parts) {}
}
