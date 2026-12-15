varying vec2 interp_tc;
attribute vec4 in_pos;
attribute vec2 in_tc;
uniform mat4 vertexMatrix;
void main() {
    gl_Position = vertexMatrix * in_pos;
    interp_tc = in_tc;
}