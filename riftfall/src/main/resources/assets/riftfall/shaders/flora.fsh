uniform sampler2D uSheet;
uniform vec4 uHurt;     // a colour laid over everything, and how much of it
uniform float uGlow, uPulse;

varying vec3 vRel, vNorm;
varying float vStream;
varying vec2 vUv;
varying vec4 vTint, vLit;

void main() {
    vec4 t = texture2D(uSheet, vUv);
    if (t.a < 0.3) discard;
    vec3 base = t.rgb * vTint.rgb, n = normalize(vNorm);
    if (dot(n, vRel) > 0.0) n = -n;
    // Sap. It is marked by being exactly this clear, and is next to nothing to look at until the beat gets to it.
    float going = t.a > 0.72 && t.a < 0.77 ? sap(vStream, uPulse) : -1.0;
    if (going >= 0.0) base = mix(vec3(0.34, 0.17, 0.07) * (0.6 + 0.6 * t.g), base, going);
    vec3 c = base * (lamp(vLit.xy) * side(n) * vLit.z + pool(vRel, 1.0 - max(n.y, 0.0)) * 0.8);
    float lit = (1.0 - t.a) * 2.0;
    if (going >= 0.0) lit = 0.12 + going;
    c = mix(c, base * 1.1, clamp(max(vTint.a, lit) * uGlow, 0.0, 1.0));
    c = mix(c, uHurt.rgb, uHurt.a);
    gl_FragColor = vec4(haze(c, vRel), 1.0);
}
