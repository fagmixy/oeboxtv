uniform mat4 uMvpMatrix;
uniform mat3 uTexMatrix;
attribute vec4 aPosition;
attribute vec2 aTexCoords;
varying vec2 vTexCoords;
void main() {
    gl_Position = uMvpMatrix * aPosition;
    vTexCoords = (uTexMatrix * vec3(aTexCoords, 1)).xy;
}