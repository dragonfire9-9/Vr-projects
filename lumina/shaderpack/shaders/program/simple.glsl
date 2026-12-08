// ============================================================================
//  LUMINA - simple programs: clouds, weather, lines, glowing overlays
// ============================================================================
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

varying vec2 texcoord;
varying vec2 lmcoord;
varying vec4 glcolor;
varying vec3 viewPos;

#ifdef VSH
void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    lmcoord  = clamp((gl_TextureMatrix[1] * gl_MultiTexCoord1).xy * (33.05 / 32.0) - (1.05 / 32.0), 0.0, 1.0);
    glcolor  = gl_Color;
    vec4 vp  = gl_ModelViewMatrix * gl_Vertex;
#ifdef WEATHER
    // Slant the rain with the wind.
    vec4 pp = gbufferModelViewInverse * vp;
    float h = pp.y;
    pp.x += h * 0.12 * (1.0 + rainStrength);
    pp.z += h * 0.05;
    vp = gbufferModelView * pp;
#endif
    viewPos = vp.xyz;
    gl_Position = gl_ProjectionMatrix * vp;
}
#endif

#ifdef FSH
uniform sampler2D texture;

/* DRAWBUFFERS:0 */
void main() {
    vec4 tex = texture2D(texture, texcoord);
    vec4 c = tex * glcolor;
    vec3 sunW = worldSunDir();
    vec3 col;
    float a = c.a;

#if defined CLOUDS
    if (a < 0.05) discard;
    vec3 V = normalize(viewPos);
    vec3 dirW = mat3(gbufferModelViewInverse) * V;
    float mu = max(dot(dirW, sunW), 0.0);
    vec3 lit = directLightColor(sunW.y) * (0.35 + pow(mu, 6.0) * 1.6) + ambientSkyColor(sunW.y) * 1.3;
    col = toLinear(c.rgb) * lit;
    // Fade into the sky with distance.
    float d = length(viewPos);
    vec3 sky = getSky(normalize(dirW), sunW);
    col = mix(col, sky, smoothstep(far * 0.6, far * 3.5, d));
    a *= 0.85 * (1.0 - smoothstep(far * 2.0, far * 4.0, d));
#elif defined WEATHER
    if (a < 0.02) discard;
    vec3 sky = getSky(vec3(0.0, 1.0, 0.0), sunW);
    col = mix(vec3(0.9), sky * 1.5, 0.5) * (0.25 + lmcoord.y * 0.75) + vec3(1.0, 0.6, 0.3) * lmcoord.x * lmcoord.x * 0.6;
    a *= 0.35;
#elif defined BASIC
    if (a < 0.01) discard;
    col = toLinear(c.rgb);       // selection outline, leash etc.
#elif defined GLOW
    if (a < 0.01) discard;
    col = toLinear(c.rgb) * 4.0 * EMISSIVE_STRENGTH;  // spider eyes, beacon beam, enchant glint
#else
    col = toLinear(c.rgb);
#endif

    gl_FragData[0] = vec4(col, a);
}
#endif
