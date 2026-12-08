// ============================================================================
//  LUMINA - wind animation for foliage, plants and water
//  Needs: frameTimeCounter, rainStrength (common.glsl)
// ============================================================================

// Layered gusts: a slow sway, a faster flutter and a travelling gust front.
vec3 windOffset(vec3 wp, float amount) {
    float t = frameTimeCounter * WAVING_SPEED;
    float storm = 1.0 + rainStrength * 1.6;

    float gust = sin(dot(wp.xz, vec2(0.035, 0.021)) + t * 0.55) * 0.5 + 0.5;
    gust = 0.35 + gust * gust * 0.9;

    float sway  = sin(t * 1.3 + wp.x * 0.45 + wp.z * 0.27) * 0.6
                + sin(t * 2.1 + wp.z * 0.71 - wp.y * 0.3) * 0.4;
    float sway2 = cos(t * 1.7 + wp.z * 0.39 + wp.x * 0.21) * 0.6
                + cos(t * 2.7 + wp.x * 0.83) * 0.4;
    float flutter = sin(t * 9.0 + dot(wp, vec3(2.1, 1.7, 2.9))) * 0.15;

    vec3 o = vec3(sway + flutter, flutter * 0.4, sway2 - flutter);
    return o * amount * gust * storm * WAVING_STRENGTH;
}

// Returns a player-space offset for terrain vertex `wp` (absolute world position).
// isTop: vertex is on the upper edge of its texture (used for rooted plants).
vec3 waveTerrain(vec3 wp, float id, bool isTop) {
    vec3 o = vec3(0.0);
#ifdef WAVING_FOLIAGE
    if (abs(id - ID_LEAVES) < 0.5) {
        o = windOffset(wp, 0.045);
    } else if (abs(id - ID_PLANT) < 0.5 || abs(id - ID_PLANT_LOW) < 0.5) {
        if (isTop) o = windOffset(wp, 0.11);
    } else if (abs(id - ID_PLANT_HIGH) < 0.5) {
        o = windOffset(wp, isTop ? 0.2 : 0.11);
    }
#endif
    return o;
}
