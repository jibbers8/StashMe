attribute vec3 aAt;
attribute vec2 aPicture;
attribute vec3 aFacing;
attribute float aBone;
uniform mat4 uSee;
uniform vec4 uBones[120]; // three to a bone, for as many of them as Parts.java puts into one piece
varying vec2 vPicture;
varying vec3 vFacing, vAt, vOwn;
void main() {
    int i = int(aBone + .5) * 3;
    vec4 p = vec4(aAt, 1.0);
    vAt = vec3(dot(uBones[i], p), dot(uBones[i + 1], p), dot(uBones[i + 2], p));
    vFacing = vec3(dot(uBones[i].xyz, aFacing), dot(uBones[i + 1].xyz, aFacing), dot(uBones[i + 2].xyz, aFacing));
    vPicture = aPicture;
    vOwn = aAt;
    gl_Position = uSee * vec4(vAt, 1.0);
}
