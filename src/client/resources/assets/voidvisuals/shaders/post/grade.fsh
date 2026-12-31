#version 330

uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform GradeConfig {
    vec4 TintSaturation;
    vec4 ShadowsContrast;
};

out vec4 fragColor;

void main() {
    vec3 c = texture(InSampler, texCoord).rgb;
    float luma = dot(c, vec3(0.299, 0.587, 0.114));
    c = mix(vec3(luma), c, TintSaturation.a);
    c = (c - 0.5) * ShadowsContrast.a + 0.5;
    c = c * TintSaturation.rgb + ShadowsContrast.rgb * (1.0 - luma);
    fragColor = vec4(clamp(c, 0.0, 1.0), 1.0);
}
