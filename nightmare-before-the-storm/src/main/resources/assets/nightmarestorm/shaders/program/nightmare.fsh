#version 150

// The Nightmare Before the Storm — single-pass atmosphere grade.
// Distortion wobble, chromatic aberration, cheap bloom (bright-pass from a 9-tap neighbourhood),
// hurt blur, desaturation, colour tint, vignette and film grain.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform float Time;
uniform float Vignette;
uniform float Grain;
uniform float Chromatic;
uniform float Distort;
uniform float Desaturate;
uniform vec3 Tint;
uniform float Bloom;
uniform float Blur;

out vec4 fragColor;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

vec3 sampleRGB(vec2 uv) {
    if (Chromatic <= 0.001) return texture(DiffuseSampler, uv).rgb;
    vec2 dir = (uv - 0.5) * Chromatic * 0.012;
    return vec3(texture(DiffuseSampler, uv + dir).r, texture(DiffuseSampler, uv).g, texture(DiffuseSampler, uv - dir).b);
}

void main() {
    vec2 uv = texCoord;
    if (Distort > 0.001) {
        uv.x += sin(uv.y * 18.0 + Time * 2.7) * 0.004 * Distort;
        uv.y += cos(uv.x * 14.0 + Time * 2.1) * 0.003 * Distort;
    }
    vec3 col = sampleRGB(uv);

    if (Blur > 0.001 || Bloom > 0.001) {
        vec3 acc = vec3(0.0);
        vec3 bright = vec3(0.0);
        float r = 2.5 + Blur * 3.0;
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) {
                vec3 s = texture(DiffuseSampler, uv + vec2(x, y) * oneTexel * r).rgb;
                acc += s;
                bright += max(s - 0.72, 0.0);
            }
        }
        acc /= 9.0;
        col = mix(col, acc, clamp(Blur, 0.0, 1.0));
        col += bright / 9.0 * Bloom * 1.6;
    }

    float lum = dot(col, vec3(0.299, 0.587, 0.114));
    col = mix(col, vec3(lum), clamp(Desaturate, 0.0, 1.0));
    col *= Tint;

    vec2 c = texCoord - 0.5;
    float v = 1.0 - dot(c, c) * 2.2 * Vignette;
    col *= clamp(v, 0.0, 1.0);

    if (Grain > 0.001) {
        float n = hash(texCoord * 731.0 + fract(Time * 13.0)) - 0.5;
        col += n * 0.06 * Grain;
    }
    fragColor = vec4(clamp(col, 0.0, 1.0), 1.0);
}
