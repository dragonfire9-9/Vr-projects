package com.nightmarestorm.story;

/** The three friends. Each is claimed by one of the three entities. */
public enum Friend {
    MARA("mara", 0xD9A441), THEO("theo", 0x8FB3D9), IRIS("iris", 0xC77FB8);

    public final String id;
    public final int color;

    Friend(String id, int color) {
        this.id = id;
        this.color = color;
    }

    public static Friend byId(String id) {
        for (Friend f : values()) if (f.id.equals(id)) return f;
        return MARA;
    }
}
