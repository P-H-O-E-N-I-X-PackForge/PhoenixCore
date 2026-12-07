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
    vec2 c = texCoord - 0.5;
    float d = length(c);
    float a = atan(c.y, c.x);

    // Swirl: rotate more strongly toward the centre so the void looks like it is draining inward.
    float swirl = a + (1.0 - d) * 3.0 - Time * 0.4;
    vec2 sp = vec2(cos(swirl), sin(swirl)) * d * 5.0;
    float cloud = noise(sp + 3.0) * 0.6 + noise(sp * 2.3 - Time * 0.1) * 0.4;

    // Sparse twinkling stars drifting in the dark.
    vec2 g = texCoord * 18.0;
    vec2 cell = floor(g);
    float star = step(0.93, hash(cell));
    float tw = 0.5 + 0.5 * sin(Time * 2.0 + hash(cell + 7.0) * 6.28);
    float dotMask = smoothstep(0.35, 0.0, length(fract(g) - 0.5));
    float stars = star * tw * dotMask;

    vec3 col = vec3(0.01, 0.0, 0.03);
    col += vec3(0.28, 0.06, 0.5) * cloud * smoothstep(0.0, 0.5, d) * 0.9;
    col += vec3(0.55, 0.3, 1.0) * stars;

    // Pitch-black core with a faint violet event-horizon ring.
    float ring = smoothstep(0.06, 0.0, abs(d - 0.2));
    col = mix(col, vec3(0.0), smoothstep(0.2, 0.0, d));
    col += vec3(0.5, 0.15, 0.9) * ring * 0.6;

    col *= 1.0 - edge * 0.45;
    col += vec3(0.5, 0.15, 0.9) * edge * edge * 0.5;

    fragColor = vec4(col, shapeAlpha);
}
