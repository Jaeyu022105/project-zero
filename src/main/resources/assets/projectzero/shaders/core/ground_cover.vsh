#version 150

// Blades and leaves on the ground (DESIGN-DOCUMENT.md §48).

#moj_import <light.glsl>
#moj_import <fog.glsl>
#moj_import <projectzero:wind.glsl>

in vec3 Position;
in vec4 Color;      // its colour; alpha says how far off this one is still drawn
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;     // y: how far up the plant this corner is, 0..1

uniform sampler2D Sampler2;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;
uniform float Reach;

out float vertexDistance;
out vec4 tint;
out vec3 light;
out vec2 texCoord0;

void main() {
    vec3 pos = Position + ChunkOffset;
    float ground = floor(Position.y + 0.01) + ChunkOffset.y;
    float high = pos.y - ground, up = max(Normal.y, 0.0);

    // the many thin out first, the few that stay to the end sink into the ground there
    float limit = mix(Reach * 0.30, Reach, Color.a);
    float grown = 1.0 - smoothstep(limit * 0.80, limit, length(pos.xz));
    high *= grown;

    vec3 at = vec3(pos.xz + CamAt.xz, ground + CamAt.y).xzy;
    float g = gust(at.xz);
    vec2 move = sway(at.xz, g) * up * up * min(high * 2.2, 1.0);
    vec3 trod = pressed(at);
    move *= 1.0 - trod.z;
    move += trod.xy * trod.z * up * high * 0.9;
    pos.xz += move;
    pos.y = ground + high * (1.0 - 0.78 * trod.z) - dot(move, move) * 0.35;

    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);
    vertexDistance = fog_distance(pos, FogShape);
    // bent over, a field shows its paler side: that is what makes the wind visible
    tint = vec4(Color.rgb * (1.0 + 0.20 * g * up * min(Wind.z, 1.5)), 1.0);
    light = minecraft_sample_lightmap(Sampler2, UV2).rgb;
    texCoord0 = UV0;
}
