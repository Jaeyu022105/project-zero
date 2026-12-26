#version 150

// Lays the far land over the sky. Where large and small faces meet, single pixels can stay open: they take their
// neighbours' colour.

uniform sampler2D Land;
uniform float Strength;

in vec2 ndc;
out vec4 fragColor;

void main() {
    ivec2 p = ivec2(gl_FragCoord.xy);
    vec4 c = texelFetch(Land, p, 0);
    if (c.a == 0.0) {
        ivec2 last = textureSize(Land, 0) - 1;
        vec4 u = texelFetch(Land, min(p + ivec2(0, 1), last), 0), d = texelFetch(Land, max(p - ivec2(0, 1), ivec2(0)), 0);
        vec4 r = texelFetch(Land, min(p + ivec2(1, 0), last), 0), l = texelFetch(Land, max(p - ivec2(1, 0), ivec2(0)), 0);
        if (u.a > 0.0 && d.a > 0.0) c = (u + d) * 0.5;
        else if (l.a > 0.0 && r.a > 0.0) c = (l + r) * 0.5;
        else discard;
    }
    fragColor = vec4(c.rgb, c.a * Strength);
}
