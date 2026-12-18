package dev.zenith.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class EnumSetting<E extends Enum<E>> extends Setting<E> {
    private final Class<E> type;
    public EnumSetting(String name, String description, E def) {
        super(name, description, def);
        this.type = def.getDeclaringClass();
    }
    public E[] values() { return type.getEnumConstants(); }
    public void cycle() {
        E[] v = values();
        set(v[(value.ordinal() + 1) % v.length]);
    }
    @Override public JsonElement toJson() { return new JsonPrimitive(value.name()); }
    @Override public void fromJson(JsonElement e) {
        if (e == null || !e.isJsonPrimitive()) return;
        try { value = Enum.valueOf(type, e.getAsString()); } catch (IllegalArgumentException ignored) {}
    }
}
