#version 120
// ============================================================================
//  LUMINA - composite: water depth & caustics, screen-space reflections,
//  atmospheric fog and volumetric god rays.
// ============================================================================
#include "/lib/settings.glsl"
#include "/lib/common.glsl"
#include "/lib/water.glsl"

/*
const int colortex0Format = RGBA16F;
const int colortex1Format = RGBA16;
const int colortex3Format = RGBA16;
const int colortex4Format = RGBA16F;
const bool colortex4Clear = true;
const vec4 colortex3ClearColor = vec4(0.0, 0.0, 0.0, 1.0);
const vec4 shadowcolor0ClearColor = vec4(1.0, 1.0, 1.0, 0.0);
*/

uniform sampler2D colortex0;
uniform sampler2D colortex1;
uniform sampler2D colortex3;
uniform sampler2D depthtex0;
uniform sampler2D depthtex1;
uniform sampler2DShadow shadowtex1;

varying vec2 texcoord;

float fresnelSchlickRefl(float cosT, float f0) {
    return f0 + (1.0 - f0) * pow(1.0 - clamp(cosT, 0.0, 1.0), 5.0);
}

// ---------------------------------------------------------------------------
//  Screen-space reflections (view-space ray march with binary refinement)
// ---------------------------------------------------------------------------
vec4 traceSSR(vec3 origin, vec3 dir, float dither) {
    float stepLen = 0.35 + length(origin) * 0.025;
    vec3 stepV = dir * stepLen;
    vec3 pos = origin + dir * 0.1 + stepV * dither;

    for (int i = 0; i < SSR_STEPS; i++) {
        vec3 sp = viewToScreen(pos);
        if (sp.x < 0.0 || sp.x > 1.0 || sp.y < 0.0 || sp.y > 1.0 || pos.z > -near) break;

        float sceneD = texture2D(depthtex0, sp.xy).r;
        if (sceneD < 0.56) { pos += stepV; stepV *= 1.3; continue; } // hand
        vec3 sceneV = screenToView(sp.xy, sceneD);
        float diff = pos.z - sceneV.z;      // < 0 : ray is behind the surface

        if (diff < 0.0 && diff > -(length(stepV) * 3.0 + 0.4)) {
            // Binary search refinement
            for (int j = 0; j < 5; j++) {
                stepV *= 0.5;
                pos += (diff < 0.0) ? -stepV : stepV;
                sp = viewToScreen(pos);
                sceneV = screenToView(sp.xy, texture2D(depthtex0, sp.xy).r);
                diff = pos.z - sceneV.z;
            }
            vec2 edge = smoothstep(vec2(0.0), vec2(0.08), sp.xy) * (1.0 - smoothstep(vec2(0.92), vec2(1.0), sp.xy));
            if (texture2D(depthtex0, sp.xy).r >= 1.0) return vec4(0.0); // hit sky -> use sky fallback
            return vec4(texture2D(colortex0, sp.xy).rgb, edge.x * edge.y);
        }
        pos += stepV;
        stepV *= 1.28;
    }
    return vec4(0.0);
}

// ---------------------------------------------------------------------------
//  Volumetric light: march the view ray through the shadow map.
// ---------------------------------------------------------------------------
float hgPhase(float mu, float g) {
    float g2 = g * g;
    return (1.0 - g2) / (4.0 * PI * pow(1.0 + g2 - 2.0 * g * mu, 1.5));
}

vec3 volumetricLight(vec3 viewPos, float isSky, float dither) {
    vec3 endP = (gbufferModelViewInverse * vec4(viewPos, 1.0)).xyz;
    vec3 startP = gbufferModelViewInverse[3].xyz;
    float maxDist = shadowDistance * 0.9;
    vec3 ray = endP - startP;
    float rayLen = (isSky > 0.5) ? maxDist : min(length(ray), maxDist);
    vec3 dir = normalize(ray);

    float stepL = rayLen / float(GODRAY_STEPS);
    float lit = 0.0;
    for (int i = 0; i < GODRAY_STEPS; i++) {
        vec3 p = startP + dir * stepL * (float(i) + dither);
        vec3 sc = (shadowProjection * vec4((shadowModelView * vec4(p, 1.0)).xyz, 1.0)).xyz;
        sc = distortShadow(sc) * 0.5 + 0.5;
        // Weight nearer samples a little more - fog is denser close up visually.
        lit += shadow2D(shadowtex1, vec3(sc.xy, sc.z - 0.0002)).r;
    }
    lit /= float(GODRAY_STEPS);

    vec3 sunW = worldSunDir();
    vec3 lightW = normalize(mat3(gbufferModelViewInverse) * shadowLightPosition);
    float mu = dot(dir, lightW);
    float phase = hgPhase(mu, 0.72) * 2.2 + hgPhase(mu, -0.2) * 0.6 + 0.04;

    float sunset = sunsetFactor(sunW.y) * dayFactor(sunW.y);
    float density = 0.0035 + sunset * 0.009 + rainStrength * 0.012;
    if (isEyeInWater == 1) density = 0.03;
    float amount = 1.0 - exp(-rayLen * density);

    vec3 col = directLightColor(sunW.y) * lit * phase * amount;
    if (isEyeInWater == 1) col *= vec3(0.25, 0.75, 1.0);
    // Reduce indoors; full strength when the player can see the sky.
    float eyeSky = float(eyeBrightnessSmooth.y) / 240.0;
    col *= mix(0.35, 1.0, eyeSky);
    return col * GODRAY_STRENGTH * 3.0;
}

