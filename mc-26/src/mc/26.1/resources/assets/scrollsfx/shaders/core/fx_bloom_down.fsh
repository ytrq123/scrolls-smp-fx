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
    vec3 a = tap(uv + t * vec2(-2, -2)), b = tap(uv + t * vec2(0, -2)), c = tap(uv + t * vec2(2, -2));
    vec3 d = tap(uv + t * vec2(-1, -1)), e = tap(uv + t * vec2(1, -1));
    vec3 f = tap(uv + t * vec2(-2, 0)), g = tap(uv), h = tap(uv + t * vec2(2, 0));
    vec3 i = tap(uv + t * vec2(-1, 1)), j = tap(uv + t * vec2(1, 1));
    vec3 k = tap(uv + t * vec2(-2, 2)), l = tap(uv + t * vec2(0, 2)), m = tap(uv + t * vec2(2, 2));
    vec3 col = (d + e + i + j) * 0.125 + (a + c + k + m) * 0.03125 + (b + f + h + l) * 0.0625 + g * 0.125;
    float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(col + n / 255.0, 1.0);
}
