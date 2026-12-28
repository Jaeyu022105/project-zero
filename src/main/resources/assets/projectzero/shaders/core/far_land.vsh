#version 150

// Land beyond the view distance (client/farview/FarRenderer, DESIGN-DOCUMENT §43).

in ivec2 Place;          // FarMesher.FORMAT: cells of the tile and height
in vec4 Color;

uniform sampler2D LightMap;
uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec4 TileAt;    // the tile's corner from the camera, and how wide its cells are
uniform vec2 TileGrain; // and in the world, wrapped
uniform vec4 Fog;       // start and end of the game's fog, view distance, haze length

out vec4 color;
out vec3 place;         // from the camera
out vec3 grain;

void main() {
    int a = Place.x & 0xFFFF;
    vec3 at = vec3(float(a & 127) * TileAt.w, float((a >> 14) << 16 | (Place.y & 0xFFFF)) / 64.0 - 1536.0, float(a >> 7 & 127) * TileAt.w);
    place = at + TileAt.xyz;
    // a little lower where the real chunks end, so that they always lie on top
    float d = length(place.xz);
    float under = 1.0 - smoothstep(Fog.z * 0.9, Fog.z * 1.6 + 60.0, d);
    vec3 p = place;
    // only a hair, and water no less than land: else a step shows in the sea, or the sky between a pond and its bank
    p.y -= under * 0.25;
    gl_Position = ProjMat * ModelViewMat * vec4(p, 1.0);
    color = vec4(Color.rgb * texelFetch(LightMap, ivec2(0, 15), 0).rgb, Color.a);
    grain = at + vec3(TileGrain.x, 0.0, TileGrain.y);
}
