#extension GL_OES_EGL_image_external_essl3 : require

precision mediump float;

in vec2 picturePosition;

uniform samplerExternalOES picture;

out vec4 result;

void main() {
    result = vec4(texture(picture, picturePosition).rgb, 1.0);
}
