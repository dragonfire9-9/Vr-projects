package com.nightmarestorm.item;

import com.nightmarestorm.block.GateKey;

/** Unseals the {@link com.nightmarestorm.block.SealedGateBlock} with the matching key. */
public class KeyItem extends LoreItem {
    private final GateKey opens;

    public KeyItem(Properties props, GateKey opens, boolean foil) {
        super(props, foil);
        this.opens = opens;
    }

    public GateKey opens() { return opens; }
}
