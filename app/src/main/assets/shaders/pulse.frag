#version 300 es
precision highp float;
uniform highp sampler2DArray masks;
uniform vec3 tint;
uniform float school;
uniform float gain;
in vec2 uv;
out vec4 color;
void main(){
    vec4 energy=texture(masks,vec3(uv,floor(school*.25)));
    float a=energy[int(mod(school,4.))];
    color=vec4((tint*tint*a+vec3(.31)*a*a*a)*gain,0.);
}
