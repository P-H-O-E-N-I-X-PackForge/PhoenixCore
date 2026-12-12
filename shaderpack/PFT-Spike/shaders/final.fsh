#version 330 compatibility

// PFT spike: uniforms from PhoenixCore + a first sky for the Conflux dimensions.
// Corner squares: pulse / health / discipline (see README).

uniform sampler2D colortex0;
uniform sampler2D depthtex0;
uniform float viewWidth;
uniform float viewHeight;
uniform float frameTimeCounter;
uniform vec3 fogColor;
uniform vec3 cameraPosition;
uniform mat4 gbufferProjectionInverse;
uniform mat4 gbufferModelViewInverse;
uniform mat4 gbufferModelView;
uniform mat4 gbufferProjection;

uniform float pft_pulse;
uniform int pft_discipline;
uniform vec3 pft_planet_light;
uniform vec3 pft_planet0_pos;
uniform vec3 pft_planet0_color;
uniform float pft_planet0_radius;
uniform float pft_planet0_glow;
uniform vec3 pft_planet1_pos;
uniform vec3 pft_planet1_color;
uniform float pft_planet1_radius;
uniform float pft_planet1_glow;
uniform vec3 pft_planet2_pos;
uniform vec3 pft_planet2_color;
uniform float pft_planet2_radius;
uniform float pft_planet2_glow;
uniform float pft_health;

in vec2 texCoord;

/* DRAWBUFFERS:0 */

// ---- Void: ported from Conflux void_galaxy.fsh and void_black_hole.fsh (same constants) ----

float vgHash(vec3 p) {
    p = fract(p * vec3(0.1031, 0.1030, 0.0973));
    p += dot(p, p.yxz + 33.33);
    return fract((p.x + p.y) * p.z);
}

float vgNoise(vec3 p) {
    vec3 i = floor(p);
    vec3 f = fract(p);
    f = f * f * (3.0 - 2.0 * f);
    return mix(
        mix(mix(vgHash(i), vgHash(i + vec3(1,0,0)), f.x), mix(vgHash(i + vec3(0,1,0)), vgHash(i + vec3(1,1,0)), f.x), f.y),
        mix(mix(vgHash(i + vec3(0,0,1)), vgHash(i + vec3(1,0,1)), f.x), mix(vgHash(i + vec3(0,1,1)), vgHash(i + vec3(1,1,1)), f.x), f.y),
        f.z);
}

float vgFbm(vec3 p) {
    float v = 0.0, a = 0.5;
    for (int i = 0; i < 3; i++) {
        v += a * vgNoise(p);
        p = p * 2.01 + vec3(7.3, 5.9, 11.1);
        a *= 0.5;
    }
    return v;
}

vec3 voidGalaxy(vec3 rayDir) {
    const vec3 primary = vec3(0.7, 0.15, 0.9);
    const vec3 secondary = vec3(0.15, 0.35, 1.0);
    const vec3 galaxyDir = vec3(0.3, 0.5, 0.8);
    const float density = 0.55;
    const float scale = 1.1;
    float time = frameTimeCounter / 10.0;

    float drift = time * 0.0003;
    float galDot = clamp(dot(normalize(galaxyDir), rayDir), 0.0, 1.0);
    vec3 glow = primary * 1.6 * pow(galDot, 60.0) + secondary * 0.5 * pow(galDot, 6.0);

    vec3 p = (rayDir + drift) * scale;
    vec3 q = vec3(vgFbm(p), vgFbm(p + vec3(5.2, 1.3, 2.7)), vgFbm(p + vec3(1.7, 9.2, 3.6)));
    float d = vgFbm(p + 1.5 * q);
    float clamped = smoothstep(0.35, 0.75, d);
    float bright = pow(clamped, 2.0);
    vec3 cloud = mix(secondary * 0.5, primary * 1.2, clamped) * bright * density;

    float sn = vgFbm(rayDir * 850.0);
    float stars = pow(max(sn - 0.965, 0.0) * 28.57, 6.0);

    vec3 col = glow + cloud + vec3(1.0, 0.95, 0.85) * stars;
    float alpha = clamp(bright * density + stars + pow(galDot, 40.0), 0.0, 1.0);
    return col * alpha + fogColor * (1.0 - alpha);   // the mod blends this over the fog colour the dimension clears to
}

