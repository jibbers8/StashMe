varying vec3 vWay;
varying vec4 vCol;

void main() {
    vWay = gl_Vertex.xyz;
    vCol = gl_Color;
    gl_Position = gl_ModelViewProjectionMatrix * gl_Vertex;
}
