package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Grimoire.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Valley.*;
import static com.cbferz.mushokutensei.Mesh.*;

/** World-space effects, including slope-following glyphs. No alpha-sorted billboards. */
final class Effects {
    static void stroke(Mesh m,float x,float z,float u,float v,float width,int color){
        float d=Math.max(.001f,len(u-x,v-z)),a=(z-v)*width/d,b=(u-x)*width/d;
        float h=m.floor(x,z)+.066f,k=m.floor(u,v)+.066f;
        m.quad(x-a,h,z-b,x+a,h,z+b,u+a,k,v+b,u-a,k,v-b,color);
    }
    static void glyph(Mesh m,float x,float z,float r,float a,int col,boolean detail){
        m.mat=GLOW;
        for(int i=0;i<36;i++){
            float u=a+TAU*i/36,v=u+TAU/36;
            stroke(m,x+cos(u)*r,z+sin(u)*r,x+cos(v)*r,z+sin(v)*r,.018f,col);
            if(!detail)continue;
            stroke(m,x+cos(u)*r*.85f,z+sin(u)*r*.85f,x+cos(v)*r*.85f,z+sin(v)*r*.85f,.009f,col);
            if(i%6==0){
                stroke(m,x+cos(u)*r*.85f,z+sin(u)*r*.85f,x+cos(u+TAU/3)*r*.85f,z+sin(u+TAU/3)*r*.85f,.012f,col);
                m.oval(x+cos(u)*r,m.floor(x+cos(u)*r,z+sin(u)*r)+.133f,z+sin(u)*r,.054f,.11f,.054f,4,0xffe6a3);
            }
        }
    }
    static void sword(Mesh m,Game g,Hero hero){
        Battle b=g.battle;
        if(b.thrown<=0&&b.slash<=0&&b.parry<=0)return;
        float x=hero.hand[12],y=hero.hand[13],z=hero.hand[14];
        float f=g.facing,phase=1-sat(b.slash/.39f),sign=b.chain==1?-1:1;
        float yaw=f+sign*(phase-.5f)*3.2f,pitch=.36f+.38f*cos(phase*PI);
        int color=b.style==0?0xffbe53:b.style==1?0x5bbdff:0x9dffc3;
        if(b.style==1){yaw=f+.71f;pitch=1.02f;}
        if(b.thrown>0){
            float q=1-b.thrown/.52f,d=10.4f*sin(q*PI);
            x=g.x+sin(f)*d;z=g.z+cos(f)*d;y=m.floor(x,z)+.99f+.64f*sin(PI*q);
            yaw=f+q*TAU*3;pitch=.12f;
        }
        m.frame(x,y,z,yaw,1);
        float h=sin(pitch),v=cos(pitch);
        m.beam(0,-h*.19f,-v*.19f,0,h*.14f,v*.14f,.041f,.041f,6,0x56352c);
        m.beam(-.21f,h*.14f,v*.14f,.21f,h*.14f,v*.14f,.034f,.034f,5,0xffb748);
        m.beam(0,h*.16f,v*.16f,0,h*1.35f,v*1.35f,.096f,.009f,4,0xb4dcf0);
        m.mat=GLOW;m.beam(0,h*.16f-.04f,v*.16f,0,h*1.38f,v*1.38f,.04f,0,4,color);
        m.reset();m.mat=GLOW;
        if(b.style==0){
            for(int i=0;i<12;i++){
                float a=yaw-i*sign*.098f,c=a-sign*.098f;
                float r=2.1f,k=r-.26f*(1-i/12f);
                m.quad(g.x+sin(a)*r,g.y+.9f,g.z+cos(a)*r,g.x+sin(c)*r,g.y+.9f,g.z+cos(c)*r,
                  g.x+sin(c)*k,g.y+.96f,g.z+cos(c)*k,g.x+sin(a)*k,g.y+.96f,g.z+cos(a)*k,color);
            }
        }
        if(b.parry>0)glyph(m,g.x,g.z,1.48f,g.time*3,color,true);
        m.reset();
    }
    static void zone(Mesh m,Battle.Zone q,float t){
        int c=q.spell.color;
        if(q.spell.form==Form.WALL){
            for(int i=0;i<22;i++){
                float u=(i/21f-.5f)*2*q.r;
                float x=q.x+(q.round()?sin(i*TAU/22)*q.r:cos(q.angle)*u);
                float z=q.z+(q.round()?cos(i*TAU/22)*q.r:-sin(q.angle)*u);
                float h=.8f+.44f*sin(i*7.37f)+.67f;
                boolean rock=q.spell.school==EARTH;
                m.mat=rock?Mesh.STONE:GLOW;
                float r=q.round()?q.r*.19f:q.r*.078f;
                m.pillar(x,m.floor(x,z)-.06f,z,r,rock?r*.82f:0,h*sat(q.life*2),5,c);
            }
        }else{
            m.mat=GLOW;glyph(m,q.x,q.z,q.r,t*.19f,c,false);
            for(int i=0;i<19;i++){
                float a=i*2.39f+t*(q.spell.school==WIND?2.45f:.3f),r=q.r*(.23f+.71f*(i%9)/8);
                float x=q.x+sin(a)*r,z=q.z+cos(a)*r,y=m.floor(x,z);
                if(q.spell.id==70){
                    m.mat=PLAIN;m.oval(x,y+.019f,z,.99f,.052f,.87f,6,0x704433);
                }else if(q.spell.school==WIND||q.spell.id==19){
                    float h=(t*2+i*.34f)%3.6f;
                    m.beam(x,y+h,z,x+cos(a)*.95f,y+h+.28f,z-sin(a)*.95f,.046f,.008f,4,c);
                }else if(q.spell.id==76){
                    float h=(i*.47f+t*1.58f)%1;
                    float a1=x+(1-h)*2.4f,b1=y+(1-h)*8.6f;
                    m.mat=Mesh.STONE;m.oval(a1,b1,z,.229f,.229f,.229f,6,0x79392b);
                    m.mat=GLOW;m.beam(a1,b1,z,a1+.55f,b1+1.94f,z,.18f,0,6,0xff9a26);
                }else{
                    float h=.28f+.91f*Math.abs(sin(t*4+i));
                    m.pillar(x,y,z,.171f,.01f,h,5,c);
                    m.oval(x,y+h+.27f,z,.051f,.1f,.051f,4,0xffe6a3);
                }
            }
        }
        m.reset();
    }
    static void familiar(Mesh m,Battle b,float t){
        float k=b.pet==6?1.46f:1;
        m.frame(b.petX,b.petY,b.petZ,-t*1.96f,k);
        int color=COLOR[b.pet],coat=b.pet==6?0x68435e:0x436075;
        if(b.pet==2){
            m.mat=Mesh.STONE;m.oval(0,0,0,.24f,.27f,.21f,7,0xb38a5d);
            for(int s:Actors.SIDES){
                m.oval(s*.28f,.08f*sin(t*4+s),0,.12f,.18f,.12f,6,0x897a73);
                m.mat=GLOW;m.oval(s*.08f,.072f,.19f,.04f,.039f,.024f,5,0xffb03a);m.mat=Mesh.STONE;
            }
            m.reset();return;
        }
        if(b.pet==0||b.pet==1||b.pet==5){
            m.mat=GLOW;
            m.oval(0,0,0,.131f,.19f,.13f,7,b.pet==5?0xffe6aa:color);
            for(int j=0;j<3;j++)m.ring(0,.1f*sin(t*4+j*2),0,.23f+j*.047f,.015f,12,color);
            if(b.pet==0)m.beam(0,.056f,0,.1f*sin(t*5),.44f,-.1f,.122f,0,6,0xff6237);
            m.reset();return;
        }
        m.oval(0,0,0,.142f,.143f,.244f,8,coat);
        m.oval(0,.114f,.157f,.122f,.12f,.134f,8,color);
        for(int s:Actors.SIDES){
            m.mat=GLOW;m.oval(.075f*s,.148f,.256f,.028f,.037f,.024f,5,0xffffbf);
            float h=.29f*sin(t*9);
            m.tri(.1f*s,0,.11f,.49f*s,h,-.024f,.21f*s,.031f,-.218f,color);
            m.mat=PLAIN;m.tri(.49f*s,h,-.024f,.63f*s,h-.13f,-.18f,.21f*s,.031f,-.218f,coat);
            if(b.pet==6)m.beam(.073f*s,.15f,.145f,.12f*s,.32f,.022f,.051f,0,6,0xffcd6e);
        }
        m.beam(0,0,-.077f,.094f*sin(t*5),.05f,-.5f,.081f,0,6,color);m.reset();
    }
    // Sweeps unfold along the direction at cast time, even as the player turns.
    static void wave(Mesh m,Battle b,Spell s){
        float phase=1-sat(b.sealTime/.68f);
        boolean cone=s.form==Form.SWEEP,gravity=s.form==Form.GRAVITY;
        if(!cone&&!gravity&&s.form!=Form.NOVA)return;
        float waveRadius=s.radius*(gravity?1-phase:.1f+.9f*(1-(1-phase)*(1-phase)));
        float reach=cone?waveRadius*cos(b.castElevation):waveRadius;
        float offset=cone?waveRadius*sin(b.castElevation):0;
        int steps=cone?24:48;
        float size=sin(PI*phase);
        for(int i=0;i<steps;i++){
            float a=b.sealAngle+(cone?(i/(float)steps-.5f)*2.65f:TAU*i/steps);
            float next=a+(cone?2.65f:TAU)/steps;
            float dx=sin(a),dz=cos(a),x=b.sealX+dx*reach,z=b.sealZ+dz*reach;
            float u=b.sealX+sin(next)*reach,v=b.sealZ+cos(next)*reach;
            float y=m.floor(x,z)+offset,h=.39f+size*(.32f+.14f*sin(4*a+phase*TAU));
            m.mat=GLOW;
            m.beam(x,y+h,z,u,m.floor(u,v)+h+offset,v,.056f*size,.047f*size,4,s.color);
            if((i&1)!=0)continue;
            float tall=size*(.81f+.45f*sin(i*8.01f));
            if(s.school==EARTH||s.school==FROST){
                m.mat=s.school==EARTH?Mesh.STONE:GLOW;
                m.beam(x,y,z,x+dx*.53f,y+tall*1.6f,z+dz*.53f,.25f*size,0,5,s.color);
            }else if(s.school==FIRE||s.id==72){
                m.beam(x,y,z,x+dx*.28f,y+tall*1.82f,z+dz*.28f,.22f*size,0,5,s.color);
                m.oval(x,y+tall,z,.064f*size,.18f*size,.064f*size,4,0xffeb93);
            }else if(gravity){
                m.beam(x,y+h,z,x+dx*1.9f,y+h+.6f,z+dz*1.9f,.082f*size,0,5,0xd78fff);
            }
        }
        m.reset();
    }
    static void charge(Mesh m,Game g,Hero hero){
        Aim aim=g.aim;
        if(!aim.held)return;
        float t=g.time,amount=aim.charge(),radius=.078f+.143f*amount;
        int c=g.battle.current().color;
        float x=hero.hand[12],y=hero.hand[13],z=hero.hand[14];
        m.mat=GLOW;
        m.oval(x,y,z,radius,radius,radius,10,c);
        for(int i=0;i<18;i++){
            float a=i*2.4f+t*(4+amount*4),k=1-(t+i/18f)%1,r=radius+.34f*k;
            m.beam(x+cos(a)*r,y+(k-.5f)*.53f,z+sin(a)*r,
                  x+cos(a+.32f)*r,y+(k-.56f)*.53f,z+sin(a+.32f)*r,.018f,0,4,i%3==0?0xffefb7:c);
        }
        if(aim.aimed()&&aim.focus>.1f){
            for(int i=1;i<=16;i++){
                float f=(i+(t*3)%1)/17;
                float px=g.x+(aim.x-g.x)*f,py=g.y+Aim.HEIGHT+(aim.y-g.y-Aim.HEIGHT)*f,pz=g.z+(aim.z-g.z)*f;
                if(len(px-g.x,pz-g.z)<.65f&&Math.abs(py-g.y)<1.9f)continue;
                m.oval(px,py,pz,.022f,.022f,.022f,4,c);
            }
            Spell s=g.battle.current();
            if(s.form==Form.FIELD||s.form==Form.WALL||s.form==Form.WEATHER)
                glyph(m,aim.x,aim.z,Math.min(5,s.radius),t,c,false);
        }
        m.reset();
    }
    static void targets(Mesh m,Game g){
        Aim aim=g.aim;
        if(len(g.x,g.z-2)>32)return;
        for(int i=0;i<Aim.TARGETS.length;i++){
            if((aim.broken&(1<<i))!=0)continue;
            float[] p=Aim.TARGETS[i];
            float h=aim.height(i);
            int c=aim.held&&aim.target==i?0xff7851:0x68f9ee;
            m.frame(p[0],h,p[2],g.time+i*2,1);m.mat=GLOW;
            m.pillar(0,-.48f,0,0,.26f,.48f,5,0x2995bc);
            m.pillar(0,0,0,.26f,0,.48f,5,c);
            m.frame(p[0],h,p[2],0,1);
            for(int j=0;j<24;j++){
                float a=j*TAU/24+g.time*.37f,u=a+TAU/24;
                m.beam(.61f*cos(a),.61f*sin(a),0,.61f*cos(u),.61f*sin(u),0,.022f,.022f,4,0xffd26d);
                if(j%6==0)m.oval(.61f*cos(a),.61f*sin(a),0,.068f,.068f,.068f,4,c);
            }
            m.reset();
        }
    }
    static void draw(Mesh m,Game g){
        if(g.j.area==0)targets(m,g);
        float t=g.time;Battle b=g.battle;
        if(b.summon>0)familiar(m,b,t);
        if(b.sealTime>0)wave(m,b,ALL[b.lastId]);
        if(b.marked&&len(g.x-b.anchorX,g.z-b.anchorZ)<30)glyph(m,b.anchorX,b.anchorZ,1,t*.64f,0xa08aff,true);
        if(b.sealTime>0||g.aim.held){
            float r=g.aim.held?1+g.aim.charge():Math.min(4.6f,b.sealR)*(1.13f-.34f*b.sealTime);
            glyph(m,g.aim.held?g.x:b.sealX,g.aim.held?g.z:b.sealZ,r,t*.74f,g.aim.held?b.current().color:ALL[b.lastId].color,true);
        }
        for(Battle.Zone q:b.zones)if(q.life>0)zone(m,q,t);
        m.mat=GLOW;
        for(Battle.Ray r:b.rays)if(r.life>0){
            float x=r.x,y=r.y,z=r.z;
            for(int j=1;j<=9;j++){
                float p=j/9f,sway=j==9?0:.19f*sin(j*12.7+t*16);
                float u=r.x+(r.u-r.x)*p+sway,v=r.y+(r.v-r.y)*p+sway,w=r.z+(r.w-r.z)*p-sway;
                m.beam(x,y,z,u,v,w,.042f,.033f,5,r.color);
                x=u;y=v;z=w;
            }
        }
        for(Game.Fox f:g.foxes)if(f.hp>0&&len(f.x-g.x,f.z-g.z)<22){
            float y=m.floor(f.x,f.z)+f.lift;
            if(f.ritual>0){
                if(g.j.free())m.ring(f.aimX,f.aimY+.06f,f.aimZ,1.86f,.07f,32,0xff4639);
                glyph(m,f.aimX,f.aimZ,1.86f,t*1.85f,0xff4332,true);
                glyph(m,f.aimX,f.aimZ,1.86f*(1-f.ritual/1.36f),t*1.85f,0xffd166,false);
                m.oval(f.x,y+1.89f,f.z,.21f,.21f,.21f,8,f.species==2?0x77deff:0xff9254);
            }
            if(f.freeze>0||b.stop>0)for(int j=0;j<5;j++){
                float a=j*TAU/5;
                m.pillar(f.x+.53f*cos(a),y,f.z+.53f*sin(a),.169f,0,.72f+.27f*sin(j*5),5,0x80e4ff);
            }
            if(f.wet>0||f.burn>0){
                for(int j=0;j<8;j++){
                    float a=j*TAU/8+t;float h=(t*1.9f+j*.14f)%1.21f;
                    m.oval(f.x+.39f*cos(a),y+h+.19f,f.z+.39f*sin(a),.037f,.118f,.041f,4,f.burn>0?0xff6828:0x53beff);
                }
            }
            if(b.eye>0){
                float x=f.x+sin(f.angle)*f.speed*.91f,z=f.z+cos(f.angle)*f.speed*.91f;
                stroke(m,f.x,f.z,x,z,.024f,0xfeaa4e);glyph(m,x,z,.56f,0,0xffb557,false);
            }
        }
        if(b.storm>0){
            for(int i=0;i<60;i++){
                float x=b.stormX+sin(i*3.3)*8,z=b.stormZ+cos(i*4.83)*8,y=m.floor(x,z)+6-(t*12+i*.48f)%6;
                m.tri(x,y,z,x+.025f,y,z+.025f,x+.08f,y+.51f,z,0x9dbbdb);
            }
        }
        m.reset();
    }
}
