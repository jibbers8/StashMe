#include light.glsl
attribute vec3 aAt;
attribute vec4 aFlow; // east and south in blocks a second (or which way it falls), 1 if it falls, how deep it is or how high
uniform mat4 uSee;
uniform vec3 uOrigin;
varying vec3 vAt;
varying vec4 vFlow, vSeen;
void main() {
    vAt = aAt + uOrigin;
    vFlow = aFlow;
    vSeen = gl_Position = uSee * vec4(vAt, 1.0);
#ifdef MIRROR
    // Only what falls is seen in a mirror.
    if (aFlow.z < .5) gl_Position = vec4(2.0, 2.0, 2.0, 1.0);
#endif
}
