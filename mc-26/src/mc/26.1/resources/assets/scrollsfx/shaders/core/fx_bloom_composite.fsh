#version 330

uniform sampler2D InSampler;
layout(std140) uniform FxPost {
    vec4 Texel;
    vec4 BloomA;
    vec4 BloomB;
    vec4 Lift;
    vec4 Gamma;
    vec4 Gain;
    vec4 Tint;
    vec4 Flash;
    vec4 Wave;
    vec4 Lens;
    vec4 Zoom;
    vec4 Ground;
    vec4 ViewUp;
    vec4 ProjInv;
};

in vec2 texCoord;
out vec4 fragColor;

vec3 tap(vec2 uv) { return texture(InSampler, uv).rgb; }

void main() {
    vec2 t = Texel.xy;
    vec2 uv = texCoord;
    vec3 col = tap(uv) * 4.0;
    col += (tap(uv + vec2(t.x, 0)) + tap(uv - vec2(t.x, 0)) + tap(uv + vec2(0, t.y)) + tap(uv - vec2(0, t.y))) * 2.0;
    col += tap(uv + t) + tap(uv - t) + tap(uv + vec2(t.x, -t.y)) + tap(uv + vec2(-t.x, t.y));
    col /= 16.0;
    vec3 bloom = col * 2.0 * BloomB.x;
    bloom = bloom / (1.0 + bloom * 0.35);
    float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    fragColor = vec4(bloom + n / 255.0, 0.0);
}
