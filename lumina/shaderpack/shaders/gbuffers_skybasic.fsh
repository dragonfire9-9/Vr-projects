#version 120
// LUMINA - procedural sky replacing the vanilla sky dome. Vanilla stars are kept
// and turned into twinkling HDR points.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

varying vec4 glcolor;

/* DRAWBUFFERS:013 */
void main() {
    vec2 uv = gl_FragCoord.xy / vec2(viewWidth, viewHeight);
    vec3 vp = screenToView(uv, 1.0);
    vec3 dirW = normalize(mat3(gbufferModelViewInverse) * vp);
    vec3 sunW = worldSunDir();

    bool isStar = glcolor.r == glcolor.g && glcolor.g == glcolor.b && glcolor.r > 0.0;
    vec3 col;
    if (isStar) {
        float tw = 0.6 + 0.4 * sin(frameTimeCounter * 3.0 + dot(gl_FragCoord.xy, vec2(12.9898, 78.233)));
        col = vec3(0.85, 0.9, 1.0) * glcolor.r * 6.0 * tw * (1.0 - dayFactor(sunW.y)) * (1.0 - rainStrength);
    } else {
        col = getSky(dirW, sunW);
    }
    gl_FragData[0] = vec4(col, 1.0);
    gl_FragData[1] = vec4(0.5, 0.5, 1.0, 1.0);
    gl_FragData[2] = vec4(0.0, 0.0, 1.0, 1.0);
}
