package com.cbferz.mushokutensei;

import java.util.Random;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Valley.*;
import static com.cbferz.mushokutensei.Architecture.*;

/** Static tile construction. The sink uploads each tile immediately so CPU memory is bounded. */
final class Scenery {
    interface Sink {void tile(Mesh m,float x,float z,int layer);}
    static final int SKYLINE=0, BASE=1, DETAIL=2, CANOPY=3, SILHOUETTE=4;
    final Random rng=new Random(14277);
    float rnd(){return rng.nextFloat();}
    void bake(Valley v,Sink sink){
        Mesh m=new Mesh(24000);
        horizon(m);sink.tile(m,0,0,SKYLINE);
        for(int i=-4;i<4;i++)for(int j=-4;j<4;j++){
            float startX=i*16,startZ=j*16,cx=startX+8,cz=startZ+8;
            m.clear();m.mat=GROUND;
            for(int u=0;u<24;u++)for(int w=0;w<24;w++){
                float x=startX+u*2f/3,z=startZ+w*2f/3,a=x+2f/3,b=z+2f/3;
                m.quad(x,land(x,z),z,x,land(x,b),b,a,land(a,b),b,a,land(a,z),z,0xffffff);
            }
            if(j==0||j==-1){
                m.mat=WATER;m.quad(startX,-.58f,-5,startX,-.58f,7,startX+16,-.58f,7,startX+16,-.58f,-5,0x39bbcc);
            }
            for(float[] p:HOUSES)if(in(p,cx,cz))house(m,p);
            for(float[] p:STONES)if(in(p,cx,cz))ruins(m,p);
            if(i==0&&j==0)bridge(m);
            if(i==0&&j==-2)fountain(m);
            if(i==1&&j==-1)mill(m,false,0);
            for(float[] p:CAMPS)if(in(p,cx,cz)){
                m.mat=Mesh.STONE;
                for(int k=0;k<11;k++){
                    float a=TAU*k/11;
                    m.oval(p[0]+.54f*cos(a),land(p[0],p[1])+.09f,p[1]+.54f*sin(a),.21f,.18f,.18f,6,ROCK);
                }
            }
            for(int k=0;k<25;k++){
                float x=startX+16*rnd(),z=startZ+16*rnd(),r=.14f+rnd()*.6f;
                if(path(x,z)<2||bank(x,z)<3||len(x,z)<28)continue;
                m.mat=Mesh.STONE;m.oval(x,land(x,z)-.13f,z,r*1.41f,r*.91f,r,6,tint(0x928e87,.88f+.26f*rnd()));
            }
            if(i==0&&j==0)fence(m,3,14,7,0);
            if(i==-1&&j==0){fence(m,-3,14,7,0);light(m,-3,land(-3,12),12);}
            if(i==0&&j==-1){fence(m,3,-7,7,-PI/2);light(m,3,ground(3,-9),-9);light(m,-3,0,-12);}
            if(i==-1&&j==-2){light(m,-3,0,-22);light(m,4,0,-23);}
            sink.tile(m,cx,cz,BASE);
            for(int lod=0;lod<2;lod++){
                m.clear();
                for(float[] t:v.trees)if(in(t,cx,cz))tree(m,t,lod!=0);
                if(m.count>0)sink.tile(m,cx,cz,lod==0?CANOPY:SILHOUETTE);
            }
            m.clear();
            for(int k=0;k<590;k++){
                float x=startX+16*rnd(),z=startZ+16*rnd(),y=land(x,z),a=path(x,z);
                if(bank(x,z)<3.15f||a<1.6f+rnd()*.63f)continue;
                float r=.11f+rnd()*.24f;
                m.mat=GRASS;int col=tint(x<-22?0x7eaa59:0xa7c949,.78f+.37f*rnd());
                for(int f=-1;f<=1;f++){
                    float b=x+f*.08f,h=r*(1-.18f*Math.abs(f));
                    m.tri(b-.047f,y-.04f,z,b+.047f,y-.04f,z+.04f*f,b+.12f*f,y+h,z-.05f,col);
                }
                if(rnd()<.16f){
                    m.mat=LEAF;int flower=rnd()<.42f?0xffbc2c:rnd()<.5?0xfffcd3:0x9c83ee;
                    m.tri(x-.08f,y+r,z,x+.08f,y+r,z,x,y+r+.13f,z+.04f,flower);
                    m.tri(x,y+r,z-.083f,x,y+r,z+.083f,x+.06f,y+r+.13f,z,flower);
                }
            }
            if(m.count>0)sink.tile(m,cx,cz,DETAIL);
        }
    }
    boolean in(float[] p,float x,float z){return p[0]>=x-8&&p[0]<x+8&&p[1]>=z-8&&p[1]<z+8;}
    void fountain(Mesh m){
        m.frame(0,0,-17,0,1);m.mat=Mesh.STONE;
        m.pillar(0,0,0,1.8f,1.7f,.28f,16,ROCK);m.pillar(0,.27f,0,1.46f,1.63f,.44f,16,WALL);
        m.mat=WATER;m.pillar(0,.7f,0,1.4f,1.42f,.04f,16,0x46c9d8);
        m.mat=Mesh.STONE;m.pillar(0,.7f,0,.4f,.22f,1.4f,9,ROCK);m.pillar(0,1.76f,0,.38f,.9f,.36f,12,WALL);
        m.mat=GLOW;m.oval(0,2.52f,0,.24f,.45f,.24f,6,0x74edff);m.reset();
    }
    void fence(Mesh m,float x,float z,int n,float a){
        float dir=Math.signum(x);m.mat=WOOD;
        for(int i=0;i<n;i++){
            float u=x+dir*1.45f*i*cos(a),v=z+1.45f*i*sin(a),y=land(u,v);
            m.box(u,y+.52f,v,.16f,1.3f,.16f,OAK);
            if(i==n-1)continue;
            float b=u+dir*1.45f*cos(a),d=v+1.45f*sin(a);
            for(int k=1;k<3;k++)m.beam(u,y+.44f*k,v,b,land(b,d)+.44f*k,d,.09f,.09f,5,0xa86a38);
        }m.reset();
    }
    void tree(Mesh m,float[] t,boolean far){
        float x=t[0],z=t[1];m.frame(x,land(x,z),z,x*z,t[2]);m.mat=WOOD;
        boolean pine=t[3]==2;
        m.beam(0,-.55f,0,.16f,4.35f,.2f,.41f,.17f,far?4:8,0x644233);
        if(pine){
            m.mat=LEAF;
            for(int i=0;i<5;i++)m.pillar(.04f,1.15f+i*1.17f,.12f,2.3f-i*.33f,0,3.8f-i*.24f,far?5:9,tint(0x267563,.7f+i*.12f));
        }else{
            int base=t[3]==1?0xe88a28:x<0?0x669c38:0x86b735;
            if(far){m.mat=LEAF;m.oval(0,5,0,3.5f,2.9f,3.55f,6,base);}
            else{
                for(int i=0;i<6;i++){
                    float a=i*2.4f,dx=cos(a),dz=sin(a),h=4.46f+1.45f*rnd();
                    m.mat=WOOD;m.beam(0,2+i*.26f,0,dx*2,h,dz*2,.21f,.078f,5,0x6a4830);
                    m.beam(0,1,0,dx*1.07f,-.2f,dz*1.07f,.23f,.16f,5,0x654130);
                    m.mat=LEAF;
                    m.oval(dx*2,h+.21f,dz*2,2.11f,1.55f,2.06f,8,tint(base,.77f+.24f*rnd()));
                    m.oval(dx*2.52f,h+.95f,dz*2.52f,1.38f,1.03f,1.27f,6,tint(base,1.04f+.16f*rnd()));
                    // Small sprays break the edge of each crown, without alpha overdraw.
                    for(int j=0;j<20;j++){
                        float b=j*2.4f,px=dx*2+cos(b)*1.94f,pz=dz*2+sin(b)*1.94f,py=h+sin(b*5)*.49f;
                        float vx=cos(b*2)*.34f,vz=sin(b*2)*.34f;
                        int leaf=tint(base,1.12f+.17f*cos(b*5));
                        m.quad(px-vx,py,pz-vz,px,py+.26f,pz,px+vx,py-.05f,pz+vz,px+.16f,py-.42f,pz-.11f,leaf);
                    }
                }
                m.oval(0,6.17f,0,2.89f,2.17f,2.79f,8,tint(base,1.14f));
            }
        }
        m.reset();
    }
    void horizon(Mesh m){
        for(int i=0;i<58;i++){
            float a=TAU*i/58,r=78+52*rnd(),x=r*sin(a),z=r*cos(a),h=15+rnd()*40,w=12+rnd()*18;
            float peak=x+(rnd()-.5f)*w;
            for(int k=0;k<9;k++){
                float u=TAU*k/9,v=u+TAU/9;
                float ax=x+w*cos(u),az=z+w*sin(u),bx=x+w*cos(v),bz=z+w*sin(v);
                m.tri(ax,-5,az,bx,-5,bz,peak,h,z,k%2==0?0x7286a1:0x72819b);
                float q=.14f+.16f*rnd(),b=.21f;
                if(h>30)m.tri(peak+(ax-peak)*q,h-(h+5)*q,az*q+z*(1-q),peak+(bx-peak)*b,h-(h+5)*b,bz*b+z*(1-b),peak,h+.22f,z,0xf5f2eb);
            }
        }
        m.mat=Mesh.STONE;
        m.pillar(-8,-2,-60,18,11,12,16,0x798681);
        m.box(-8,12,-60,17,7,9,0xcac1b2);
        for(int i=0;i<8;i++){
            float x=-8+cos(i*2.4)*9,z=-64+sin(i*2.4)*6,h=i==0?22:14+6*rnd(),r=i==0?2.7f:1.75f;
            m.pillar(x,8,z,r,r,h-8,10,0xeee0ca);m.pillar(x,h-1,z,r*1.14f,r*1.13f,1.25f,10,ROCK);
            m.pillar(x,h,z,r*1.5f,.04f,r*3.4f,10,0x315579);
            m.pillar(x,h+r*3.4f,z,.08f,.06f,1.94f,5,BRASS);
            m.tri(x,h+r*3.4f+1.9f,z,x,h+r*3.4f+.5f,z,x+3.2f,h+r*3.4f+1,z,0xba3739);
        }
        m.reset();
    }
}
