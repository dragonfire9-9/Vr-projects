package com.nightmarestorm.ai;

/**
 * Tunables describing a creature's personality. Built fluently per creature type.
 */
public final class BehaviorProfile {
    public double sightRange = 24, hearing = 1.0, fovDegrees = 120;
    /** 0 = almost never attacks directly; 1 = always hunts once it sees you. */
    public float aggression = 0.6f;
    public boolean fearsLight;
    public boolean vanishWhenWatched;
    public double stalkDistance = 14;
    public double attackReach = 2.4;
    public double walkSpeed = 0.8, huntSpeed = 1.15, stalkSpeed = 0.7;
    public int territory = 48;
    public int observeTicks = 60;
    public int stalkTicks = 400;
    public int memoryTicks = 2400;
    public int attackCooldown = 30;
    public boolean canBeDormant = true;
    public boolean flies;

    public BehaviorProfile sight(double r) { sightRange = r; return this; }
    public BehaviorProfile hearing(double h) { hearing = h; return this; }
    public BehaviorProfile fov(double f) { fovDegrees = f; return this; }
    public BehaviorProfile aggression(float a) { aggression = a; return this; }
    public BehaviorProfile fearsLight() { fearsLight = true; return this; }
    public BehaviorProfile vanishWhenWatched() { vanishWhenWatched = true; return this; }
    public BehaviorProfile stalk(double dist, int ticks) { stalkDistance = dist; stalkTicks = ticks; return this; }
    public BehaviorProfile reach(double r) { attackReach = r; return this; }
    public BehaviorProfile speeds(double walk, double stalk, double hunt) { walkSpeed = walk; stalkSpeed = stalk; huntSpeed = hunt; return this; }
    public BehaviorProfile territory(int t) { territory = t; return this; }
    public BehaviorProfile observe(int t) { observeTicks = t; return this; }
    public BehaviorProfile cooldown(int t) { attackCooldown = t; return this; }
    public BehaviorProfile neverDormant() { canBeDormant = false; return this; }
    public BehaviorProfile flies() { flies = true; return this; }
}
