// ============================================================================
//  LUMINA - soft, coloured shadows (rotated Vogel-disk PCF)
// ============================================================================

uniform sampler2DShadow shadowtex0;
uniform sampler2DShadow shadowtex1;
uniform sampler2D shadowcolor0;

vec2 vogelDisk(int i, int n, float phi) {
    float r = sqrt((float(i) + 0.5) / float(n));
    float theta = float(i) * 2.39996323 + phi * 6.2831853;
    return r * vec2(cos(theta), sin(theta));
}

// shadowClip: undistorted shadow clip-space position. Returns RGB visibility.
vec3 sampleShadow(vec3 shadowClip, float NdotL, float dither) {
    float f = shadowDistortFactor(shadowClip.xy);
    vec3 p = distortShadow(shadowClip) * 0.5 + 0.5;

    if (p.x <= 0.0 || p.x >= 1.0 || p.y <= 0.0 || p.y >= 1.0 || p.z >= 1.0) return vec3(1.0);

    // Slope scaled depth bias, scaled by the distortion (texel size grows outward).
    float texel = 1.0 / float(shadowMapResolution);
    p.z -= (0.00012 + 0.0006 * sqrt(1.0 - NdotL * NdotL)) * f;

    float radius = SHADOW_SOFTNESS * texel * 1.6;

    float solid = 0.0;
    vec3  tinted = vec3(0.0);
    for (int i = 0; i < SHADOW_SAMPLES; i++) {
        vec2 off = vogelDisk(i, SHADOW_SAMPLES, dither) * radius;
        vec3 sp = vec3(p.xy + off, p.z);
        float s0 = shadow2D(shadowtex0, sp).r;
#ifdef COLORED_SHADOWS
        float s1 = shadow2D(shadowtex1, sp).r;
        vec4  sc = texture2D(shadowcolor0, sp.xy);
        tinted += vec3(s0) + (s1 - s0) * sc.rgb * (1.0 - sc.a * 0.6);
#else
        tinted += vec3(s0);
#endif
    }
    return tinted / float(SHADOW_SAMPLES);
}
