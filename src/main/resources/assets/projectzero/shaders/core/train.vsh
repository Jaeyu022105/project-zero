#version 150
// A moving train (client/TrainBatch): the mesh stays on the graphics card, and a small texture says where each block
// column of the train lies this frame and how light it is there. Shading and fog are those of the game's entity shader.

#moj_import <light.glsl>
#moj_import <fog.glsl>

in vec3 Position;   // from the middle of its column's floor
in vec4 Color;
in vec2 UV0;
in ivec2 UV1;       // which column, and which of the column's lights
in ivec2 UV2;       // the block's own glow
in vec3 Normal;

uniform sampler2D Sampler2;
uniform sampler2D Columns;  // a texel column per train column: place and turn, slant and whether it shows, then two lights a row

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform int FogShape;

uniform vec3 Light0_Direction;
uniform vec3 Light1_Direction;

out float vertexDistance;
out vec4 vertexColor;
out vec4 lightMapColor;
out vec2 texCoord0;

void main() {
    vec4 place = texelFetch(Columns, ivec2(UV1.x, 0), 0);
    vec4 more = texelFetch(Columns, ivec2(UV1.x, 1), 0);
    float s = sin(place.w), c = cos(place.w);
    vec3 p = Position;
    p.y += more.x * p.x;
    p = vec3(c * p.x + s * p.z, p.y, c * p.z - s * p.x) + place.xyz;
    vec3 n = vec3(c * Normal.x + s * Normal.z, Normal.y, c * Normal.z - s * Normal.x);
    // a column that is behind the tunnel's black wall is put behind the far plane
    gl_Position = more.y > 0.5 ? ProjMat * ModelViewMat * vec4(p, 1.0) : vec4(0.0, 0.0, 2.0, 1.0);

    vec4 pair = texelFetch(Columns, ivec2(UV1.x, 2 + UV1.y / 2), 0);
    ivec2 light = max(ivec2((UV1.y & 1) == 0 ? pair.xy : pair.zw), UV2);
    vertexDistance = fog_distance(p, FogShape);
    vertexColor = minecraft_mix_light(Light0_Direction, Light1_Direction, n, Color);
    lightMapColor = texelFetch(Sampler2, light / 16, 0);
    texCoord0 = UV0;
}
