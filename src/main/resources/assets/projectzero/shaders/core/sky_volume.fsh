#version 150
// Overworld volumetric clouds and sky light (client/sky/SkyVolume, DESIGN-DOCUMENT §15c).
// Ray-marches four layers through real 3D space: the low cloud sea, the cumulus (thin wisps to towers)
// with the rain deck at its base, thin altocumulus and high cirrus. Clouds are lit by marching toward the
// sun or moon, stop at the terrain depth, fade into the fog colour with distance, and hide the sun's glow.
// Light shafts come from sampling the cloud shadow along the air in front of the camera.

uniform sampler2D DepthSampler;
uniform sampler2D NoiseSampler;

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
uniform sampler2D FarSampler; // depth of the far land (§43)
uniform vec2 Far;           // turns it into blocks; 0 when there is none
uniform vec4 Look;          // haze distance, dusk, day, quality (1 fancy, 0.5 fast)

in vec2 ndc;
out vec4 fragColor;

const float BIG = 1.0e6;
const float SIGMA = 0.12;   // extinction per block at density 1

float cover;
vec2 drift;

// smoothstep that also works with edge0 > edge1 (GLSL leaves that undefined).
float sstep(float a, float b, float x) {
    float t = clamp((x - a) / (b - a), 0.0, 1.0);
    return t * t * (3.0 - 2.0 * t);
}

float hash12(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx) * 0.1031);
    p3 += dot(p3, p3.yzx + 33.33);
    return fract((p3.x + p3.y) * p3.z);
}

vec4 tex(vec2 uv) { return texture(NoiseSampler, uv); }

/** Fine 3D noise from two slices of the noise texture. */
float detail(vec3 p) {
    float y = p.y / 22.0;
    float fy = floor(y), ty = fract(y);
    ty = ty * ty * (3.0 - 2.0 * ty);
    vec2 uv = p.xz / 128.0;
    vec2 off = vec2(0.137, 0.291);
    return mix(tex(uv + fy * off).b, tex(uv + (fy + 1.0) * off).b, ty);
}

/** Cumulus coverage 0..1 at a world xz (noise space). */
float coverage(vec2 xz) {
    float n = tex(xz / 4096.0 + drift).r * 0.65 + tex(xz / 1024.0 - drift * 2.0).g * 0.35;
    return clamp((n - cover) / 0.11, 0.0, 1.0);
}

/**
 * Cumulus and rain-deck density; h01 is the height inside the cloud (0 base, 1 top). d is coverage(p.xz),
 * worked out once by the caller (the march already needs it to skip empty sky).
 */
