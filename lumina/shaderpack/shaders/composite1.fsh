#version 120
#extension GL_ARB_shader_texture_lod : enable
// ============================================================================
//  LUMINA - bloom: wide, energy-conserving multi-scale glow built from the
//  mip chain of the HDR scene.
// ============================================================================
#include "/lib/settings.glsl"

const bool colortex0MipmapEnabled = true;

uniform sampler2D colortex0;
uniform float viewWidth;
uniform float viewHeight;
varying vec2 texcoord;

vec3 blurLod(vec2 uv, float lod) {
    vec2 px = exp2(lod) / vec2(viewWidth, viewHeight);
    vec3 c = vec3(0.0);
    float w = 0.0;
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            float k = exp(-float(x * x + y * y) * 0.35);
            vec3 s = texture2DLod(colortex0, uv + vec2(x, y) * px * 1.25, lod).rgb;
            // Soft knee so only genuinely bright light spreads strongly.
            float l = dot(s, vec3(0.2126, 0.7152, 0.0722));
            s *= mix(0.25, 1.0, smoothstep(0.6, 3.0, l));
            c += min(s, vec3(64.0)) * k;
            w += k;
        }
    }
    return c / w;
}

/* DRAWBUFFERS:4 */
void main() {
    vec3 bloom = vec3(0.0);
#ifdef BLOOM
    bloom += blurLod(texcoord, 1.0) * 0.30;
    bloom += blurLod(texcoord, 2.0) * 0.25;
    bloom += blurLod(texcoord, 3.0) * 0.20;
    bloom += blurLod(texcoord, 4.0) * 0.13;
    bloom += blurLod(texcoord, 5.0) * 0.08;
    bloom += blurLod(texcoord, 6.0) * 0.04;
#endif
    gl_FragData[0] = vec4(bloom, 1.0);
}
