#version 300 es
precision highp float;
in vec2 uv;
uniform highp sampler2D scene,depth;
uniform vec3 pixel,disc;
uniform float ultra;
uniform float impact,day;
out vec4 color;
float metres(vec2 p){
    return .065/(1.-texture(depth,p).r*.999666667);
}
void main(){
    vec2 p=uv*.5+.5;
    vec3 c=texture(scene,p).rgb;
    float z=metres(p);
    vec3 bloom=vec3(0.);
    float contact=0.;
    vec2 d=vec2(.864,.503);
    float rad=clamp(.24/(z+.05),.004,.033);
    for(int i=0;i<8;i++){
        d=mat2(.7071,-.7071,.7071,.7071)*d;
        vec2 delta=d*vec2(1./pixel.z,1.);
        float dz=z-metres(p+delta*rad*(i%2==0?.34:1.));
        contact+=smoothstep(.028,.24,dz)*(1.-smoothstep(.3,1.42,dz));
        vec4 tap=texture(scene,p+delta*(i%2==0?.005:.015));
        bloom+=tap.rgb*(.33*smoothstep(.86,1.,max(tap.r,max(tap.g,tap.b)))+tap.a);
    }
    c*=1.-contact*.049*(1.-smoothstep(15.,33.,z));
    c+=bloom*.061;
    // Gentle highlight roll-off, shadow colour and short edge fall-off.
    c=clamp((c-.39)*1.09+.39,0.,1.4);
    c+=vec3(.014,.028,.043)*max(0.,1.-2.*c.g);
    c-=max(c-.86,vec3(0.))*.44;
    if(ultra>.5){
        // Use the depth buffer to occlude shafts behind buildings and foliage.
        if(disc.z>.001){
            vec2 path=disc.xy-p;
            float contribution=0.;
            for(int i=1;i<=12;i++){
                vec2 q=p+path*(float(i)*.055);
                if(any(lessThan(q,vec2(0.)))||any(greaterThan(q,vec2(1.))))break;
                contribution+=smoothstep(.9988,.99998,texture(depth,q).r)*(1.-float(i)*.046);
            }
            c+=vec3(1.,.79,.48)*disc.z*.024*contribution*exp(-length(path)*2.1);
        }
        vec3 local=(texture(scene,p-vec2(pixel.x,0.)).rgb+texture(scene,p+vec2(pixel.x,0.)).rgb
                  + texture(scene,p-vec2(0.,pixel.y)).rgb+texture(scene,p+vec2(0.,pixel.y)).rgb)*.25;
        c+=clamp((texture(scene,p).rgb-local)*.25,-.032,.032);
    }
    float edge=dot(uv,uv);
    c*=1.-smoothstep(.32,2.1,edge)*.24;
    c+=vec3(.31,.033,.014)*impact*edge;
    color=vec4(c,1.);
}
