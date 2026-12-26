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

out vec2 rest;
out vec3 place;
out vec3 cover;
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
    float open = texture(Cover, (p + Origin.xy) / Origin.z).r;
    vec3 d = displace(p, open, max(1.0, distance(p, Eye.xz)));
    return vec3(p.x + d.x, d.y, p.y + d.z);
}

void main() {
    vec2 p = Position.xz;
    vec3 w;
    if (Position.y > 0.5) w = 0.5 * (at(p - vec2(Position.y, 0.0)) + at(p + vec2(Position.y, 0.0)));
    else if (Position.y < -0.5) w = 0.5 * (at(p + vec2(0.0, Position.y)) + at(p - vec2(0.0, Position.y)));
    else w = at(p);
    rest = p;
    height = w.y;
    cover = texture(Cover, (p + Origin.xy) / Origin.z).rgb;
    // a hair over the still water, or the two flicker where the waves lie down
    w.y += 0.012;
    place = w - Eye;
    gl_Position = ProjMat * ModelViewMat * vec4(w, 1.0);
}
