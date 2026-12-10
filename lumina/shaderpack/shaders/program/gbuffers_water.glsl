// ============================================================================
//  LUMINA - translucent geometry: water, stained glass, ice, portals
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

#include "/lib/water.glsl"

#ifdef VSH
attribute vec4 mc_Entity;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord  = (gl_TextureMatrix[1] * gl_MultiTexCoord1).xy;
    lmcoord  = clamp(lmcoord * (33.05 / 32.0) - (1.05 / 32.0), 0.0, 1.0);
    glcolor  = gl_Color;
    normal   = normalize(gl_NormalMatrix * gl_Normal);
    matId    = mc_Entity.x;

    vec4 vp = gl_ModelViewMatrix * gl_Vertex;
    vec4 pp = gbufferModelViewInverse * vp;
    worldPos = pp.xyz + cameraPosition;

#ifdef WATER_WAVES
    vec3 nW = mat3(gbufferModelViewInverse) * normal;
    if (abs(matId - ID_WATER) < 0.5 && nW.y > 0.5) {
        // Gentle physical displacement of the surface, kept below the block top.
        pp.y += (waterHeight(worldPos.xz) * 0.05 - 0.03);
    }
#endif
    vp = gbufferModelView * pp;
    viewPos = vp.xyz;

    vec3 sv = (shadowModelView * vec4(pp.xyz + mat3(gbufferModelViewInverse) * normal * 0.05, 1.0)).xyz;
    shadowClip = (shadowProjection * vec4(sv, 1.0)).xyz;
    gl_Position = gl_ProjectionMatrix * vp;
}
#endif

#ifdef FSH
uniform sampler2D texture;

#include "/lib/shadows.glsl"
#include "/lib/lighting.glsl"

/* DRAWBUFFERS:013 */
void main() {
    vec4 tex = texture2D(texture, texcoord);
    vec4 albedo = tex * glcolor;
    bool isWater = abs(matId - ID_WATER) < 0.5;

    Surface s;
    s.N          = normalize(normal);
    s.viewPos    = viewPos;
    s.lm         = lmcoord;
    s.sss        = 0.0;
    float reflectivity;
    vec3 emissive = vec3(0.0);

    if (isWater) {
        vec3 nW = mat3(gbufferModelViewInverse) * s.N;
        if (nW.y > 0.5) {
            nW = waterNormalWorld(worldPos, length(viewPos));
        } else {
            // Waterfalls / sides: scrolling ripples.
            nW = normalize(nW + vec3(vnoise(worldPos.xy * 2.0 + frameTimeCounter * vec2(0.0, 2.5)) - 0.5) * 0.15);
        }
        s.N = normalize(mat3(gbufferModelView) * nW);
        // Biome-tinted water body; most of its colour comes from depth fog in composite.
        vec3 tint = toLinear(glcolor.rgb);
        s.albedo = mix(tint * vec3(0.25, 0.65, 0.75), toLinear(albedo.rgb), 0.25) * 0.55;
        s.smoothness = 0.985;
        s.f0 = 0.02;
        albedo.a = 0.22;
        reflectivity = 1.0;
    } else {
        s.albedo = toLinear(albedo.rgb);
        s.smoothness = 0.93;
        s.f0 = 0.05;
        reflectivity = 0.45 * (1.0 - albedo.a * 0.5);
        if (abs(matId - ID_EMISSIVE) < 0.5) { // nether portal
            emissive = s.albedo * 4.0 * EMISSIVE_STRENGTH;
            reflectivity = 0.0;
        }
    }

    float NdotL = dot(s.N, normalize(shadowLightPosition));
    vec3 shadowVis = sampleShadow(shadowClip, abs(NdotL), ign(gl_FragCoord.xy));

    vec3 spec;
    vec3 col = shadeSurface(s, shadowVis, spec);
    // Make the sun glint on water an intense glare source for bloom + flares.
    if (isWater) spec *= 2.5;
    // Pre-multiply so the specular glint is added at full strength even though
    // the water body itself is mostly transparent:  out*a = body*alpha + spec.
    float a = clamp(albedo.a + luma(spec) * 0.05, albedo.a, 1.0);
    col = ((col + emissive) * albedo.a + spec) / a;

    gl_FragData[0] = vec4(col, a);
    gl_FragData[1] = vec4(s.N * 0.5 + 0.5, 1.0);
    gl_FragData[2] = vec4(reflectivity, isWater ? 1.0 : 0.5, lmcoord.y, 1.0);
}
#endif
