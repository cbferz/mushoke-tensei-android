#version 300 es
precision highp float;
#include_noise
in vec2 uv;
uniform vec3 sun,air;
uniform sampler2D dome;
uniform float shadows,realm,time,day,cloud;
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
    float phi=atan(d.x*sun.z-d.z*sun.x,d.x*sun.x+d.z*sun.z);
    vec3 photo=texture(dome,vec2(.595+phi*.159155+time*.00024,.5-asin(clamp(d.y,-.999,.999))*.31831)).rgb;
    c=mix(c,photo,day*(1.-cloud*.75)*smoothstep(-.03,.095,d.y));
    if(realm==1.&&d.y<0.){
        vec2 q=d.xz/max(.06,-d.y)*1.8+time*.018;
        float t=noise(q)*.65+noise(q*3.)*.25+noise(q*9.)*.1;
        c=mix(c,vec3(.39,.66,.91)+smoothstep(.24,.84,t)*vec3(.67,.4,.12),smoothstep(.02,.31,-d.y)*day);
    }
    if(realm==2.)c=air*(.66+.8*smoothstep(-.4,.74,d.y));
    if(realm==3.){
        float band=.22+.13*sin(d.x*4.+time*.13)+.18*d.z;
        float curtain=exp(-abs(d.y-band)*6.)*noise(d.xz*vec2(71.,1.)+time*.09);
        c=mix(air,vec3(.035,.026,.18),smoothstep(-.28,.6,d.y));
        c+=curtain*vec3(.12,.95,.77)+step(.996,hash(floor(d.xy*231.)))*.85;
    }
    if(realm==5.||realm==15.)c=air;
    if(realm==12.||realm==16.)c=mix(c,vec3(1.,.61,.337),.47*(1.-high));
    if(realm==11.)c+=vec3(.24,.063,.17)*(1.-high);
    if(realm==13.)c=mix(vec3(.94,.31,.095),vec3(.19,.084,.2),smoothstep(.0,.65,d.y))*(.57+c*.58);
    if(realm==9.)c=mix(vec3(.87,.41,.19),vec3(.16,.11,.21),smoothstep(.0,.6,d.y))*(.62+c*.52);
    if(realm==19.)c=mix(air,c*vec3(.69,1.05,.86),smoothstep(.015,.45,d.y));
    if(realm==20.){
        c=mix(air,vec3(.076,.082,.231),smoothstep(.0,.54,d.y));
        float a=.34+.091*sin(d.x*7.+time*.13)+.18*d.z;
        c+=exp(-abs(d.y-a)*8.)*noise(d.xz*vec2(67.,1.)+time*.13)*vec3(.1,1.,.81);
        c+=exp(-abs(d.y-a-.16)*8.)*vec3(.19,.075,.36);
        c+=stars*.83;
    }
    if(realm==21.)c=mix(vec3(1.,.66,.23),vec3(.39,.146,.33),high)+c*.28;
    if(realm==22.||realm==21.){
        if(realm==22.)c=mix(vec3(.92,.23,.09),vec3(.068,.045,.143),high)*(.53+.68*n);
        float ring=distance(d,normalize(vec3(.24,.325,-1.)));
        c+=vec3(1.25,.65,.24)*exp(-abs(ring-.111)*21.);
        c=mix(realm==22.?vec3(.071,.029,.057):vec3(1.,.96,.68),c,smoothstep(.102,.11,ring));
    }
    color=vec4(c,1.-shadows);
}
