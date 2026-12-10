// ============================================================================
//  LUMINA - procedural ocean surface (directional waves + ripple noise)
// ============================================================================

float waterHeight(vec2 p) {
    float t = frameTimeCounter;
    float h = 0.0;
    // Long swells
    h += sin(dot(p, vec2( 0.42,  0.18)) * 1.0 + t * 1.10) * 0.30;
    h += sin(dot(p, vec2(-0.27,  0.51)) * 1.0 + t * 1.35) * 0.22;
    h += sin(dot(p, vec2( 0.73, -0.61)) * 1.0 + t * 1.90) * 0.12;
    // Chop
    h += (vnoise(p * 1.6 + vec2(t * 0.9, t * 0.55)) - 0.5) * 0.30;
    h += (vnoise(p * 3.7 - vec2(t * 1.3, -t * 0.8)) - 0.5) * 0.14;
    h += (vnoise(p * 8.1 + vec2(-t * 2.1, t * 1.7)) - 0.5) * 0.05;
    return h * WATER_WAVE_HEIGHT;
}

vec3 waterNormalWorld(vec3 wp, float dist) {
    vec2 p = wp.xz;
    float e = 0.06;
    float h  = waterHeight(p);
    float hx = waterHeight(p + vec2(e, 0.0));
    float hz = waterHeight(p + vec2(0.0, e));
    // Flatten far away to avoid shimmering.
    float strength = 0.22 / (1.0 + dist * 0.04);
    vec3 n = normalize(vec3((h - hx) / e * strength, 1.0, (h - hz) / e * strength));
    return n;
}

// Bright caustic network, used on surfaces under water.
float caustics(vec3 wp) {
    float t = frameTimeCounter * 0.8;
    vec2 p = wp.xz * 0.9 + wp.y * 0.2;
    float c = 0.0;
    for (int i = 0; i < 3; i++) {
        float fi = float(i);
        vec2 q = p * (1.0 + fi * 0.6) + vec2(t * (0.6 + fi * 0.2), -t * (0.4 + fi * 0.15));
        float n = vnoise(q + vnoise(q * 0.7 + t) * 1.5);
        c += pow(1.0 - abs(n * 2.0 - 1.0), 6.0) / (1.0 + fi);
    }
    return c;
}