/* DRAWBUFFERS:0 */
void main() {
    vec3 color  = texture2D(colortex0, texcoord).rgb;
    float d0    = texture2D(depthtex0, texcoord).r;
    float d1    = texture2D(depthtex1, texcoord).r;
    vec4  mat   = texture2D(colortex3, texcoord);
    vec3  N     = normalize(texture2D(colortex1, texcoord).rgb * 2.0 - 1.0);
    float dither = ign(gl_FragCoord.xy);

    vec3 viewPos0 = screenToView(texcoord, d0);
    vec3 viewPos1 = screenToView(texcoord, d1);
    vec3 V = normalize(viewPos0);
    vec3 dirW = mat3(gbufferModelViewInverse) * V;
    vec3 sunW = worldSunDir();
    float isSky = d0 >= 1.0 ? 1.0 : 0.0;
    bool isWater = mat.g > 0.75;
    float skyLight = mat.b;
    float eyeSky = float(eyeBrightnessSmooth.y) / 240.0;

    // ---- Looking through a water surface: depth tint + caustics ----
    if (isWater && isEyeInWater == 0) {
        float thickness = length(viewPos1) - length(viewPos0);
        if (d1 >= 1.0) thickness = 64.0;
#ifdef WATER_CAUSTICS
        vec3 bedW = (gbufferModelViewInverse * vec4(viewPos1, 1.0)).xyz + cameraPosition;
        float c = caustics(bedW);
        color *= 1.0 + c * 0.9 * exp(-thickness * 0.25) * skyLight * dayFactor(sunW.y);
#endif
        vec3 absorb = exp(-thickness * vec3(0.45, 0.12, 0.08));
        vec3 scatter = ambientSkyColor(sunW.y) * vec3(0.05, 0.28, 0.32) * (0.2 + skyLight * 0.8);
        color = color * absorb + scatter * (1.0 - exp(-thickness * 0.2));
    }
    if (isEyeInWater == 1 && isSky < 0.5) {
#ifdef WATER_CAUSTICS
        vec3 wp = (gbufferModelViewInverse * vec4(viewPos0, 1.0)).xyz + cameraPosition;
        color *= 1.0 + caustics(wp) * 0.7 * skyLight * dayFactor(sunW.y);
#endif
    }

    // ---- Reflections (water, glass, wet ground, polished blocks) ----
#ifdef WATER_REFLECTIONS
    if (mat.r > 0.01 && isSky < 0.5 && isEyeInWater == 0) {
        vec3 R = reflect(V, N);
        float NdotV = max(dot(N, -V), 0.0);
        float f0 = isWater ? 0.02 : 0.04;
        float fres = fresnelSchlickRefl(NdotV, f0);
        vec4 ssr = traceSSR(viewPos0, R, dither);
        vec3 Rw = mat3(gbufferModelViewInverse) * R;
        vec3 skyRefl = getSky(normalize(vec3(Rw.x, abs(Rw.y), Rw.z)), sunW) * smoothstep(0.3, 0.9, skyLight);
        vec3 refl = mix(skyRefl, ssr.rgb, ssr.a);
        color = mix(color, refl, fres * mat.r);
    }
#endif

    // ---- Fog ----
    float dist = length(viewPos0);
    if (isEyeInWater == 1) {
        vec3 wf = ambientSkyColor(sunW.y) * vec3(0.04, 0.22, 0.28) * (0.15 + eyeSky * 0.85) + vec3(0.0, 0.01, 0.015);
        color = mix(color, wf, 1.0 - exp(-dist * 0.07));
    } else if (isEyeInWater == 2) {
        color = mix(color, vec3(2.0, 0.6, 0.1), 1.0 - exp(-dist * 0.9));
    } else if (isEyeInWater == 3) {
        color = mix(color, vec3(0.75, 0.8, 0.9), 1.0 - exp(-dist * 0.6));
    } else if (isSky < 0.5) {
        vec3 fogCol = getSky(normalize(vec3(dirW.x, max(dirW.y, 0.02), dirW.z)), sunW);
        fogCol *= mix(0.12, 1.0, max(eyeSky, skyLight));
        float density = (0.0012 + rainStrength * 0.012) * FOG_DENSITY;
        float fogAmt = 1.0 - exp(-dist * density);
        // Height fog collects in valleys.
        float h = (gbufferModelViewInverse * vec4(viewPos0, 1.0)).y + cameraPosition.y;
        fogAmt += (1.0 - fogAmt) * (1.0 - exp(-dist * 0.004 * FOG_DENSITY)) * exp(-max(h - 62.0, 0.0) * 0.06) * 0.35;
        // Hide the chunk border.
        fogAmt = max(fogAmt, smoothstep(far * 0.72, far * 0.98, dist));
        color = mix(color, fogCol, saturate(fogAmt));
    }
    color = mix(color, vec3(0.0), blindness * saturate(dist / 8.0));

    // ---- Volumetric god rays ----
#ifdef GODRAYS
    color += volumetricLight(viewPos0, isSky, dither) * (1.0 - blindness);
#endif

    gl_FragData[0] = vec4(max(color, vec3(0.0)), 1.0);
}
