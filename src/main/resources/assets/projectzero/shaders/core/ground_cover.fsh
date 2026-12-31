#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 tint;
in vec3 light;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 c = texture(Sampler0, texCoord0);
    if (c.a < 0.5) discard;
    // grey pixels take the colour of the grass here, coloured ones keep their own
    float own = step(0.06, max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b)));
    vec3 col = mix(c.rgb * tint.rgb * 1.12, c.rgb, own) * light * ColorModulator.rgb;
    fragColor = linear_fog(vec4(col, 1.0), vertexDistance, FogStart, FogEnd, FogColor);
}
