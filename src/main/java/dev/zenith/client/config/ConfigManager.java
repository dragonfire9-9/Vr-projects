package dev.zenith.client.config;

import com.google.gson.*;
import dev.zenith.client.ZenithClient;
import dev.zenith.client.module.Module;
import dev.zenith.client.module.setting.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.*;

public final class ConfigManager {
    private final Path dir = FabricLoader.getInstance().getConfigDir().resolve("zenith");
    private final Path profiles = dir.resolve("profiles");
    private String active = "default";

    public ConfigManager() {
        try { Files.createDirectories(profiles); } catch (IOException e) {
            ZenithClient.LOG.warn("couldn't create config dir: {}", e.getMessage());
        }
    }

    public void load() { load(active); }
    public void save() { save(active); }

    public void load(String profile) {
        this.active = profile;
        Path p = profiles.resolve(profile + ".json");
        if (!Files.exists(p)) { save(profile); return; }
        try {
            JsonObject root = JsonParser.parseString(Files.readString(p)).getAsJsonObject();
            JsonObject mods = root.getAsJsonObject("modules");
            if (mods != null) for (Module m : ZenithClient.MODULES.getAll()) {
                JsonElement me = mods.get(m.getName());
                if (me == null || !me.isJsonObject()) continue;
                JsonObject mo = me.getAsJsonObject();
                if (mo.has("enabled")) m.setEnabled(mo.get("enabled").getAsBoolean());
                JsonObject sets = mo.getAsJsonObject("settings");
                if (sets != null) for (Setting<?> s : m.getSettings()) {
                    if (sets.has(s.getName())) s.fromJson(sets.get(s.getName()));
                }
            }
            if (root.has("hud")) ZenithClient.HUD.fromJson(root.get("hud"));
            ZenithClient.LOG.info("loaded profile '{}'", profile);
        } catch (Throwable t) {
            ZenithClient.LOG.error("failed to load profile '{}': ", profile, t);
        }
    }

    public void save(String profile) {
        this.active = profile;
        JsonObject root = new JsonObject();
        JsonObject mods = new JsonObject();
        for (Module m : ZenithClient.MODULES.getAll()) {
            JsonObject mo = new JsonObject();
            mo.addProperty("enabled", m.isEnabled());
            JsonObject sets = new JsonObject();
            for (Setting<?> s : m.getSettings()) sets.add(s.getName(), s.toJson());
            mo.add("settings", sets);
            mods.add(m.getName(), mo);
        }
        root.add("modules", mods);
        root.add("hud", ZenithClient.HUD.toJson());
        try {
            Files.createDirectories(profiles);
            Files.writeString(profiles.resolve(profile + ".json"),
                    new GsonBuilder().setPrettyPrinting().create().toJson(root),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        } catch (IOException e) {
            ZenithClient.LOG.error("failed to save profile '{}': ", profile, e);
        }
    }

    public String getActive() { return active; }
}
