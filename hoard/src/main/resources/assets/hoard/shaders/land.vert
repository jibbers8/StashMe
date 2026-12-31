attribute vec3 aAt;
attribute vec2 aTile;
attribute vec2 aLayer;
attribute vec4 aLight;
attribute vec4 aGlow;
uniform mat4 uSee;
uniform vec3 uOrigin, uEye;
uniform float uTime;
varying vec3 vAt;
varying vec2 vTile, vLayer;
varying vec4 vLight;
varying vec3 vGlow, vFacing;
void main() {
    vec3 p = aAt + uOrigin;
    vec3 w = p + uEye;
    p.x += aLight.w * .06 * sin(uTime * 1.7 + w.x * .7 + w.z * .5 + w.y);
    p.z += aLight.w * .05 * sin(uTime * 1.3 + w.z * .8 + w.y * .6);
    vAt = p;
    vTile = aTile / 16.0;
    vLayer = aLayer;
    vLight = aLight;
    vGlow = aGlow.rgb;
    float f = aGlow.a * 255.0;
    vFacing = f < .5 ? vec3(0, 1, 0) : f < 1.5 ? vec3(0, -1, 0) : f < 2.5 ? vec3(0, 0, -1) : f < 3.5 ? vec3(0, 0, 1) : f < 4.5 ? vec3(-1, 0, 0) : vec3(1, 0, 0);
    gl_Position = uSee * vec4(p, 1.0);
}
