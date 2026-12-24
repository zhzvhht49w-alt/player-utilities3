#version 330

uniform sampler2D InSampler;

layout(std140) uniform OutlineConfig {
    int Radius;
};

out vec4 fragColor;

// Verbreitert die Silhouette in eine Richtung und übernimmt die Farbe des nächsten Treffers.
void main() {
    ivec2 pos = ivec2(gl_FragCoord.xy);
    ivec2 limit = textureSize(InSampler, 0) - 1;
    vec4 result = texelFetch(InSampler, pos, 0);
    for (int i = 1; i <= Radius && result.a == 0.0; i++) {
        result = texelFetch(InSampler, clamp(pos + ivec2(0, 1) * i, ivec2(0), limit), 0);
        if (result.a == 0.0) {
            result = texelFetch(InSampler, clamp(pos - ivec2(0, 1) * i, ivec2(0), limit), 0);
        }
    }
    fragColor = result;
}
