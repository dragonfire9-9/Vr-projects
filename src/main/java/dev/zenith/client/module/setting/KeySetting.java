package dev.zenith.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.lwjgl.glfw.GLFW;

public class KeySetting extends Setting<Integer> {
    public KeySetting(String name, String description, int defKey) { super(name, description, defKey); }
    public static final int NONE = GLFW.GLFW_KEY_UNKNOWN;
    public boolean isSet() { return value != NONE; }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }
    @Override public void fromJson(JsonElement e) { if (e != null && e.isJsonPrimitive()) value = e.getAsInt(); }

    public String display() {
        if (value == NONE) return "NONE";
        String n = GLFW.glfwGetKeyName(value, 0);
        return n == null ? ("KEY " + value) : n.toUpperCase();
    }
}
