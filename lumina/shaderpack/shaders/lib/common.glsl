// ============================================================================
//  LUMINA - shared uniforms and helper functions
// ============================================================================

uniform mat4 gbufferModelView;
uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferProjection;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferPreviousModelView;
uniform mat4 shadowModelView;
uniform mat4 shadowProjection;

uniform vec3  cameraPosition;
uniform vec3  previousCameraPosition;
uniform vec3  sunPosition;
uniform vec3  moonPosition;
uniform vec3  shadowLightPosition;
uniform vec3  upPosition;
uniform vec3  fogColor;
uniform vec3  skyColor;

uniform float frameTimeCounter;
uniform float rainStrength;
uniform float wetness;
uniform float viewWidth;
uniform float viewHeight;
uniform float near;
uniform float far;
uniform float nightVision;
uniform float blindness;
uniform float darknessFactor;
uniform float screenBrightness;

uniform int   frameCounter;
uniform int   isEyeInWater;
uniform int   worldTime;
uniform int   heldItemId;
uniform int   heldItemId2;
uniform int   heldBlockLightValue;
uniform int   heldBlockLightValue2;
uniform ivec2 eyeBrightnessSmooth;

const float PI = 3.14159265359;

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }
vec3  toLinear(vec3 c) { return pow(c, vec3(2.2)); }
float saturate(float x) { return clamp(x, 0.0, 1.0); }

// Interleaved gradient noise - temporally varied dither used by every ray march.
float ign(vec2 p) {
    p += mod(float(frameCounter), 64.0) * 5.588238;
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715))));
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

float vnoise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash12(i), hash12(i + vec2(1.0, 0.0)), u.x),
               mix(hash12(i + vec2(0.0, 1.0)), hash12(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 4; i++) { v += a * vnoise(p); p = p * 2.03 + vec2(17.1, 9.2); a *= 0.5; }
    return v;
}

// ---------------------------------------------------------------------------
//  Shadow space distortion - more resolution close to the player.
//  Must be identical in shadow.vsh and in every sampler.
// ---------------------------------------------------------------------------
const float SHADOW_DISTORT = 0.86;
float shadowDistortFactor(vec2 p) { return length(p) * SHADOW_DISTORT + (1.0 - SHADOW_DISTORT); }
vec3 distortShadow(vec3 p) {
    return vec3(p.xy / shadowDistortFactor(p.xy), p.z * 0.25);
}

// ---------------------------------------------------------------------------
//  Time of day
// ---------------------------------------------------------------------------
vec3 worldSunDir() { return normalize(mat3(gbufferModelViewInverse) * sunPosition); }

float dayFactor(float sunY)    { return smoothstep(-0.12, 0.12, sunY); }
float sunsetFactor(float sunY) { return (1.0 - smoothstep(0.02, 0.38, abs(sunY))) ; }

// Colour of the direct light (sun during the day, moon at night).
vec3 directLightColor(float sunY) {
    float day = dayFactor(sunY);
    vec3 noon    = vec3(1.00, 0.93, 0.82) * 3.4;
    vec3 golden  = vec3(1.00, 0.52, 0.22) * 2.4;
    vec3 sunCol  = mix(golden, noon, smoothstep(0.03, 0.45, sunY));
    vec3 moonCol = vec3(0.42, 0.55, 0.95) * 0.22;
    vec3 c = mix(moonCol, sunCol, day);
    // Fade to nothing right at the horizon crossing so the light switch is invisible.
    c *= smoothstep(0.0, 0.07, abs(sunY));
    c *= 1.0 - rainStrength * 0.82;
    return c * SUN_BRIGHTNESS;
}

vec3 ambientSkyColor(float sunY) {
    float day = dayFactor(sunY);
    vec3 dayAmb    = vec3(0.42, 0.56, 0.85) * 0.85;
    vec3 sunsetAmb = vec3(0.55, 0.42, 0.42) * 0.55;
    vec3 nightAmb  = vec3(0.07, 0.09, 0.17) * 0.55;
    vec3 c = mix(nightAmb, mix(sunsetAmb, dayAmb, smoothstep(0.05, 0.4, sunY)), day);
    c = mix(c, vec3(luma(c)) * 0.75, rainStrength * 0.7);
    return c * AMBIENT_BRIGHTNESS;
}

// ---------------------------------------------------------------------------
//  Procedural physically-inspired sky (world-space directions, linear HDR)
// ---------------------------------------------------------------------------
vec3 getSky(vec3 dir, vec3 sunDir) {
    float sunY   = sunDir.y;
    float day    = dayFactor(sunY);
    float sunset = sunsetFactor(sunY);

    float up = max(dir.y, 0.0);
    float horizon = pow(1.0 - up, 5.0);

    vec3 zenithDay    = vec3(0.05, 0.17, 0.62);
    vec3 horizonDay   = vec3(0.45, 0.62, 0.92);
    vec3 zenithNight  = vec3(0.0025, 0.004, 0.012);
    vec3 horizonNight = vec3(0.012, 0.018, 0.04);

    vec3 dayCol   = mix(zenithDay, horizonDay, horizon);
    vec3 nightCol = mix(zenithNight, horizonNight, horizon);
    vec3 col = mix(nightCol, dayCol, day);

    float mu = dot(dir, sunDir);
    float sd = max(mu, 0.0);

    // Golden-hour band hugging the horizon, strongest towards the sun.
    vec3 sunsetCol = vec3(1.0, 0.38, 0.10);
    float band = horizon * (0.35 + 1.4 * pow(sd, 3.0));
    col = mix(col, sunsetCol * 1.4, saturate(band * sunset * smoothstep(-0.25, 0.02, sunY)));
    // Purple tint opposite the sun at dusk.
    col += vec3(0.20, 0.10, 0.30) * sunset * horizon * (1.0 - sd) * 0.35 * smoothstep(-0.2, 0.0, sunY);

    // Mie forward-scattering halo around the sun.
    col += vec3(1.0, 0.82, 0.58) * (pow(sd, 12.0) * 0.45 + pow(sd, 80.0) * 1.6) * smoothstep(-0.1, 0.05, sunY);
    // Cold halo around the moon.
    col += vec3(0.30, 0.42, 0.75) * pow(max(-mu, 0.0), 40.0) * 0.12 * (1.0 - day);

    // Ground below the horizon.
    col *= mix(1.0, 0.3, smoothstep(0.0, -0.35, dir.y));

    // Overcast.
    float l = luma(col);
    col = mix(col, vec3(l) * vec3(0.85, 0.9, 1.0) * 0.75, rainStrength * 0.85);
    return col * 1.25;
}

// Screen <-> view helpers
vec3 screenToView(vec2 uv, float depth) {
    vec4 p = gbufferProjectionInverse * vec4(vec3(uv, depth) * 2.0 - 1.0, 1.0);
    return p.xyz / p.w;
}
vec3 viewToScreen(vec3 v) {
    vec4 p = gbufferProjection * vec4(v, 1.0);
    return (p.xyz / p.w) * 0.5 + 0.5;
}
float linearDepth(float d) {
    return (2.0 * near * far) / (far + near - (d * 2.0 - 1.0) * (far - near));
}
