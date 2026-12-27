#version 150
// Spreads the half-resolution cloud picture over the screen. Inside a cloud it takes the mean of 4 x 4 pixels, which
// cancels the 4 x 4 dither of the march completely; at edges a tighter 3 x 3 tent keeps the outline.
// The picture is premultiplied: blend with ONE, ONE_MINUS_SRC_ALPHA.

uniform sampler2D CloudSampler;
uniform vec2 TexelSize;

in vec2 ndc;
out vec4 fragColor;

void main() {
    vec2 uv = ndc * 0.5 + 0.5;
    vec4 mean = vec4(0.0);
    for (int y = 0; y < 4; y++) {
        for (int x = 0; x < 4; x++) mean += texture(CloudSampler, uv + (vec2(x, y) - 1.5) * TexelSize);
    }
    mean /= 16.0;

    vec4 c = texture(CloudSampler, uv) * 4.0;
    c += texture(CloudSampler, uv + vec2(TexelSize.x, 0.0)) * 2.0;
    c += texture(CloudSampler, uv - vec2(TexelSize.x, 0.0)) * 2.0;
    c += texture(CloudSampler, uv + vec2(0.0, TexelSize.y)) * 2.0;
    c += texture(CloudSampler, uv - vec2(0.0, TexelSize.y)) * 2.0;
    c += texture(CloudSampler, uv + TexelSize) + texture(CloudSampler, uv - TexelSize);
    c += texture(CloudSampler, uv + vec2(TexelSize.x, -TexelSize.y)) + texture(CloudSampler, uv + vec2(-TexelSize.x, TexelSize.y));
    c /= 16.0;

    vec4 gap = abs(c - mean);
    fragColor = mix(mean, c, smoothstep(0.05, 0.14, max(max(gap.r, gap.g), max(gap.b, gap.a))));
}
