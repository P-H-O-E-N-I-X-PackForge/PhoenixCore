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
    vec2 uv = texCoord * 6.0;

    // Slowly breathing organic warp.
    float n = noise(uv + vec2(Time * 0.15, -Time * 0.1));
    float n2 = noise(uv * 2.0 - n * 1.5 + Time * 0.05);

    // Vein lines: thin bands where the noise crosses a threshold.
    float vein = 1.0 - smoothstep(0.0, 0.07, abs(n2 - 0.5));

    // Sculk-catalyst style pulse travelling from the centre outward.
    float d = distance(texCoord, vec2(0.5));
    float pulse = smoothstep(0.12, 0.0, abs(fract(d * 1.4 - Time * 0.35) - 0.5) - 0.38);

    vec3 dark = vec3(0.02, 0.07, 0.09);
    vec3 teal = vec3(0.05, 0.28, 0.32);
    vec3 glow = vec3(0.25, 0.9, 0.85);

    vec3 col = mix(dark, teal, n);
    col += glow * vein * (0.35 + 0.25 * sin(Time * 1.5 + n * 6.0));
    col += glow * pulse * 0.45;

    // Dark vignette toward the edges of the node.
    col *= 1.0 - edge * 0.55;
    col += glow * edge * edge * 0.3;

    fragColor = vec4(col, shapeAlpha);
}
