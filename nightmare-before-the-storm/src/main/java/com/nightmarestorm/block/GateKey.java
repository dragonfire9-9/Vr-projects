package com.nightmarestorm.block;

import net.minecraft.util.StringRepresentable;

/** Which artifact unseals a {@link SealedGateBlock}. */
public enum GateKey implements StringRepresentable {
    ASHGRAVE("ashgrave"), WIDOW("widow"), STORM("storm");

    private final String name;
    GateKey(String name) { this.name = name; }
    @Override public String getSerializedName() { return name; }
}
