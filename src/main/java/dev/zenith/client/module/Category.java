package dev.zenith.client.module;

public enum Category {
    COMBAT("Combat"),
    VISUALS("Visuals"),
    MOVEMENT("Movement"),
    PLAYER("Player"),
    MISC("Misc"),
    SETTINGS("Settings");

    public final String display;
    Category(String display) { this.display = display; }
}
