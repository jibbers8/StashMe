uniform sampler2D uSheet;
uniform vec4 uHurt;     // a colour laid over everything, and how much of it
uniform float uGlow;

varying vec3 vRel, vNorm;
varying vec2 vUv;
varying vec4 vTint, vLit;

void main() {
    vec4 t = texture2D(uSheet, vUv);
    if (t.a < 0.3) discard;
    vec3 base = t.rgb * vTint.rgb, n = normalize(vNorm);
    if (dot(n, vRel) > 0.0) n = -n;
    vec3 c = base * lamp(vLit.xy) * side(n) * vLit.z;
    c = mix(c, base * 1.1, clamp(max(vTint.a, (1.0 - t.a) * 2.0) * uGlow, 0.0, 1.0));
    c = mix(c, uHurt.rgb, uHurt.a);
    gl_FragColor = vec4(haze(c, vRel), 1.0);
}
