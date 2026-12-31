#version 150

uniform sampler2D Mask;
uniform sampler2D Pictures; // 16 x 16 block pictures, 128 is the block's average (FarPictures)
uniform vec3 FogCol;
uniform vec3 SkyCol;
uniform vec4 Fog;
uniform vec2 Air;       // how high the eye is over the sea, and over how much height the air thins out
uniform vec2 Edge;
uniform vec3 MaskAt;
uniform vec3 LightDir;
uniform vec4 Only;      // the part of the tile to draw
uniform float Waves;    // 1 while the sea moves
// the moving sea as client/sea/swell/SeaSheet hands it to swell.fsh too
uniform sampler2D Ripples;
uniform mat4 WaveA;
uniform vec4 Shape;
uniform vec3 Eye;
uniform vec4 Drift;     // how far the wind has pushed the ripples, sun or moon on the water, 1 by day (client/water/WaterLook)
uniform float Night;    // 0 by day to 1
uniform vec2 Sun;       // how strong the light has a direction, dusk

in vec4 color;
in vec3 place;
in vec3 grain;

out vec4 fragColor;

float hash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

// how a block's picture lightens and tints its face, at the size of picture that fits the distance
vec3 picture(int which, vec2 uv, float lod) {
    int l = int(lod), size = 16 >> l;
    ivec2 at = ivec2(which % 16, which / 16) * size + ivec2(fract(uv) * float(size));
    return texelFetch(Pictures, at, l).rgb * (255.0 / 128.0);
}

// Water from further off (include/water.glsl near by): c is what shows through it. Only the waves still wide enough to see are
// worked out one by one; the wind's ripples come from a picture that has already melted them together at this distance.
vec3 water(vec3 c, bool sea) {
    float far = length(place);
    vec3 toEye = -place / far;
    vec2 at = grain.xz;
    float px = max(length(dFdx(place.xz)), length(dFdy(place.xz)));
    vec3 n = vec3(0.0, 1.0, 0.0);
    if (sea) {
        vec2 rest = place.xz + Eye.xz;
        // the four long ones; the short ones are lost before this begins
        for (int i = 0; i < 4 && px < 60.0; i++) {
            vec4 w = WaveA[i];
            float k = length(w.xy);
            n.xz -= w.xy * cos(dot(w.xy, rest) + w.z) * w.w * clamp(0.8 / (k * px), 0.0, 1.0);
        }
    }
    vec2 r = texture(Ripples, (at - Drift.xy) / 32.0).rg - 0.5 + (texture(Ripples, (at.yx - Drift.yx * 0.5) / 256.0).gr - 0.5) * 0.5;
    n = normalize(n - vec3(r.x, 0.0, r.y) * 0.22);
    if (dot(n, toEye) < 0.02) n = normalize(n + toEye * (0.02 - dot(n, toEye)) * 1.05);
    float face = clamp(sqrt(pow(max(dot(n, toEye), 0.0), 2.0) + 0.042 + 0.03 * Shape.w), 0.0, 1.0);
    float glance = 0.02 + 0.98 * pow(1.0 - face, 5.0);
    vec3 bounce = reflect(-toEye, n);
    bounce.y = abs(bounce.y) + 0.01;
    c = mix(c, mix(FogCol, SkyCol, smoothstep(0.0, 0.55, bounce.y)), glance);
    // the sun's road: waves too small to see spread it out and make it glitter
    float toSun = clamp(dot(normalize(bounce), normalize(LightDir)), 0.0, 1.0);
    return c + mix(vec3(0.62, 0.72, 0.95), vec3(1.0, 0.91, 0.74), Drift.w) * (0.5 * pow(toSun, 220.0) + 0.16 * pow(toSun, 36.0)) * Drift.z;
}

