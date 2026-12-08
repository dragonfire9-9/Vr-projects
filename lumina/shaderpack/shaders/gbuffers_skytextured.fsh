#version 120
// LUMINA - round, blinding HDR sun with corona; softly glowing moon.
#include "/lib/settings.glsl"
#include "/lib/common.glsl"

uniform sampler2D texture;
varying vec2 texcoord;
varying vec4 glcolor;
varying vec3 viewPos;

/* DRAWBUFFERS:0 */
void main() {
    vec3 V = normalize(viewPos);
    float cSun  = dot(V, normalize(sunPosition));
    float cMoon = dot(V, normalize(moonPosition));
    vec4 tex = texture2D(texture, texcoord) * glcolor;
    vec3 col;
    float a;
#ifdef ROUND_SUN
    if (cSun > cMoon) {
        // Angular distance from the sun centre.
        float ang = acos(clamp(cSun, -1.0, 1.0));
        float disc   = 1.0 - smoothstep(0.034, 0.040, ang);
        float corona = exp(-ang * 38.0) * 0.6 + exp(-ang * 9.0) * 0.08;
        float sunY = worldSunDir().y;
        vec3 sunTint = mix(vec3(1.0, 0.45, 0.15), vec3(1.0, 0.93, 0.82), smoothstep(0.0, 0.35, sunY));
        col = sunTint * (disc * 60.0 + corona * 6.0) * (1.0 - rainStrength);
        a = 1.0;
        gl_FragData[0] = vec4(col, saturate(disc + corona));
        return;
    }
#endif
    col = toLinear(tex.rgb) * 3.0 * vec3(0.85, 0.92, 1.0) * (1.0 - rainStrength * 0.8);
    a = tex.a;
    gl_FragData[0] = vec4(col, a);
}
