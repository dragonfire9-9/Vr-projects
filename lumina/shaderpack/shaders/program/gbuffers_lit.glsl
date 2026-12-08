// ============================================================================
//  LUMINA - forward-lit geometry: terrain, block entities, entities,
//  hand (view model), particles.
//  Variants are selected by TERRAIN / BLOCK / ENTITIES / HAND / PARTICLES.
// ============================================================================
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

varying vec2  texcoord;
varying vec2  lmcoord;
varying vec4  glcolor;
varying vec3  normal;
varying vec3  viewPos;
varying vec3  shadowClip;
varying vec3  worldPos;
varying float matId;

// ---------------------------------------------------------------------------
#ifdef VSH
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;

#include "/lib/waving.glsl"

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord  = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    lmcoord  = clamp(lmcoord * (33.05 / 32.0) - (1.05 / 32.0), 0.0, 1.0);
    glcolor  = gl_Color;
    normal   = normalize(gl_NormalMatrix * gl_Normal);

#if defined TERRAIN
    matId = mc_Entity.x;
#else
    matId = 0.0;
#endif

    vec4 vp = gl_ModelViewMatrix * gl_Vertex;

#ifdef HAND
    // ---- View model animation: breathing, look-inertia and movement lag ----
    #ifdef VIEWMODEL_BREATHING
    float t = frameTimeCounter;
    vp.y += sin(t * 1.55) * 0.0045 * VIEWMODEL_SWAY_STRENGTH;
    vp.x += sin(t * 0.77) * 0.0030 * VIEWMODEL_SWAY_STRENGTH;
    #endif
    #ifdef VIEWMODEL_SWAY
    // Where the camera was looking last frame, expressed in this frame's view space.
    vec3 prevFwd = mat3(gbufferModelView) * (transpose(mat3(gbufferPreviousModelView)) * vec3(0.0, 0.0, -1.0));
    vec2 lag = clamp(prevFwd.xy, vec2(-0.08), vec2(0.08));
    vec3 vel = mat3(gbufferModelView) * (cameraPosition - previousCameraPosition);
    vel = clamp(vel, vec3(-0.6), vec3(0.6));
    float handDist = length(vp.xyz);
    vp.xy += lag * handDist * 0.55 * VIEWMODEL_SWAY_STRENGTH;
    vp.xyz -= vel * vec3(0.05, 0.08, 0.03) * VIEWMODEL_SWAY_STRENGTH;
    #endif
    viewPos    = vp.xyz;
    worldPos   = vec3(0.0);
    shadowClip = vec3(0.0);
    gl_Position = gl_ProjectionMatrix * vp;
#else
    vec4 pp = gbufferModelViewInverse * vp;
    worldPos = pp.xyz + cameraPosition;
    #if defined TERRAIN && defined WAVING_FOLIAGE
    bool isTop = gl_MultiTexCoord0.t < mc_midTexCoord.t;
    pp.xyz += waveTerrain(worldPos, matId, isTop);
    #endif
    vp = gbufferModelView * pp;
    viewPos = vp.xyz;

    // Normal-offset shadow coordinate (reduces acne without peter-panning).
    vec3 nW = mat3(gbufferModelViewInverse) * normal;
    float offs = 0.03 + length(pp.xyz) * 0.0025;
    vec3 sv = (shadowModelView * vec4(pp.xyz + nW * offs, 1.0)).xyz;
    shadowClip = (shadowProjection * vec4(sv, 1.0)).xyz;

    gl_Position = gl_ProjectionMatrix * vp;
#endif
}
#endif

// ---------------------------------------------------------------------------
#ifdef FSH
uniform sampler2D texture;
uniform vec4 entityColor;

#include "/lib/shadows.glsl"
#include "/lib/lighting.glsl"

