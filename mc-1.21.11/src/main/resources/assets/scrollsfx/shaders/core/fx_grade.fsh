#version 330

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

vec3 scene(vec2 uv, vec2 caDir) {
    vec3 c;
    c.r = texture(SceneSampler, uv + caDir).r;
    c.g = texture(SceneSampler, uv).g;
    c.b = texture(SceneSampler, uv - caDir).b;
    return c;
}

void main() {
    vec2 uv = texCoord;
    float aspect = Texel.w / Texel.z;
    if (Zoom.w > 0.0) {
        vec2 p = uv * vec2(aspect, 1.0);
        float t = Ground.w;
        vec2 off = vec2(sin(p.y * 41.0 + t * 9.0) + 0.6 * sin(p.x * 23.0 - t * 6.5 + p.y * 7.0),
                        cos(p.x * 37.0 - t * 8.0) + 0.6 * sin(p.y * 19.0 + t * 5.0 + p.x * 5.0));
        uv += off * Zoom.w * 0.0032;
    }
    vec2 toC = uv - Wave.xy;
    vec2 toCa = vec2(toC.x * aspect, toC.y);
    float r = length(toCa);
    vec2 dir = r > 1e-5 ? vec2(toCa.x / aspect, toCa.y) / r : vec2(0.0);
    float ring = 0.0;
    if (Wave.w != 0.0) {
        float x = (r - Wave.z) / max(Lens.x, 1e-3);
        ring = exp(-x * x) * x * -1.6;
        uv -= dir * ring * Wave.w;
    }
    vec2 fromMid = uv - 0.5;
    uv = 0.5 + fromMid * (1.0 - Lens.w * 0.06);
    vec2 caDir = (uv - 0.5) * (Lens.y * (0.012 + 0.02 * abs(ring)));
    vec3 col;
    if (Zoom.z > 0.001) {
        vec2 toward = Zoom.xy - uv;
        float jitter = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
        vec3 sum = vec3(0.0);
        float wsum = 0.0;
        for (int i = 0; i < 12; i++) {
            float k = (float(i) + jitter) / 12.0;
            float w = 1.0 - 0.6 * k;
            sum += scene(uv + toward * k * Zoom.z * 0.22, caDir) * w;
            wsum += w;
        }
        col = sum / wsum;
    } else {
        col = scene(uv, caDir);
    }

    if (dot(Ground.rgb, vec3(1.0)) > 0.001) {
        vec3 ray = normalize(vec3((texCoord.x * 2.0 - 1.0) * ProjInv.x, (texCoord.y * 2.0 - 1.0) * ProjInv.y, -1.0));
        float elev = dot(ray, ViewUp.xyz);
        float below = smoothstep(0.04, -0.22, elev);
        col += (col * 2.2 + 0.012) * Ground.rgb * below;
    }
    col *= ViewUp.w;

    col *= Gain.w;
    col = col * Gain.rgb + Lift.rgb * (1.0 - col);
    col = pow(max(col, 0.0), 1.0 / max(Gamma.rgb, vec3(0.05)));
    float l = luma(col);
    float jade = smoothstep(0.06, 0.25, col.g - max(col.r, col.b)) * smoothstep(0.18, 0.5, l);
    col = mix(vec3(l), col, mix(Lift.w, 1.0, ProjInv.z * jade));
    col = (col - 0.45) * Gamma.w + 0.45;
    col *= mix(vec3(1.0), Tint.rgb, Tint.w);
    col = clamp(col, 0.0, 1.0);
    col = 1.0 - (1.0 - col) * (1.0 - Flash.rgb * Flash.w);
    vec2 v = (texCoord - 0.5) * vec2(aspect, 1.0) * 1.15;
    float vig = smoothstep(0.35, 1.05, length(v));
    col *= 1.0 - Lens.z * vig * vig;
    float n = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5;
    fragColor = vec4(col + n / 255.0, 1.0);
}
