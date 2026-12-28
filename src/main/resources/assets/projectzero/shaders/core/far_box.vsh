#version 150

// The box round a tile of far land, never seen: it only asks whether any of it would be (client/farview/FarHidden).

in vec3 Position;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform vec3 BoxAt;
uniform vec3 BoxSize;

void main() {
    gl_Position = ProjMat * ModelViewMat * vec4(BoxAt + Position * BoxSize, 1.0);
}
