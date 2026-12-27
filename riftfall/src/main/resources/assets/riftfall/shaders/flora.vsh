// Everything in the city that is a model: plants, machines, and what is both.
attribute vec3 aPos;
attribute vec4 aNorm;   // w: how freely it bends, from nothing at the root
attribute vec2 aUv;
attribute vec4 aTint;   // a: how much it glows
attribute vec4 aLit;
attribute vec4 aWall;   // which way the wall it hangs on moves, and how much

uniform mat4 uPlace;    // from the model to the eye, without turning the view
uniform vec3 uWorld;
uniform vec3 uYou;
uniform vec4 uLitAll;   // light for something that moves, used where a is 1
uniform float uMoves;
uniform vec3 uWall;     // the same, for something that moves as one

varying vec3 vRel, vNorm;
varying float vStream;
varying vec2 vUv;
varying vec4 vTint, vLit;

void main() {
    vec4 r = uPlace * vec4(aPos, 1.0);
    vec3 w = aPos + uWorld;
    float bend = aNorm.w;
    if (bend > 0.004) {
        float gust = sin(uTime * 0.7 + (w.x + w.z) * 0.147) * 0.5 + 0.7;
        r.x += (sin(uTime * 1.7 + w.x * 0.9 + w.y * 0.6) * 0.5 + sin(uTime * 3.1 + w.z * 1.7) * 0.18) * bend * gust * 0.35;
        r.z += (cos(uTime * 1.4 + w.z * 0.8 + w.y * 0.5) * 0.5 + sin(uTime * 2.7 + w.x * 1.9) * 0.18) * bend * gust * 0.35;
        // Pushed aside by whoever walks through it.
        vec2 off = r.xz - uYou.xz;
        float far = length(off) + 0.01, high = clamp(1.0 - abs(r.y - uYou.y) * 0.45, 0.0, 1.0);
        float push = max(1.0 - far / 1.6, 0.0) * high * bend;
        r.xz += off / far * push * 0.9;
        r.y -= push * 0.35;
    }
    r.xz += (aWall.xy * 2.0 - 1.0) * aWall.z * (swell(w) + lump(r.xyz)) + uWall.xy * uWall.z * (swell(uWorld) + lump(uPlace[3].xyz));
    vRel = r.xyz;
    vStream = stream(r.xyz);
    vNorm = mat3(uPlace) * (aNorm.xyz * 2.0 - 1.0);
    vUv = aUv;
    vTint = aTint;
    vLit = mix(aLit, vec4(uLitAll.xy, aLit.z, uLitAll.w), uMoves);
    gl_Position = gl_ModelViewProjectionMatrix * vec4(r.xyz, 1.0);
}
