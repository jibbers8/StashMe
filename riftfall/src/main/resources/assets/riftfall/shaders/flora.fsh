uniform sampler2D uSheet;
uniform vec4 uHurt;     // a colour laid over everything, and how much of it
uniform float uGlow, uTime;

varying vec3 vRel, vNorm, vAt;
varying vec2 vUv;
varying vec4 vTint, vLit;

void main() {
    vec4 t = texture2D(uSheet, vUv);
    if (t.a < 0.3) discard;
    vec3 base = t.rgb * vTint.rgb, n = normalize(vNorm);
    if (dot(n, vRel) > 0.0) n = -n;
    vec3 c = base * lamp(vLit.xy) * side(n) * vLit.z;
    float lit = (1.0 - t.a) * 2.0;
    // Sap, on its way to somewhere. It is marked by being exactly this clear.
    if (t.a > 0.72 && t.a < 0.77) lit *= 0.15 + 1.7 * floor(pow(max(sin((vAt.x + vAt.z) * 0.44 + vAt.y * 0.3 - uTime * 2.1), 0.0), 3.0) * 4.0 + 0.5) / 4.0;
    c = mix(c, base * 1.1, clamp(max(vTint.a, lit) * uGlow, 0.0, 1.0));
    c = mix(c, uHurt.rgb, uHurt.a);
    gl_FragColor = vec4(haze(c, vRel), 1.0);
}
