#include light.glsl
attribute vec3 aAt;
attribute vec2 aKind, aTile, aLayer;
attribute vec4 aLight, aGlow;
uniform mat4 uSee;
uniform vec4 uOrigin; // where the piece begins, and how many blocks to one of its units
uniform vec3 uEye;
uniform float uTime, uDawn;
varying vec3 vAt, vStill; // where it is, and where it would be without the wind
varying vec2 vTile;
varying vec4 vLight; // sun, sky, how open, shine
varying vec3 vGlow, vFacing;
varying vec3 vLayer; // now, in spring, steps of its animation
varying float vKind; // 0 plain, 1 plant, 2 leaf card, 3 leaf
void main() {
    vec3 p = aAt * uOrigin.w + uOrigin.xyz, w = p + uEye;
    vStill = p;
#ifndef DEPTH
    // The wind: slow gusts that cross the country, and a quick shiver on top.
    float gust = .55 + .45 * sin(uTime * .5 + w.x * .045 + w.z * .03), blow = aLight.w * gust;
    p.x += blow * (.075 * sin(uTime * 1.7 + w.x * .7 + w.z * .5 + w.y * .8) + .05);
    float hard = aLight.w > 0.0 ? gusting(vStill.xz) : 0.0;
    p.xz += uGust.zw * aLight.w * hard * (.36 + .1 * sin(uTime * 11.0 + w.x * 1.3 + w.z * 1.7));
    p.z += blow * .06 * sin(uTime * 1.3 + w.z * .8 + w.y * .6 + w.x * .2);
#endif
    vAt = p;
    vTile = aTile / 16.0;
    float steps = floor(aLayer.x / 4096.0);
    vLayer = vec3(aLayer.x - steps * 4096.0, aLayer.y - floor(aLayer.y / 4096.0) * 4096.0, steps);
    float f = aKind.x;
    vFacing = f < .5 ? vec3(0, 1, 0) : f < 1.5 ? vec3(0, -1, 0) : f < 2.5 ? vec3(0, 0, -1) : f < 3.5 ? vec3(0, 0, 1) : f < 4.5 ? vec3(-1, 0, 0) : f < 5.5 ? vec3(1, 0, 0) : vec3(0.0);
    float shine = floor(aKind.y / 4.0);
    vKind = aKind.y - shine * 4.0;
    vLight = vec4(mix(aLight.x, aGlow.w, uDawn), aLight.yz, shine / 15.0);
#ifdef RICH
    vGlow = aGlow.rgb * aGlow.rgb;
#else
    vGlow = aGlow.rgb;
#endif
    gl_Position = uSee * vec4(p, 1.0);
}