vec3 rayFromUv(vec2 uv) {
    vec4 view = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, 1.0, 1.0);
    return normalize((gbufferModelViewInverse * vec4(view.xyz / view.w, 0.0)).xyz);
}

vec3 voidSky(vec2 uv) {
    vec3 base = voidGalaxy(rayFromUv(uv));

    vec4 clip = gbufferProjection * (gbufferModelView * vec4(normalize(vec3(0.8, 0.1, -0.4)), 0.0));
    if (clip.w <= 0.01) return base;

    const float horizon = 0.045;
    const float lensing = 0.015;
    const float diskBrightness = 1.3;
    float aspect = viewWidth / viewHeight;
    vec2 holePos = clip.xy / clip.w * 0.5 + 0.5;

    vec2 toHole = holePos - uv;
    toHole.x *= aspect;
    float dist = length(toHole);
    if (dist < horizon) return vec3(0.0);

    float deflection = lensing / (dist * dist);
    vec2 deflDir = normalize(toHole);
    deflDir.x /= aspect;
    vec2 lensedUv = clamp(uv + deflDir * deflection, 0.001, 0.999);
    vec3 sky = voidGalaxy(rayFromUv(lensedUv));

    float gravDepth = horizon / max(dist, 0.0001);
    sky.b = min(sky.b * (1.0 + gravDepth * 0.4), 1.0);
    sky.r = min(sky.r * (1.0 + gravDepth * 0.2), 1.0);
    sky.g = sky.g * max(1.0 - gravDepth * 0.3, 0.0);

    float photonR = horizon * 1.5;
    float photonWidth = horizon * 0.18;
    float photon = exp(-pow((dist - photonR) / photonWidth, 2.0) * 12.0);
    sky += photon * vec3(0.85, 0.60, 1.00) * 2.2;

    float diskInner = horizon * 1.15;
    float diskOuter = horizon * 4.0;
    if (dist > diskInner && dist < diskOuter) {
        float t = (dist - diskInner) / (diskOuter - diskInner);
        float angle = atan(toHole.y, toHole.x / aspect);
        float animAngle = angle + frameTimeCounter * 0.4;
        float doppler = 0.5 + 0.5 * cos(animAngle);
        float structure = 0.6 + 0.4 * sin(animAngle * 3.0 + fract(sin(floor(dist * 120.0)) * 43758.5453123) * 6.28);
        float radialFade = pow(1.0 - t, 1.8) * smoothstep(0.0, 0.05, t);
        vec3 diskCol = mix(vec3(0.95, 0.85, 1.00) * 4.0, vec3(0.55, 0.08, 0.85) * 1.2, t);
        sky += diskCol * radialFade * (0.4 + 0.6 * doppler) * structure * diskBrightness;
    }
    return sky;
}

// ---- Sculk: ported from Conflux sculk_abyss.fsh (same constants) ----

float skRidged(vec3 p) {
    return 1.0 - abs(vgNoise(p) * 2.0 - 1.0);
}

vec3 sculkSky(vec3 rayDir) {
    const vec3 veinColor = vec3(0.1, 1.0, 0.75);
    const vec3 glowColor = vec3(0.0, 0.6, 0.55);
    float time = frameTimeCounter;

    float drift = time * 0.01;
    vec3 p = rayDir * 2.2 + vec3(drift, drift * 0.6, 0.0);

    vec3 warp = vec3(vgFbm(p * 0.5), vgFbm(p * 0.5 + vec3(3.1, 1.7, 9.4)), vgFbm(p * 0.5 + vec3(7.2, 4.4, 2.1)));
    vec3 warped = p + (warp - 0.5) * 3.0;
    float ridge = mix(skRidged(warped * 0.9), skRidged(warped * 1.8 + 4.2), 0.4);
    float core = pow(ridge, 10.0);
    float halo = pow(ridge, 3.0) * 0.4;

    float pulse = 0.6 + 0.4 * sin(time * 0.8 + vgHash(floor(p * 4.0)) * 6.283);
    float vein = core * pulse;

    vec3 col = veinColor * vein + glowColor * halo;
    float stars = pow(max(vgNoise(rayDir * 400.0) - 0.975, 0.0) * 40.0, 6.0);
    col += vec3(0.7, 1.0, 0.9) * stars;

    float alpha = clamp(vein + halo * 0.6 + stars, 0.0, 1.0);
    return col * alpha + fogColor * (1.0 - alpha);
}

