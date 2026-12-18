package dev.zenith.client.module.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public class ColorSetting extends Setting<Integer> {
    private boolean rainbow;
    private float rainbowSpeed = 1.0f;

    public ColorSetting(String name, String description, int argbDefault) { super(name, description, argbDefault); }

    public int argb() {
        if (!rainbow) return value;
        float hue = (System.currentTimeMillis() % (long)(5000 / rainbowSpeed)) / (5000f / rainbowSpeed);
        int rgb = java.awt.Color.HSBtoRGB(hue, 0.8f, 1f);
        return (value & 0xFF000000) | (rgb & 0x00FFFFFF);
    }

    public int alpha() { return (value >> 24) & 0xFF; }
    public int red()   { return (value >> 16) & 0xFF; }
    public int green() { return (value >> 8) & 0xFF; }
    public int blue()  { return value & 0xFF; }

    public boolean rainbow() { return rainbow; }
    public ColorSetting rainbow(boolean r) { this.rainbow = r; return this; }
    public float rainbowSpeed() { return rainbowSpeed; }
    public ColorSetting rainbowSpeed(float s) { this.rainbowSpeed = s; return this; }

    @Override public JsonElement toJson() { return new JsonPrimitive(value); }
    @Override public void fromJson(JsonElement e) { if (e != null && e.isJsonPrimitive()) value = e.getAsInt(); }
}
