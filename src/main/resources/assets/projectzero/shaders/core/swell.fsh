#version 150

#moj_import <projectzero:water.glsl>

// The moving sea: its waves, foam and whirlpools. How water looks is in include/water.glsl, the same as for the blocks.

uniform sampler2D Foam;
uniform sampler2D Shore;    // which single blocks have water at the sea's height
uniform sampler2D LightMap;
uniform mat4 WaveA;
uniform mat4 WaveB;
uniform vec4 Shape;
uniform vec2 Crest; // how steep the sea is on the whole, and how many times that breaks
uniform vec4 Origin;
uniform sampler2D Land; // depth of the far land, which the game's own depth knows nothing of
uniform vec2 Far;       // turns that into blocks (FarRenderer.depthA and B), 0 without far land
uniform vec3 Eye;
uniform sampler2D Tint; // the colour of the biome's water, chunk by chunk
// a column for each ship: where it is from the eye, and which way it points over half its length; then how slim it is
uniform mat4 Hulls;
uniform vec4 Slim;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;
uniform vec4 Whirl;  // sea/swell/Whirl.java: middle, half width, 0 shut to 1 wide open
uniform vec2 Ring;   // a ring of water running out: how far it is, how high
uniform vec3 Spin;   // its depth, how far it has turned, and the hole in its middle

float fall(float r) {
    float s = 1.0 - clamp((r - 8.0) / (Whirl.z - 8.0), 0.0, 1.0);
    return s * s;
}

float dip(vec2 p) {
    vec2 d = p - Whirl.xy;
    float r = length(d), off = (r - Ring.x) / 6.5, up = Ring.y > 0.0 ? Ring.y * exp(-off * off) : 0.0;
    if (Whirl.w <= 0.0 || r >= Whirl.z) return up;
    float f = fall(r);
    float ridge = sin(3.0 * (atan(d.y, d.x) - Spin.y) + 7.8 * log(max(r, 2.0)));
    return up - Spin.x * Whirl.w * f + ridge * 0.55 * Whirl.w * 4.0 * f * (1.0 - f);
}

float calm(vec2 p) {
    float r = length(p - Whirl.xy);
    if (Whirl.w <= 0.0 || r >= Whirl.z) return 1.0;
    return 1.0 - min(1.0, Whirl.w * 1.5) * min(1.0, (1.0 - r / Whirl.z) * 2.2) * 0.92;
}

in vec2 rest;
in vec3 place;
in vec4 cover;
in float height;

out vec4 fragColor;

// A bridge or a rock of the far land stands before this bit of sea, because the game hasn't drawn its own there yet.
// Only what rises clearly out of the water counts: the far land's own sea lies in the same place as this one
bool hidden() {
    if (Far.x <= 0.0) return false;
    float d = texelFetch(Land, ivec2(gl_FragCoord.xy), 0).r;
    if (d >= 1.0) return false;
    float share = Far.y / (Far.x - (2.0 * d - 1.0)) * gl_FragCoord.w;
    return share < 0.995 && place.y * share + Eye.y > 1.5;
}

// blocks of water under this spot, as the picture shows them
float here_deep() {
    float here = 1.0 / gl_FragCoord.w;
    return max(-place.y * (blocksOff(texture(SceneDepth, gl_FragCoord.xy * Lens.zw).r) / here - 1.0), 0.0);
}

