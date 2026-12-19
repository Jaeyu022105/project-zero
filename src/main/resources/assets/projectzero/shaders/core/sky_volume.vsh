#version 150
// Full-screen pass for the overworld's volumetric clouds and sky light (client/sky/SkyVolume).

in vec3 Position;

out vec2 ndc;

void main() {
    gl_Position = vec4(Position.xy, 0.0, 1.0);
    ndc = Position.xy;
}
