#version 300 es
precision highp float;
layout(location=0) in vec3 position;
layout(location=1) in vec3 normal;
layout(location=2) in vec4 paint;
#ifdef HERO
layout(location=3) in vec4 joints;
layout(location=4) in vec4 weights;
uniform mat4 bones[15],model;
#endif
uniform mat4 vp,lightVP;
uniform float time;
out vec3 pos,norm,rgb;
out vec4 shadow;
out vec2 tex;
flat out int kind;
void main(){
#ifdef HERO
    mat4 skin=model*(weights.x*bones[int(joints.x)]+weights.y*bones[int(joints.y)]
        +weights.z*bones[int(joints.z)]+weights.w*bones[int(joints.w)]);
    pos=(skin*vec4(position,1.)).xyz;
    norm=normalize(mat3(skin)*normal);
    tex=paint.xy;
    rgb=vec3(1.);
    kind=10;
#else
    pos=position;
    norm=normal;
    rgb=paint.rgb;
    tex=vec2(0.);
    kind=int(paint.w*255.+.5);
    if(kind==2||kind==7){
        float gust=sin(time*2.17+pos.z*.77+pos.y*3.+pos.x*.61);
        pos.x+=(kind==7?.056:.089)*gust;
        pos.z+=.034*sin(pos.x*3.+time*2.3);
    }
#endif
    shadow=lightVP*vec4(pos,1.);
    gl_Position=vp*vec4(pos,1.);
}
