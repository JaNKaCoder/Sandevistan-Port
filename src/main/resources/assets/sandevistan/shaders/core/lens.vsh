#version 150

in vec3 Position;

out vec2 texCoord;

// Full-screen quad with Position already in clip space (-1..1).
void main() {
    texCoord = Position.xy * 0.5 + 0.5;
    gl_Position = vec4(Position.xy, 0.0, 1.0);
}
