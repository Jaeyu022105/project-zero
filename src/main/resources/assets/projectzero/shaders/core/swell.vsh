#version 150

// The moving sea: sea/swell/Swell.java in GLSL. Keep the two alike, hulls ride the one and eyes see the other.

in vec3 Position;

uniform sampler2D Cover;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
// a column for each wave: change of phase per block in x and z, phase at the origin, half height
uniform mat4 WaveA;
uniform mat4 WaveB;
uniform vec4 Shape;  // lift, softness of the hold over the blocks, pinch, roughness
uniform vec4 Origin; // the sheet's origin in the cover texture, that texture's and the foam's size in blocks
uniform vec3 Eye;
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

out vec2 rest;
out vec3 place;
out vec4 cover;
out float height;

vec3 displace(vec2 p, float open, float far) {
    vec3 s = vec3(0.0);
    for (int i = 0; i < 8; i++) {
        vec4 w = i < 4 ? WaveA[i] : WaveB[i - 4];
        float k = length(w.xy);
        // short waves are lost on the coarse grid far out
        float a = w.w * clamp(100.0 / (k * far), 0.0, 1.0);
        float ph = dot(w.xy, p) + w.z;
        s.y += sin(ph) * a;
        s.xz += w.xy / k * cos(ph) * a * Shape.z;
    }
    float y = s.y + Shape.x;
    return vec3(s.x, 0.5 * (y + sqrt(y * y + Shape.y * Shape.y)), s.z) * open;
}

vec3 at(vec2 p) {
    float open = texture(Cover, (p + Origin.xy) / Origin.z).r * calm(p);
    vec3 d = displace(p, open, max(1.0, distance(p, Eye.xz)));
    return vec3(p.x + d.x, d.y + dip(p), p.y + d.z);
}

void main() {
    vec2 p = Position.xz;
    vec3 w;
    if (Position.y > 0.5) w = 0.5 * (at(p - vec2(Position.y, 0.0)) + at(p + vec2(Position.y, 0.0)));
    else if (Position.y < -0.5) w = 0.5 * (at(p + vec2(0.0, Position.y)) + at(p - vec2(0.0, Position.y)));
    else w = at(p);
    rest = p;
    height = w.y;
    cover = texture(Cover, (p + Origin.xy) / Origin.z);
    // a hair over the still water, or the two flicker where the waves lie down
    w.y += 0.012;
    place = w - Eye;
    gl_Position = ProjMat * ModelViewMat * vec4(w, 1.0);
}
