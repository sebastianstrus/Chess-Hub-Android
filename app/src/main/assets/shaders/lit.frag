// Physically based light: the surroundings, their strongest source, and the lamp above the board.
// MODEL: has its own textures. SQUARES: coloured squares. PICTURE: a tinted, partly transparent
// picture. TABLE: fades away with the distance. None of them: a single colour.

precision highp float;
precision highp sampler2DShadow;

in vec3 worldPosition;
in vec3 worldNormal;
in vec2 picturePosition;
in vec3 shadowPosition;

#ifdef MODEL
in vec4 worldTangent;
uniform sampler2D colorMap;
uniform sampler2D roughnessMap;
uniform sampler2D normalMap;
#else
uniform float roughness;
#endif
#ifdef SQUARES
flat in vec3 squareColor;
#elif !defined(MODEL)
uniform vec3 color;
#endif
#ifdef PICTURE
uniform sampler2D colorMap;
#endif

uniform vec3 eye;

// The light of the surroundings: diffuse as spherical harmonics, mirrored as a cube of pictures.
uniform vec3 ambient[9];
uniform samplerCube reflections;
uniform float reflectionLevels;
uniform float exposure;
uniform vec3 sunDirection;
uniform vec3 sunColor;

// The lamp: parallel light that throws shadows, and a bulb right above the board.
uniform vec3 lampDirection;
uniform vec3 lampColor;
uniform vec3 bulbPosition;
uniform vec3 bulbColor;
uniform float bulbHeight;
uniform sampler2DShadow shadows;

out vec4 result;

vec3 toLinear(vec3 color) { return pow(color, vec3(2.2)); }

// Keeps the colours as they are and only softens what is too bright for the screen (Khronos PBR Neutral).
vec3 toScreen(vec3 light) {
    const float start = 0.76;
    float darkest = min(light.r, min(light.g, light.b));
    light -= darkest < 0.08 ? darkest - 6.25 * darkest * darkest : 0.04;
    float peak = max(light.r, max(light.g, light.b));
    if (peak > start) {
        const float room = 1.0 - start;
        float softened = 1.0 - room * room / (peak + room - start);
        light *= softened / peak;
        light = mix(light, vec3(softened), 1.0 - 1.0 / (0.15 * (peak - softened) + 1.0));
    }
    return pow(clamp(light, 0.0, 1.0), vec3(1.0 / 2.2));
}

vec3 ambientLight(vec3 n) {
    return max(
        ambient[0]
        + ambient[1] * n.y + ambient[2] * n.z + ambient[3] * n.x
        + ambient[4] * n.y * n.x + ambient[5] * n.y * n.z
        + ambient[6] * (3.0 * n.z * n.z - 1.0)
        + ambient[7] * n.z * n.x + ambient[8] * (n.x * n.x - n.y * n.y),
        0.0);
}

// How much of the surroundings a surface mirrors (Karis, "Physically Based Shading on Mobile").
vec2 mirrorStrength(float rough, float nv) {
    vec4 r = rough * vec4(-1.0, -0.0275, -0.572, 0.022) + vec4(1.0, 0.0425, 1.04, -0.04);
    float a = min(r.x * r.x, exp2(-9.28 * nv)) * r.x + r.y;
    return vec2(-1.04, 1.04) * a + r.zw;
}

// Light from one direction, diffuse and as a highlight (GGX). A white surface facing it gets as bright as [light].
vec3 directLight(vec3 direction, vec3 light, vec3 base, float rough, vec3 n, vec3 v) {
    float nl = dot(n, direction);
    if (nl <= 0.0) return vec3(0.0);
    vec3 h = normalize(direction + v);
    float nv = max(dot(n, v), 0.001);
    float nh = max(dot(n, h), 0.0);
    float alpha = max(rough * rough, 0.02);
    float a2 = alpha * alpha;
    float d = (nh * a2 - nh) * nh + 1.0;
    float distribution = a2 / (d * d);
    float visibility = 0.5 / (nl * sqrt(nv * nv * (1.0 - a2) + a2) + nv * sqrt(nl * nl * (1.0 - a2) + a2));
    float fresnel = 0.04 + 0.96 * pow(1.0 - max(dot(v, h), 0.0), 5.0);
    return (base * (1.0 - fresnel) + distribution * visibility * fresnel) * light * nl;
}

// The share of the lamp's light that arrives; the edges of the shadows are soft.
float lampShare() {
    if (any(lessThan(shadowPosition, vec3(0.0))) || any(greaterThan(shadowPosition, vec3(1.0)))) return 1.0;
    float texel = 1.5 / float(textureSize(shadows, 0).x);
    float sum = 0.0;
    for (float y = -1.5; y <= 1.5; y += 1.0) {
        for (float x = -1.5; x <= 1.5; x += 1.0) {
            sum += texture(shadows, vec3(shadowPosition.xy + vec2(x, y) * texel, shadowPosition.z));
        }
    }
    return sum / 16.0;
}

void main() {
    vec3 n = normalize(worldNormal);
    vec3 v = normalize(eye - worldPosition);
    float opacity = 1.0;

#ifdef MODEL
    vec3 base = texture(colorMap, picturePosition).rgb;
    float rough = texture(roughnessMap, picturePosition).g;
    vec3 t = normalize(worldTangent.xyz - n * dot(n, worldTangent.xyz));
    vec3 b = cross(n, t) * worldTangent.w;
    n = normalize(mat3(t, b, n) * (texture(normalMap, picturePosition).xyz * 2.0 - 1.0));
#else
    float rough = roughness;
#endif
#ifdef SQUARES
    vec3 base = squareColor;
#elif !defined(MODEL)
    vec3 base = color;
#endif
#ifdef PICTURE
    vec4 picture = texture(colorMap, picturePosition);
    opacity = picture.a;
    if (opacity < 0.004) discard;
    base *= toLinear(picture.rgb / opacity);
    if (dot(n, v) < 0.0) n = -n;
#endif
#ifdef TABLE
    float away = length(picturePosition - 0.5) * 2.0;
    opacity = (1.0 - smoothstep(0.1, 1.0, away)) * 0.9;
#endif

    float nv = max(dot(n, v), 0.001);
    vec2 mirror = mirrorStrength(rough, nv);
    float level = max(reflectionLevels - 2.0 + 1.2 * log2(max(rough, 0.05)), 0.0);
    vec3 light = base * ambientLight(n) * 0.96;
    light += textureLod(reflections, reflect(-v, n), level).rgb * (0.04 * mirror.x + mirror.y);
    light += directLight(sunDirection, sunColor, base, rough, n, v);
    light *= exposure;

    if (lampColor.r > 0.0) {
        light += directLight(-lampDirection, lampColor * lampShare(), base, rough, n, v);
        vec3 toBulb = bulbPosition - worldPosition;
        float reach = length(toBulb) / bulbHeight;
        float fade = clamp(1.0 - pow(reach / 3.0, 4.0), 0.0, 1.0);
        light += directLight(toBulb / (reach * bulbHeight), bulbColor * fade * fade / (reach * reach), base, rough, n, v);
    }
    result = vec4(toScreen(light), opacity);
}
