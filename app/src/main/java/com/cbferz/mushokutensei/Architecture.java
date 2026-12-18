package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Valley.*;

final class Architecture {
    static final int OAK=0x6a3d2c, TRIM=0x49303a, BRASS=0xeba650, ROCK=0xa99785, WALL=0xffe6bc;
    static void house(Mesh m,float[] p){
        float x=p[0],z=p[1],y=land(x,z);
        int roof=p[2]==0?0x397480:p[2]==1?0xab4938:0x554b6a;
        int plaster=p[3]==0?0xf8ce93:p[3]==1?0xffe1b4:p[3]==2?0xdf9a6d:0xf7eed4;
        float angle=z>5?PI:z<-22?0:x>0?-PI/2:PI/2;
        m.frame(x,y,z,angle,1);
        m.mat=Mesh.STONE;m.box(0,.02f,0,5.25f,1.22f,4.96f,ROCK);
        m.mat=PLASTER;m.box(0,2.1f,0,5,3.8f,4.8f,plaster);
        for(int sign:new int[]{-1,1}){
            float d=sign*2.41f;m.mat=PLASTER;
            m.tri(-2.5f,4,d,2.5f,4,d,0,6.65f,d,plaster);
            m.mat=WOOD;
            for(int k=-2;k<=2;k++)m.box(1.2f*k,4.03f+(2-Math.abs(k))*.54f,d,.13f,.24f+(2-Math.abs(k))*1.13f,.18f,OAK);
            for(int i=-1;i<=1;i++)m.box(2.42f*i,2.17f,d,.18f,3.94f,.18f,OAK);
            m.box(0,3.97f,d,5.35f,.2f,.25f,TRIM);m.box(0,2.53f,d,5.25f,.18f,.22f,OAK);
            m.beam(0,2.53f,d,2.4f,3.95f,d,.11f,.11f,5,OAK);
            m.beam(0,2.53f,d,-2.4f,3.95f,d,.11f,.11f,5,OAK);
            m.box(2.5f*sign,2.55f,0,.2f,.15f,4.94f,OAK);
            m.box(2.5f*sign,2.2f,0,.15f,3.8f,.17f,OAK);
            m.mat=TILE;
            for(int row=0;row<8;row++){
                float r=row*.39f,d1=6.9f-r*1.04f,d2=d1-.46f;
                m.quad(sign*r,d1,-2.97f,sign*r,d1,2.97f,sign*(r+.46f),d2,2.97f,sign*(r+.46f),d2,-2.97f,tint(roof,1.03f-row*.021f));
                m.box(sign*(r+.44f),d2-.045f,0,.09f,.09f,5.94f,tint(roof,.74f));
            }
            m.mat=WOOD;
            for(int t:new int[]{-1,1})m.beam(0,6.91f,t*2.96f,3.16f*sign,3.62f,t*2.96f,.15f,.12f,6,TRIM);
            m.box(3.08f*sign,3.57f,0,.2f,.19f,6.06f,OAK);
            window(m,sign*1.61f,1.65f,2.46f);
            window(m,sign*1.6f,1.67f,-2.46f);
            for(int t:new int[]{-1,1}){
                m.box(sign*2.54f,1.6f,1.14f*t,.12f,1.4f,1.04f,TRIM);
                m.mat=LAMP;m.box(sign*2.61f,1.6f,1.14f*t,.04f,1.18f,.84f,0xffcb70);
                m.mat=WOOD;m.box(sign*2.65f,1.7f,1.14f*t,.06f,.08f,.96f,OAK);
                m.box(sign*2.65f,1.6f,1.14f*t,.06f,1.3f,.08f,OAK);
            }
        }
        m.mat=WOOD;
        m.box(0,6.88f,0,.31f,.22f,6.27f,TRIM);
        m.box(0,1.34f,2.54f,1.41f,2.42f,.18f,TRIM);
        for(int i=-2;i<=2;i++)m.box(i*.236f,1.28f,2.65f,.22f,2.17f,.08f,tint(OAK,1.22f));
        m.oval(.37f,1.29f,2.75f,.07f,.07f,.07f,6,BRASS);
        m.mat=Mesh.STONE;m.box(0,.09f,2.9f,1.68f,.32f,.92f,ROCK);
        m.box(1.48f,5.75f,-1,.77f,2.94f,.8f,0xb0836c);m.box(1.48f,7.17f,-1,.96f,.24f,.98f,TRIM);
        window(m,0,5,2.47f);
        if(p[3]==1){
            for(int i=-4;i<=4;i++){
                float a=i*.49f;
                int col=i%2==0?0xc44039:0xffeac3;
                m.quad(a-.245f,2.96f,2.48f,a+.245f,2.96f,2.48f,a+.245f,2.45f,4,a-.245f,2.45f,4,col);
                m.tri(a-.245f,2.45f,4,a+.245f,2.45f,4,a,2.17f,4,col);
            }
            for(int i:new int[]{-1,1})m.pillar(2*i,0,3.94f,.07f,.07f,2.5f,6,OAK);
        }
        m.reset();
    }
    static void window(Mesh m,float x,float y,float z){
        float s=Math.signum(z);
        m.mat=WOOD;m.box(x,y,z,1.02f,1.24f,.17f,TRIM);
        m.mat=LAMP;m.box(x,y,z+.09f*s,.79f,1,.05f,0xffce73);
        m.mat=WOOD;m.box(x,y,z+.14f*s,.08f,1.09f,.07f,TRIM);
        m.box(x,y+.13f,z+.14f*s,.85f,.075f,.06f,TRIM);
        m.box(x,y-.64f,z+.1f*s,1.23f,.12f,.4f,OAK);
    }
    static void light(Mesh m,float x,float y,float z){
        m.mat=WOOD;m.pillar(x,y,z,.105f,.069f,2.95f,7,OAK);
        m.box(x,y+2.7f,z,.19f,.12f,1.03f,TRIM);
        m.beam(x,y+2.19f,z,x,y+2.71f,z+.51f,.056f,.056f,6,OAK);
        m.pillar(x,y+2.32f,z+.48f,.029f,.029f,.4f,6,TRIM);
        m.mat=LAMP;m.pillar(x,y+1.88f,z+.48f,.145f,.197f,.43f,6,0xffd776);
        m.mat=PLAIN;m.pillar(x,y+2.31f,z+.48f,.25f,.06f,.17f,6,TRIM);
        m.pillar(x,y+1.82f,z+.48f,.1f,.19f,.08f,6,TRIM);
        m.pillar(x,y+2.92f,z,.12f,0,.26f,6,BRASS);
    }
    static void bridge(Mesh m){
        m.mat=WOOD;
        for(int i=0;i<30;i++){
            float z=-4+(i+.5f)/3;
            m.box(0,ground(0,z)-.13f,z,4.72f,.26f,.328f,tint(0xb57645,1+.07f*sin(i*35)));
        }
        for(int s:new int[]{-1,1}){
            float x=s*2.27f;
            for(int i=0;i<=6;i++){
                float z=-4+i*(10f/6),y=ground(0,z);
                m.mat=WOOD;m.pillar(x,-1.7f,z,.14f,.12f,y+2.83f,8,TRIM);
                m.pillar(x,y+1.08f,z,.17f,.1f,.12f,8,BRASS);
                if(i==6||i==0)light(m,x,y,z);
                if(i==6)continue;
                for(int j=1;j<=2;j++)m.beam(x,y+j*.48f,z,x,ground(0,z+1.66f)+j*.48f,z+1.67f,.086f,.086f,6,OAK);
            }
        }
        m.reset();
    }
    static void mill(Mesh m,boolean moving,float time){
        m.frame(19,land(19,-6),-6,-.65f,1);
        if(!moving){
            m.mat=Mesh.STONE;m.pillar(0,-1,0,2.5f,1.5f,8.6f,12,WALL);
            for(int i=1;i<=3;i++)m.pillar(0,i*2.4f,0,2.54f-i*.26f,2.54f-i*.26f,.18f,12,OAK);
            m.mat=TILE;m.pillar(0,7.4f,0,2.25f,.11f,3.15f,12,0x793f48);m.mat=PLAIN;
            m.box(0,1.2f,2.24f,1.37f,2.5f,.28f,OAK);
            m.pillar(0,10.48f,0,.18f,.01f,.64f,8,BRASS);
        }else{
            m.beam(0,6,1,0,6,2.6f,.37f,.23f,8,OAK);
            for(int i=0;i<4;i++){
                float a=i*PI/2+time*.42f,u=cos(a),v=sin(a);
                m.beam(0,6,2.52f,u*5,6+v*5,2.52f,.14f,.067f,5,TRIM);
                for(int j=0;j<8;j++){
                    float r=1.12f+j*.48f,t=r+.44f;
                    m.quad(u*r,6+v*r,2.49f,u*t,6+v*t,2.49f,u*t-v,6+v*t+u,2.49f,u*r-v,6+v*r+u,2.49f,j==6?0xb54833:0xffedc4);
                }
                m.beam(u-v,6+v+u,2.49f,u*5-v,6+v*5+u,2.49f,.04f,.04f,4,OAK);
            }
        }
        m.reset();
    }
    static void ruins(Mesh m,float[] p){
        m.frame(p[0],ground(p[0],p[1]),p[1],0,1);m.mat=Mesh.STONE;
        for(int sign:new int[]{-1,1}){
            float x=2.35f*sign;
            m.box(x,0,0,1.68f,1.46f,1.63f,ROCK);
            for(int i=0;i<6;i++)m.pillar(x,.71f+i*.65f,0,.66f,.66f,.62f,8,tint(0xabafa7,.94f+.04f*(i%3)));
            m.box(x,4.69f,0,1.62f,.35f,1.51f,WALL);
            m.beam(x,4.62f,0,0,6.08f,0,.55f,.52f,8,ROCK);
            m.mat=GLOW;m.ring(x,1.4f,0,.66f,.06f,16,0x77fff9);m.mat=Mesh.STONE;
        }
        m.oval(0,6,0,.58f,.92f,.65f,6,0x365364);m.mat=GLOW;m.oval(0,6,.58f,.24f,.52f,.23f,6,0x64fbff);m.reset();
    }
}