// ---- Phoenix: ported from Conflux phoenix_sunflare.fsh (same constants) ----

float pxHash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float pxNoise(vec2 x) {
    vec2 i = floor(x);
    vec2 f = fract(x);
    f = f * f * (3.0 - 2.0 * f);
    return mix(mix(pxHash(i), pxHash(i + vec2(1.0, 0.0)), f.x),
               mix(pxHash(i + vec2(0.0, 1.0)), pxHash(i + vec2(1.0, 1.0)), f.x), f.y);
}

float pxFbmRays(vec2 p) {
    const mat2 m2 = mat2(0.80, 0.60, -0.60, 0.80);
    float z = 2.0;
    float rz = -0.05;
    p *= 0.25;
    for (int i = 1; i < 4; i++) {
        rz += abs((pxNoise(p) - 0.5) * 2.0) / z;
        z *= 2.0;
        p = p * 2.0 * m2;
    }
    return rz;
}

vec3 phoenixSky(vec3 rayDir) {
    const float RAY_BRIGHTNESS = 0.9;
    const float GAMMA = 1.0;
    const float RAY_DENSITY = 4.5;
    const float PROJECTION_SCALE = 8.0;
    const vec3 flareColor = vec3(4.0, 1.0, 0.3);
    const float coreRadius = 24.0;
    float time = frameTimeCounter / 10.0;

    vec3 sunDir = normalize(vec3(0.55, 0.28, 0.65));
    float facing = dot(rayDir, sunDir);
    if (facing < 0.5) return fogColor;

    vec3 right = normalize(cross(vec3(0.0, 1.0, 0.0), sunDir));
    vec3 up = cross(sunDir, right);
    vec2 uv = vec2(dot(rayDir, right), dot(rayDir, up)) * PROJECTION_SCALE;

    float t = -time * 0.33;
    float r = length(uv);
    vec2 nuv = normalize(uv + 1e-5);
    float x = dot(nuv, vec2(0.5, 0.0)) + t;
    float y = dot(nuv, vec2(0.0, 0.5)) + t;

    float val = pxFbmRays(vec2(r + y * RAY_DENSITY, r + x * RAY_DENSITY));
    val = smoothstep(GAMMA * 0.02 - 0.1, RAY_BRIGHTNESS + (GAMMA * 0.02 - 0.1) + 0.001, val);
    val = sqrt(val);

    vec3 col = 1.0 - val / flareColor;
    col = mix(col, vec3(1.0), coreRadius - 266.667 * r);

    float edgeFade = smoothstep(0.5, 0.85, facing);
    float alpha = clamp(max(val, coreRadius - 266.667 * r) * edgeFade, 0.0, 1.0);
    return clamp(col, 0.0, 1.0) * alpha + fogColor * (1.0 - alpha);
}

// ---- Sealed A: ported from Conflux sealed_a_industrial.fsh ----

vec3 sealedASky(vec3 rayDir) {
    const vec3 gridColor = vec3(1.0, 0.2, 0.9);
    const vec3 hazeColor = vec3(0.15, 0.5, 0.55);
    float time = frameTimeCounter;

    vec2 ang = vec2(atan(rayDir.z, rayDir.x), asin(clamp(rayDir.y, -1.0, 1.0)));
    vec2 gridUv = ang * vec2(6.0, 8.0) + vec2(time * 0.01, 0.0);
    vec2 gridFrac = abs(fract(gridUv) - 0.5);
    float gridLine = 1.0 - smoothstep(0.0, 0.025, min(gridFrac.x, gridFrac.y));

    float haze = vgFbm(rayDir * 2.0 + vec3(time * 0.01, 0.0, time * 0.005));
    haze = smoothstep(0.35, 0.85, haze) * 0.4;

    vec3 col = hazeColor * haze + gridColor * gridLine;
    float alpha = clamp(gridLine + haze * 0.6, 0.0, 1.0);
    return col * alpha + fogColor * (1.0 - alpha);
}

