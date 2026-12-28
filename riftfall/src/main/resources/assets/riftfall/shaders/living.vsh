// The faces of a room. They breathe: every corner moves its own way by an amount decided when the skin was made.
attribute vec3 aPos;
attribute vec4 aNorm;   // which way this corner goes, and w: how freely
attribute vec4 aSkinA;  // where on the sheet, shade of this side, kind
attribute vec4 aSkinB;  // which way the face looks
attribute vec4 aLit;    // block light, sky light, how open the corner is

uniform vec3 uOrigin;   // from the eye to this chunk
uniform vec3 uWorld;    // where this chunk is, wrapped so that every pattern still meets itself
uniform float uBeat;
uniform vec4 uHit[4];   // from the eye to a blow, and how long ago
uniform vec3 uYou;      // from the eye to the player's middle

varying vec3 vWorld, vRel;
varying vec2 vUv;
varying vec3 vLit;
varying float vStream, vBelow;

void main() {
    vec3 w = aPos + uWorld, r = aPos + uOrigin;
    vec3 n = aNorm.xyz * 2.0 - 1.0 - 0.0039;
    float flex = aNorm.w * 2.0;
    // A squeeze travels along the walls with the pulse.
    float wave = sin(K * (9.0 * w.x + 9.0 * w.z + 4.0 * w.y) - uTime * 2.1);
    float move = swell(w) + lump(r) + pow(max(wave, 0.0), 4.0) * (0.03 + uBeat * 0.04);
    // It leans in a little where you are.
    move += exp(-dot(r - uYou, r - uYou) * 0.055) * 0.04 * (0.6 + 0.4 * sin(uTime * 2.3));
    for (int i = 0; i < 4; i++) {
        float d = length(r - uHit[i].xyz), t = uHit[i].w;
        float cold = exp(-t * 2.2) * step(t, 5.0);
        move -= exp(-d * d * 0.22) * cold * 0.40;
        move += sin(d * 3.2 - t * 13.0) * exp(-d * 0.35) * cold * 0.10;
    }
    vWorld = w - (aSkinB.xyz * 2.0 - 1.0) * 0.02;
    r += n * move * flex;
    vRel = r;
    vStream = stream(r);
    vBelow = 1.0 - max(aSkinB.y * 2.0 - 1.0, 0.0);
    vUv = aSkinA.xy * 255.0 / 128.0;
    vLit = vec3(aLit.xy, aSkinA.z * aLit.z);
    gl_Position = gl_ModelViewProjectionMatrix * vec4(r, 1.0);
}