/* DRAWBUFFERS:013 */
void main() {
    vec4 albedo = texture2D(texture, texcoord) * glcolor;
#ifdef ENTITIES
    albedo.rgb = mix(albedo.rgb, entityColor.rgb, entityColor.a);
#endif
#ifdef PARTICLES
    if (albedo.a < 0.004) discard;
#else
    if (albedo.a < 0.1) discard;
#endif

    vec3 srgb = albedo.rgb;
    Surface s;
    s.albedo     = toLinear(srgb);
    s.N          = normalize(normal);
    s.viewPos    = viewPos;
    s.lm         = lmcoord;
    s.smoothness = 0.18 + luma(srgb) * 0.15;
    s.f0         = 0.04;
    s.sss        = 0.0;

    float id = matId;
    vec3 emissive = vec3(0.0);
    float reflectivity = 0.0;

#ifdef PARTICLES
    // Particles are camera-facing; light them from the front.
    s.N = vec3(0.0, 0.0, 1.0);
    s.sss = 1.0;
    // Hot, saturated particles (flame, embers, sparks, magic) glow.
    float sat = (max(srgb.r, max(srgb.g, srgb.b)) - min(srgb.r, min(srgb.g, srgb.b)));
    float hot = smoothstep(0.55, 0.95, max(srgb.r, max(srgb.g, srgb.b))) * smoothstep(0.25, 0.6, sat);
    emissive = s.albedo * hot * smoothstep(0.85, 1.0, lmcoord.x + 0.1) * 6.0 * EMISSIVE_STRENGTH;
#endif

    if (abs(id - ID_LEAVES) < 0.5 || abs(id - ID_PLANT) < 0.5 || abs(id - ID_PLANT_LOW) < 0.5 || abs(id - ID_PLANT_HIGH) < 0.5) {
        s.sss = 1.0;
        s.smoothness = 0.35;
    } else if (abs(id - ID_EMISSIVE) < 0.5 || abs(id - ID_FIRE) < 0.5) {
        float l = luma(srgb);
        float mask = smoothstep(0.42, 0.85, l);
        if (abs(id - ID_FIRE) < 0.5) mask = 1.0;
        emissive = s.albedo * mask * 5.0 * EMISSIVE_STRENGTH;
    } else if (abs(id - ID_LAVA) < 0.5) {
        emissive = s.albedo * (3.0 + 4.0 * luma(srgb)) * EMISSIVE_STRENGTH;
    } else if (abs(id - ID_METAL) < 0.5) {
        s.smoothness = 0.82; s.f0 = 0.6; reflectivity = 0.35;
    } else if (abs(id - ID_POLISHED) < 0.5) {
        s.smoothness = 0.7; s.f0 = 0.05; reflectivity = 0.15;
    } else if (abs(id - ID_GEM) < 0.5) {
        s.smoothness = 0.9; s.f0 = 0.17; reflectivity = 0.3;
        emissive = s.albedo * 0.15;
    }

    // ---- Rain: darkened wet surfaces and reflective puddles ----
    vec3 Nw = mat3(gbufferModelViewInverse) * s.N;
#if defined TERRAIN && defined RAIN_PUDDLES
    float wet = wetness * smoothstep(0.88, 0.97, lmcoord.y);
    if (wet > 0.001 && s.sss < 0.5) {
        float upward = smoothstep(0.7, 0.95, Nw.y);
        float puddle = smoothstep(0.48, 0.62, fbm(worldPos.xz * 0.18)) * upward;
        float w = wet * mix(0.45, 1.0, puddle);
        s.albedo *= mix(1.0, 0.6, w);
        s.smoothness = mix(s.smoothness, 0.97, w * mix(0.6, 1.0, puddle));
        s.f0 = mix(s.f0, 0.02, w);
        reflectivity = max(reflectivity, wet * puddle * 0.9 + wet * upward * 0.15);
    }
#endif

    vec3 shadowVis = vec3(1.0);
#ifndef HAND
    float NdotL = dot(s.N, normalize(shadowLightPosition));
    if (NdotL > 0.0 || s.sss > 0.0) {
        shadowVis = sampleShadow(shadowClip, abs(NdotL), ign(gl_FragCoord.xy));
    } else {
        shadowVis = vec3(0.0);
    }
#else
    shadowVis = vec3(smoothstep(0.75, 0.95, lmcoord.y));
#endif

    vec3 spec;
    vec3 col = shadeSurface(s, shadowVis, spec);
    col += spec + emissive;

#ifdef ENTITIES
    // Glowing mobs / spectral outline brightness boost
    col += s.albedo * entityColor.a * 0.5;
#endif

    gl_FragData[0] = vec4(col, albedo.a);
    gl_FragData[1] = vec4(s.N * 0.5 + 0.5, 1.0);
    gl_FragData[2] = vec4(reflectivity, 0.0, lmcoord.y, 1.0);
}
#endif