void main() {
    if (hidden()) discard;
    // blue is 1 where a cell has water in it, alpha how much of that is sea; and never over a block of land
    if (cover.b < 0.02 || cover.a < 0.01) discard;
    // but where the game hasn't drawn that land yet there would be a hole with the sky in it
    if (texelFetch(Shore, ivec2(floor(place.xz + Eye.xz + Origin.xy)) & 1023, 0).r < 0.5
            && (Look.x < 0.5 || texelFetch(SceneDepth, ivec2(gl_FragCoord.xy), 0).r < 1.0)) discard;
    if (length(rest - Whirl.xy) < Spin.z) discard; // the maw at the bottom
    for (int i = 0; i < 4; i++) {
        vec2 d = place.xz - Hulls[i].xy, ahead = Hulls[i].zw;
        float s = abs(dot(d, ahead)), wide = abs(d.x * ahead.y - d.y * ahead.x) * Slim[i];
        // the hull's own lines (client/sea/ship/ShipMesh), a little under half way up its side
        if (s < 1.0 && wide < (1.0 - pow(s, 2.6)) * pow(0.45, 0.30 + 0.45 * s)) discard;
    }
    float open = cover.r * calm(rest), far = length(place);
    vec2 m = rest + Origin.xy; // the same spot of the sea wherever the sheet lies; its patterns repeat within that texture's size
    vec3 tint = texture(Tint, m / Origin.z).rgb, kind = texture(Kinds, m / Origin.z).rgb * vec3(2.0, 4.0, 2.0);
    // a storm stirs up the floor and takes the blue out of the water
    float storm = Shape.w * open;
    tint = mix(tint, vec3(0.16, 0.34, 0.36), storm * 0.75);
    kind.y *= 1.0 + storm;

    float px = max(length(dFdx(rest)), length(dFdy(rest)));
    vec3 n = vec3(0.0, 1.0, 0.0);
    float xx = 0.0, zz = 0.0, xz = 0.0, up = Shape.x;
    for (int i = 0; i < 8 && open > 0.004; i++) {
        vec4 w = i < 4 ? WaveA[i] : WaveB[i - 4];
        float k = length(w.xy);
        float a = w.w * open * clamp(0.8 / (k * px), 0.0, 1.0);
        float ph = dot(w.xy, rest) + w.z, s = sin(ph), c = cos(ph) * a;
        vec2 d = w.xy / k;
        up += s * w.w;
        s *= a * k * Shape.z;
        n.xz -= w.xy * c;
        n.y -= s;
        xx += d.x * d.x * s;
        zz += d.y * d.y * s;
        xz += d.x * d.y * s;
    }
    // the sheet is held up over the blocks, so its troughs are flatter than the waves alone would make them
    n.xz *= 0.5 + 0.5 * up / sqrt(up * up + Shape.y * Shape.y);
    // the wall of a whirlpool
    vec2 off = rest - Whirl.xy;
    float round = length(off), sunk = Whirl.w > 0.0 && round < Whirl.z ? fall(round) : 0.0;
    float in_whirl = smoothstep(0.0, 0.10, sunk) * min(1.0, Whirl.w * 3.0);
    float by = Ring.y > 0.0 ? (round - Ring.x) / 6.5 : 9.0, rolling = exp(-by * by) * min(1.0, Ring.y);
    if (in_whirl > 0.0 || rolling > 0.02) {
        n.x -= (dip(rest + vec2(0.3, 0.0)) - dip(rest - vec2(0.3, 0.0))) / 0.6;
        n.z -= (dip(rest + vec2(0.0, 0.3)) - dip(rest - vec2(0.0, 0.3))) / 0.6;
    }
    n = normalize(n);
    vec3 r = ripples(m, kind.x);
    n = normalize(n - vec3(r.x, 0.0, r.y) * max(n.y, 0.0));
    float fold = (1.0 - (1.0 - xx) * (1.0 - zz) + xz * xz) / Crest.x;

    // foam: on crests that fold, wherever something left it, and a thin moving line along a shore of the open sea
    float lying = texture(Foam, m / Origin.w).r * (1.0 - smoothstep(100.0, 122.0, max(abs(place.x), abs(place.z)))) * (1.0 - in_whirl);
    float breaking = clamp((fold - Crest.y * open / clamp(kind.z, 0.4, 1.4)) / 1.1, 0.0, 1.0) * open;
    // fair weather leaves a few broken white caps, a storm whole ones
    float foam = max(breaking * (0.42 + 0.40 * Shape.w), lying);
    if (Look.x > 0.5 && here_deep() < 1.6) {
        float down = here_deep(), beat = 0.5 + 0.5 * sin(Drift.x * 0.9 + Drift.y * 0.9 + r.z * 1.5 - down * 3.0);
        foam = max(foam, smoothstep(0.9 + 0.5 * storm, 0.0, down) * (0.10 + 0.28 * beat + 0.4 * storm) * min(kind.z, 1.0) * smoothstep(0.5, 1.0, cover.a));
    }
    if (in_whirl > 0.0) {
        // foam drawn out into threads that run round and down, thickest on the ridges and round the throat
        float ridge = sin(3.0 * (atan(off.y, off.x) - Spin.y) + 7.8 * log(max(round, 2.0)));
        foam = max(foam, in_whirl * (0.26 + 0.30 * smoothstep(0.0, 1.0, ridge) + 0.40 * smoothstep(0.55, 1.0, sunk)) * min(1.0, Whirl.w * 1.6));
    }
    // the ring breaks along its top and trails foam behind it
    foam = max(foam, max(rolling, by < 0.0 ? 0.62 * exp(by * 0.45) * min(1.0, Ring.y) : 0.0));

    vec3 lit = texelFetch(LightMap, ivec2(0, 15), 0).rgb;
    vec4 c = water(place, n, tint, lit, 1.0, kind, foam, max(cover.g * 40.0 + height, in_whirl * 9.0), FogColor.rgb);
    if (place.y < 0.0) {
        // light comes through the thin top of a wave
        float crest = clamp(height / (Shape.x * 2.4 + 0.2), 0.0, 1.0);
        c.rgb += (tint * 0.22 + 0.02) * lit * crest * crest * clamp((1.0 - n.y) * 3.0, 0.0, 1.0);
        // the deeper down a funnel, the less sky
        c.rgb *= 1.0 - 0.45 * sunk * Whirl.w;
    }
    c.a *= smoothstep(0.0, 0.9, cover.a);
    float fog = FogEnd > FogStart ? smoothstep(FogStart, FogEnd, far) : 0.0;
    fragColor = vec4(mix(c.rgb, FogColor.rgb, fog * FogColor.a), c.a);
}
