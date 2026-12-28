#version 150

// How water looks (DESIGN-DOCUMENT §36l), for the blocks' own water and the moving sea alike. client/water/WaterLook sets it up.

uniform sampler2D Scene;      // the picture as it is without water, and its depth
uniform sampler2D SceneDepth;
uniform sampler2D Ripples;    // slope in x and z, height, froth (client/water/Ripples)
uniform sampler2D Kinds;      // sea/swell/SeaKind chunk by chunk: chop, murk, white caps
uniform mat4 ToScreen;        // from blocks round the camera to the screen
uniform vec4 Lens;            // depth to blocks (x, y), size of a pixel
uniform vec4 Cam;             // where the camera is, wrapped; 1 with the eye in water
uniform vec4 Drift;           // how far the wind has pushed the ripples, sun or moon on the water, 1 by day
uniform vec3 SkyCol;
uniform vec3 LightDir;
uniform vec2 Look;            // 0 off, 1 clear water, 2 with mirror image and light on the floor; storm

float blocksOff(float depth) { return Lens.y / (2.0 * depth - 1.0 - Lens.x); }

// the slope the wind makes, in blocks per block; z is the height, about -1 to 1
vec3 ripples(vec2 at, float chop) {
    vec2 d = Drift.xy;
    vec3 broad = texture(Ripples, (at - d) / 32.0).rgb - 0.5;
    vec3 cross_ = texture(Ripples, (at.yx - d.yx * 0.5) / 16.0 + 0.37).rgb - 0.5;
    vec3 fine = texture(Ripples, (at - d * 1.5) / 4.0 + 0.71).rgb - 0.5;
    // gusts: dark ruffled patches that run over smooth water
    float gust = smoothstep(-0.16, 0.20, texture(Ripples, (at - d * 0.5) / 256.0).b - 0.5);
    float wind = chop * (0.45 + 0.85 * gust) * (1.0 + Look.y);
    return vec3((broad.xy * 0.20 + cross_.yx * 0.16 + fine.xy * 0.20) * wind, (broad.z + cross_.z) * 1.6);
}

// sky a mirror at the camera would show in this direction
vec3 skyIn(vec3 dir, vec3 fogCol) {
    return mix(fogCol, SkyCol, smoothstep(0.0, 0.55, dir.y));
}

// how much of each colour a block of water swallows
vec3 thirst(vec3 tint, float murk) {
    return (vec3(0.34, 0.17, 0.12) * (1.15 - tint) + 0.012) * murk;
}

// what comes back out of water with no floor in sight
vec3 depths(vec3 tint, float murk) {
    float peat = clamp((murk - 2.0) * 0.5, 0.0, 1.0);
    return mix(vec3(0.008, 0.028, 0.050) + tint * vec3(0.06, 0.135, 0.165), tint * vec3(0.42, 0.36, 0.22), peat);
}

// The land and sky on the water: runs along the mirrored ray over the screen until it goes behind something there.
vec4 mirrored(vec3 from, vec3 dir) {
    float t = 0.5 + length(from) * 0.02, before = 0.0;
    vec4 c;
    vec2 uv = vec2(0.0);
    for (int i = 0; i < 14; i++) {
        c = ToScreen * vec4(from + dir * t, 1.0);
        if (c.w <= 0.05) return vec4(0.0);
        uv = c.xy / c.w * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) return vec4(0.0);
        float there = blocksOff(textureLod(SceneDepth, uv, 0.0).r), behind = c.w - there;
        if (behind > 0.0 && behind < (t - before) * 1.5 + 0.5) {
            // between the last two steps
            float lo = before, hi = t;
            for (int k = 0; k < 4; k++) {
                float mid = 0.5 * (lo + hi);
                vec4 m = ToScreen * vec4(from + dir * mid, 1.0);
                vec2 at = m.xy / m.w * 0.5 + 0.5;
                if (m.w > blocksOff(textureLod(SceneDepth, at, 0.0).r)) {
                    hi = mid;
                    uv = at;
                } else lo = mid;
            }
            vec2 rim = min(uv, 1.0 - uv);
            return vec4(textureLod(Scene, uv, 0.0).rgb, smoothstep(0.0, 0.10, min(rim.x, rim.y)));
        }
        before = t;
        t = t * 1.55 + 0.3;
    }
    // nothing in the way: the sky, clouds and far land, which are only a picture
    c = ToScreen * vec4(dir, 0.0);
    if (c.w <= 0.0) return vec4(0.0);
    uv = c.xy / c.w * 0.5 + 0.5;
    vec2 rim = min(uv, 1.0 - uv);
    float edge = min(rim.x, rim.y);
    if (edge <= 0.0 || textureLod(SceneDepth, uv, 0.0).r < 1.0) return vec4(0.0);
    return vec4(textureLod(Scene, uv, 0.0).rgb, smoothstep(0.0, 0.10, edge));
}

/**
 * p: from the camera. n: the surface with its ripples. lit: daylight and lamps on it. open: 1 under the open sky.
 * kind: chop, murk, caps. foam: 0 to 1. guess: blocks of water below, for when there is no picture to look into.
 */
