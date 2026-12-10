package com.nightmarestorm.ai;

/** Behaviour states shared by every creature. */
public enum BrainState {
    DORMANT, WANDERING, OBSERVING, INVESTIGATING, STALKING, HUNTING, ATTACKING, RETREATING, SEARCHING, VANISHING;

    public static final BrainState[] VALUES = values();

    public boolean alert() {
        return this == OBSERVING || this == STALKING || this == HUNTING || this == ATTACKING || this == SEARCHING;
    }
}
