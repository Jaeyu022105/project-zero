#version 150

// How the wind moves plants (DESIGN-DOCUMENT.md §48). Used by the ground cover and by the blocks' own plants, so that a
// gust runs through both together. Places are blocks, wrapped round every 1024.

uniform vec4 Wind;      // direction it blows to (x, z), strength, seconds
uniform vec3 CamAt;     // the camera's place, wrapped
uniform sampler2D Pressed;

const float TURN = 6.2831853 / 1024.0;

// 0..1: how hard a gust pulls here right now. Long fronts cross the field, broken up so that no two are alike.
float gust(vec2 at) {
    float along = dot(at, Wind.xy), across = dot(at, vec2(-Wind.y, Wind.x));
    float bend = sin(across * TURN * 21.0 + Wind.w * 0.21) * 1.7 + sin(across * TURN * 55.0 - along * TURN * 13.0) * 0.8;
    float a = 0.5 + 0.5 * sin(along * TURN * 47.0 - Wind.w * 1.45 + bend);
    float b = 0.5 + 0.5 * sin(along * TURN * 113.0 - Wind.w * 2.6 - bend * 1.3);
    return a * a * (0.65 + 0.35 * b);
}

// How far the tip of a plant one block high moves. Runs on without a break from place to place, so leaves stay joined.
vec2 sway(vec2 at, float g) {
    float own = at.x * 2.3 + at.y * 3.1;
    float flutter = sin(Wind.w * 4.3 + own) * 0.6 + sin(Wind.w * 7.1 - own * 1.4) * 0.4;
    return (Wind.xy * (0.05 + 0.42 * g + 0.035 * flutter) + vec2(-Wind.y, Wind.x) * flutter * (0.03 + 0.05 * g)) * Wind.z;
}

// Where feet have been: the push (x, z) and how flat things lie (0..1), if it was at this height.
vec3 pressed(vec3 at) {
    vec4 p = texture(Pressed, at.xz / 64.0);
    float high = texelFetch(Pressed, ivec2(floor(at.xz * 2.0)) & 127, 0).a * 255.0;
    float off = abs(mod(at.y - high + 128.0, 256.0) - 128.0);
    return off > 1.6 ? vec3(0.0) : vec3(p.rg * 2.0 - 1.0, p.b);
}

// The blocks' own plants, leaves and hanging lanterns. Their models carry a short normal that says what they are and how
// far this corner is from where it is held (client/foliage/PlantWind); all other blocks have normals of length 1.
vec3 living(vec3 pos, vec3 n, float sky) {
    float len = dot(n, n);
    if (len > 0.5 || len < 0.00002) return pos;
    vec3 at = pos + CamAt;
    float out_ = smoothstep(0.35, 0.8, sky);
    if (n.y > 0.003) {
        float w = n.y / 0.3;
        vec2 move = sway(at.xz, gust(at.xz)) * out_ * w * 0.62;
        vec3 trod = pressed(vec3(at.x, at.y - w, at.z));
        pos.xz += move * (1.0 - trod.z) + trod.xy * trod.z * min(w, 1.0) * 0.45;
        pos.y -= trod.z * min(w, 1.0) * 0.40 + dot(move, move) * 0.3;
    } else if (n.y < -0.003) {
        float g = gust(at.xz);
        vec2 move = sway(at.xz + at.y * 0.35, g) * out_ * 0.20;
        pos.xz += move;
        pos.y += (move.x - move.y) * 0.35;
    } else if (n.x > 0.003) {
        float w = n.x / 0.045;
        float swing = sin(Wind.w * 1.9 + at.x * 0.7 + at.z * 0.9) * 0.028 + sin(Wind.w * 1.27 - at.x * 0.4) * 0.016;
        pos.xz += (Wind.xy * (swing + 0.03 * gust(at.xz)) + vec2(-Wind.y, Wind.x) * swing * 0.45) * w * out_ * Wind.z;
    }
    return pos;
}
