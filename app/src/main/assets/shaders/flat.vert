// Things with a plain colour that no light falls on.

layout(location = 0) in vec3 position;
layout(location = 3) in vec2 texturePosition;

uniform mat4 model;
uniform mat4 camera;

out vec2 picturePosition;

void main() {
    picturePosition = texturePosition;
    gl_Position = camera * (model * vec4(position, 1.0));
}
