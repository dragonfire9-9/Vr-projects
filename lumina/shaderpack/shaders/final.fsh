#version 120
// ============================================================================
//  LUMINA - final: bloom, anamorphic glare, lens flare, auto exposure,
//  filmic tone mapping, colour grade, vignette, chromatic aberration, grain.
// ============================================================================
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

uniform sampler2D colortex0;
uniform sampler2D colortex4;
uniform sampler2D depthtex0;
varying vec2 texcoord;

// ACES filmic curve (Narkowicz fit).
vec3 aces(vec3 x) {
    return clamp((x * (2.51 * x + 0.03)) / (x * (2.43 * x + 0.59) + 0.14), 0.0, 1.0);
}

vec3 lensFlare(vec2 uv, vec2 sunUV, float vis) {
    vec3 f = vec3(0.0);
    vec2 toCenter = vec2(0.5) - sunUV;
    float aspect = viewWidth / viewHeight;
    // Ghosts along the sun -> centre axis.
    for (int i = 0; i < 6; i++) {
        float fi = float(i);
        float k = -0.35 + fi * 0.42;
        vec2 gp = sunUV + toCenter * (1.0 + k);
        vec2 dv = (uv - gp) * vec2(aspect, 1.0);
        float size = 0.025 + fract(fi * 0.618) * 0.06;
        float ring = smoothstep(size, size * 0.75, length(dv));
        vec3 tint = 0.5 + 0.5 * cos(vec3(0.0, 2.1, 4.2) + fi * 1.7);
        f += tint * ring * 0.05;
    }
    // Halo ring around the screen centre opposite the sun.
    vec2 hv = (uv - (vec2(0.5) + toCenter * 0.5)) * vec2(aspect, 1.0);
    float halo = smoothstep(0.03, 0.0, abs(length(hv) - 0.32));
    f += vec3(0.6, 0.8, 1.0) * halo * 0.03;
    // Starburst glare around the sun itself.
    vec2 sv = (uv - sunUV) * vec2(aspect, 1.0);
    float ang = atan(sv.y, sv.x);
    float rays = pow(abs(sin(ang * 6.0 + 0.3)), 18.0) + pow(abs(sin(ang * 4.0 + 1.1)), 30.0) * 0.6;
    float sd = length(sv);
    f += vec3(1.0, 0.85, 0.6) * (rays * exp(-sd * 9.0) * 0.6 + exp(-sd * 5.0) * 0.25);
    return f * vis;
}

void main() {
    vec2 uv = texcoord;
    if (isEyeInWater == 1) {
        uv += vec2(sin(uv.y * 25.0 + frameTimeCounter * 2.0), cos(uv.x * 20.0 + frameTimeCounter * 1.7)) * 0.0012;
    }

    vec3 color;
#ifdef CHROMATIC_ABERRATION
    vec2 ca = (uv - 0.5) * 0.0025 * dot(uv - 0.5, uv - 0.5) * 4.0;
    color.r = texture2D(colortex0, uv + ca).r;
    color.g = texture2D(colortex0, uv).g;
    color.b = texture2D(colortex0, uv - ca).b;
#else
    color = texture2D(colortex0, uv).rgb;
#endif

#ifdef BLOOM
    vec3 bloom = texture2D(colortex4, uv).rgb;
    color = mix(color, bloom, 0.14 * BLOOM_STRENGTH);
    color += bloom * 0.04 * BLOOM_STRENGTH;
    #ifdef ANAMORPHIC_GLARE
    // Horizontal streak - the "cinema lens" glare on bright lights.
    vec3 streak = vec3(0.0);
    for (int i = -8; i <= 8; i++) {
        float o = float(i) * 0.018;
        streak += texture2D(colortex4, uv + vec2(o, 0.0)).rgb * exp(-abs(float(i)) * 0.3);
    }
    streak = max(streak / 6.0 - 0.8, 0.0);
    color += streak * vec3(0.35, 0.55, 1.0) * 0.12 * BLOOM_STRENGTH;
    #endif
#endif

    // ---- Sun lens flare & glare ----
#ifdef LENS_FLARE
    vec4 sc = gbufferProjection * vec4(sunPosition, 1.0);
    if (sc.w > 0.0) {
        vec2 sunUV = (sc.xy / sc.w) * 0.5 + 0.5;
        if (sunUV.x > -0.2 && sunUV.x < 1.2 && sunUV.y > -0.2 && sunUV.y < 1.2) {
            float vis = 0.0;
            for (int i = 0; i < 9; i++) {
                vec2 o = vec2(mod(float(i), 3.0) - 1.0, floor(float(i) / 3.0) - 1.0) * 0.012;
                vis += texture2D(depthtex0, clamp(sunUV + o, 0.0, 1.0)).r >= 1.0 ? 1.0 : 0.0;
            }
            vis /= 9.0;
            vec2 edge = smoothstep(vec2(-0.2), vec2(0.05), sunUV) * (1.0 - smoothstep(vec2(0.95), vec2(1.2), sunUV));
            vis *= edge.x * edge.y;
            float sunY = worldSunDir().y;
            vis *= smoothstep(-0.02, 0.08, sunY) * (1.0 - rainStrength) * float(isEyeInWater == 0);
            vec3 sunTint = mix(vec3(1.0, 0.55, 0.25), vec3(1.0), smoothstep(0.0, 0.4, sunY));
            color += lensFlare(uv, sunUV, vis) * sunTint * 2.0 * LENS_FLARE_STRENGTH;
        }
    }
#endif

    // ---- Exposure ----
    float exposure = EXPOSURE * 1.1;
#ifdef AUTO_EXPOSURE
    float eyeSky = float(eyeBrightnessSmooth.y) / 240.0;
    float eyeBlock = float(eyeBrightnessSmooth.x) / 240.0;
    float day = dayFactor(worldSunDir().y);
    float sceneLight = max(eyeSky * mix(0.25, 1.0, day), eyeBlock * 0.6);
    exposure *= mix(2.6, 1.0, smoothstep(0.0, 0.8, sceneLight));
#endif
    color *= exposure;

    color = aces(color);
    color = pow(color, vec3(1.0 / 2.2));

    // ---- Grade ----
    float l = luma(color);
    color = mix(vec3(l), color, SATURATION);
    color = (color - 0.5) * CONTRAST + 0.5;
    // Warm highlights / cool shadows split tone.
    color += mix(vec3(-0.008, 0.0, 0.015), vec3(0.012, 0.004, -0.01), smoothstep(0.2, 0.8, l));

#ifdef VIGNETTE
    vec2 vv = texcoord - 0.5;
    color *= 1.0 - dot(vv, vv) * 0.55 * VIGNETTE_STRENGTH;
#endif
#ifdef FILM_GRAIN
    color += (hash12(gl_FragCoord.xy + mod(float(frameCounter), 128.0) * 13.7) - 0.5) * 0.012;
#endif
    // Dither to kill banding in skies.
    color += (hash12(gl_FragCoord.xy * 1.37) - 0.5) / 255.0;

    gl_FragColor = vec4(clamp(color, 0.0, 1.0), 1.0);
}
