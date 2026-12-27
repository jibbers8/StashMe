uniform sampler2D uSheet;
uniform float uTime, uBeat, uAlarm;
uniform vec3 uYou;
uniform vec4 uHit[4];

varying vec3 vWorld, vRel;
varying vec2 vUv;
varying vec3 vLit;

void main() {
    vec4 t = texture2D(uSheet, vUv);
    vec3 light = lamp(vLit.xy) * vLit.z, c = t.rgb * light;
    vec3 pix = floor(vWorld * 16.0);

    // Sap runs along the walls in time with the pulse, and gathers where you are.
    vec3 at = pix / 16.0, off = vRel - uYou;
    float run = sin((at.x + at.z) * 0.2209 + at.y * 0.0982 - uTime * 2.1);
    float awake = 0.35 + 0.35 * floor(pow(max(run, 0.0), 5.0) * 3.0 + 0.5) / 3.0 + 0.4 * exp(-dot(off, off) * 0.03) + uAlarm * 0.3;
    c = mix(c, t.rgb * 1.1, clamp((1.0 - t.a) * 2.0 * awake, 0.0, 1.0));

    // Struck, a panel breaks open, pixel by pixel, and grows shut again from the edge.
    for (int i = 0; i < 4; i++) {
        float age = uHit[i].w;
        if (age > 9.0) continue;
        vec3 far = floor((vRel - uHit[i].xyz) * 16.0) / 16.0;
        float d = length(far) + (dice(floor(pix / 2.0)) - 0.5) * 0.35 + (dice(pix) - 0.5) * 0.16;
        float wide = 1.05 * min(age * 9.0, 1.0) * (1.0 - smoothstep(1.5, 9.0, age));
        if (d > wide) continue;
        float tone = dice(pix + 7.0) * 0.5 + dice(floor(pix / vec3(2.0, 5.0, 2.0))) * 0.5;
        vec3 raw = tone < 0.35 ? vec3(0.208, 0.075, 0.086) : tone < 0.6 ? vec3(0.329, 0.110, 0.114) : tone < 0.82 ? vec3(0.478, 0.165, 0.153) : vec3(0.627, 0.235, 0.196);
        c = d > wide - 0.10 ? vec3(0.07, 0.09, 0.08) * light : raw * (light * 0.7 + 0.35);
    }
    gl_FragColor = vec4(haze(c, vRel), 1.0);
}
