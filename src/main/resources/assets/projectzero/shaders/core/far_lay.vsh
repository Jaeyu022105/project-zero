#version 150
// Full-screen pass of the far land, at the depth it is given (client/farview/FarRenderer).

in vec3 Position;

out vec2 ndc;

void main() {
    gl_Position = vec4(Position, 1.0);
    ndc = Position.xy;
}
