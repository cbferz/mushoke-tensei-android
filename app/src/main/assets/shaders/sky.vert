#version 300 es
precision highp float;
out vec2 uv;
void main(){
    uv=vec2(gl_VertexID==1?3.:-1.,gl_VertexID==2?3.:-1.);
    gl_Position=vec4(uv,1.,1.);
}
