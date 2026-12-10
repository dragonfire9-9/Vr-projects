#version 120
// LUMINA - shadow map pass. Water is skipped so light and caustics reach the sea bed;
// stained glass writes its colour into shadowcolor0 for coloured shadows.
#include "/lib/settings.glsl"

uniform sampler2D texture;
varying vec2  texcoord;
varying vec4  glcolor;
varying float matId;

void main() {
    if (abs(matId - ID_WATER) < 0.5) discard;
    vec4 c = texture2D(texture, texcoord) * glcolor;
    if (c.a < 0.1) discard;
    gl_FragData[0] = c;
}
