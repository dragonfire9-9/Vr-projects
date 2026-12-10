#version 120
// LUMINA - shadow map pass (shares wind animation with the main pass)
#include "/lib/settings.glsl"
#include "/lib/common.glsl"
#include "/lib/waving.glsl"

uniform mat4 shadowModelViewInverse;
attribute vec4 mc_Entity;
attribute vec4 mc_midTexCoord;

varying vec2  texcoord;
varying vec4  glcolor;
varying float matId;

void main() {
    texcoord = (gl_TextureMatrix[0] * gl_MultiTexCoord0).xy;
    glcolor  = gl_Color;
    matId    = mc_Entity.x;

    vec4 pp = shadowModelViewInverse * (gl_ModelViewMatrix * gl_Vertex);
#ifdef WAVING_FOLIAGE
    vec3 wp = pp.xyz + cameraPosition;
    pp.xyz += waveTerrain(wp, matId, gl_MultiTexCoord0.t < mc_midTexCoord.t);
#endif
    vec4 cp = gl_ProjectionMatrix * (shadowModelView * pp);
    cp.xyz = distortShadow(cp.xyz);
    gl_Position = cp;
}