void main() {
    // FarRenderer leaves the lines between these two marks out for tiles shown whole: without discard hidden land costs next to nothing
    // CUT>
    if (place.x < Only.x || place.z < Only.y || place.x > Only.z || place.z > Only.w) discard;
    vec2 m = (place.xz - MaskAt.xy) / MaskAt.z;
    if (m.x > 0.0 && m.y > 0.0 && m.x < 1.0 && m.y < 1.0 && texture(Mask, m).r > 0.5) discard;
    // <CUT

    float flat_ = length(place.xz);
    float d = max(flat_, abs(place.y));
    vec3 n = normalize(cross(dFdx(place), dFdy(place)));
    int kind = int(color.a * 255.0 + 0.5); // FarMesher: 1 sea, 2 lakes and rivers, 3 house walls, then pictures, 255 plain
    bool wet = kind <= 2;
    vec3 c = color.rgb;

    // the grain of single blocks, as long as a block is wider than a pixel or two
    float wide = max(length(fwidth(grain.xz)), fwidth(grain.y) * 0.7);
    vec3 cell = grain - n * 0.02;
    float near = clamp(1.4 - wide * 1.5, 0.0, 1.0), mid = clamp(1.4 - wide * 0.35, 0.0, 1.0);
    if (!wet) {
        if (kind > 3 && kind < 255) {
            vec2 uv = abs(n.y) > 0.5 ? grain.xz : vec2(abs(n.x) > 0.5 ? grain.z : grain.x, -grain.y);
            // seen at a slant a pixel is long and narrow: go by its width more than its length
            float a = length(dFdx(uv)), b = length(dFdy(uv)), lod = clamp(log2(16.0 * max(min(a, b), max(a, b) * 0.4)), 0.0, 4.0);
            c *= mix(picture(kind, uv, floor(lod)), picture(kind, uv, min(floor(lod) + 1.0, 4.0)), fract(lod));
        }
        // tufts and flowers make a meadow more uneven than bare ground
        float rough = abs(n.y) > 0.5 && c.g > max(c.r, c.b) * 1.12 ? 0.30 : 0.12;
        c *= 1.0 + (hash(floor(cell)) - 0.5) * rough * near + (hash(floor(cell / 4.0)) - 0.5) * 0.09 * mid;
        // further out the sun shapes the hills, which up close is left to the blocks as in the rest of the game
        float side = dot(n, LightDir) - max(LightDir.y, 0.0);
        c *= 1.0 + clamp(side * 0.75, -0.38, 0.32) * Sun.x * smoothstep(Fog.z * 1.5, Fog.z * 1.5 + 900.0, d);
        if (kind == 3 && abs(n.y) < 0.5) {
            // a house: windows two blocks wide and high in every four, dark by day, many of them lit at night
            vec2 w = vec2(abs(n.x) > 0.5 ? grain.z : grain.x, grain.y) / 4.0;
            vec2 f = fract(w);
            float pane = step(0.25, f.x) * step(f.x, 0.75) * step(0.3, f.y) * step(f.y, 0.8);
            float lit = step(0.5, hash(vec3(floor(w), abs(n.x) > 0.5 ? 3.0 : 7.0)));
            // too far to tell them apart, they are one glow
            float apart = clamp(1.6 - wide * 0.6, 0.0, 1.0);
            pane = mix(0.25, pane, apart);
            lit = mix(0.5, lit, apart);
            c *= 1.0 - 0.45 * pane;
            c += vec3(1.0, 0.70, 0.36) * 0.85 * pane * lit * smoothstep(0.35, 0.85, Night);
        }
    } else {
        c = water(c, kind == 1 && Waves > 0.5);
    }

    float game = smoothstep(Fog.x, Fog.y, d);
    // Air is thick down low and thin high up: from a peak one sees far over the land, while the horizon still drowns in grey.
    float from = max(Air.x, 0.0) / Air.y, to = max(Air.x + place.y, 0.0) / Air.y;
    float thick = abs(to - from) < 0.01 ? exp(-from) : (exp(-from) - exp(-to)) / (to - from);
    float through = max(0.0, length(place) - Fog.z) * thick / Fog.w;
    // blue is lost first on the way, so each ridge is paler and cooler than the one before it
    vec3 left = exp(-through * vec3(0.86, 1.0, 1.16)) * (1.0 - game);
    float haze = 1.0 - left.g;
    vec3 air = mix(FogCol, SkyCol, 0.5 * (1.0 - haze) * (1.0 - haze));
    // halfway out it is greyer than the sky; at the very end it has the sky's own colour, so no edge shows there
    air = mix(air, vec3(dot(air, vec3(0.30, 0.59, 0.11))), 0.9 * haze * (1.0 - haze));
    c = c * left + air * (1.0 - left);
    fragColor = vec4(c, 1.0 - smoothstep(Edge.x, Edge.y, flat_));
}
