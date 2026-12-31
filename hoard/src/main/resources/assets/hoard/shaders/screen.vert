varying vec2 vAt;
void main() {
    vAt = gl_Vertex.xy * .5 + .5;
    gl_Position = vec4(gl_Vertex.xy, 0.0, 1.0);
}
