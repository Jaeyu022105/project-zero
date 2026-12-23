#version 150
// A System window drawn as one picture: scan bar, glitch rows, colour split, flash and dissolve.
// The picture is premultiplied: blend with ONE, ONE_MINUS_SRC_ALPHA.

uniform sampler2D PanelSampler;
uniform vec4 Region;    // u0, v0, u1, v1 of the window in the picture (v runs up)
uniform vec2 PanelSize; // window size in GUI pixels
uniform float Time;
uniform float Glitch;
uniform float Split;
uniform float Flash;
uniform float Dissolve;
uniform float Alpha;
uniform float Solid;    // 1: the picture is a copy of the screen, ignore its alpha

in vec2 uv;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453);
}

vec4 pick(vec2 p) {
    vec2 q = clamp(p, 0.0, 1.0);
    vec4 c = texture(PanelSampler, mix(Region.xy, Region.zw, vec2(q.x, 1.0 - q.y)));
    c.a = max(c.a, Solid);
    return c;
}

void main() {
    float beat = floor(Time * 24.0);
    float band = floor(uv.y * PanelSize.y / 5.0);
    vec2 u = uv;
    u.x += (hash(vec2(band, beat)) - 0.5) * Glitch * step(0.45, hash(vec2(band * 3.1, beat + 7.0)));
    if (u.x < 0.0 || u.x > 1.0) discard;
    if (hash(floor(uv * PanelSize / 5.0)) < Dissolve) discard;
    vec4 c = pick(u);
    if (Split > 0.0005) {
        c.r = pick(u + vec2(Split, 0.0)).r;
        c.b = pick(u - vec2(Split, 0.0)).b;
    }
    c.rgb += vec3(0.35, 0.85, 1.0) * Flash * c.a;
    float bar = abs(fract(uv.y * 0.8 - Time * 0.22) - 0.5);
    c.rgb += vec3(0.10, 0.30, 0.40) * c.a * smoothstep(0.03, 0.0, bar) * 0.5 * (1.0 - Solid);
    fragColor = c * Alpha;
}
