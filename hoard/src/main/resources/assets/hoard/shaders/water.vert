#include light.glsl
attribute vec3 aAt;
attribute vec4 aFlow;
uniform mat4 uSee;
uniform vec3 uOrigin;
varying vec3 vAt;
varying vec4 vFlow;
void main() {
    vAt = aAt + uOrigin;
    vFlow = aFlow;
    gl_Position = uSee * vec4(vAt, 1.0);
}
