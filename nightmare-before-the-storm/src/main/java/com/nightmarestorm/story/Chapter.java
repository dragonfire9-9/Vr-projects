package com.nightmarestorm.story;

/** Campaign progression. Order matters: later chapters compare greater. */
public enum Chapter {
    NOT_STARTED, PROLOGUE, RIFT_OPENED, FOREST, WIDOW_FIGHT, DROWNED, KING_FIGHT, CRIMSON, STORM_FIGHT, ENDING, COMPLETE;

    public boolean atLeast(Chapter other) { return ordinal() >= other.ordinal(); }

    public static Chapter byName(String name) {
        for (Chapter c : values()) if (c.name().equalsIgnoreCase(name)) return c;
        return NOT_STARTED;
    }
}
