#version 150

#moj_import <fog.glsl>
#moj_import <vbp_terrain.glsl>

uniform sampler2D Sampler0;
// vbp: native terrain sampling + chunk fade
uniform float ChunkVisibility;
uniform vec2 VbpTextureSize;
uniform int VbpTerrainSampling;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = vbp_sample_terrain(Sampler0, texCoord0, VbpTextureSize, VbpTerrainSampling) * vertexColor * ColorModulator;
    color = mix(FogColor * vec4(1, 1, 1, color.a), color, ChunkVisibility);
    if (color.a < 0.5) {
        discard;
    }
    fragColor = linear_fog(color, vertexDistance, FogStart, FogEnd, FogColor);
}
