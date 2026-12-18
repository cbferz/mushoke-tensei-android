#version 300 es
precision highp float;
precision highp sampler2DShadow;
#include_noise
in vec3 pos,norm,rgb;
in vec4 shadow;
in vec2 tex;
flat in int kind;
uniform sampler2D atlas;
uniform sampler2DShadow depthMap;
uniform vec3 sun,air,eye,actor,spell,radiance;
uniform float realm,season,day,time,cloud,mist,shadows,flash;
out vec4 color;
float light(){
    vec3 p=shadow.xyz*.5+.5;
    float edge=max(abs(p.x-.5),abs(p.y-.5));
    if(shadows<.5||edge>.496)return 1.;
    p.z-=.00135;
    vec2 d=vec2(.00062,0.);
    float lit=(texture(depthMap,p+d.xyy)+texture(depthMap,p-d.xyy)
        +texture(depthMap,p+d.yxy)+texture(depthMap,p-d.yxy))*.25;
    return mix(lit,1.,smoothstep(.39,.496,edge));
}
vec3 meadow(vec2 p){
    float t=noise(p*.46)*.58+noise(p*2.)*.26+noise(p*8.)*.16;
    float road=abs(p.x-1.6*sin(p.y*.16)*smoothstep(5.,15.,abs(p.y)));
    if(p.y< -8.&&p.y> -28.)road=min(road,abs(p.y+18.+.09*p.x));
    if(p.y>7.&&p.y<32.)road=min(road,abs(p.y-13.-.18*p.x));
    road=min(road,length(p+vec2(0,17))*.37);
    float bank=abs(p.y-1.-sin(p.x*.13)*2.*smoothstep(0.,12.,abs(p.x)));
    float a=smoothstep(1.34,2.38,road+t*.93-.48)*smoothstep(3.43,4.52,bank+t*.72);
    vec3 grass=mix(vec3(.19,.42,.18),vec3(.75,.82,.26),t);
    vec3 dirt=mix(vec3(.57,.34,.19),vec3(1.,.87,.58),t);
    vec2 tile=p*vec2(1.8,2.7)+.09*noise(p*6.);
    tile.x+=floor(tile.y)*.5;
    vec2 f=abs(fract(tile)-.5);
    float stones=(1.-smoothstep(.39,.5,max(f.x,f.y)+f.x*f.y*.26))*(.2+.22*hash(floor(tile)));
    dirt=mix(dirt,vec3(.96,.82,.64),stones);
    return mix(dirt,grass,a);
}
void main(){
    vec3 n=normalize(norm+vec3(0.,.00001,0.)),v=eye-pos;
    float dist=length(v);
    v/=max(dist,.001);
    if(dot(n,v)<0.)n=-n;
    vec3 albedo=rgb;
    if(kind==1)albedo=meadow(pos.xz);
    if(kind==2){
        vec2 leaf=(pos.xz+pos.y*vec2(.55,.82))*5.;
        float clumps=noise(leaf*.51)*.65+noise(leaf*2.12)*.35;
        albedo*=.76+.24*smoothstep(.22,.51,clumps)+.21*smoothstep(.54,.62,clumps);
    }
    if(kind==5)albedo*=.8+.33*noise(vec2((pos.x+pos.z)*25.,pos.y*3.));
    if(kind==6){
        vec2 p=vec2(pos.x+pos.z,pos.y)*vec2(1.35,2.9);
        p.x+=floor(p.y)*.5;
        albedo*=.86+.17*hash(floor(p))-.13*step(.929,max(fract(p.x),fract(p.y)));
    }
    if(kind==9)albedo*=.88+.15*noise(floor(pos.xz*2.5))-.13*step(.92,fract((pos.z+pos.x)*2.5));
    if(kind==10)albedo=texture(atlas,tex).rgb;
    float lit=light();
    float diffuse=max(0.,dot(n,sun));
    float k=(.22*diffuse+.78*smoothstep(-.06,.42,diffuse))*lit;
    if(kind==7)k=.75*lit;
    vec3 tint=mix(vec3(.25,.33,.60),vec3(.68,.76,.92),day);
    tint+=mix(vec3(.13,.14,.21),vec3(.47,.35,.17),day)*k*(1.-.52*cloud);
    vec3 c=albedo*tint*(.94+.08*n.y);
    if(kind==10)c=mix(c,albedo,day*.38+.15)+vec3(.7,.16,.08)*flash;
    if(kind==3){
        float waves=noise(pos.xz*vec2(1.,6.)+vec2(time*.67,time*.24));
        vec3 water=mix(vec3(.05,.46,.56),vec3(.34,.87,.82),waves);
        c=mix(water,air,.64*pow(1.-abs(v.y),3.))*tint;
        c+=smoothstep(.81,.88,waves)*.42+smoothstep(-.06,-.01,pos.y)*.09;
    }
    if(kind==4)c=albedo*1.16+.065;
    if(kind==8)c=albedo*mix(1.08,.94,day);
    if(day<.96){
        vec2 p=vec2(abs(pos.x),pos.z);
        vec2 lamp=vec2(2.27,clamp(round((p.y+3.52)/10.),0.,1.)*10.-3.52);
        float d=min(length(p-lamp),min(length(p-vec2(3.,-11.)),length(p-vec2(3.5,-22.))));
        d=min(d,min(length(pos.xz-vec2(-4.,9.)),length(pos.xz-vec2(12.,-21.))));
        c+=albedo*vec3(.8,.42,.13)*(1.-day)*(1.-smoothstep(.0,4.7,d))*(1.-smoothstep(2.,4.,pos.y));
    }
    c+=radiance*.72*(1.-smoothstep(.0,2.25,distance(spell,pos)));
    if(kind==1||kind==5)c*=.65+.35*smoothstep(.0,.57,length(pos.xz-actor.xz));
    if(realm==2.){
        float wave=noise(pos.xz*.58+pos.y*.31+time*.31);
        c=c*vec3(.61,.96,1.11)+vec3(.11,.29,.27)*smoothstep(.72,.92,wave);
    }
    if(realm==6.)c+=vec3(.45,.28,.14)*albedo*(1.-smoothstep(.0,7.,length(pos.xz)));
    if((realm==0.||realm==4.)&&(kind==1||kind==2||kind==7)){
        if(season==2.)c*=vec3(1.46,.79,.58);
        if(season==3.)c=mix(c,vec3(.78,.89,.98)*tint,.8*smoothstep(.03,.65,n.y));
    }
    float fog=1.-exp(-dist*dist*mist);
    c=mix(c,air,min(.96,fog));
    color=vec4(c,1.);
}
