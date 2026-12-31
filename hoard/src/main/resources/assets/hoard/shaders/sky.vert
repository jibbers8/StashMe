uniform mat4 uBack; // from the eye's own space to the world's
uniform vec2 uWide;
varying vec3 vDir;
void main() {
    vDir = mat3(uBack) * vec3(gl_Vertex.xy * uWide, -1.0);
    gl_Position = vec4(gl_Vertex.xy, 1.0, 1.0);
}
