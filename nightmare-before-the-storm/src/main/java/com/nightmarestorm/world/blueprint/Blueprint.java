package com.nightmarestorm.world.blueprint;

/** A structure authored in code. Must be deterministic given the context's random source. */
public interface Blueprint {
    /** Local bounds: minX, minY, minZ, maxX, maxY, maxZ relative to the origin. */
    int[] bounds();

    void build(BuildContext ctx);
}
