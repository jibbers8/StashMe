#include light.glsl
attribute vec4 aAt;
attribute vec4 aLight;
uniform mat4 uSee;
uniform vec3 uOrigin, uCell;
uniform float uDawn;
varying vec3 vAt, vFacing, vOwn;
varying vec4 vLight; // sun, how open, how much cloud there is over it
void main() {
    vec3 p = aAt.xyz * uCell + uOrigin;
    // They thin out to bars across the sun, so that it is never hidden for long.
    vec3 low = vec3(p.x, uOrigin.y, p.z);
    float thin = smoothstep(.975, .86, dot(normalize(low), uSunSeen));
    p.y = uOrigin.y + aAt.y * uCell.y * mix(.12, 1.0, thin);
    vAt = p;
    vOwn = aAt.xyz;
    float f = aAt.w;
    vFacing = f < .5 ? vec3(0, 1, 0) : f < 1.5 ? vec3(0, -1, 0) : f < 2.5 ? vec3(0, 0, -1) : f < 3.5 ? vec3(0, 0, 1) : f < 4.5 ? vec3(-1, 0, 0) : vec3(1, 0, 0);
    vLight = vec4(mix(aLight.x, aLight.y, uDawn), aLight.z, aLight.w, thin);
    gl_Position = uSee * vec4(p, 1.0);
}