vec4 water(vec3 p, vec3 n, vec3 tint, vec3 lit, float open, vec3 kind, float foam, float guess, vec3 fogCol) {
    float far = length(p);
    vec3 toEye = -p / far;
    vec2 at = p.xz + Cam.xz;
    vec2 uv = gl_FragCoord.xy * Lens.zw;
    float here = 1.0 / gl_FragCoord.w;
    vec3 swallow = thirst(tint, kind.y), deep = depths(tint, kind.y) * lit;

    if (toEye.y < 0.0) {
        // from below: the world above in a round window, and round it the dark water mirrored
        if (Look.x < 0.5) return vec4(deep * 2.0, 0.6);
        vec3 above = texture(Scene, clamp(uv + n.xz * 0.05, 0.001, 0.999)).rgb;
        float window = smoothstep(0.52, 0.80, -toEye.y + dot(n.xz, toEye.xz) * 0.5);
        return vec4(mix(deep * 2.4, above * vec3(0.86, 0.96, 1.0), 0.15 + 0.85 * window), 1.0);
    }
    if (dot(n, toEye) < 0.02) n = normalize(n + toEye * (0.02 - dot(n, toEye)) * 1.05);

    vec3 body;
    float alpha = 1.0;
    vec3 sun = normalize(LightDir);
    if (Look.x > 0.5) {
        float there = blocksOff(texture(SceneDepth, uv).r);
        // things under water shift with its slopes, more the deeper they lie
        vec2 bent = clamp(uv + n.xz * vec2(1.0, -1.0) * 0.10 * clamp((there - here) * 0.4, 0.0, 1.0) / (1.0 + here * 0.06), 0.001, 0.999);
        float moved = blocksOff(texture(SceneDepth, bent).r);
        if (moved > here) there = moved;
        else bent = uv;
        vec3 bed = texture(Scene, bent).rgb;
        float through = max(there - here, 0.0) * far / here;
        vec3 floor_ = p * (there / here);
        float down = max(p.y - floor_.y, 0.0);
        if (Look.x > 1.5 && down < 14.0 && here < 90.0) {
            // the ripples gather the sun into bright patches on the floor
            vec2 f = floor_.xz + Cam.xz + sun.xz * down * 0.5;
            float a = texture(Ripples, (f - Drift.xy) / 8.0 + 0.13).b, b = texture(Ripples, (f.yx + Drift.yx) / 8.0 + 0.57).b;
            float light = pow(1.0 - clamp(abs(a - b) * 1.7, 0.0, 1.0), 3.0);
            bed *= 1.0 + (light * 0.36 - 0.12) * smoothstep(80.0, 12.0, here) * open * Drift.z * Drift.w * exp(-down * 0.16) * smoothstep(0.0, 0.8, down);
        }
        // sunlight has to come down before it can come back
        vec3 left = exp(-swallow * (through + down * 0.7));
        body = mix(deep, bed, left);
        // and lights up the water it goes through on the way
        body += tint * lit * 0.42 * (1.0 - exp(-down * 0.55)) * exp(-swallow * (through + down) * 1.1) * open;
        // the last finger of water on a beach has no edge
        foam *= smoothstep(0.0, 0.06, through);
    } else {
        vec3 left = exp(-swallow * guess * 1.7);
        body = mix(deep, tint * lit * 0.55, left);
        alpha = 1.0 - 0.75 * left.g;
    }

    // waves too small to see still tilt the mirror: far off it never gets as bright as a flat one
    float rough = 0.012 + 0.03 * kind.x * (1.0 + Look.y);
    float face = clamp(sqrt(pow(max(dot(n, toEye), 0.0), 2.0) + rough), 0.0, 1.0);
    float glance = 0.02 + 0.98 * pow(1.0 - face, 5.0);
    vec3 bounce = reflect(-toEye, n);
    bounce.y = abs(bounce.y) + 0.01;
    vec3 seen = mix(deep, skyIn(bounce, fogCol), open);
    if (Look.x > 1.5 && glance > 0.03) {
        // the picture is steadier in calmer water
        vec3 calm = normalize(vec3(n.x * 0.55, n.y, n.z * 0.55));
        vec3 dir = reflect(-toEye, calm);
        dir.y = max(dir.y, 0.015);
        vec4 m = mirrored(p, normalize(dir));
        // from far the steps along the ray are too wide to hit thin things cleanly
        seen = mix(seen, m.rgb, m.a * (1.0 - 0.75 * smoothstep(60.0, 180.0, far)));
    }
    vec3 c = mix(body, seen, glance);
    float toSun = clamp(dot(normalize(bounce), sun), 0.0, 1.0);
    c += mix(vec3(0.62, 0.72, 0.95), vec3(1.0, 0.91, 0.74), Drift.w) * (1.0 * pow(toSun, 420.0) + 0.16 * pow(toSun, 36.0)) * Drift.z * open * open;

    if (foam > 0.0) {
        float froth = 0.6 * texture(Ripples, at / 8.0).a + 0.4 * texture(Ripples, at.yx / 32.0 + 0.23).a;
        // far off the bubbles are too small to see, so foam thins out there and has no hard rim
        float soft = smoothstep(20.0, 110.0, far);
        float white = smoothstep(0.0, 0.22 + 0.75 * soft, foam - froth * 0.92 * (1.0 - 0.6 * soft) - 0.04);
        c = mix(c, c * 0.6 + lit * vec3(0.22, 0.32, 0.36), foam * 0.5);
        c = mix(c, lit * vec3(0.86, 0.92, 0.96) * (0.8 + 0.2 * max(dot(n, sun), 0.0)), white * 0.88);
        alpha = max(alpha, white);
    }
    return vec4(c, max(alpha, glance));
}
