#version 330

layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};

uniform sampler2D Sampler0;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

float fxDither(vec2 p) {
    return fract(52.9829189 * fract(dot(p, vec2(0.06711056, 0.00583715)))) - 0.5;
}

void main() {
    vec4 c = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    float a = clamp(c.a, 0.0, 1.0);
#ifdef FX_CUTOUT
    if (a < 0.5) {
        discard;
    }
#endif
#if defined(FX_ADDITIVE) || defined(FX_EMISSIVE)
    vec3 rgb = c.rgb * a;
#else
    vec3 rgb = c.rgb;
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
