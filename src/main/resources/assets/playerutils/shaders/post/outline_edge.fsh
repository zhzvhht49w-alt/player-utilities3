#version 330

uniform sampler2D DilatedSampler;
uniform sampler2D MaskSampler;

out vec4 fragColor;

// Rand = verbreiterte Silhouette minus ursprüngliche Silhouette.
void main() {
    ivec2 pos = ivec2(gl_FragCoord.xy);
    vec4 dilated = texelFetch(DilatedSampler, pos, 0);
    bool inside = texelFetch(MaskSampler, pos, 0).a > 0.0;
    fragColor = (inside || dilated.a == 0.0) ? vec4(0.0) : vec4(dilated.rgb, 1.0);
}
