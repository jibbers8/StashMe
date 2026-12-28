// Water: what lies there, what comes down, and what jumps out of it.
attribute vec3 aPos;    // from the middle of the room
attribute vec4 aNorm;   // which way it faces, or how fast a drop sets out
attribute vec2 aUv;
attribute vec4 aTint;   // a: which of the four it is. The rest depends on that
attribute vec4 aLit;
attribute vec4 aWall;

uniform vec3 uOrigin;   // from the eye to the middle of the room

varying vec3 vPos, vRel, vTint;
varying vec2 vUv, vLit;
varying float vKind;

void main() {
    vec3 p = aPos;
    float kind = floor(aTint.a * 255.0 / 40.0);
    if (kind > 2.5) {
        vec3 v = (aNorm.xyz * 2.0 - 1.0) * 5.2;
        float far = aTint.g * 24.0, life = far > 0.5 ? sqrt(far / 7.0) + 0.9 : max(v.y, 0.1) / 6.0, wait = far > 0.5 ? 2.6 : 0.25;
        float t = mod(uTime + aTint.r * 40.0, life + wait);
        // It gathers for a while before it lets go.
        float t2 = far > 0.5 ? max(t - 0.9, 0.0) : t;
        p += far > 0.5 ? vec3(0.0, -7.0 * t2 * t2, 0.0) : vec3(v.x * t, v.y * t - 6.0 * t * t, v.z * t);
        float big = t > life ? 0.0 : far > 0.5 ? 0.031 * min(1.0, t * 1.5) : 0.031;
        vec3 right = vec3(gl_ModelViewMatrix[0][0], gl_ModelViewMatrix[1][0], gl_ModelViewMatrix[2][0]);
        p += right * aUv.x * big + vec3(0.0, aUv.y * big * (1.0 + t2 * 2.0), 0.0);
    }
    vKind = kind;
    vPos = p;
    vRel = p + uOrigin;
    vTint = aTint.rgb;
    vUv = aUv;
    vLit = aLit.xy;
    gl_Position = gl_ModelViewProjectionMatrix * vec4(vRel, 1.0);
}