float cumulus(vec3 p, float d, out float h01) {
    float base = Cloud.y;
    h01 = 0.0;
    float deck = 0.0;
    if (Cloud.w > 0.02) {
        float dh = (p.y - base) / 14.0;
        if (dh > 0.0 && dh < 1.0) {
            float n = tex(p.xz / 2048.0 + vec2(0.5, 0.2) - drift * 3.0).g;
            deck = Cloud.w * (0.3 + 0.45 * sstep(0.35, 0.65, n)) * sstep(0.0, 0.3, dh) * sstep(1.0, 0.45, dh);
            deck *= (0.55 + 0.45 * detail(p * 0.25 + 9.0)) * (0.8 + 0.2 * detail(p * 0.5));
            h01 = dh * 0.2;
        }
    }
    if (d < 0.01) return deck;
    float tall = sstep(0.33, 0.72, tex(p.xz / 8192.0 + drift * 0.5).a);
    float top = base + Cloud.z * d * (0.22 + 1.15 * tall) + 8.0;
    float h = (p.y - base) / (top - base);
    if (h < 0.0 || h > 1.0) return deck;
    // Flat bases, round tops: the envelope narrows as it climbs, so heaps get domes.
    float env = sstep(0.0, 0.08, h) * sstep(1.0, 0.5 - 0.3 * d, h);
    float shape = d * env;
    // The fine detail only ever takes density away (n >= 0), so where the shape alone cannot reach above zero
    // the result is 0 whatever it is: skip its six texture reads. Same picture, less work at cloud edges.
    if (shape * 1.7 - 0.04 <= 0.0) return deck;
    float n = detail(p * 0.25 + 3.0) * 0.45 + detail(p) * 0.35 + detail(p * 2.0 + 17.0) * 0.2;
    float dens = clamp(shape * 1.7 - n * (0.6 + 0.25 * h) * (1.0 - 0.25 * d) - 0.04, 0.0, 1.0);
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

/** Cheap cumulus shape (no fine detail) for the light march. */
float cumulusShape(vec3 p) {
    float d = coverage(p.xz);
    if (d < 0.01) return 0.0;
    float tall = sstep(0.33, 0.72, tex(p.xz / 8192.0 + drift * 0.5).a);
    float top = Cloud.y + Cloud.z * d * (0.22 + 1.15 * tall) + 8.0;
    float h = (p.y - Cloud.y) / (top - Cloud.y);
    if (h < 0.0 || h > 1.0) return 0.0;
    return clamp(d * sstep(0.0, 0.08, h) * sstep(1.0, 0.5 - 0.3 * d, h) * 1.6 - 0.35, 0.0, 1.0);
}

/** Light reaching a point inside the cumulus from the sun or moon (few steps, growing). */
float lightTo(vec3 p) {
    float sum = 0.0, t = 0.0, step = 5.0;
    for (int i = 0; i < 4; i++) {
        t += step;
        sum += cumulusShape(p + LightDir * t) * step;
        step *= 2.0;
    }
    return exp(-sum * SIGMA * 2.6);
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

/** March one slab [y0, y1] front to back, adding to col / trans. kind: 0 cumulus, 1 sea, 2 alto. */
void march(float y0, float y1, int kind, float maxSteps) {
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
    float len = t1 - t0;
    float n = clamp(len / 6.0, 8.0, maxSteps);
    float dt = len / n;
    float t = t0 + dt * fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    float phase = mix(phaseHG(mu, 0.55), phaseHG(mu, -0.25), 0.3) * 12.566;
    for (float i = 0.0; i < 96.0; i += 1.0) {
        if (i >= n || trans < 0.02) break;
        vec3 p = cam + rd * t;
        float h = 0.5;
        float cov = 0.0;
        if (kind == 0) {
            cov = coverage(p.xz);
            if (cov < 0.01) {
                if (Cloud.w < 0.02) { t += dt * 2.0; i += 1.0; continue; }
                // Rain: empty sky outside the deck's band has nothing to add; skip it without changing the steps.
                float dh = (p.y - Cloud.y) / 14.0;
                if (dh <= 0.0 || dh >= 1.0) { t += dt; continue; }
            }
        }
        float d = kind == 0 ? cumulus(p, cov, h) : kind == 1 ? sea(p, h) : alto(p);
        if (d > 0.003) {
            float l = kind == 0 ? lightTo(p) : kind == 1 && Sea.z > 0.0 ? 0.10 + 0.90 * h : 0.75 + 0.25 * h;
            float powder = 1.0 - exp(-d * 4.0);
            vec3 amb = mix(ShadeCol * 0.8, SkyCol * 0.45 + LightCol * 0.2, clamp(h * 1.1 + (kind == 1 && Sea.z <= 0.0 ? 0.6 : 0.0), 0.0, 1.0));
            vec3 lit = LightCol * l * (0.35 + 0.6 * phase) * mix(0.45, 1.0, powder);
            vec3 c = aerial(amb + lit, kind == 1 && Sea.z > 0.0 ? t * 0.3 : t);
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
    cover = 0.5 + (0.5 - Cloud.x) * 0.42;
    drift = vec2(Layers.w * 0.011, -Layers.w * 0.007);
    col = vec3(0.0);
    trans = 1.0;

    float base = Cloud.y;
    float top = base + Cloud.z * 1.4 + 10.0;
    float q = Look.w;
    // Layers in the order the ray meets them.
    bool up = rd.y >= 0.0;
    if (cam.y < Layers.y || !up) {
        if (up) {
            march(Layers.y - Sea.x - 2.0, Layers.y + 2.0, 1, (Sea.z > 0.0 ? 44.0 : 24.0) * q);
            march(base, top, 0, 44.0 * q);
            march(488.0 + Sea.w, 504.0 + Sea.w, 2, 10.0 * q);
            cirrus();
        } else {
            march(488.0 + Sea.w, 504.0 + Sea.w, 2, 10.0 * q);
            march(base, top, 0, 44.0 * q);
            march(Layers.y - Sea.x - 2.0, Layers.y + 2.0, 1, (Sea.z > 0.0 ? 44.0 : 24.0) * q);
        }
    } else {
        march(Layers.y - Sea.x - 2.0, Layers.y + 2.0, 1, (Sea.z > 0.0 ? 44.0 : 24.0) * q);
        march(base, top, 0, 44.0 * q);
        march(488.0 + Sea.w, 504.0 + Sea.w, 2, 10.0 * q);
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
        float t = dt * hash12(gl_FragCoord.yx);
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

    vec3 outCol = col + (shafts + glow) * trans;
    fragColor = vec4(outCol, 1.0 - trans);
}
