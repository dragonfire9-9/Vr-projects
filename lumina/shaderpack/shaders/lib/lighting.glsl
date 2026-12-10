// ============================================================================
//  LUMINA - shared lighting model
//  Sun / moon direct light with soft coloured shadows, sky ambient,
//  flickering warm block light, dynamic hand-held light and glare specular.
// ============================================================================

vec3 heldLightColor(int id) {
    if (id == 20002) return vec3(0.25, 0.80, 1.00);  // soul torch / lantern / campfire
    if (id == 20003) return vec3(1.00, 0.12, 0.04);  // redstone torch
    if (id == 20004) return vec3(0.80, 0.92, 1.00);  // sea lantern, froglights, beacon
    if (id == 20005) return vec3(1.00, 0.90, 1.00);  // end rod
    if (id == 20006) return vec3(1.00, 0.45, 0.10);  // lava bucket, magma
    if (id == 20007) return vec3(0.60, 0.90, 0.45);  // glow berries, glow lichen
    return vec3(1.00, 0.60, 0.28);                   // fire, torches, lanterns
}

// Dynamic light emitted by the items held in either hand.
vec3 handLight(vec3 viewPos, vec3 N) {
#ifdef DYNAMIC_HANDLIGHT
    float d = length(viewPos);
    vec3 L = -normalize(viewPos + vec3(0.25, 0.3, 0.0)); // light sits slightly below/right of the eye
    float ndl = mix(1.0, max(dot(N, L), 0.0), 0.65);
    vec3 total = vec3(0.0);
    float l1 = float(heldBlockLightValue);
    float l2 = float(heldBlockLightValue2);
    if (l1 > 0.5) {
        float a = (l1 / 15.0) * saturate(1.0 - d / (l1 + 1.0));
        total += heldLightColor(heldItemId) * a * a / (1.0 + d * d * 0.015);
    }
    if (l2 > 0.5) {
        float a = (l2 / 15.0) * saturate(1.0 - d / (l2 + 1.0));
        total += heldLightColor(heldItemId2) * a * a / (1.0 + d * d * 0.015);
    }
    float flicker = 1.0;
#ifdef TORCH_FLICKER
    flicker = 0.93 + 0.07 * vnoise(vec2(frameTimeCounter * 9.0, 3.7));
#endif
    return total * ndl * flicker * 2.6 * HANDLIGHT_BRIGHTNESS;
#else
    return vec3(0.0);
#endif
}

vec3 blockLight(float bl) {
    float flicker = 1.0;
#ifdef TORCH_FLICKER
    float t = frameTimeCounter;
    flicker = 0.94 + 0.04 * sin(t * 11.0 + sin(t * 3.7) * 2.0) + 0.04 * (vnoise(vec2(t * 7.0, 1.3)) - 0.5) * 2.0;
#endif
    float soft = bl * bl * bl;
    float hot  = pow(bl, 10.0);
    vec3 warm  = vec3(1.00, 0.55, 0.24);
    vec3 core  = vec3(1.00, 0.80, 0.55);
    return (warm * soft * 1.5 + core * hot * 1.3) * flicker * BLOCKLIGHT_BRIGHTNESS;
}

// GGX distribution + Schlick fresnel - used for the sun glare on every surface.
float ggx(float NdotH, float rough) {
    float a = rough * rough;
    float a2 = a * a;
    float d = NdotH * NdotH * (a2 - 1.0) + 1.0;
    return a2 / (PI * d * d + 1e-5);
}
float fresnelSchlick(float cosT, float f0) {
    return f0 + (1.0 - f0) * pow(1.0 - saturate(cosT), 5.0);
}

struct Surface {
    vec3  albedo;     // linear
    vec3  N;          // view space
    vec3  viewPos;
    vec2  lm;         // block, sky (0..1)
    float smoothness;
    float f0;
    float sss;        // translucency (leaves, plants)
};

// Returns lit HDR colour. `shadowVis` already contains shadow sampling.
vec3 shadeSurface(Surface s, vec3 shadowVis, out vec3 specOut) {
    vec3 sunDirW = worldSunDir();
    float sunY = sunDirW.y;
    vec3 L = normalize(shadowLightPosition);
    vec3 V = -normalize(s.viewPos);
    vec3 Nw = mat3(gbufferModelViewInverse) * s.N;

    float NdotL = dot(s.N, L);
    float diffuse = max(NdotL, 0.0);
    // Leaves and grass let light through - wrap lighting + back scatter.
    if (s.sss > 0.0) {
        float wrap = saturate((NdotL + 0.6) / 1.6);
        float back = pow(saturate(dot(-V, L)), 6.0) * 1.4;
        diffuse = mix(diffuse, wrap * 0.9 + back * 0.5, s.sss);
    }

    // Fade out shadow map near its edge and fall back on the sky light map.
    vec3 playerPos = (gbufferModelViewInverse * vec4(s.viewPos, 1.0)).xyz;
    float edge = smoothstep(shadowDistance * 0.8, shadowDistance * 0.98, length(playerPos.xz));
    shadowVis = mix(shadowVis, vec3(smoothstep(0.82, 0.97, s.lm.y)), edge);

    vec3 direct  = directLightColor(sunY) * diffuse * shadowVis;

    float skyL = s.lm.y;
    float skyAmbient = skyL * skyL * (0.7 + 0.3 * Nw.y);
    vec3 ambient = ambientSkyColor(sunY) * skyAmbient;
    ambient += vec3(0.6, 0.7, 1.0) * MIN_LIGHT;
    ambient += vec3(0.5, 0.6, 0.5) * nightVision * 0.6;

    vec3 light = direct + ambient + blockLight(s.lm.x) + handLight(s.viewPos, s.N);
    light *= 1.0 - darknessFactor * 0.7;

    specOut = vec3(0.0);
#ifdef SPECULAR_HIGHLIGHTS
    vec3 H = normalize(L + V);
    float NdotH = max(dot(s.N, H), 0.0);
    float rough = max(1.0 - s.smoothness, 0.04);
    float F = fresnelSchlick(max(dot(H, V), 0.0), s.f0);
    float D = ggx(NdotH, rough);
    specOut = directLightColor(sunY) * shadowVis * D * F * max(NdotL, 0.0) * 0.5;
    specOut = min(specOut, vec3(40.0));
#endif

    return s.albedo * light;
}
