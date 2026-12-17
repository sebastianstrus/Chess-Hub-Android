// Draws only how far away things are from the lamp.

layout(location = 0) in vec3 position;

uniform mat4 model;
uniform mat4 camera;

void main() {
    gl_Position = camera * (model * vec4(position, 1.0));
}
