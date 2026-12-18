package dev.zenith.client.module.setting;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import net.minecraft.block.Block;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

import java.util.HashSet;
import java.util.Set;

public class BlocksSetting extends Setting<Set<Block>> {
    public BlocksSetting(String name, String description, Set<Block> def) {
        super(name, description, new HashSet<>(def));
        this.value = new HashSet<>(def);
    }
    public boolean contains(Block b) { return value.contains(b); }
    public void add(Block b) { value.add(b); }
    public void remove(Block b) { value.remove(b); }
    public void toggle(Block b) { if (!value.add(b)) value.remove(b); }

    @Override public JsonElement toJson() {
        JsonArray arr = new JsonArray();
        for (Block b : value) {
            Identifier id = Registries.BLOCK.getId(b);
            arr.add(new JsonPrimitive(id.toString()));
        }
        return arr;
    }
    @Override public void fromJson(JsonElement e) {
        if (e == null || !e.isJsonArray()) return;
        value.clear();
        for (JsonElement el : e.getAsJsonArray()) {
            Identifier id = Identifier.tryParse(el.getAsString());
            if (id != null) {
                Block b = Registries.BLOCK.get(id);
                if (b != null) value.add(b);
            }
        }
    }
}
