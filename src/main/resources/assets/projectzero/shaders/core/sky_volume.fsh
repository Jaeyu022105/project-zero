#version 150
// Overworld volumetric clouds and sky light (client/sky/SkyVolume, DESIGN-DOCUMENT §15c).
// Ray-marches four layers through real 3D space: the low cloud sea, the cumulus (thin wisps to towers)
// with the rain deck at its base, thin altocumulus and high cirrus. Clouds are lit by marching toward the
// sun or moon, stop at the terrain depth, fade into the fog colour with distance, and hide the sun's glow.
// What has been done to the clouds (§44) comes in as a small float texture: holes, trails and frost are cut into the
// density, and lightning or fire lights the cloud from inside, shaded by the creatures, craft and land in between.
// Light shafts come from sampling the cloud shadow along the air in front of the camera.

uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;
uniform sampler3D Billows;         // bound by hand (client/sky/CloudBillows): r, g, b round lumps large to small, a soft noise
uniform sampler2D StirSampler;     // client/sky/CloudMarks: a column per mark, light or body, rows below
uniform sampler2D GroundSampler;   // heights of the loaded land round the camera

uniform mat4 InvProj;
uniform mat4 InvView;
uniform vec3 NoiseOrigin;   // xz: wrapped world position minus wind; y: camera world y
uniform vec3 SunDir;
uniform vec3 LightDir;
uniform vec3 LightCol;
uniform vec3 ShadeCol;
uniform vec3 SkyCol;
uniform vec3 FogCol;
uniform vec4 Cloud;         // coverage, base y, thickness, wet
uniform vec4 Layers;        // sea strength, sea top y, thunder, evolve
uniform vec4 Sea;           // thickness, noise value where holes open, billow height, lift of the high clouds
uniform float MoonGlow;     // 0 new moon or day, 1 clear full moon night
uniform vec4 Stir;          // marks, lights, bodies, and how many of the first marks let sunbeams through
uniform vec3 Ground;        // where the ground map starts (from the camera, xz) and one over its size
uniform sampler2D FarSampler; // depth of the far land (§43)
uniform vec2 Far;           // turns it into blocks; 0 when there is none
uniform vec4 Look;          // haze distance, dusk, day, quality (1 fancy, 0.5 fast)

in vec2 ndc;
out vec4 fragColor;

const float BIG = 1.0e6;
const float SIGMA = 0.12;   // extinction per block at density 1

const float BASE_SWAY = 90.0;   // the same as in SkyVolume.java

float cover;
vec3 cam0;                  // the camera in the space of the noise
float cam0y;                // the camera's height
vec2 drift;

