#version 330

uniform sampler2D GlowSampler;
uniform sampler2D SceneSampler;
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

float luma(vec3 c) { return dot(c, vec3(0.2126, 0.7152, 0.0722)); }

vec3 tap(vec2 uv) { return texture(GlowSampler, uv).rgb; }

void main() {
    vec2 t = Texel.xy;
    vec2 uv = texCoord;
    vec3 a = tap(uv + t * vec2(-2, -2)), b = tap(uv + t * vec2(0, -2)), c = tap(uv + t * vec2(2, -2));
    vec3 d = tap(uv + t * vec2(-1, -1)), e = tap(uv + t * vec2(1, -1));
    vec3 f = tap(uv + t * vec2(-2, 0)), g = tap(uv), h = tap(uv + t * vec2(2, 0));
    vec3 i = tap(uv + t * vec2(-1, 1)), j = tap(uv + t * vec2(1, 1));
    vec3 k = tap(uv + t * vec2(-2, 2)), l = tap(uv + t * vec2(0, 2)), m = tap(uv + t * vec2(2, 2));
    vec3 g0 = (d + e + i + j) * 0.25, g1 = (a + b + f + g) * 0.25, g2 = (b + c + g + h) * 0.25;
    vec3 g3 = (f + g + k + l) * 0.25, g4 = (g + h + l + m) * 0.25;
    vec3 col;
    if (BloomB.w > 0.5) {
        float s0 = 1.0 / (1.0 + luma(g0) * 2.0), s1 = 1.0 / (1.0 + luma(g1) * 2.0), s2 = 1.0 / (1.0 + luma(g2) * 2.0);
        float s3 = 1.0 / (1.0 + luma(g3) * 2.0), s4 = 1.0 / (1.0 + luma(g4) * 2.0);
        col = (g0 * s0 * 0.5 + (g1 * s1 + g2 * s2 + g3 * s3 + g4 * s4) * 0.125)
            / (s0 * 0.5 + (s1 + s2 + s3 + s4) * 0.125);
    } else {
        col = g0 * 0.5 + (g1 + g2 + g3 + g4) * 0.125;
    }
    if (BloomB.y > 0.0) {
        float gb = max(col.r, max(col.g, col.b));
        float knee = BloomB.y * 0.5;
        float soft = clamp(gb - BloomB.y + knee, 0.0, 2.0 * knee);
        soft = soft * soft / (4.0 * knee + 1e-4);
        col *= max(soft, gb - BloomB.y) / max(gb, 1e-4);
    }
    if (BloomA.z > 0.0) {
        vec3 s = (texture(SceneSampler, uv + t * vec2(-1, -1)).rgb + texture(SceneSampler, uv + t * vec2(1, -1)).rgb
                + texture(SceneSampler, uv + t * vec2(-1, 1)).rgb + texture(SceneSampler, uv + t * vec2(1, 1)).rgb) * 0.25;
        float br = max(s.r, max(s.g, s.b));
        float soft = clamp(br - BloomA.x + BloomA.y, 0.0, 2.0 * BloomA.y);
        soft = soft * soft / (4.0 * BloomA.y + 1e-4);
        float contrib = max(soft, br - BloomA.x) / max(br, 1e-4);
        col += s * contrib * BloomA.z * 0.5;
    }
    float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(col + n / 255.0, 1.0);
}
