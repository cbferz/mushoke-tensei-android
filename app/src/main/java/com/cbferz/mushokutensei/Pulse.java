package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;

/** Short-lived presentation cues. They never influence damage, saves or the simulation RNG. */
final class Pulse {
    static final class Mark {
        int school;
        float age,life,x,y,z,radius;
    }
    final Mark[] marks=new Mark[18];
    int cursor;
    Pulse(){for(int i=0;i<marks.length;i++)marks[i]=new Mark();}
    void clear(){for(Mark p:marks)p.life=0;cursor=0;}
    void emit(int school,float x,float y,float z,float radius,float seconds){
        Mark p=marks[cursor];cursor=(cursor+1)%marks.length;
        p.school=school;p.x=x;p.y=y;p.z=z;p.radius=radius;p.life=seconds;p.age=0;
    }
    void tick(float dt){for(Mark p:marks)if(p.age<p.life)p.age+=dt;}
    void particles(Mesh m){
        m.mat=Mesh.EMBER;
        for(Mark p:marks)if(p.age<p.life){
            float t=p.age/p.life,r=p.radius*(.16f+.79f*ease(t)),w=.038f*(1-t);
            int color=Grimoire.COLOR[p.school%12];
            for(int i=0;i<12;i++){
                float a=i*2.39996f+p.school+t*.56f;
                float u=cos(a),v=sin(a),h=.21f+.058f*i;
                float dx=u*r,dz=v*r,y=p.y+h*r-t*t*p.radius*.57f;
                m.tri(p.x+dx,y+w,p.z+dz,p.x+dx-v*w,y-w,p.z+dz+u*w,
                      p.x+dx*.79f,y-h*r*.225f,p.z+dz*.79f,i%4==0?0xffefbd:color);
            }
        }
        m.mat=Mesh.PLAIN;
    }
}
