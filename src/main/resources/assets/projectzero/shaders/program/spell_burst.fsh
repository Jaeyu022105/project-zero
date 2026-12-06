#version 150

// Project Zero big-spell screen pass (owner exception 2026-12-06: screen shaders for magic only).
// Our own shader: a shockwave ring that bends the picture as it rolls out from the spell, a bloom
// burst that lets bright magic bleed light, and a white release flash. All three are off at 0.

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

uniform vec2 InSize;
uniform float Bloom;
uniform float Ripple;
uniform float CenterX;
uniform float CenterY;
uniform float Flash;

out vec4 fragColor;

void main() {
    vec2 uv = texCoord;
    float aspect = InSize.x / InSize.y;

    if (Ripple > 0.0) {
        vec2 d = uv - vec2(CenterX, CenterY);
        d.x *= aspect;
        float dist = length(d);
        float radius = Ripple * 1.25;
        float band = (dist - radius) / 0.09;
        if (abs(band) < 1.0) {
            float push = (1.0 - band * band) * (1.0 - Ripple) * 0.04;
            vec2 dir = d / max(dist, 0.0001);
            dir.x /= aspect;
            uv -= dir * push;
        }
    }

    vec3 col = texture(DiffuseSampler, uv).rgb;

    if (Bloom > 0.0) {
        vec3 glow = vec3(0.0);
        for (int i = -3; i <= 3; i++) {
            for (int j = -3; j <= 3; j++) {
                vec3 s = texture(DiffuseSampler, uv + vec2(float(i), float(j)) * oneTexel * 3.0).rgb;
                glow += max(s - vec3(0.55), vec3(0.0));
            }
        }
        col += glow / 49.0 * 3.0 * Bloom;
    }

    col = mix(col, vec3(1.0), clamp(Flash, 0.0, 1.0));
    fragColor = vec4(col, 1.0);
}
