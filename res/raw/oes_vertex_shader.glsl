attribute vec4 position;
attribute vec2 inputTextureCoordinate;
varying vec2 textureCoordinate;
uniform mat4 vertexMatrix;
void main() {
    gl_Position = vertexMatrix * position;
    textureCoordinate = inputTextureCoordinate.xy;
}