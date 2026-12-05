#version 330
#extension GL_ARB_separate_shader_objects : require

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

uniform sampler2D Sampler0;

layout(location = 0) in vec2 texCoord0;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) in vec3 flowPos;

layout(location = 0) out vec4 fragColor;

float fxDither(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))) - 0.5;
}

void main() {
    float time = TextureMat[2].w;
    float kind = floor(texCoord0.x);
    float erosion = floor(texCoord0.y) / 16.0;
    vec2 l = (fract(texCoord0) - 0.02) / 0.96 * 2.0 - 1.0;
    vec4 tint = vertexColor * ColorModulator;
    vec2 pa = vec2(flowPos.x + flowPos.z * 0.71, flowPos.y);
    vec2 pb = vec2(flowPos.x - flowPos.z * 0.63, flowPos.y);
#ifdef FX_SMOKE
    float a;
    vec3 rgb;
    float shape = clamp(1.0 - dot(l, l), 0.0, 1.0);
    shape = shape * shape * (3.0 - 2.0 * shape);
    float n1 = texture(Sampler0, pa * vec2(0.034, 0.026) + vec2(time * 0.010, -time * 0.030)).r;
    float n2 = texture(Sampler0, pb * vec2(0.085, 0.066) + vec2(n1 * 0.12, -time * 0.062)).b;
    float n = n1 * 0.62 + n2 * 0.58;
    float d = shape * (0.30 + 1.45 * n);
    a = smoothstep(0.16 + erosion, 0.80 + erosion, d) * tint.a;
    rgb = tint.rgb * (0.62 + 0.80 * n2);
#else
    float n1 = texture(Sampler0, pa * vec2(0.060, 0.034) + vec2(0.0, -time * 0.16)).r;
    float n2 = texture(Sampler0, pb * vec2(0.130, 0.078) + vec2(n1 * 0.10, -time * 0.33)).g;
    float n = n1 * 0.55 + n2 * 0.95;
    float shape = 1.0;
    if (kind < 0.5) {
        float w = mix(1.0, 0.28, smoothstep(-0.4, 1.0, l.y));
        vec2 q = vec2(l.x / w, l.y);
        shape = clamp(1.0 - dot(q, q), 0.0, 1.0);
        shape *= shape;
    } else if (kind > 2.5 && kind < 3.5) {
        shape = clamp(1.0 - l.x * l.x, 0.0, 1.0) * clamp(1.0 - l.y * l.y, 0.0, 1.0);
        shape *= shape;
    } else if (kind > 1.5) {
        shape = clamp(1.0 - dot(l, l), 0.0, 1.0);
        shape *= shape;
    }
    float d = shape * (0.22 + 1.5 * n);
    float a = smoothstep(erosion, erosion + 0.5, d);
    float hot = smoothstep(0.95, 1.6, d);
    if (kind > 0.5 && kind < 1.5) {
        a = smoothstep(0.22, 0.85, n1 * 0.8 + n2 * 0.45);
        hot = 0.0;
    }
    if (kind > 2.5 && kind < 3.5) {
        a = shape;
        hot = shape;
    } else if (kind > 1.5 && kind < 2.5) {
        a = shape * (0.72 + 0.38 * n1 + 0.22 * n2) * (1.0 - erosion * 4.0 * (1.0 - shape));
        hot = 0.0;
    }
    vec3 rgb = mix(tint.rgb, vec3(0.90, 1.0, 0.95), hot * 0.28) * (1.0 + 0.35 * hot) * a * tint.a;
    a *= tint.a;
#endif
    if (max(max(rgb.r, rgb.g), max(rgb.b, a)) < 0.0015) {
        discard;
    }
#ifdef FX_ERASE
    fragColor = vec4(0.0, 0.0, 0.0, a);
#elif defined(FX_GLOW)
    fragColor = vec4(rgb * 0.5, a);
#else
    fragColor = vec4(rgb + fxDither(gl_FragCoord.xy) / 255.0, a);
#endif
}
