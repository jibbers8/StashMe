// Mist in the low ground and the sun coming through it, a quarter of the size of the picture: walks from the eye to whatever is there.
#include light.glsl
#include shade.glsl
uniform sampler2D uDeep, uCountry;
uniform mat4 uBack;
uniform vec2 uWide, uSize; // half the picture's width and height one block away; its size here
uniform vec3 uEye;
uniform vec2 uClip; // near and far
uniform float uTime, uMist;
varying vec2 vAt;

float lump(vec3 p) {
    p.y *= 1.7;
    return sin(p.x * .11 + p.z * .07 + sin(p.z * .13 + uTime * .05) * 1.5) * sin(p.z * .09 - p.x * .05 + p.y * .2 + uTime * .06) * .5 + .5;
}

void main() {
    float z = texture2D(uDeep, vAt).r;
    float ahead = uClip.x * uClip.y / (uClip.y - z * (uClip.y - uClip.x));
    vec3 ray = mat3(uBack) * vec3((vAt * 2.0 - 1.0) * uWide, -1.0);
    float long1 = length(ray), d = min(ahead * long1, 260.0);
    vec3 dir = ray / long1;
    // An even scatter over 4 x 4 pixels, taken out again by the blur that follows.
    vec2 g = mod(floor(gl_FragCoord.xy), 4.0);
    float start = fract((g.x * 4.0 + g.y) * .618034 + g.y * .3247);
    float toSun = max(0.0, dot(dir, uSun)), phase = .16 + 1.5 * pow(toSun, 5.0) + 2.2 * pow(toSun, 32.0);
    vec3 sum = vec3(0.0);
    float left = 1.0, was = 0.0;
    for (int i = 0; i < 18; i++) {
        float k = (float(i) + start) / 18.0, t = d * k * sqrt(k);
        vec3 p = dir * t, w = p + uEye;
        vec4 land = texture2D(uCountry, w.xz / 1024.0);
        float over = w.y - land.g * 255.0;
        // Over the marsh it lies low, and what stands in it has its head out.
        float fen = max(0.0, land.a * 2.0 - 1.0);
        float thick = land.r * mix(.024, .027, fen) * exp(-max(over, 0.0) / mix(3.0 + 7.0 * land.r, 3.4, fen)) * (.35 + 1.3 * lump(w)) + .0005;
        thick *= uMist;
        float step1 = t - was, lost = 1.0 - exp(-thick * step1);
        was = t;
        float s = shade(p, land.b);
        vec3 light = uSunColour * phase * s * .8 + (uSkyColour + uGroundColour) * .55;
        sum += left * lost * light;
        left *= 1.0 - lost;
    }
    gl_FragColor = vec4(sum, left);
}
