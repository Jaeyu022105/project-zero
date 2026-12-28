#version 150

uniform sampler2D Mask;
uniform sampler2D Pictures; // 16 x 16 block pictures, 128 is the block's average (FarPictures)
uniform vec3 FogCol;
uniform vec3 SkyCol;
uniform vec4 Fog;
uniform vec2 Edge;
uniform vec3 MaskAt;
uniform vec3 LightDir;
uniform vec4 Only;      // the part of the tile to draw
uniform float Waves;    // 1 while the sea moves
// the moving sea as client/sea/swell/SeaSheet hands it to swell.fsh too
uniform sampler2D Lace;
uniform mat4 WaveA;
uniform mat4 WaveB;
uniform vec4 Shape;
uniform vec2 Crest;
uniform vec4 Origin;
uniform vec3 Eye;
uniform vec3 ShallowCol;
uniform vec4 Light;     // daylight, sun or moon on the water, lightning, time in ticks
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

// The moving sea as swell.fsh draws it near by, seen from further off: waves too small to tell apart only make it rougher
vec3 swell(vec3 c) {
    float far = length(place);
    vec2 rest = place.xz + Eye.xz;
    float px = max(length(dFdx(rest)), length(dFdy(rest)));
    float grain = 0.125 * exp2(ceil(clamp(log2(px * 8.0), 0.0, 12.0)));
    vec2 q = (floor(rest / grain) + 0.5) * grain;
    vec3 n = vec3(0.0, 1.0, 0.0);
    float xx = 0.0, zz = 0.0, xz = 0.0, up = Shape.x, lost = 0.0, high = 0.0;
    for (int i = 0; i < 8; i++) {
        vec4 w = i < 4 ? WaveA[i] : WaveB[i - 4];
        float k = length(w.xy), keep = clamp(2.0 / (k * grain * 4.0) - 0.1, 0.0, 1.0), a = w.w * keep;
        float ph = dot(w.xy, q) + w.z, s = sin(ph) * a * k * Shape.z;
        vec2 d = w.xy / k;
        n.xz -= w.xy * cos(ph) * a;
        up += sin(ph) * a;
        high += sin(ph) * a;
        n.y -= s;
        xx += d.x * d.x * s;
        zz += d.y * d.y * s;
        xz += d.x * d.y * s;
        lost += 0.5 * k * k * w.w * w.w * (1.0 - keep * keep);
    }
    n.xz *= 0.5 + 0.5 * up / sqrt(up * up + Shape.y * Shape.y);
    n = normalize(n);
    float fold = (1.0 - (1.0 - xx) * (1.0 - zz) + xz * xz) / Crest.x;
    vec3 toEye = -place / far;
    if (dot(n, toEye) < 0.0) n = normalize(n - toEye * dot(n, toEye) * 1.05);
    vec3 l = normalize(LightDir);
    // a storm takes the blue out of it
    float lit = dot(c, vec3(0.34));
    c = mix(c, vec3(0.05, 0.19, 0.19) * clamp(lit * 5.0, 0.0, 1.0), Shape.w * 0.75);
    float crest = clamp((Shape.x + high) / (Shape.x * 2.4 + 0.2), 0.0, 1.0);
    c += ShallowCol * crest * crest * (0.20 + 0.55 * clamp(1.0 - n.y, 0.0, 1.0)) * 0.8;
    c *= 0.38 + 0.78 * pow(clamp(dot(n, l) * 0.5 + 0.5, 0.0, 1.0), 2.0);
    c *= Light.x;
    // rough water looks at the eye with the sides of its waves
    float face = clamp(sqrt(pow(max(dot(n, toEye), 0.0), 2.0) + lost * 0.35), 0.0, 1.0);
    float glance = pow(1.0 - face, 5.0);
    vec3 bounce = reflect(-toEye, n);
    c = mix(c, mix(FogCol, SkyCol, clamp(abs(bounce.y) * 1.6, 0.0, 1.0)), 0.03 + 0.72 * glance);
    c += vec3(0.16, 0.19, 0.20) * Shape.w * clamp(glance * 1.6 + 0.25 * crest, 0.0, 1.0) * Light.x;
    float sharp = 1.0 / (1.0 + lost * 90.0), toSun = clamp(dot(bounce, l), 0.0, 1.0);
    // lone glints where the sun's road is made of waves too small to see
    float spark = mix(1.0, 0.45 + 1.4 * step(0.72, hash(vec3(floor(q / grain), floor(Light.w * 0.2)))), clamp(lost * 40.0, 0.0, 1.0));
    float shine = pow(toSun, 70.0 * sharp + 6.0) * sqrt(sharp) * spark + 0.22 * pow(toSun, 12.0);
    c += vec3(1.0, 0.93, 0.78) * shine * Light.y * 0.8;
    // white caps, in the same lace as long as its threads can be seen
    float breaking = clamp((fold - Crest.y) / 0.9, 0.0, 1.0);
    vec2 m = q + Origin.xy;
    float web = max(texture(Lace, m / 16.0).r * 0.92, texture(Lace, (m.yx * vec2(1.0, -1.0)) / 32.0).r);
    float lace = smoothstep(0.0, 0.16, web - (1.0 - breaking * 0.80)) * smoothstep(0.02, 0.15, breaking);
    lace = mix(lace, breaking * 0.45, smoothstep(0.5, 2.0, grain));
    c = mix(c, vec3(0.88, 0.94, 0.97) * Light.x * (0.72 + 0.28 * clamp(dot(n, l), 0.0, 1.0)), lace * 0.9);
    return c + Light.z * (vec3(0.30, 0.33, 0.42) + 0.45 * glance);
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
    bool water = kind <= 2;
    vec3 c = color.rgb;

    // the grain of single blocks, as long as a block is wider than a pixel or two
    float wide = max(length(fwidth(grain.xz)), fwidth(grain.y) * 0.7);
    vec3 cell = grain - n * 0.02;
    float near = clamp(1.4 - wide * 1.5, 0.0, 1.0), mid = clamp(1.4 - wide * 0.35, 0.0, 1.0);
    if (!water) {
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
        vec3 v = normalize(place);
        float graze = pow(1.0 - clamp(-v.y, 0.0, 1.0), 5.0);
        if (kind == 1) {
            c = Waves > 0.5 ? swell(c) : mix(c, mix(FogCol, SkyCol, clamp(abs(v.y) * 1.6, 0.0, 1.0)), 0.05 + 0.6 * graze);
        } else {
            c = mix(c, mix(FogCol, SkyCol, 0.35), 0.10 + 0.55 * graze);
        }
    }

    float game = smoothstep(Fog.x, Fog.y, d);
    float haze = 1.0 - (1.0 - game) * exp(-max(0.0, d - Fog.z) / Fog.w);
    // clear air is bluer than the bright band at the horizon
    vec3 air = mix(mix(FogCol, SkyCol, 0.7), FogCol, haze * haze);
    c = mix(c, air, haze);
    fragColor = vec4(c, 1.0 - smoothstep(Edge.x, Edge.y, flat_));
}
