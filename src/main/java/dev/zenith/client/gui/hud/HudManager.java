package dev.zenith.client.gui.hud;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import dev.zenith.client.ZenithClient;
import dev.zenith.client.gui.hud.elements.*;
import dev.zenith.client.module.modules.misc.HudToggle;
import net.minecraft.client.gui.DrawContext;

import java.util.ArrayList;
import java.util.List;

public final class HudManager {
    private final List<HudElement> elements = new ArrayList<>();

    public HudManager() {
        elements.add(new Watermark(4, 4));
        elements.add(new FpsCounter(4, 20));
        elements.add(new Coordinates(4, 34));
        elements.add(new PingDisplay(4, 48));
        elements.add(new ArrayList2D(0, 0)); // right-anchored, computes own x each frame
        elements.add(new TargetInfo(0, 0));
        elements.add(new DirectionIndicator(0, 0));
    }

    public List<HudElement> getElements() { return elements; }

    public void render(DrawContext ctx) {
        HudToggle t = ZenithClient.MODULES.get(HudToggle.class);
        if (t == null || !t.isEnabled()) return;
        for (HudElement e : elements) if (e.enabled) try { e.render(ctx); } catch (Throwable ignored) {}
    }

    public JsonElement toJson() {
        JsonArray a = new JsonArray();
        for (HudElement e : elements) {
            JsonObject o = new JsonObject();
            o.addProperty("name", e.name);
            o.addProperty("x", e.getX()); o.addProperty("y", e.getY());
            o.addProperty("enabled", e.enabled);
            a.add(o);
        }
        return a;
    }
    public void fromJson(JsonElement el) {
        if (el == null || !el.isJsonArray()) return;
        for (JsonElement je : el.getAsJsonArray()) {
            if (!je.isJsonObject()) continue;
            JsonObject o = je.getAsJsonObject();
            String n = o.get("name").getAsString();
            for (HudElement e : elements) if (e.name.equals(n)) {
                e.setPosition(o.get("x").getAsInt(), o.get("y").getAsInt());
                if (o.has("enabled")) e.enabled = o.get("enabled").getAsBoolean();
            }
        }
    }
}
