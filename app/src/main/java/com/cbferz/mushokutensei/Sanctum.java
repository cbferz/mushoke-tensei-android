package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;

/** The basalt court, its heraldry, champions, attack tells and player steel. */
final class Sanctum {
    static final int GOLD=0xd4a15b,IRON=0x465161,PALE=0xadc2c8,INK=0x222033;
    static final int[] CLOTH={0xad2633,0x157179,0x354996,0x78142c};

    static void court(Mesh m,Game g){
        Duel d=g.duel;float t=g.time;int c=Duel.GEMS[d.level];
        m.mat=FLOOR;m.box(0,-.31f,0,45,.62f,45,0x9799a9);
        m.mat=STEEL;
        for(int i=1;i<=3;i++){
            m.ring(0,.012f,0,i*4.44f,.083f,72,GOLD);
            m.ring(0,.013f,0,i*4.44f+.19f,.032f,72,GOLD);
        }
        m.mat=GLOW;
        for(int k=0;k<8;k++){
            float a=TAU*k/8,b=a+PI*.75f;
            m.beam(4.4f*sin(a),.02f,4.4f*cos(a),4.4f*sin(b),.02f,4.4f*cos(b),.024f,.024f,3,c);
        }
        for(int i=0;i<20;i++){
            float a=TAU*i/20+PI/20,x=sin(a)*21,z=cos(a)*21;
            float peak=13+4*cos(i*12.7);
            m.frame(x,0,z,a+PI,1);
            m.mat=CLIFF;m.pillar(0,-4,-16,10,1,peak+4,7,0x675d63);
            m.mat=STONE;
            m.box(0,1.3f,-.2f,6.8f,2.6f,1.84f,0x8c8275);
            m.pillar(0,.07f,0,1.27f,.86f,9,8,0x7d7a80);
            for(int j=0;j<4;j++)m.pillar(0,1+j*2.52f,0,1.22f,1.18f,.31f,8,GOLD);
            m.pillar(0,9,0,1.48f,1.6f,.68f,8,0x948f88);
            m.pillar(0,9.68f,0,1.72f,0,4.1f,8,0x374051);
            for(int s:Actors.SIDES){
                m.beam(0,4,0,s*1.72f,7.46f,.28f,.8f,.59f,6,0xbfb5a7);
                m.beam(s*1.72f,7.46f,.28f,s*3.4f,8.52f,.54f,.6f,.67f,6,0xc0ad9a);
            }
            if(i%2==0){
                m.mat=STEEL;m.beam(-1.48f,8,1.24f,1.48f,8,1.24f,.078f,.078f,6,GOLD);
                for(int k=0;k<9;k++){
                    float y=8-k*.51f,u=sin(t*2+i+k*.68)*.17f,v=sin(t*2+i+(k+1)*.68)*.17f;
                    m.mat=PLAIN;
                    m.quad(-1,y,1.45f+u,1,y,1.45f+u,1,y-.51f,1.45f+v,-1,y-.51f,1.45f+v,CLOTH[d.level]);
                    m.mat=STEEL;
                    for(int s:Actors.SIDES)m.beam(.92f*s,y,1.47f+u,.92f*s,y-.51f,1.47f+v,.026f,.026f,4,GOLD);
                    if(k>0&&k<8)m.beam(0,y,1.48f+u,0,y-.51f,1.48f+v,.081f,.076f,4,GOLD);
                    if(k==3)m.beam(-.56f,y,1.49f+u,.56f,y,1.49f+u,.08f,.08f,4,GOLD);
                }
            }else{
                m.mat=STEEL;m.pillar(0,0,1.69f,.37f,.55f,1.44f,6,IRON);
                m.pillar(0,1.44f,1.69f,.51f,1,.65f,8,GOLD);
                m.mat=EMBER;
                for(int k=0;k<9;k++){
                    float u=.52f*sin(k*2.4),v=1.69f+.52f*cos(k*2.4);
                    m.beam(u,2,v,u+.23f*sin(t*4+i),3.22f+.69f*sin(t*7+k*32),v,.39f,.014f,5,k%2==0?0xff6818:0xffbd36);
                }
            }
            m.reset();
        }
        m.mat=EMBER;
        for(int i=0;i<164;i++){
            float u=sin(t*.72+i*3.33)*13,y=(i*.382f+t*.77f)%11,z=cos(i*32.5+t*.3)*13;
            m.tri(u,y,z,u+.04f,y,z,u+.051f,y+.088f,z,c);
        }
        m.reset();
        Game.Fox f=g.foxes[0];
        if(f.hp>0||d.fall>0)knight(m,g,f);
        if(d.wind>0||d.impact>0)warning(m,g);
    }
    static void warning(Mesh m,Game g){
        Duel d=g.duel;
        float p=d.wind>0?1-d.wind/d.length:1;
        int col=d.wind<=0?Duel.GEMS[d.level]:d.wind<.24f?0xffedac:0xff4332;
        m.frame(d.x,0,d.z,d.angle,1);m.mat=EMBER;
        if(d.move==1){
            for(int s:Actors.SIDES){
                m.box(s*1.37f,.04f,d.reach*.5f,.088f,.04f,d.reach,col);
                m.box(s*1.37f,.06f,d.reach*p,.21f,.31f,.18f,col);
            }
        }else{
            float r=d.move==0?3.6f:d.move==2?2.95f:6.7f;
            m.ring(0,.05f,0,r,.12f,52,col);
            if(d.move==3)m.ring(0,.05f,0,1.84f,.12f,48,col);
            m.ring(0,.05f,0,r*Math.max(.02f,p),.065f,48,col);
            if(d.impact>0)for(int i=0;i<30;i++){
                float a=i*TAU/30;
                m.pillar(sin(a)*r,0,cos(a)*r,.14f,0,d.impact*(1.6f+sin(i*31)),4,col);
            }
        }
        m.reset();
    }
    static void knight(Mesh m,Game g,Game.Fox f){
        Duel d=g.duel;float t=g.time,prep=d.wind>0?1-d.wind/d.length:0;
        float swing=ease(1-sat(d.impact/.44f)),fall=f.hp<=0?1-d.fall:0;
        float step=sin(t*7)*sat(f.speed)*.27f,breath=.027f*sin(t*2.2)+.052f*Math.abs(step);
        int coat=CLOTH[d.level],metal=f.hurt>0?0xf9bd93:d.level==3?0x49394c:0x758693;
        int rune=d.enraged?0xff4b19:Duel.GEMS[d.level];
        m.frame(f.x,-fall*1.3f,f.z,f.angle,1.22f+.066f*d.level);
        for(int s:Actors.SIDES){
            float z=s*step,knee=.48f+.16f*Math.max(0,step*s);
            m.mat=STEEL;
            m.beam(s*.16f,.99f,0,s*.22f,knee,.14f+z*.43f,.151f,.128f,7,IRON);
            m.beam(s*.22f,knee,.14f+z*.43f,s*.24f,.11f,z,.141f,.092f,7,metal);
            m.oval(s*.22f,knee,.23f+z*.43f,.14f,.16f,.112f,6,GOLD);
            m.box(s*.24f,.107f,z+.08f,.224f,.213f,.39f,IRON);
            m.pillar(.49f*s,1.38f+breath,0,.298f,.208f,.28f,8,metal);
            m.pillar(.49f*s,1.39f+breath,0,.303f,.293f,.045f,8,GOLD);
            if(d.level>=2)m.beam(.54f*s,1.57f,0,.78f*s,1.98f,-.21f,.13f,.01f,7,GOLD);
            m.mat=PLAIN;
            m.quad(.42f*s,1.58f,-.22f,0,1.58f,-.22f,0,.21f,-.73f,.57f*s,.1f,-.78f-.15f*sin(t*4+s),coat);
        }
        m.mat=STEEL;
        m.pillar(0,.69f,0,.42f,.244f,.38f,9,coat);
        m.pillar(0,.99f,0,.254f,.43f,.53f+breath,9,metal);
        m.pillar(0,.98f,0,.305f,.31f,.088f,10,GOLD);
        m.pillar(0,1.53f+breath,0,.45f,.22f,.13f,9,GOLD);
        for(int s:Actors.SIDES){
            m.beam(0,1.18f,.32f,s*.29f,1.49f+breath,.309f,.033f,.066f,5,GOLD);
            m.beam(s*.46f,1.44f,0,s*.56f,1.08f,.13f,.16f,.115f,7,IRON);
        }
        m.oval(0,1.839f+breath,0,.254f,.29f,.265f,10,metal);
        m.pillar(0,1.61f+breath,0,.232f,.25f,.22f,9,IRON);
        m.box(0,1.81f+breath,.226f,.39f,.092f,.067f,INK);
        m.box(0,1.87f+breath,.27f,.047f,.39f,.061f,GOLD);
        m.mat=EMBER;m.box(0,1.81f+breath,.267f,.317f,.041f,.035f,rune);
        m.oval(0,1.4f+breath,.41f,.109f,.14f,.094f,7,rune);
        m.mat=PLAIN;
        for(int k=0;k<6;k++)m.beam(0,2,0,.12f*sin(t*4+k*.21f),2.52f-k*.099f,-.34f-k*.14f,.107f,.01f,6,coat);
        m.mat=STEEL;
        m.beam(-.56f,1.08f,.13f,-.59f,1.26f,.48f,.13f,.1f,7,metal);
        m.oval(-.57f,1.18f,.58f,.459f,.61f,.127f,10,GOLD);
        m.oval(-.57f,1.18f,.64f,.411f,.55f,.109f,10,IRON);
        m.mat=GLOW;m.box(-.57f,1.18f,.756f,.045f,.74f,.03f,rune);m.box(-.57f,1.3f,.756f,.48f,.051f,.03f,rune);
        float h=1.09f+.67f*prep+.35f*sin(swing*PI);
        m.mat=STEEL;m.beam(.56f,1.08f,.13f,.73f,h,.61f,.14f,.092f,7,metal);
        float pitch=.42f+prep*1.27f-.75f*sin(swing*PI);
        sword(m,cos(pitch),sin(pitch),rune,d.level%3,1.53f,.73f,h,.61f);
        m.reset();
    }
    static void sword(Mesh m,float v,float h,int c,int style,float scale,float x,float y,float z){
        float w=style==2?.098f:style==1?.061f:.083f;
        m.mat=STEEL;
        m.beam(x,y-h*.28f,z-v*.28f,x,y+h*.16f,z+v*.16f,.037f,.041f,7,0x503535);
        m.oval(x,y-h*.27f,z-v*.27f,.063f,.078f,.065f,7,GOLD);
        for(int s:Actors.SIDES){
            m.beam(x,y+h*.15f,z+v*.15f,x+s*.238f,y+h*.22f,z+v*.22f,.06f,.018f,7,GOLD);
            float a=.18f,b=scale*.81f;
            m.quad(x,y+h*a+v*.031f,z+v*a-h*.031f,x+s*w,y+h*a,z+v*a,
                x+s*w*.68f,y+h*b,z+v*b,x,y+h*b+v*.031f,z+v*b-h*.031f,PALE);
            m.tri(x+s*w*.68f,y+h*b,z+v*b,x,y+h*b+v*.031f,z+v*b-h*.031f,x,y+h*scale,z+v*scale,0xe9f9ff);
        }
        m.mat=EMBER;
        m.beam(x,y+h*.18f,z+v*.18f,x,y+h*scale,z+v*scale,.036f,.009f,5,c);
        m.oval(x,y+h*.16f,z+v*.16f,.067f,.065f,.067f,6,c);
    }
}