// ---- Sealed B: ported from Conflux sealed_b_chaos.fsh ----

float sbHash1(float n) {
    return fract(sin(n) * 43758.5453123);
}

float sbDensity(vec3 dir) {
    vec3 q = vec3(vgFbm(dir), vgFbm(dir + vec3(5.2, 1.3, 2.7)), vgFbm(dir + vec3(1.7, 9.2, 3.6)));
    return vgFbm(dir + 1.5 * q);
}

vec3 sealedBSky(vec2 uv) {
    const vec3 primary = vec3(1.0, 0.15, 0.85);
    const vec3 secondary = vec3(0.85, 0.85, 0.1);
    float time = frameTimeCounter;

    float row = floor(uv.y * 40.0);
    float glitchTime = floor(time * 6.0);
    float glitchRoll = sbHash1(row * 13.7 + glitchTime * 91.7);
    float glitchAmount = step(0.93, glitchRoll) * (sbHash1(row + glitchTime) - 0.5) * 0.06;
    uv.x += glitchAmount * 0.5;   // the mod shifts NDC x, which is twice the uv range

    vec3 rayDir = rayFromUv(uv);
    float drift = time * 0.02;
    vec3 p = rayDir * 1.4 + vec3(drift, -drift * 0.7, drift * 0.3);

    vec3 dens = vec3(sbDensity(p + vec3(0.015, 0.0, 0.0)), sbDensity(p), sbDensity(p - vec3(0.015, 0.0, 0.0)));
    vec3 clamped = smoothstep(vec3(0.35), vec3(0.8), dens);

    vec3 col = mix(secondary, primary, clamped.g) * clamped;
    float alpha = clamp(max(max(clamped.r, clamped.g), clamped.b), 0.0, 1.0);
    return col * alpha + fogColor * (1.0 - alpha);
}

// ---- Sky bodies: the planets, moons and stars the mod draws as meshes (PlanetOrbit) ----
// The mod draws them near the camera, so each is a sphere centred at `pos` (relative to the camera).

vec3 drawBody(vec3 sky, vec3 d, vec3 pos, vec3 color, float radius, float glowIntensity) {
    if (radius <= 0.0) return sky;
    float centerDist2 = dot(pos, pos);
    float b = dot(d, pos);
    if (b <= 0.0) return sky;                      // behind the camera
    float closest2 = centerDist2 - b * b;          // squared distance from the ray to the centre
    float r2 = radius * radius;

    bool hitsBody = closest2 < r2;
    float glowR = radius * 1.35;
    bool hitsGlow = closest2 < glowR * glowR;

    vec3 result = sky;
    if (hitsBody) {
        float t = b - sqrt(r2 - closest2);
        vec3 n = normalize(t * d - pos);
        float brightness = 0.15 + 0.85 * max(0.0, dot(n, normalize(pft_planet_light)));
        float band = 0.92 + 0.08 * sin(asin(clamp(n.y, -1.0, 1.0)) * 7.0);
        result = color * brightness * band;
    }
    if (hitsGlow) {
        // the mod blends a translucent shell (alpha 60/255) with both faces drawn, so rays that miss the body
        // cross it twice and rays that hit the body only see the near face
        float a = 60.0 / 255.0;
        float layers = hitsBody ? 1.0 : 2.0;
        float alpha = 1.0 - pow(1.0 - a, layers);
        result = mix(result, min(color * glowIntensity, vec3(1.0)), alpha);
    }
    return result;
}

