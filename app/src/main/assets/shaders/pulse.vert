#version 300 es
uniform mat4 vp;
uniform vec3 center;
uniform vec3 sizeFrame;
out vec2 uv;
const vec2 corners[6]=vec2[](vec2(0,0),vec2(1,0),vec2(1,1),vec2(0,0),vec2(1,1),vec2(0,1));
void main(){
    vec2 p=corners[gl_VertexID];
    vec4 projected=vp*vec4(center,1.);
    projected.xy+=(p*2.-1.)*sizeFrame.xy*1.76;
    float frame=floor(sizeFrame.z*63.);
    uv=(p+vec2(mod(frame,8.),floor(frame/8.)))*.125;
    gl_Position=projected;
}
