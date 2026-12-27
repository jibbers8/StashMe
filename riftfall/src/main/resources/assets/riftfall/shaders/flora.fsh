uniform sampler2D uSheet;
uniform vec4 uHurt;     // a colour laid over everything, and how much of it
uniform float uGlow;

varying vec3 vRel, vNorm;
varying vec2 vUv;
varying vec4 vTint, vLit;

void main() {
    vec4 t = texture2D(uSheet, vUv);
    if (t.a < 0.5) discard;
    vec3 base = open(t.rgb * vTint.rgb * 1.08);
    vec3 eye = normalize(-vRel), n = normalize(vNorm);
    if (dot(n, eye) < 0.0) n = -n;
    vec3 lit = base * daylight(n, vLit);
    lit += base * (0.35 + base) * uSun * vLit.w * (max(dot(-n, uSunDir), 0.0) * 0.55 + 0.05);
    float shine = pow(max(dot(n, normalize(uSunDir + eye)), 0.0), 26.0);
    lit += uSun * shine * vLit.w * 0.10;
    lit += uSky * pow(1.0 - max(dot(n, eye), 0.0), 3.0) * vLit.y * vLit.z * 0.12;
    lit = mix(lit, base * 3.2, vTint.a * uGlow);
    lit = mix(lit, uHurt.rgb, uHurt.a);
    gl_FragColor = vec4(film(haze(lit, vRel)), 1.0);
}