vec3 drawBodies(vec3 sky, vec3 d) {
    sky = drawBody(sky, d, pft_planet0_pos, pft_planet0_color, pft_planet0_radius, pft_planet0_glow);
    sky = drawBody(sky, d, pft_planet1_pos, pft_planet1_color, pft_planet1_radius, pft_planet1_glow);
    sky = drawBody(sky, d, pft_planet2_pos, pft_planet2_color, pft_planet2_radius, pft_planet2_glow);
    return sky;
}

vec3 sky(vec3 d, vec2 uv) {
    vec3 base;
    if (pft_discipline == 1) base = voidSky(uv);
    else if (pft_discipline == 2) base = phoenixSky(d);
    else if (pft_discipline == 3) base = sculkSky(d);
    else if (pft_discipline == 4) base = sealedASky(d);
    else if (pft_discipline == 5) base = sealedBSky(uv);
    else return vec3(-1.0);             // normal world: leave the pack's own sky alone
    return drawBodies(base, d);         // the bodies are drawn over the sky, as in the mod
}

// ---- Atmospheric haze: distant terrain fades into the sky, and glows toward the brightest body ----

const float HAZE_DENSITY = 0.007;   // haze thickness at HAZE_BASE_Y, per block of distance
const float HAZE_BASE_Y = 62.0;     // the height where the haze is at HAZE_DENSITY
const float HAZE_FALLOFF = 0.03;    // how fast it thins going up (higher = thinner sooner, about 1/33 blocks here)
const float HAZE_MAX = 0.8;         // never fade terrain out completely
const float HAZE_GLOW = 0.6;        // how strongly the haze lights up toward the body

vec3 applyHaze(vec3 color, float depth, vec2 uv) {
    vec4 view = gbufferProjectionInverse * vec4(uv * 2.0 - 1.0, depth * 2.0 - 1.0, 1.0);
    vec3 viewPos = view.xyz / view.w;
    float dist = length(viewPos);
    vec3 rayDir = normalize((gbufferModelViewInverse * vec4(viewPos, 0.0)).xyz);

    // Haze density falls off exponentially with height: density(y) = k0 * exp(-falloff * (y - base)).
    // The thickness along the ray is the integral of that from the camera to the pixel, which has a closed form.
    float densityAtCamera = HAZE_DENSITY * exp(-HAZE_FALLOFF * clamp(cameraPosition.y - HAZE_BASE_Y, -60.0, 200.0));
    float t = max(HAZE_FALLOFF * rayDir.y * dist, -20.0);
    float thickness = abs(t) < 0.001 ? dist : dist * (1.0 - exp(-t)) / t;
    float amount = (1.0 - exp(-densityAtCamera * thickness)) * HAZE_MAX;

    vec3 hazeColor = fogColor;
    if (pft_planet0_radius > 0.0) {
        float facing = pow(max(dot(rayDir, normalize(pft_planet0_pos)), 0.0), 6.0);
        hazeColor += pft_planet0_color * facing * HAZE_GLOW;
    }
    return mix(color, hazeColor, amount);
}

void main() {
    vec3 color = texture(colortex0, texCoord).rgb;

    float depth = texture(depthtex0, texCoord).r;
    if (depth < 1.0 && pft_discipline > 0) color = applyHaze(color, depth, texCoord);
    if (depth >= 1.0 && pft_discipline > 0) {
        vec4 ndc = vec4(texCoord * 2.0 - 1.0, 1.0, 1.0);
        vec4 view = gbufferProjectionInverse * ndc;
        vec3 dir = normalize((gbufferModelViewInverse * vec4(view.xyz / view.w, 0.0)).xyz);
        vec3 s = sky(dir, texCoord);
        if (s.x >= 0.0) color = s;
    }

    vec2 px = texCoord * vec2(viewWidth, viewHeight);
    float fromTop = viewHeight - px.y;
    if (fromTop < 24.0 && px.x < 72.0) {
        if (px.x < 24.0) color = vec3(pft_pulse);
        else if (px.x < 48.0) color = vec3(1.0 - pft_health, pft_health, 0.0);
        else color = vec3(float(pft_discipline) / 5.0);
    }

    gl_FragData[0] = vec4(color, 1.0);
}