// smoothstep that also works with edge0 > edge1 (GLSL leaves that undefined).
float sstep(float a, float b, float x) {
    float t = clamp((x - a) / (b - a), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

/** 0..1 in sixteen even steps, repeating every 4 x 4 pixels: sky_volume_blit averages exactly that many, so none of it is left. */
float weave() {
    ivec2 p = ivec2(gl_FragCoord.xy) & 3;
    int a = p.x ^ p.y;
    return (float(((a & 1) << 3) | ((p.y & 1) << 2) | (a & 2) | (p.y >> 1)) + 0.5) / 16.0;
}

vec4 tex(vec2 uv) { return texture(NoiseSampler, uv); }

// ---- what has been done to the clouds: all of it is relative to the camera

const int ROW_MARK = 0, ROW_LIGHT = 3, ROW_BODY = 6;
const int MOST_HITS = 6;

int hits = 0;               // the marks this pixel's ray passes, worked out once
vec4 hitA[MOST_HITS];       // one end and the radius there
vec4 hitB[MOST_HITS];       // the other end
vec4 hitC[MOST_HITS];       // heat, ring radius, ring strength, way (-1 frost, 0 hole, more: how far a trail has curled)

vec4 stirred(int column, int row) { return texelFetch(StirSampler, ivec2(column, row), 0); }

/** Finds the marks near the ray, so the march only has to look at those. */
void findHits(vec3 dir) {
    int n = int(Stir.x + 0.5);
    for (int i = 0; i < n && hits < MOST_HITS; i++) {
        vec4 a = stirred(i, ROW_MARK), b = stirred(i, ROW_MARK + 1), c = stirred(i, ROW_MARK + 2);
        // closest approach of the ray (from the camera along dir) and the mark's line
        vec3 u = b.xyz - a.xyz;
        float uu = max(dot(u, u), 1.0e-3), ud = dot(u, dir), ad = dot(a.xyz, dir), au = dot(a.xyz, u);
        float den = uu - ud * ud;
        float s = den > 1.0e-3 * uu ? clamp((ad * ud - au) / den, 0.0, 1.0) : 0.5;
        float t = max(dot(a.xyz + u * s, dir), 0.0);
        s = clamp(dot(dir * t - a.xyz, u) / uu, 0.0, 1.0);
        float reach = max(a.w, b.w) * 1.7 + c.y + (c.y > 0.0 ? 10.0 : 0.0) + 2.0;
        if (den <= 1.0e-3 * uu) t = max(t, 0.0);
        vec3 gap = a.xyz + u * s - dir * t;
        if (dot(gap, gap) > reach * reach) continue;
        hitA[hits] = a;
        hitB[hits] = b;
        hitC[hits] = c;
        hits++;
    }
}

/** 0 whole, 1 gone: the holes without their ragged edges, for the light on its way through them. */
float gone(vec3 rel) {
    float open = 0.0;
    for (int i = 0; i < hits; i++) {
        if (hitC[i].w < 0.0) continue;
        vec3 u = hitB[i].xyz - hitA[i].xyz;
        float k = clamp(dot(rel - hitA[i].xyz, u) / max(dot(u, u), 1.0e-3), 0.0, 1.0);
        float r = mix(hitA[i].w, hitB[i].w, k);
        if (r > 0.3) open = max(open, sstep(r * 1.1, r * 0.65, length(rel - hitA[i].xyz - u * k)));
    }
    return open;
}

/** Soft fine 3D noise. */
float detail(vec3 p) { return texture(Billows, p / vec3(128.0, 96.0, 128.0)).a; }

/** Cumulus coverage 0..1 at a world xz (noise space). */
float coverage(vec2 xz) {
    float n = tex(xz / 4096.0 + drift).r * 0.65 + tex(xz / 1024.0 - drift * 2.0).g * 0.35;
    return clamp((n - cover) / 0.11, 0.0, 1.0);
}

/** Where the cumulus starts and ends over a place: no two heaps sit at quite the same height. */
vec2 bounds(vec2 xz, float d) {
    vec4 w = tex(xz / 8192.0 + drift * 0.5);
    float low = Cloud.y + (w.r - 0.5) * BASE_SWAY;
    float heave = 0.45 + 0.7 * sstep(0.32, 0.68, tex(xz / 1400.0 + 0.23).g);
    return vec2(low, low + Cloud.z * d * heave * (0.22 + 1.15 * sstep(0.33, 0.72, w.a)) + 8.0);
}

/** The outline of a heap before anything is carved from it: flat below, round above. */
float heap(float h, float d) { return d * sstep(0.0, 0.10, h) * sstep(1.0, 0.45 - 0.3 * d, h); }

/**
 * Cumulus and rain-deck density; h01 is the height inside the cloud (0 base, 1 top). d is coverage(p.xz),
 * worked out once by the caller (the march already needs it to skip empty sky). fine is how much of the
 * smallest lumps can still be seen from here.
 */
float cumulus(vec3 p, float d, float fine, out float h01) {
    h01 = 0.0;
    float deck = 0.0;
    vec2 b = bounds(p.xz, d);
    if (Cloud.w > 0.02) {
        float dh = (p.y - b.x) / 22.0;
        if (dh > 0.0 && dh < 1.0) {
            float n = tex(p.xz / 2048.0 + vec2(0.5, 0.2) - drift * 3.0).g;
            deck = Cloud.w * (0.3 + 0.45 * sstep(0.35, 0.65, n)) * sstep(0.0, 0.4, dh) * sstep(1.0, 0.45, dh);
            deck *= 0.35 + 0.9 * texture(Billows, p / vec3(420.0, 210.0, 420.0)).r;
            h01 = dh * 0.2;
        }
    }
    if (d < 0.01) return deck;
    float h = (p.y - b.x) / (b.y - b.x);
    if (h < 0.0 || h > 1.0) return deck;
    float shape = heap(h, d);
    // Carving only ever takes density away, so where the outline alone cannot reach above zero there is nothing to read.
    if (shape * 1.7 - 0.04 <= 0.0) return deck;
    vec3 q = p / 340.0;
    float n = (1.0 - texture(Billows, q).r) * 0.55 + (1.0 - texture(Billows, q * 2.7 + 0.31).g) * 0.30;
    // from afar the smallest lumps would only shimmer: their average stands in for them
    n += fine > 0.0 ? mix(0.5, 1.0 - texture(Billows, q * 7.3 + 0.67).b, fine) * 0.15 : 0.075;
    float dens = clamp((shape * 1.7 - n * (1.55 + 0.45 * h) * (1.0 - 0.2 * d) - 0.04) * 1.6, 0.0, 1.0);
    if (dens > deck) h01 = h;
    return max(dens, deck);
}

/** Top of the cloud sea at a place: flat, or heaped into billows. */
float seaTop(vec2 xz) {
    if (Sea.z <= 0.0) return Layers.y;
    float b = tex(xz / 1024.0 + drift).g * 0.6 + tex(xz / 384.0 - drift).g * 0.4;
    return Layers.y - Sea.z * (1.0 - sstep(0.30, 0.68, b));
}

/** Low cloud sea: a soft layer below seaY. h is how lit the point is: near the top, and not behind a higher billow. */
float sea(vec3 p, out float h) {
    float top = seaTop(p.xz);
    float floor0 = Layers.y - Sea.x;
    h = 0.5;
    float k = sstep(top + 1.0, top - 5.0, p.y) * sstep(floor0, floor0 + 12.0, p.y);
    if (k <= 0.0) return 0.0;
    float n = tex(p.xz / 2048.0 + vec2(0.37, 0.71) + drift * 0.4).r;
    float d = clamp((n - Sea.y) / 0.2, 0.0, 1.0) * Layers.x;
    if (d < 0.01) return 0.0;
    if (Sea.z > 0.0) {
        vec2 toLight = LightDir.xz / max(length(LightDir.xz), 0.05);
        float over = seaTop(p.xz + toLight * 26.0) - p.y - 26.0 * max(LightDir.y, 0.12);
        h = sstep(-Sea.x * 0.75, 0.0, p.y - Layers.y) * (1.0 - 0.75 * sstep(-10.0, 12.0, over));
    }
    return clamp(d * k * 1.2 - detail(p + 5.0) * 0.35, 0.0, 1.0) * 0.8;
}

/** Thin altocumulus flakes around y 490-502 (plus the lift). */
float alto(vec3 p) {
    p.y -= Sea.w;
    float k = sstep(488.0, 492.0, p.y) * sstep(504.0, 498.0, p.y);
    if (k <= 0.0) return 0.0;
    float c = 0.18 + 0.22 * (0.5 + 0.5 * sin(Layers.w * 0.9 + 0.7)) + Cloud.w * 0.25;
    float n = tex(p.xz / 2048.0 + vec2(0.11, 0.53) - drift * 1.4).g * 0.7 + tex(p.xz / 256.0).b * 0.3;
    float d = clamp((n - (0.5 + (0.5 - c) * 0.42)) / 0.12, 0.0, 1.0);
    return clamp(d * k - detail(p * 2.0) * 0.3, 0.0, 1.0) * 0.5;
}

float phaseHG(float mu, float g) {
    float g2 = g * g;
    return (1.0 - g2) / (12.566 * pow(1.0 + g2 - 2.0 * g * mu, 1.5));
}

/** What the marks do at one point of the march. */
struct Touch {
    float open;     // share of the cloud gone
    float swell;    // cloud pushed together: at the rim of a hole, in a shock ring
    float chill;    // frost
    float heat;     // embers on the rim
};

/** Works out the marks at a point and winds p round the trails, so the cloud behind a flyer curls. */
Touch touch(inout vec3 p, vec3 rel) {
    Touch o = Touch(0.0, 0.0, 0.0, 0.0);
    float rough = -1.0;
    for (int i = 0; i < hits; i++) {
        vec4 c = hitC[i];
        vec3 u = hitB[i].xyz - hitA[i].xyz;
        float k = clamp(dot(rel - hitA[i].xyz, u) / max(dot(u, u), 1.0e-3), 0.0, 1.0);
        float r = mix(hitA[i].w, hitB[i].w, k);
        if (r < 0.3) continue;
        vec3 q = rel - hitA[i].xyz - u * k;
        float d = length(q);
        if (d > r * 1.7 + c.y + 10.0) continue;
        if (rough < 0.0) rough = detail(p * 0.45 + 31.0) * 0.65 + detail(p * 1.3) * 0.35;
        float e = d + (rough - 0.5) * r * 1.7;
        if (c.w < 0.0) {
            o.chill = max(o.chill, sstep(r, r * 0.4, e));
            continue;
        }
        o.open = max(o.open, sstep(r * 1.04, r * 0.74, e));
        o.swell += 0.9 * exp(-pow((e - r * 1.2) / (r * 0.22 + 1.0), 2.0));
        if (c.y > 0.0) o.swell += 2.2 * c.z * exp(-pow((d - c.y) / 5.0, 2.0));
        o.heat = max(o.heat, c.x * exp(-max(e - r, 0.0) / (r * 0.3 + 0.5)));
        if (c.w > 0.0) {
            // two rolls, one off each wing, turning opposite ways
            vec3 axis = normalize(u + vec3(0.0, 0.0, 1.0e-4));
            vec3 side = normalize(cross(axis, vec3(0.0, 1.0, 0.001)));
            float ang = c.w * dot(q, side) / (r + d) * exp(-pow(d / (r * 1.3), 2.0));
            p += q * (cos(ang) - 1.0) + cross(axis, q) * sin(ang);
        }
    }
    return o;
}

/** Closest gap between the stretch p..p+v and the rod a..b. */
float rodGap(vec3 p, vec3 v, vec3 a, vec3 b) {
    vec3 u = b - a, w = p - a;
    float vv = max(dot(v, v), 1.0e-3), uu = max(dot(u, u), 1.0e-3), uv = dot(u, v), vw = dot(v, w), uw = dot(u, w);
    float den = vv * uu - uv * uv;
    float s = den > 1.0e-4 * vv * uu ? clamp((uv * uw - uu * vw) / den, 0.0, 1.0) : 0.0;
    float t = clamp((uv * s + uw) / uu, 0.0, 1.0);
    s = clamp((uv * t - vw) / vv, 0.0, 1.0);
    return length(w + v * s - u * t);
}

float cumulusShape(vec3 p);

/** Light from lightning and fire inside the cloud, shaded by whatever stands between. */
vec3 inner(vec3 p, vec3 rel, int kind) {
    vec3 sum = vec3(0.0);
    int n = int(Stir.y + 0.5), rods = int(Stir.z + 0.5);
    for (int i = 0; i < n; i++) {
        vec4 a = stirred(i, ROW_LIGHT), b = stirred(i, ROW_LIGHT + 1);
        vec3 u = b.xyz - a.xyz;
        float k = clamp(dot(rel - a.xyz, u) / max(dot(u, u), 1.0e-3), 0.0, 1.0);
        vec3 v = a.xyz + u * k - rel;
        float d = length(v), x = d / b.w;
        float power = a.w * exp(-x * 2.2) / (1.0 + 10.0 * x * x);
        if (power < 0.012) continue;
        // the lumps of the cloud itself
        if (kind == 0) power *= exp(-cumulusShape(p + v * 0.5) * min(d, 70.0) * 0.014);
        for (int j = 0; j < rods; j++) {
            vec4 ra = stirred(j, ROW_BODY), rb = stirred(j, ROW_BODY + 1);
            float gap = rodGap(rel, v, ra.xyz, rb.xyz);
            // sharp close behind the body, softer far behind it
            float soft = ra.w * 0.35 + 0.02 * length(rel - ra.xyz);
            power *= 1.0 - 0.94 * sstep(ra.w + soft, max(ra.w - soft, 0.0), gap);
        }
        if (power > 0.03) {
            float land = 0.0;
            for (float s = 0.12; s < 0.95; s += 0.16) {
                vec3 q = rel + v * s;
                float top = texture(GroundSampler, (q.xz - Ground.xy) * Ground.z).r - cam0y;
                land = max(land, sstep(-3.0, 5.0, top - q.y));
            }
            power *= 1.0 - 0.92 * land;
        }
        sum += stirred(i, ROW_LIGHT + 2).rgb * power;
    }
    return sum / (1.0 + 0.45 * max(sum.r, max(sum.g, sum.b)));      // the middle stays short of plain white, so shadows show in it
}

/** Cheap cumulus shape (only the large lumps) for the light march. */
float cumulusShape(vec3 p) {
    float d = coverage(p.xz);
    if (d < 0.01) return 0.0;
    vec2 b = bounds(p.xz, d);
    float h = (p.y - b.x) / (b.y - b.x);
    if (h < 0.0 || h > 1.0) return 0.0;
    float shape = heap(h, d) * 1.7;
    if (shape < 0.1) return 0.0;
    float n = (1.0 - texture(Billows, p / 340.0).r) * 0.55 + 0.225;
    return clamp((shape - n * (1.55 + 0.45 * h) * (1.0 - 0.2 * d) - 0.04) * 1.6, 0.0, 1.0);
}

/** Light reaching a point inside the cumulus from the sun or moon (few steps, growing). */
float lightTo(vec3 p) {
    float sum = 0.0, t = 0.0, step = 5.0;
    for (int i = 0; i < 4; i++) {
        t += step;
        float s = cumulusShape(p + LightDir * t);
        if (hits > 0 && s > 0.0) s *= 1.0 - 0.75 * gone(p - cam0 + LightDir * t);
        sum += s * step;
        step *= 2.0;
    }
    // light that has bounced about inside reaches deeper than light straight from the sun
    return max(exp(-sum * SIGMA * 2.4), 0.34 * exp(-sum * SIGMA * 0.4));
}

vec3 cam;
vec3 rd;
float mu;
float sceneDist;
vec3 col;
float trans;

vec3 aerial(vec3 c, float t) {
    float a = 1.0 - exp(-t / (Look.x * 1.6));
    return mix(c, FogCol, clamp(a, 0.0, 0.92));
}

/**
 * March one slab [y0, y1] front to back, adding to col / trans. kind: 0 cumulus, 1 sea, 2 alto. The steps grow with the
 * distance, so a far cloud is cut as finely for its size on the screen as a near one; empty sky is crossed at double pace.
 */
void march(float y0, float y1, int kind, float q) {
    if (trans < 0.02) return;
    float t0, t1;
    if (abs(rd.y) < 1.0e-4) {
        if (cam.y < y0 || cam.y > y1) return;
        t0 = 0.0; t1 = 6000.0;
    } else {
        float a = (y0 - cam.y) / rd.y, b = (y1 - cam.y) / rd.y;
        t0 = max(min(a, b), 0.0);
        t1 = max(a, b);
    }
    t1 = min(t1, min(sceneDist, kind == 1 && Far.x > 0.0 ? 40000.0 : 9000.0));
    if (kind == 1 && Sea.z > 0.0) t1 = min(t1, t0 + 1100.0);     // thick enough to stop the eye well before that
    if (t1 <= t0) return;
    float grow = 0.022 / q, least = (kind == 0 ? 6.0 : 4.0) / q;
    // a thin or short stretch still gets a few looks
    float most = max((t1 - t0) / 9.0, 0.5);
    float t = t0 + min(least + grow * t0, most) * weave();
    float skipped = 0.0, sun = 0.0;
    bool known = false;
    float phase = mix(phaseHG(mu, 0.55), phaseHG(mu, -0.25), 0.3) * 12.566;
    for (int i = 0; i < 170; i++) {
        if (t >= t1 || trans < 0.04) break;
        float dt = min(least + grow * t, most);
        vec3 p = cam + rd * t;
        float h = 0.5;
        float cov = 0.0;
        Touch on = Touch(0.0, 0.0, 0.0, 0.0);
        if (hits > 0) {
            on = touch(p, rd * t);
            if (on.open > 0.995) { t += dt; continue; }
        }
        if (kind == 0) {
            cov = coverage(p.xz);
            if (cov < 0.01) {
                if (Cloud.w < 0.02) {
                    t += skipped < 0.0 ? dt : dt * 2.0;
                    skipped = skipped < 0.0 ? 0.0 : dt;
                    continue;
                }
                // Rain: empty sky outside the deck's band has nothing to add.
                float dh = p.y - Cloud.y;
                if (dh < -BASE_SWAY * 0.35 || dh > BASE_SWAY * 0.35 + 22.0) { t += dt; continue; }
            } else if (skipped > 0.0) {
                // came in at double pace: step back so the edge isn't missed
                t -= skipped;
                skipped = -1.0;
                continue;
            }
        }
        float d = kind == 0 ? cumulus(p, cov, 1.0 - sstep(500.0, 1800.0, t), h) : kind == 1 ? sea(p, h) : alto(p);
        if (hits > 0) d = min(d * (1.0 + on.swell + 2.0 * on.chill) * (1.0 - on.open), 1.0);
        if (d > 0.003) {
            // deep inside, where little of it reaches the eye, the sunlight is worked out at every other step
            if (kind == 0 && !(known && trans < 0.55)) sun = lightTo(p);
            known = !known;
            float l = kind == 0 ? sun : kind == 1 && Sea.z > 0.0 ? 0.10 + 0.90 * h : 0.75 + 0.25 * h;
            float powder = 1.0 - exp(-d * 4.0);
            // thick heaps are darker underneath than thin ones
            float under = kind == 0 ? mix(1.12, 0.72, cov) * (0.8 + 0.4 * detail(p * 0.35)) : 0.8;
            vec3 amb = mix(ShadeCol * under, SkyCol * 0.45 + LightCol * 0.2, clamp(h * 1.1 + (kind == 1 && Sea.z <= 0.0 ? 0.6 : 0.0), 0.0, 1.0));
            vec3 lit = LightCol * l * (0.35 + 0.6 * phase) * mix(0.45, 1.0, powder);
            vec3 c = aerial(amb + lit, kind == 1 && Sea.z > 0.0 ? t * 0.3 : t);
            // however clear the air over the land is, far clouds melt into the sky
            if (kind != 1) c = mix(FogCol, c, exp(-pow(t / 4200.0, 1.6)));
            if (on.chill > 0.0) c = mix(c, c * vec3(0.97, 1.0, 1.05) + vec3(0.03, 0.04, 0.05) * Look.z, on.chill);
            float clear = exp(-t / max(Look.x * 5.0, 1400.0));
            if (on.heat > 0.0) c += vec3(0.95, 0.27, 0.05) * on.heat * clear;
            if (Stir.y > 0.5) c += inner(p, rd * t, kind) * clear;
            // clouds thin out before the march ends, so there is no edge in the sky
            if (kind != 1) d *= sstep(9000.0, 6500.0, t);
            float a = 1.0 - exp(-d * SIGMA * dt);
            col += trans * a * c;
            trans *= 1.0 - a;
        }
        t += dt;
    }
}

/** High cirrus on a plane at y 580: streaks stretched along x of the noise. */
void cirrus() {
    if (trans < 0.02 || rd.y <= 0.0 || cam.y > 580.0 + Sea.w) return;
    float t = (580.0 + Sea.w - cam.y) / rd.y;
    if (t > sceneDist) return;
    vec2 xz = (cam + rd * t).xz;
    float c = 0.3 + 0.25 * (0.5 + 0.5 * sin(Layers.w * 0.61 + 2.2)) - Layers.z * 0.3;
    float n = tex(vec2(xz.x / 8192.0, xz.y / 2048.0) + drift * 2.2).g;
    float s = tex(vec2(xz.x / 2048.0, xz.y / 512.0)).g;
    float d = clamp((n - (0.5 + (0.5 - c) * 0.42)) / 0.15, 0.0, 1.0) * sstep(0.35, 0.75, s);
    float a = d * 0.35 * (1.0 - Cloud.w * 0.7) * sstep(0.0, 0.08, rd.y);
    vec3 cc = aerial(mix(ShadeCol, LightCol, 0.8) + LightCol * pow(max(mu, 0.0), 6.0) * 0.6, t * 0.5);
    col += trans * a * cc;
    trans *= 1.0 - a;
}

void main() {
    vec2 uv = ndc * 0.5 + 0.5;
    float depth = texture(DepthSampler, uv).r;
    vec4 v = InvProj * vec4(ndc, depth * 2.0 - 1.0, 1.0);
    v.xyz /= v.w;
    vec4 far = InvProj * vec4(ndc, 1.0, 1.0);
    vec3 dirView = normalize(far.xyz / far.w);
    rd = normalize((InvView * vec4(dirView, 0.0)).xyz);
    sceneDist = depth >= 0.99999 ? BIG : length(v.xyz);
    if (depth >= 0.99999 && Far.x > 0.0) {
        float fd = texture(FarSampler, uv).r;
        if (fd < 1.0) {
            depth = 0.5;
            sceneDist = Far.y / (Far.x - (fd * 2.0 - 1.0)) / max(-dirView.z, 0.05);
        }
    }
    cam = vec3(NoiseOrigin.x, NoiseOrigin.y, NoiseOrigin.z);
    mu = dot(rd, LightDir);
    cam0 = cam;
    cam0y = cam.y;
    if (Stir.x > 0.5) findHits(rd);
    cover = 0.5 + (0.5 - Cloud.x) * 0.42;
    drift = vec2(Layers.w * 0.011, -Layers.w * 0.007);
    col = vec3(0.0);
    trans = 1.0;

    float base = Cloud.y - BASE_SWAY * 0.35;
    float top = Cloud.y + BASE_SWAY * 0.35 + Cloud.z * 1.6 + 10.0;
    float q = Look.w;
    // Layers in the order the ray meets them.
    bool up = rd.y >= 0.0;
    if (cam.y < Layers.y || !up) {
        if (up) {
            march(Layers.y - Sea.x - 2.0, Layers.y + 2.0, 1, q);
            march(base, top, 0, q);
            march(488.0 + Sea.w, 504.0 + Sea.w, 2, q);
            cirrus();
        } else {
            march(488.0 + Sea.w, 504.0 + Sea.w, 2, q);
            march(base, top, 0, q);
            march(Layers.y - Sea.x - 2.0, Layers.y + 2.0, 1, q);
        }
    } else {
        march(Layers.y - Sea.x - 2.0, Layers.y + 2.0, 1, q);
        march(base, top, 0, q);
        march(488.0 + Sea.w, 504.0 + Sea.w, 2, q);
        cirrus();
    }

    // Light shafts: walk the air below the clouds and look up at the cloud shadow along the light.
    vec3 shafts = vec3(0.0);
    float low = sstep(-0.08, 0.05, SunDir.y);
    float shaftK = (0.05 + 0.3 * Look.y) * (1.0 - Cloud.w * 0.8) * low;
    if (shaftK > 0.005 && LightDir.y > 0.03 && cam.y < base) {
        float tEnd = min(sceneDist, up && rd.y > 1.0e-3 ? (base - cam.y) / rd.y : 900.0);
        tEnd = min(tEnd, 900.0);
        float dt = tEnd / 12.0;
        float t = dt * weave();
        float lit = 0.0;
        for (int i = 0; i < 12; i++) {
            vec3 p = cam + rd * t;
            float up2 = (base - p.y) / LightDir.y;
            vec2 sxz = p.xz + LightDir.xz * up2;
            lit += (1.0 - coverage(sxz) * 0.95) * dt;
            t += dt;
        }
        float mie = phaseHG(mu, 0.7) * 12.566;
        shafts = LightCol * (lit / 900.0) * mie * shaftK * 0.6;
    }

    // Sunbeams through the holes: the shafts again, only where a hole has let the light in, and much brighter.
    vec3 beam = vec3(0.0);
    int beams = int(Stir.w + 0.5);
    if (beams > 0 && LightDir.y > 0.08) {
        float tEnd = min(sceneDist, 1100.0), dt = tEnd / 18.0, start = dt * weave();
        float lit = 0.0, front = 1.0;
        for (int j = 0; j < beams; j++) {
            vec4 a = stirred(j, ROW_MARK), b = stirred(j, ROW_MARK + 1);
            // where the light came through the layer the hole is in
            float y = cam.y + a.y < Layers.y + 40.0 && Layers.x > 0.05 ? Layers.y - Sea.x * 0.5 : Cloud.y + 12.0;
            if (y < cam.y) front = 0.0;
            float rise0 = y - cam.y, wide = max(a.w, b.w);
            vec3 u = b.xyz - a.xyz;
            float uu = max(dot(u, u), 1.0e-3);
            // the spot of light on the layer runs along a line as the eye goes down the ray: miss the hole by that, miss the beam
            vec3 h0 = LightDir * (rise0 / LightDir.y), hd = rd - LightDir * (rd.y / LightDir.y);
            if (rodGap(h0, hd * tEnd, a.xyz, b.xyz) > wide) continue;
            for (int i = 0; i < 18; i++) {
                float t = start + dt * float(i), rise = rise0 - rd.y * t;
                if (rise <= 0.0) continue;
                vec3 h = h0 + hd * t;
                float k = clamp(dot(h - a.xyz, u) / uu, 0.0, 1.0);
                float r = mix(a.w, b.w, k), d = length(h - a.xyz - u * k);
                // only cloud that was there can have a hole in it
                if (r > 0.5 && d < r) lit += sstep(r, r * 0.6, d) * dt * exp(-rise / 420.0) * (y > base ? max(coverage(cam.xz + h.xz), Cloud.w) : 1.0);
            }
        }
        float mie = 0.55 + 0.45 * phaseHG(mu, 0.5) * 12.566;
        // from below the layer the beam hangs in front of the cloud, from above it is seen through it
        beam = LightCol * (1.0 - exp(-lit / 70.0)) * mie * (0.25 + 0.2 * Look.y) * (0.25 + 0.75 * Look.z) * mix(trans, 1.0, front);
    }

    // Sun glow in the sky (hidden by cloud), and the bright haze around it over far land.
    vec3 glow = vec3(0.0);
    float sunMu = dot(rd, SunDir);
    float above = sstep(-0.12, 0.04, SunDir.y);
    float clear = 1.0 - Cloud.w * 0.85;
    if (sunMu > 0.0 && above > 0.0) {
        float corona = pow(sunMu, 900.0) * 1.6 + pow(sunMu, 90.0) * (0.25 + 0.35 * Look.y) + pow(sunMu, 10.0) * 0.12 * Look.y;
        float onLand = depth >= 0.99999 ? 1.0 : 1.0 - exp(-sceneDist / (Look.x * 0.9));
        glow = LightCol * corona * above * clear * onLand;
    }

    // The same for the moon, cooler and fainter, and weak over the disc itself so its seas and craters stay clear.
    if (sunMu < 0.0 && MoonGlow > 0.005) {
        float m = -sunMu;
        float corona = pow(m, 260.0) * 0.22 + pow(m, 40.0) * 0.12 + pow(m, 8.0) * 0.035;
        corona *= 1.0 - 0.75 * sstep(0.9948, 0.9962, m);
        float onLand = depth >= 0.99999 ? 1.0 : 1.0 - exp(-sceneDist / (Look.x * 0.9));
        glow += vec3(0.55, 0.68, 1.0) * corona * MoonGlow * sstep(-0.12, 0.04, -SunDir.y) * onLand;
    }

    vec3 outCol = col + (shafts + glow) * trans + beam;
    fragColor = vec4(outCol, 1.0 - trans);
}
