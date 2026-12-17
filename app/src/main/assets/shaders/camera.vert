// The picture of the camera behind everything else.

layout(location = 0) in vec2 position;
layout(location = 3) in vec2 texturePosition;

out vec2 picturePosition;

void main() {
    picturePosition = texturePosition;
    gl_Position = vec4(position, 0.0, 1.0);
}
