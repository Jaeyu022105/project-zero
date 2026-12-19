#version 150
// Spreads the half-resolution cloud picture over the screen with a soft 3x3 tent, which also smooths the
// ray-march dither. The picture is premultiplied: blend with ONE, ONE_MINUS_SRC_ALPHA.

uniform sampler2D CloudSampler;
uniform vec2 TexelSize;

in vec2 ndc;
out vec4 fragColor;

void main() {
    vec2 uv = ndc * 0.5 + 0.5;
    vec4 c = texture(CloudSampler, uv) * 4.0;
    c += texture(CloudSampler, uv + vec2(TexelSize.x, 0.0)) * 2.0;
    c += texture(CloudSampler, uv - vec2(TexelSize.x, 0.0)) * 2.0;
    c += texture(CloudSampler, uv + vec2(0.0, TexelSize.y)) * 2.0;
    c += texture(CloudSampler, uv - vec2(0.0, TexelSize.y)) * 2.0;
    c += texture(CloudSampler, uv + TexelSize) + texture(CloudSampler, uv - TexelSize);
    c += texture(CloudSampler, uv + vec2(TexelSize.x, -TexelSize.y)) + texture(CloudSampler, uv + vec2(-TexelSize.x, TexelSize.y));
    fragColor = c / 16.0;
}
