#version 300 es
precision highp float;
#include_noise
in vec2 uv;
uniform vec3 sun,air;
uniform float time,day,cloud;
uniform mat3 orientation;
out vec4 color;
void main(){
    vec3 d=normalize(orientation*vec3(uv,-1.));
    float high=smoothstep(-.05,.72,d.y);
    vec3 zenith=mix(vec3(.029,.044,.155),vec3(.09,.49,.89),day);
    vec3 c=mix(air,zenith,high);
    float s=max(0.,dot(d,sun));
    c+=vec3(.98,.73,.39)*(pow(s,28.)*.33+pow(s,600.)*.78+step(.9991,s));
    vec2 p=d.xz/max(.04,d.y+.02)*1.9+time*vec2(.014,.007);
    float n=noise(p)*.59+noise(p*2.7)*.28+noise(p*6.5)*.11+noise(p*16.)*.04;
    float coverage=smoothstep(.53-cloud*.3,.67-cloud*.2,n)*smoothstep(.0,.21,d.y);
    float stars=step(.996,hash(floor(d.xy*258.)))*high;
    c+=stars*(1.-day);
    vec3 clouds=mix(vec3(.16,.19,.32),mix(vec3(.73,.84,.96),vec3(1.,.992,.92),smoothstep(.51,.68,n)),day);
    c=mix(c,clouds*(1.-cloud*.2),coverage*.97);
    color=vec4(c,1.);
}
