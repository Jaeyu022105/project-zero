#version 150

// Marks where the game's own land already stands: the far land behind it is not drawn (client/farview/FarRenderer).

uniform sampler2D Near;

out vec4 fragColor;

void main() {
    if (texelFetch(Near, ivec2(gl_FragCoord.xy), 0).r >= 1.0) discard;
    fragColor = vec4(0.0);
}
