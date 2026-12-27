// The skin of a room. It breathes: every point moves along its own normal by an amount decided when the skin was made.
attribute vec3 aPos;
attribute vec4 aNorm;   // w: flex
attribute vec4 aSkinA;  // plate, growth, ground, soft
attribute vec4 aSkinB;  // metal, membrane, vein, wet
attribute vec4 aLit;    // block light, sky light, openness, sun

uniform vec3 uOrigin;   // from the eye to this chunk
uniform vec3 uWorld;    // where this chunk is, wrapped so that every pattern still meets itself
uniform float uBeat;
uniform vec4 uHit[4];   // from the eye to a blow, and how long ago
uniform vec3 uYou;      // from the eye to the player's middle

varying vec3 vWorld, vRel, vNorm;
varying vec4 vSkinA, vSkinB, vLit;
varying float vBreath;

void main() {
    vec3 w = aPos + uWorld, r = aPos + uOrigin;
    vec3 n = normalize(aNorm.xyz * 2.0 - 1.0 - 0.0039);
    float flex = aNorm.w * 2.0;
    vBreath = lung(w) * min(flex, 1.0);
    // And a squeeze that travels along the walls with the pulse.
    float wave = sin(K * (9.0 * w.x + 9.0 * w.z + 4.0 * w.y) - uTime * 2.1);
    float move = swell(w) + pow(max(wave, 0.0), 5.0) * (0.05 + uBeat * 0.05);
    // It leans in a little where you are.
    float near = exp(-dot(r - uYou, r - uYou) * 0.055);
    move += near * 0.07 * (0.6 + 0.4 * sin(uTime * 2.3));
    for (int i = 0; i < 4; i++) {
        float d = length(r - uHit[i].xyz), t = uHit[i].w;
        float cold = exp(-t * 2.2) * step(t, 5.0);
        move -= exp(-d * d * 0.22) * cold * 0.55;
        move += sin(d * 3.2 - t * 13.0) * exp(-d * 0.35) * cold * 0.16;
    }
    r += n * move * flex;
    shade(r + n * 0.05);
    vWorld = w;
    vRel = r;
    vNorm = n;
    vSkinA = aSkinA;
    vSkinB = aSkinB;
    vLit = aLit;
    gl_Position = gl_ModelViewProjectionMatrix * vec4(r, 1.0);
}
