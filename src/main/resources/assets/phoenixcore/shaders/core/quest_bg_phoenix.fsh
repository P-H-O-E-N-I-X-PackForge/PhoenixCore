#version 150

uniform sampler2D Sampler0;
uniform float Time;

in vec2 texCoord;
out vec4 fragColor;

float hash(vec2 p) {
    return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1, 0)), f.x),
               mix(hash(i + vec2(0, 1)), hash(i + vec2(1, 1)), f.x), f.y);
}

// 0 deep inside the node's shape, 1 right at its edge. Measured from the shape mask itself, so it
// follows tips and notches of stars, crosses and triangles instead of assuming a circle.
float edgeness(vec2 uv) {
    float inside = 0.0;
    for (int i = 0; i < 8; i++) {
        float a = float(i) * 0.785398;
        vec2 dir = vec2(cos(a), sin(a));
        inside += texture(Sampler0, clamp(uv + dir * 0.06, 0.0, 1.0)).a;
        inside += texture(Sampler0, clamp(uv + dir * 0.12, 0.0, 1.0)).a;
    }
    return 1.0 - smoothstep(0.35, 0.95, inside / 16.0);
}

void main() {
    vec4 base = texture(Sampler0, texCoord);
    float shapeAlpha = smoothstep(0.35, 0.65, base.a);
    float edge = edgeness(texCoord);

    // Flames rise: scroll the noise upward and stretch it vertically.
    vec2 p = vec2(texCoord.x * 4.0, texCoord.y * 2.5 + Time * 0.9);
    float f = noise(p) * 0.55 + noise(p * 2.1 + vec2(0.0, Time * 0.6)) * 0.3 + noise(p * 4.3 - Time * 0.3) * 0.15;

    // Hotter toward the bottom, licking out toward the top.
    float heat = clamp(f + (1.0 - texCoord.y) * 0.65 - 0.25, 0.0, 1.0);

    vec3 ember = vec3(0.35, 0.03, 0.0);
    vec3 orange = vec3(1.0, 0.42, 0.04);
    vec3 gold = vec3(1.0, 0.85, 0.3);
    vec3 col = mix(ember, orange, smoothstep(0.15, 0.6, heat));
    col = mix(col, gold, smoothstep(0.6, 0.95, heat));

    // Rising sparks.
    vec2 g = vec2(texCoord.x * 14.0, texCoord.y * 14.0 + Time * 2.0);
    vec2 cell = floor(g);
    float spark = step(0.94, hash(cell)) * smoothstep(0.3, 0.0, length(fract(g) - 0.5));
    col += vec3(1.0, 0.7, 0.2) * spark * 0.8;

    col = mix(col, gold, edge * 0.45);
    col += vec3(1.0, 0.5, 0.1) * edge * edge * 0.25;

    fragColor = vec4(col, shapeAlpha);
}
