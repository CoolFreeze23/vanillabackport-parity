#version 150

// Native 26.2 fog (shaders/include/fog.glsl): linear ramps, and the total fog is the larger of two ramps (the
// environmental one and the render-distance one), each on its own distance shape (0 = spherical, 1 = cylindrical).

float vbp_linear_fog_value(float vertexDistance, float fogStart, float fogEnd) {
    if (vertexDistance <= fogStart) {
        return 0.0;
    } else if (vertexDistance >= fogEnd) {
        return 1.0;
    }

    return (vertexDistance - fogStart) / (fogEnd - fogStart);
}

float vbp_fog_value(float sphericalDistance, float cylindricalDistance, float fogStart, float fogEnd, int fogShape,
                    float extraStart, float extraEnd, int extraShape) {
    float d0 = fogShape == 0 ? sphericalDistance : cylindricalDistance;
    float d1 = extraShape == 0 ? sphericalDistance : cylindricalDistance;
    return max(vbp_linear_fog_value(d0, fogStart, fogEnd), vbp_linear_fog_value(d1, extraStart, extraEnd));
}

vec4 vbp_apply_fog(vec4 inColor, float sphericalDistance, float cylindricalDistance, float fogStart, float fogEnd, int fogShape,
                   float extraStart, float extraEnd, int extraShape, vec4 fogColor) {
    float fogValue = vbp_fog_value(sphericalDistance, cylindricalDistance, fogStart, fogEnd, fogShape, extraStart, extraEnd, extraShape);
    return vec4(mix(inColor.rgb, fogColor.rgb, fogValue * fogColor.a), inColor.a);
}

float vbp_fog_fade(float sphericalDistance, float cylindricalDistance, float fogStart, float fogEnd, int fogShape,
                   float extraStart, float extraEnd, int extraShape) {
    return 1.0 - vbp_fog_value(sphericalDistance, cylindricalDistance, fogStart, fogEnd, fogShape, extraStart, extraEnd, extraShape);
}

// The 1.21.1 entry points, kept for shaders that were not rewritten (other mods' shaders too), now linear like native.
vec4 linear_fog(vec4 inColor, float vertexDistance, float fogStart, float fogEnd, vec4 fogColor) {
    float fogValue = vbp_linear_fog_value(vertexDistance, fogStart, fogEnd);
    return vec4(mix(inColor.rgb, fogColor.rgb, fogValue * fogColor.a), inColor.a);
}

float linear_fog_fade(float vertexDistance, float fogStart, float fogEnd) {
    return 1.0 - vbp_linear_fog_value(vertexDistance, fogStart, fogEnd);
}

float fog_distance(vec3 pos, int shape) {
    if (shape == 0) {
        return length(pos);
    } else {
        float distXZ = length(pos.xz);
        float distY = abs(pos.y);
        return max(distXZ, distY);
    }
}
