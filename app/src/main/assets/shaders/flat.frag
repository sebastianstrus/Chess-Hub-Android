// GLOW: strong in the middle of a tile and soft towards its edges.
// CONTACT: the soft shadow around something that stands on the tile.

precision highp float;

in vec2 picturePosition;

uniform vec4 color;
#ifdef CONTACT
// Half the width of the thing that stands here and how far its shadow reaches, with the tile as unit.
uniform float halfWidth;
uniform float softness;
#endif

out vec4 result;

void main() {
    float strength = 1.0;
#ifdef GLOW
    float away = length(picturePosition - 0.5) * 2.0;
    strength = away < 0.18 ? mix(1.0, 0.85, away / 0.18)
        : away < 0.45 ? mix(0.85, 0.45, (away - 0.18) / 0.27)
        : away < 0.75 ? mix(0.45, 0.15, (away - 0.45) / 0.30)
        : mix(0.15, 0.0, min((away - 0.75) / 0.25, 1.0));
#endif
#ifdef CONTACT
    vec2 outside = max(abs(picturePosition - 0.5) - halfWidth, 0.0) / softness;
    strength = pow(max(1.0 - length(outside), 0.0), 2.0);
#endif
    result = vec4(color.rgb, color.a * strength);
}
