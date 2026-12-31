#include light.glsl
attribute vec3 aAt, aFacing;
attribute float aPaint;
uniform mat4 uSee;
uniform float uSunSize;
varying vec3 vAt, vOwn, vFacing;
varying float vPaint;
void main() {
    vec3 right = normalize(cross(uSunSeen, vec3(0, 1, 0))), up = cross(right, uSunSeen);
    vOwn = aAt;
    vPaint = aPaint;
    vFacing = aFacing;
    vAt = uSunSeen * 5000.0 + (right * aAt.x + up * aAt.y - uSunSeen * aAt.z) * uSunSize * 5000.0;
    gl_Position = uSee * vec4(vAt, 1.0);
}
