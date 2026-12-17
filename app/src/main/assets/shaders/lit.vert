// Everything that is lit: the pieces, the board and the floor.
// MODEL: has its own textures. SQUARES: the 64 squares, each in its own colour.

layout(location = 0) in vec3 position;
layout(location = 1) in vec3 normal;
#ifdef MODEL
layout(location = 2) in vec4 tangent;
#endif
layout(location = 3) in vec2 texturePosition;

uniform mat4 model;
uniform mat4 camera;
uniform mat4 lamp;

out vec3 worldPosition;
out vec3 worldNormal;
out vec2 picturePosition;
out vec3 shadowPosition;
#ifdef MODEL
out vec4 worldTangent;
#endif
#ifdef SQUARES
uniform vec3 colors[64];
flat out vec3 squareColor;
#endif

void main() {
    vec4 world = model * vec4(position, 1.0);
    worldPosition = world.xyz;
    worldNormal = mat3(model) * normal;
    picturePosition = texturePosition;
    shadowPosition = (lamp * world).xyz;
#ifdef MODEL
    worldTangent = vec4(mat3(model) * tangent.xyz, tangent.w);
#endif
#ifdef SQUARES
    squareColor = colors[int(texturePosition.x + 0.5)];
#endif
    gl_Position = camera * world;
}
