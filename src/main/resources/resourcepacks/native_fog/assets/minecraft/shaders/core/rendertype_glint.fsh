#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform float GlintAlpha;

in float vertexDistance;
in float vbpFogSph;
in float vbpFogCyl;
uniform float FogExtraStart;
uniform float FogExtraEnd;
uniform int FogExtraShape;
uniform int FogShape;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 color = texture(Sampler0, texCoord0) * ColorModulator;
    if (color.a < 0.1) {
        discard;
    }
    float fade = vbp_fog_fade(vbpFogSph, vbpFogCyl, FogStart, FogEnd, FogShape, FogExtraStart, FogExtraEnd, FogExtraShape) * GlintAlpha;
    fragColor = vec4(color.rgb * fade, color.a);
}
