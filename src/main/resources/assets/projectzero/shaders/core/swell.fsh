#version 150

uniform sampler2D Foam;
uniform sampler2D Lace;
uniform mat4 WaveA;
uniform mat4 WaveB;
uniform vec4 Shape;
uniform vec2 Crest; // how steep the sea is on the whole, and how many times that breaks
uniform vec4 Origin;
uniform sampler2D Land; // depth of the far land, which the game's own depth knows nothing of
uniform vec2 Far;       // turns that into blocks (FarRenderer.depthA and B), 0 without far land
uniform vec3 Eye;
uniform sampler2D Tint; // the colour of the biome's water, chunk by chunk
uniform vec3 SkyCol;
uniform vec3 LightDir;
uniform vec4 Light; // daylight, sun or moon on the water, lightning, time in ticks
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

void main() {
    if (hidden()) discard;
    // near black far out, clear and bright over a near floor; a storm takes the blue out of it. FarColors.seaColor and
    // far_land.fsh do the same for the sea further off
    vec3 tint = texture(Tint, (rest + Origin.xy) / Origin.z).rgb;
    float storm = Shape.w * 0.75;
    vec3 DeepCol = mix(vec3(0.02, 0.09, 0.12) + tint * vec3(0.10, 0.42, 0.36), vec3(0.05, 0.19, 0.19), storm);
    vec3 ShallowCol = mix(vec3(0.05, 0.42, 0.34) + tint * vec3(0.40, 0.68, 0.52), vec3(0.17, 0.52, 0.47), storm);
    float open = cover.r * calm(rest);
    if (cover.b < 0.02 || cover.a < 0.01) discard; // blue is 1 where a cell has water in it, alpha how much of that is sea
    if (length(rest - Whirl.xy) < Spin.z) discard; // the maw at the bottom
    for (int i = 0; i < 4; i++) {
        vec2 d = place.xz - Hulls[i].xy, ahead = Hulls[i].zw;
        float s = abs(dot(d, ahead)), wide = abs(d.x * ahead.y - d.y * ahead.x) * Slim[i];
        // the hull's own lines (client/sea/ship/ShipMesh), a little under half way up its side
        if (s < 1.0 && wide < (1.0 - pow(s, 2.6)) * pow(0.45, 0.30 + 0.45 * s)) discard;
    }
    float far = length(place);
    // everything is worked out for squares of an eighth of a block, larger ones far off where those would shimmer
    float px = max(length(dFdx(rest)), length(dFdy(rest)));
    float grain = 0.125 * exp2(ceil(clamp(log2(px * 8.0), 0.0, 5.0)));
    vec2 q = (floor(rest / grain) + 0.5) * grain;

    vec3 n = vec3(0.0, 1.0, 0.0);
    float xx = 0.0, zz = 0.0, xz = 0.0, up = Shape.x;
    for (int i = 0; i < 8; i++) {
        vec4 w = i < 4 ? WaveA[i] : WaveB[i - 4];
        float k = length(w.xy);
        float a = w.w * open * clamp(2.0 / (k * grain * 4.0), 0.0, 1.0);
        float ph = dot(w.xy, q) + w.z, s = sin(ph) * a * k * Shape.z;
        vec2 d = w.xy / k;
        n.xz -= w.xy * cos(ph) * a;
        up += sin(ph) * w.w;
        n.y -= s;
        xx += d.x * d.x * s;
        zz += d.y * d.y * s;
        xz += d.x * d.y * s;
    }
    // the sheet is held up over the blocks, so its troughs are flatter than the waves alone would make them
    n.xz *= 0.5 + 0.5 * up / sqrt(up * up + Shape.y * Shape.y);
    // the wall of a whirlpool
    vec2 off = q - Whirl.xy;
    float round = length(off), sunk = Whirl.w > 0.0 && round < Whirl.z ? fall(round) : 0.0;
    float in_whirl = smoothstep(0.0, 0.10, sunk) * min(1.0, Whirl.w * 3.0);
    float by = Ring.y > 0.0 ? (round - Ring.x) / 6.5 : 9.0, rolling = exp(-by * by) * min(1.0, Ring.y);
    if (in_whirl > 0.0 || rolling > 0.02) {
        n.x -= (dip(q + vec2(0.3, 0.0)) - dip(q - vec2(0.3, 0.0))) / 0.6;
        n.z -= (dip(q + vec2(0.0, 0.3)) - dip(q - vec2(0.0, 0.3))) / 0.6;
    }
    // small wind ripples on the backs of the waves, two sheets of grain sliding over each other
    float t = Light.w * 0.05;
    vec2 m = q + Origin.xy; // the same spot of the sea wherever the sheet lies; its patterns repeat within that texture's size
    vec2 r1 = texture(Lace, (m + vec2(t * 0.9, t * 0.4)) / 16.0).rg, r2 = texture(Lace, (m.yx - vec2(t * 0.7, t * 0.5)) / 32.0).rg;
    n.xz += (vec2(r1.r, r2.r) - 0.4) * (0.10 + 0.10 * Shape.w) * open * clamp(1.0 - far / 160.0, 0.0, 1.0);
    n = normalize(n);
    float fold = (1.0 - (1.0 - xx) * (1.0 - zz) + xz * xz) / Crest.x;

    vec3 toEye = -place / far;
    if (dot(n, toEye) < 0.0) n = normalize(n - toEye * dot(n, toEye) * 1.05);
    vec3 l = normalize(LightDir);

    // the deeper the water under a spot, the less of the floor comes through and the darker it is
    float deep = max(cover.g * 40.0 + height, in_whirl * 9.0);
    float murk = 1.0 - exp(-deep / 9.0);
    vec3 col = mix(ShallowCol, DeepCol, murk);
    // light comes through the thin top of a wave
    float crest = clamp(height / (Shape.x * 2.4 + 0.2), 0.0, 1.0);
    col += ShallowCol * crest * crest * (0.20 + 0.55 * clamp(1.0 - n.y, 0.0, 1.0));
    col *= 0.38 + 0.78 * pow(clamp(dot(n, l) * 0.5 + 0.5, 0.0, 1.0), 2.0);
    col *= Light.x;

    float glance = pow(1.0 - clamp(dot(n, toEye), 0.0, 1.0), 5.0);
    vec3 bounce = reflect(-toEye, n);
    vec3 above = mix(FogColor.rgb, SkyCol, clamp(bounce.y * 1.6, 0.0, 1.0));
    col = mix(col, above, 0.03 + 0.72 * glance);
    // under a black sky the crests still catch a grey gleam
    col += vec3(0.16, 0.19, 0.20) * Shape.w * clamp(glance * 1.6 + 0.25 * crest, 0.0, 1.0) * Light.x;
    float shine = pow(clamp(dot(bounce, l), 0.0, 1.0), 70.0) + 0.22 * pow(clamp(dot(bounce, l), 0.0, 1.0), 12.0);
    col += vec3(1.0, 0.93, 0.78) * shine * Light.y * 0.8;

    // foam: on crests that fold, and wherever something left it
    float near = 1.0 - smoothstep(100.0, 122.0, max(abs(place.x), abs(place.z)));
    float lying = texture(Foam, m / Origin.w).r * near * (1.0 - in_whirl);
    float breaking = clamp((fold - Crest.y * open) / 0.9, 0.0, 1.0) * open;
    // the swash along a shore: it comes, and draws back
    float swash = smoothstep(2.6, 0.4, deep) * (0.34 + 0.16 * sin(t * 1.3 - deep * 2.2 + r2.g * 0.8));
    // and the collar round a rock that stands in deep water
    swash = max(swash, smoothstep(0.055, 0.0, open) * (0.3 + 0.14 * sin(t * 1.1 + open * 60.0 + r2.g * 2.0)));
    float foam = max(max(breaking, lying), swash);
    // two sizes of lace; thick foam closes the small meshes first, thin foam leaves only the large threads
    float web = max(texture(Lace, m / 16.0).r * 0.92, texture(Lace, (m.yx * vec2(1.0, -1.0)) / 32.0).r);
    if (in_whirl > 0.0) {
        // foam drawn out into threads that run round and down, thickest on the ridges and round the throat
        float turn = atan(off.y, off.x) / 6.2831853, down = log(max(round, 2.0));
        float spin = Spin.y / 6.2831853;
        vec2 thread = vec2((turn - spin) * 3.0 + down * 1.24, down * 1.1 + t * 0.012);
        float drawn = max(texture(Lace, thread).r, 0.9 * texture(Lace, thread * vec2(2.0, 2.6) + vec2(0.31, t * 0.02)).r);
        web = mix(web, drawn, in_whirl);
        float ridge = sin(18.849556 * (turn - spin) + 7.8 * down);
        foam = max(foam, in_whirl * (0.30 + 0.26 * smoothstep(0.2, 1.0, ridge) + 0.42 * smoothstep(0.55, 1.0, sunk)) * min(1.0, Whirl.w * 1.6));
        // the deeper down the funnel, the less sky
        col *= 1.0 - 0.45 * sunk * Whirl.w;
    }
    // the ring breaks along its top and trails foam behind it
    foam = max(foam, max(rolling, by < 0.0 ? 0.62 * exp(by * 0.45) * min(1.0, Ring.y) : 0.0));
    float speck = texture(Lace, m / 32.0 + 0.37).g;
    float lace = smoothstep(0.0, 0.16, web - (1.0 - foam * 0.80) - 0.10 * speck) * smoothstep(0.02, 0.15, foam);
    vec3 white = vec3(0.88, 0.94, 0.97) * (Light.x * (0.72 + 0.28 * clamp(dot(n, l), 0.0, 1.0)));
    col = mix(col, white, lace * 0.90);
    // milky water where foam has just gone under
    col = mix(col, ShallowCol * Light.x, foam * 0.35 * (1.0 - lace));
    col += Light.z * (vec3(0.30, 0.33, 0.42) + 0.45 * glance + lace * 0.25);

    float alpha = mix(0.30, 0.96, 1.0 - exp(-deep / 6.0));
    alpha = max(alpha, 0.8 * glance);
    alpha = max(alpha, lace);
    alpha *= smoothstep(0.02, 0.3, cover.b) * smoothstep(0.0, 0.9, cover.a);
    if (!gl_FrontFacing) alpha = max(alpha, 0.75);

    float fog = FogEnd > FogStart ? smoothstep(FogStart, FogEnd, far) : 0.0;
    fragColor = vec4(mix(col, FogColor.rgb, fog * FogColor.a), alpha);
}
