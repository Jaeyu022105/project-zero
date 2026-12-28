#version 150

// The game's own shader for see-through blocks, with Project Zero's water added (assets/projectzero/shaders/include/water.glsl).

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform sampler2D Sampler2;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 ChunkOffset;
uniform int FogShape;

out float vertexDistance;
out vec4 vertexColor;
out vec2 texCoord0;
out vec3 place;
out vec3 light;
out float open;

void main() {
    vec3 pos = Position + ChunkOffset;
    gl_Position = ProjMat * ModelViewMat * vec4(pos, 1.0);

    vertexDistance = fog_distance(pos, FogShape);
    vertexColor = Color;
    light = minecraft_sample_lightmap(Sampler2, UV2).rgb;
    open = clamp(float(UV2.y) / 240.0, 0.0, 1.0);
    texCoord0 = UV0;
    place = pos;
}
