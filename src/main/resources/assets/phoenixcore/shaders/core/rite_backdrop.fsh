#version 150

uniform float Time;
uniform float Style;
uniform float Aspect;
uniform float Strength;
uniform vec3 ColorA;
uniform vec3 ColorB;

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

float fbm(vec2 p) {
    return noise(p) * 0.55 + noise(p * 2.1) * 0.3 + noise(p * 4.3) * 0.15;
}

void main() {
    vec2 uv = texCoord;
    vec2 p = (uv - 0.5) * vec2(Aspect, 1.0);
    float d = length(p);
    float v = 0.0;
    float mixAB = 0.5;

    if (Style < 0.5) {
        // swirling plasma: noise bent around the centre
        float a = atan(p.y, p.x) + d * 3.0 - Time * 0.25;
        vec2 q = vec2(cos(a), sin(a)) * d * 3.0;
        float n = fbm(q + Time * 0.1);
        v = smoothstep(0.35, 0.95, n) * (1.0 - smoothstep(0.2, 0.95, d) * 0.6);
        mixAB = n;
    } else if (Style < 1.5) {
        // hex grid with a travelling pulse
        vec2 g = p * 9.0;
        vec2 r = vec2(1.0, 1.7320508);
        vec2 h = r * 0.5;
        vec2 a = mod(g, r) - h;
        vec2 b = mod(g - h, r) - h;
        vec2 gv = dot(a, a) < dot(b, b) ? a : b;
        float hexD = max(abs(gv.x) * 0.866 + abs(gv.y) * 0.5, abs(gv.y));
        float edge = smoothstep(0.46, 0.5, hexD);
        float pulse = 0.5 + 0.5 * sin(d * 8.0 - Time * 1.4);
        v = edge * (0.25 + 0.75 * pulse) * (1.0 - smoothstep(0.1, 0.9, d) * 0.7);
        mixAB = pulse;
    } else if (Style < 2.5) {
        // embers rising from the bottom
        vec2 g = vec2(uv.x * Aspect * 14.0, uv.y * 14.0 - Time * 1.1);
        vec2 cell = floor(g);
        float spark = step(0.9, hash(cell)) * smoothstep(0.35, 0.0, length(fract(g) - 0.5));
        float glow = fbm(vec2(uv.x * Aspect * 3.0, uv.y * 2.0 + Time * 0.2)) * smoothstep(0.2, 1.0, uv.y);
        v = spark * 0.9 + glow * 0.45;
        mixAB = uv.y;
    } else if (Style < 3.5) {
        // slow starfield and a dim nebula
        vec2 g = p * 26.0;
        vec2 cell = floor(g);
        float star = step(0.94, hash(cell)) * smoothstep(0.3, 0.0, length(fract(g) - 0.5));
        float tw = 0.5 + 0.5 * sin(Time * 1.6 + hash(cell + 3.0) * 6.28);
        float neb = fbm(p * 2.2 + vec2(Time * 0.03, 0.0));
        v = star * tw + neb * 0.28;
        mixAB = neb;
    } else if (Style < 4.5) {
        // creeping veins
        float n = fbm(p * 4.0 + Time * 0.05);
        float n2 = fbm(p * 8.0 - n * 1.6 + Time * 0.03);
        float vein = 1.0 - smoothstep(0.0, 0.06, abs(n2 - 0.5));
        float breathe = 0.6 + 0.4 * sin(Time * 1.2 + n * 6.0);
        v = vein * breathe * (0.4 + 0.6 * smoothstep(0.0, 0.6, d));
        mixAB = n;
    } else {
        // arcing lightning
        float x = uv.x * Aspect * 3.0;
        float bolt = 0.0;
        for (int i = 0; i < 3; i++) {
            float fi = float(i);
            float y = 0.5 + (noise(vec2(x * 2.0 + fi * 7.0, floor(Time * 3.0 + fi) * 3.1)) - 0.5) * 0.6;
            float w = abs(uv.y - y);
            float on = step(0.55, hash(vec2(floor(Time * 3.0 + fi), fi)));
            bolt += on * smoothstep(0.012, 0.0, w) + on * smoothstep(0.08, 0.0, w) * 0.2;
        }
        v = bolt;
        mixAB = uv.y;
    }

    vec3 col = mix(ColorA, ColorB, clamp(mixAB, 0.0, 1.0));
    float vignette = 1.0 - smoothstep(0.35, 0.95, d) * 0.5;
    fragColor = vec4(col, clamp(v, 0.0, 1.0) * Strength * vignette);
}
