#version 150

#moj_import <fog.glsl>

uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in float vbpFogSph;
in float vbpFogCyl;
uniform float FogExtraStart;
uniform float FogExtraEnd;
uniform int FogExtraShape;
uniform int FogShape;
flat in vec4 vertexColor;

out vec4 fragColor;

void main() {
    fragColor = vbp_apply_fog(vertexColor, vbpFogSph, vbpFogCyl, FogStart, FogEnd, FogShape, FogExtraStart, FogExtraEnd, FogExtraShape, FogColor);
}
