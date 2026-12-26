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
uniform vec4 SeaLight;  // the light on the sea, and how much a storm greys it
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

void main() {
    if (place.x < Only.x || place.z < Only.y || place.x > Only.z || place.z > Only.w) discard;
    vec2 m = (place.xz - MaskAt.xy) / MaskAt.z;
    if (m.x > 0.0 && m.y > 0.0 && m.x < 1.0 && m.y < 1.0 && texture(Mask, m).r > 0.5) discard;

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
            // as swell.fsh would draw it lying still
            float lit = dot(c, vec3(0.34));
            c = mix(c, vec3(0.05, 0.19, 0.19) * clamp(lit * 5.0, 0.0, 1.0), SeaLight.w);
            c *= 0.38 + 0.78 * pow(clamp(normalize(SeaLight.xyz).y * 0.5 + 0.5, 0.0, 1.0), 2.0);
            c = mix(c, mix(FogCol, SkyCol, clamp(abs(v.y) * 1.6, 0.0, 1.0)), 0.03 + 0.62 * graze);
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
