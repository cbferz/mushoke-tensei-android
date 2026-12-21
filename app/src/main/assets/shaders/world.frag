#version 300 es
precision highp float;
precision highp sampler2DShadow;
precision highp sampler2DArray;
#include_noise
in vec3 pos,norm,rgb;
in vec4 shadow;
in vec2 tex;
flat in int kind;
uniform sampler2D atlas,dome;
uniform sampler2DArray terrain,timber,survey;
uniform float mapped;
uniform sampler2DShadow depthMap;
uniform vec3 sun,air,eye,actor,spell,radiance;
uniform float realm,season,day,time,cloud,mist,shadows,flash,rain;
out vec4 color;
float light(){
    vec3 p=shadow.xyz*.5+.5;
    float edge=max(abs(p.x-.5),abs(p.y-.5));
    if(shadows<.5||edge>.496)return 1.;
    p.z-=.00065;
    vec2 d=vec2(.00067,0.);
    float lit=(texture(depthMap,p+d.xyy)+texture(depthMap,p-d.xyy)
        +texture(depthMap,p+d.yxy)+texture(depthMap,p-d.yxy))*.25;
    return mix(lit,1.,smoothstep(.39,.496,edge));
}
vec3 sky(vec3 d){
    float angle=atan(d.x*sun.z-d.z*sun.x,d.x*sun.x+d.z*sun.z);
    vec3 sampleSky=texture(dome,vec2(.595+angle*.159155,.5-asin(clamp(d.y,-.999,.999))*.31831)).rgb;
    return mix(air*.58,sampleSky,day*(1.-cloud*.7));
}
void main(){
    vec3 n=normalize(norm+vec3(0.,.00001,0.)),v=eye-pos;
    float dist=length(v);
    v/=max(dist,.001);
    if(dot(n,v)<0.)n=-n;
    vec3 base=rgb;
    float gloss=.045,exponent=30.,glow=0.;
    float lit=light(),ambient=1.;
    // World space projection with a tangent frame for each dominant axis.
    bool top=abs(n.y)>max(abs(n.x),abs(n.z));
    bool side=abs(n.x)>abs(n.z);
    vec3 t=top||!side?vec3(1,0,0):vec3(0,0,1);
    vec3 b=top?vec3(0,0,1):vec3(0,-1,0);
    vec2 st=vec2(dot(t,pos),dot(b,pos));
    if(kind==19){
        vec2 p=pos.xz;
        vec4 field=vec4(.5,.5,.75,.0);
        if(mapped>.5)field=texture(survey,vec3(p/112.+.5,0.));
        vec3 stone=texture(terrain,vec3(p*.32,2.)).rgb;
        vec3 rock=texture(terrain,vec3(p*.19,4.)).rgb;
        vec3 moss=texture(terrain,vec3(p*.39,0.)).rgb;
        vec3 land=moss*vec3(.69,1.22,.85);
        vec3 trail=stone*vec3(.85,.96,.78);
        gloss=.089;
        if(realm==20.){
            land=vec3(.78,.89,1.)*(.92+rock*.34);
            trail=mix(stone,vec3(.48,.72,1.),.61);
            gloss=.36;
        }else if(realm==21.){
            land=vec3(1.,.66,.35)*(.87+rock*.47);
            trail=stone*vec3(1.48,1.07,.77);
        }else if(realm==22.){
            land=rock*vec3(.6,.52,.62);
            trail=stone*vec3(.73,.58,.61);
            float lava=(1.-smoothstep(.19,.35,field.b))*(1.-field.a);
            land+=lava*vec3(2.,.39,.08)*(.91+.14*sin(time*2.+p.x));
            glow=lava;
        }
        base=mix(land,trail,field.a)*(.33+.99*field.b);
        n=normalize(n+vec3(field.r-.5,0.,field.g-.5)*1.69);
        ambient=.54+.46*smoothstep(0.,.75,distance(pos,actor));
        gloss+=rain*.31;
    }else if(kind==1){
        vec2 p=pos.xz;
        float patchiness=noise(p*.29)+noise(p*2.7)*.4;
        float road=abs(p.x-1.6*sin(p.y*.16)*smoothstep(5.,15.,abs(p.y)));
        float bank=abs(p.y-1.-sin(p.x*.13)*2.*smoothstep(0.,12.,abs(p.x)));
        if(realm==0.){
            if(p.y< -8.&&p.y> -28.)road=min(road,abs(p.y+18.+.09*p.x));
            if(p.y>7.&&p.y<32.)road=min(road,abs(p.y-13.-.18*p.x));
            road=min(road,length(p+vec2(0,17))*.37);
            road=min(road,bank-1.87);
        }
        float mixGrass=smoothstep(1.37,2.29,road+patchiness-.69);
        vec2 g=p*.27,walk=p*.32+noise(p*.39)*.033;
        vec3 grass=texture(terrain,vec3(g,0)).rgb*mix(vec3(.39,.60,.27),vec3(.89,1.13,.53),patchiness*.68);
        vec3 path=texture(terrain,vec3(walk,2)).rgb*vec3(.98,.89,.76);
        if(realm==0.&&bank<3.6)path*=vec3(.59,.62,.56);
        base=mix(path,grass,mixGrass);
        if(realm==11.)base=mix(path*.84,grass*vec3(.68,1.18,1.06),mixGrass);
        if(realm==12.)base=mix(path*vec3(1.21,.89,.73),texture(terrain,vec3(g,0)).rgb*vec3(1.44,.95,.53),mixGrass);
        if(realm==13.)base=mix(path*vec3(.51,.43,.48),texture(terrain,vec3(g,4)).rgb*vec3(.42,.34,.41),mixGrass);
        if(realm==16.)base*=vec3(1.,.79,.61);
        if(realm==4.&&pos.y<-.01)base=mix(base,vec3(.31,.19,.12),smoothstep(.01,.5,-pos.y));
        if(shadows>.5){
            vec3 normalMap=mix(texture(terrain,vec3(walk,3)).xyz,texture(terrain,vec3(g,1)).xyz,mixGrass);
            n=normalize(n+(normalMap.x-.5)*t*1.12-(normalMap.y-.5)*b*1.12);
        }
        gloss=.055+.52*rain;
        ambient=.53+.47*smoothstep(0.,.67,distance(pos,actor));
    }else if(kind==5||kind==6||kind==9||kind==11||kind==12||kind==14||kind==15){
        bool wood=kind==5||kind==9||kind==11;
        float layer=kind==5?0.:kind==9?2.:kind==11?4.:kind==12||kind==15?4.:kind==14?8.:6.;
        float k=kind==12?.16:kind==11?.63:kind==5?.44:kind==9?.32:.34;
        if(kind==9)st=abs(n.x)>abs(n.z)?vec2(pos.z,-pos.y*1.4):vec2(pos.x,-pos.y*1.4);
        vec2 q=st*k;
        vec3 m=wood?texture(timber,vec3(q,layer)).rgb:texture(terrain,vec3(q,layer)).rgb;
        if(kind==15)base=rgb*(.84+.54*m);
        else if(kind==12){
            base=rgb*(.48+1.29*m);
            if(realm==0.){
                float snow=smoothstep(21.,29.,pos.y+noise(pos.xz*.19)*11.+abs(n.y)*7.);
                base=mix(base,vec3(.86,.91,.97)*(.84+m*.53),snow);
            }
        }else if(kind==11)base=m*vec3(.92,.85,.82);
        else if(kind==9)base=m*(.28+rgb*1.37);
        else if(kind==5)base=m*(.51+rgb*1.27);
        else base=m*(.38+rgb*1.03);
        if(shadows>.5){
            vec3 a=wood?texture(timber,vec3(q,layer+1.)).xyz:texture(terrain,vec3(q,layer+1.)).xyz;
            n=normalize(n+(t*(a.x-.5)-b*(a.y-.5))*(kind==15?.39:1.41));
        }
        ambient=.74+.26*smoothstep(.0,1.02,abs(pos.y));
        gloss=kind==11?.03:.081+.36*rain;
    }else if(kind==2){
        vec2 leaf=(pos.xz+pos.y*vec2(.55,.82))*3.9;
        float clumps=noise(leaf*.51)*.65+noise(leaf*2.12)*.35;
        base*=vec3(.83,.82,.64)*(.63+.27*smoothstep(.25,.51,clumps)+.31*smoothstep(.54,.62,clumps));
        ambient=.88+.16*n.y;
        if(shadows>.5&&dist<30.&&pos.y>1.){
            float veins=texture(timber,vec3(leaf*.17,4)).g;
            base*=.43+veins*1.6;
            if(veins+clumps*.24<.29)discard;
        }
    }else if(kind==7){
        base*=vec3(.81,.8,.82);
    }else if(kind==10){
        base=texture(atlas,tex).rgb;
        gloss=.084;
    }else if(kind==13){
        float edge=pow(1.-clamp(dot(n,v),0.,1.),3.);
        base=base*(.53+.66*sky(reflect(-v,n)))+vec3(.46,.51,.55)*edge;
        gloss=2.;exponent=72.;
    }else if(kind==3){
        vec2 w=pos.xz;
        vec2 tilt=vec2(noise(w*vec2(1.,5.)+time*.37),noise(w*vec2(.7,9.)-time*.41))-.5;
        n=normalize(vec3(tilt.x*.25,1.,tilt.y*.36));
        vec3 reflectDir=reflect(-v,n);
        float fresnel=.14+.74*pow(1.-abs(dot(n,v)),4.);
        vec3 lake=mix(vec3(.045,.23,.22),vec3(.16,.44,.43),.48+tilt.x);
        base=mix(lake,sky(reflectDir),fresnel);
        base+=smoothstep(.35,.5,tilt.y)*.13;
        gloss=1.8;exponent=130.;
    }
    if((realm==0.||realm==4.)&&(kind==1||kind==2||kind==7)){
        if(season==2.)base*=vec3(1.47,.73,.47);
        if(season==3.)base=mix(base,vec3(.78,.89,.98),.82*smoothstep(.0,.63,n.y));
    }
    if(rain>.5&&shadows>.5&&top&&(kind==1||kind==14||kind==3)){
        vec2 p=pos.xz*2.7;
        vec2 q=fract(p)-.5;
        float phase=fract(time*1.35+hash(floor(p)));
        float wave=sin(64.*(length(q)-phase*.42))*exp(-abs(length(q)-phase*.42)*19.)*(1.-phase);
        n=normalize(n+vec3(q.x,0.,q.y)*wave*.53);
        base=mix(base,sky(reflect(-v,n)),.085*(1.+wave));
        gloss+=.49;
    }
    float diffuse=max(0.,dot(n,sun));
    if(kind==7)diffuse=.76;
    float direct=lit*(1.-.75*cloud);
    vec3 warm=mix(vec3(.32,.44,.68),vec3(1.,.82,.58),day);
    vec3 fill=mix(vec3(.19,.27,.54),vec3(.53,.61,.72),day)*(.87+.16*n.y);
    vec3 shade=fill*ambient+warm*(.73*sqrt(diffuse))*direct;
    float spec=pow(max(0.,dot(n,normalize(sun+v))),exponent)*gloss*direct;
    vec3 c=base*shade+warm*spec;
    if(kind==17){
        float wrap=clamp(dot(n,sun)*.5+.5,0.,1.);
        c+=base*vec3(.21,.156,.118)*(.66+.34*day)*(.68+.32*wrap);
        c+=vec3(.09,.042,.026)*pow(max(0.,1.-dot(n,v)),2.)*day;
    }
    if(kind==18){
        float nap=pow(max(0.,1.-dot(n,v)),3.);
        c+=vec3(.13,.135,.17)*nap*(.65+.35*day);
        c*=.93+.07*sin(35.*pos.y+6.*n.y);
    }
    if(kind==10)c=mix(c,base,.29)+vec3(.36,.24,.1)*pow(1.-max(0.,dot(n,v)),3.)*day+vec3(.7,.16,.08)*flash;
    if(kind==2||kind==7)c+=base*.48*pow(max(0.,dot(sun,-v)),3.)*direct;
    if(kind==4||kind==16||kind==8){
        glow=kind==16?.74:kind==4?.44:.23*(1.-day);
        c=base*(1.+glow*.42)+glow*.13;
    }
    if(realm==0.){
        vec2 a=vec2(abs(pos.x),pos.z);
        vec2 lamp=vec2(2.27,clamp(round((a.y+3.52)/10.),0.,1.)*10.-3.52);
        float d=min(length(a-lamp),min(length(a-vec2(3.,-11.)),length(a-vec2(3.5,-22.))));
        d=min(d,min(length(pos.xz-vec2(-4.,9.)),length(pos.xz-vec2(12.,-21.))));
        c+=base*vec3(1.2,.65,.27)*(1.-day*.89)*(1.-smoothstep(.0,5.,d))*(1.-smoothstep(2.,4.,pos.y));
    }
    if(realm==9.){
        float radial=abs(length(pos.xz)-19.);
        c+=base*vec3(1.,.32,.08)*exp(-radial*.28)*(.89+.1*sin(time*6.+pos.z));
        c+=vec3(.32,.09,.024)*pow(1.-abs(dot(n,v)),4.)*max(0.,dot(n,sun));
    }
    if(realm==15.){
        float radius=length(pos-(actor+vec3(0.,1.42,0.)));
        c*=.64;
        c+=base*vec3(1.2,.62,.27)*(1.-smoothstep(.0,7.,radius))*(.97+.03*sin(time*8.));
        c+=base*vec3(.21,.39,.66)*max(.0,n.y);
    }
    if(realm==13.)c+=vec3(.38,.057,.006)*exp(-abs(abs(pos.x)-4.)*1.57)*exp(-abs(pos.y)*.71);
    if(realm==11.)c+=base*vec3(.28,.11,.14)*smoothstep(.3,1.,n.y);
    if(realm>=10.&&realm<=13.&&kind==3)c=mix(c,vec3(.32,.68,.86),.19);
    if(realm==19.)c+=vec3(.027,.088,.061)*smoothstep(3.,7.,pos.y);
    if(realm==20.)c+=vec3(.047,.084,.162)*max(0.,n.y);
    if(realm==22.)c+=base*vec3(.54,.092,.03)*exp(-abs(pos.y)*.45);
    float r=distance(spell,pos);
    c+=radiance*(.26+base)*1.12/(1.+r*r*2.2);
    if(realm==2.){
        float wave=noise(pos.xz*.58+pos.y*.31+time*.31);
        c=c*vec3(.61,.96,1.11)+vec3(.11,.29,.27)*smoothstep(.72,.92,wave);
    }
    if(realm==6.)c+=vec3(.45,.28,.14)*base*(1.-smoothstep(.0,7.,length(pos.xz)));
    float fog=1.-exp(-dist*dist*mist*(1.28-.78*smoothstep(.2,19.,pos.y)));
    vec3 haze=air+vec3(.22,.129,.054)*pow(max(0.,dot(-v,sun)),6.)*day;
    c=mix(c,haze,min(.96,fog));
    color=vec4(c,shadows>.5?glow*(1.-fog):1.);
}
