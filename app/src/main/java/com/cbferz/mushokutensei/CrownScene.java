package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Reign.*;

/** All landscape coordinates are also used by Reign.solid and Vault.solid. */
final class CrownScene {
    static final int IVORY=0xf6d8b3,BRASS=0xe6a24e,NIGHT=0x263344,FROST=0x63ffe4;
    static final int[] ROOF={0x355d92,0x297967,0xbb5530,0x49385a};
    static final int[] STONEWORK={0xe4caa7,0xcddec1,0xe68854,0x645771};
    static final int[] FOLIAGE={0x81a446,0xe383a6,0xc5781c,0xa43832};
    static final int[] S=Actors.SIDES;
    static void flag(Mesh m,float x,float y,float z,float k,int color,float t){
        m.mat=STEEL;m.pillar(x,y,z,.043f*k,.033f*k,k*2.7f,5,BRASS);
        for(int i=0;i<8;i++){
            float u=i*.22f,v=u+.22f,w=.22f*sin(t*3-3*u+x)*u,b=.22f*sin(t*3-3*v+x)*v;
            m.mat=PLAIN;
            m.quad(x+u*k,y+(2.6f+w*.28f)*k,z+w*k,x+v*k,y+(2.6f+b*.28f)*k,z+b*k,
                x+v*k,y+(1.46f+.22f*v+b*.28f)*k,z+b*k,x+u*k,y+(1.46f+.22f*u+w*.28f)*k,z+w*k,i==2||i==7?BRASS:color);
        }
    }
    static void spire(Mesh m,float x,float y,float z,float k,int town,int owner,float t){
        m.frame(x,y,z,0,k);int c=STONEWORK[town];
        m.mat=STONE;m.pillar(0,0,0,1.75f,1.38f,8,10,c);m.pillar(0,7,0,1.43f,1.84f,1,10,c);
        m.mat=STEEL;
        for(int j=0;j<3;j++)m.pillar(0,6+j,0,1.61f+j*.14f,1.61f+j*.14f,.15f,10,BRASS);
        for(int i=0;i<10;i++){
            float a=TAU*(i+.5f)/10;
            m.mat=LAMP;m.pillar(1.43f*sin(a),4.32f,1.43f*cos(a),.18f,.12f,1.39f,5,0xffbb4a);
            m.mat=STONE;m.box(1.54f*sin(a),8.36f,1.54f*cos(a),.55f,.81f,.5f,c);
        }
        m.mat=TILE;
        if(town==2){m.oval(0,8.35f,0,1.8f,1.84f,1.8f,10,BRASS);m.pillar(0,9.5f,0,.58f,0,2.1f,8,BRASS);}
        else{
            m.pillar(0,8,0,1.97f,.46f,3.8f,10,ROOF[town]);m.pillar(0,11.3f,0,.95f,0,2.36f,10,ROOF[town]);
            m.mat=STEEL;m.pillar(0,10.96f,0,.87f,.82f,.16f,10,BRASS);
        }
        flag(m,0,town==2?10:12.89f,0,1.3f,FLAG[owner],t+x);
        m.reset();
    }
    static void cottage(Mesh m,Game g,int i,int town){
        Reign r=g.realm;float[] p=HOMES19[i];
        m.frame(p[0],0,p[1],p[0]<0?PI/2:-PI/2,1);
        m.mat=STONE;
        if(!r.alive(i)){
            for(int j=0;j<16;j++)m.box(2.24f*sin(j*6.86),.24f,1.86f*cos(j*3),.82f,.5f+.42f*sin(j*5),.72f,0x6a5a58);
            m.reset();return;
        }
        int wall=STONEWORK[town],roof=ROOF[town];float h=i%3==0?5.1f:3.72f;
        m.box(0,.42f,0,4.52f,.84f,5.27f,wall);m.mat=PLASTER;m.box(0,h/2+.24f,0,4.3f,h,5,wall);
        m.mat=WOOD;m.box(0,1.07f,2.53f,1.18f,2.15f,.14f,0x6d3926);
        for(int n=-2;n<=2;n++)m.box(n*1.04f,h/2,2.55f,.15f,h,.13f,0x543332);
        for(int s:S){
            m.mat=WOOD;m.box(s*2.14f,h/2,0,.16f,h,.18f,0x633f32);
            m.box(0,s==1?h:h*.62f,0,4.61f,.22f,5.32f,0x503634);
            for(int n=0;n<2;n++){
                m.mat=LAMP;m.box(s*1.51f,1.72f+n*1.43f,2.531f,.69f,.91f,.097f,n==0?0xffbe6a:0x9bd5c5);
                m.mat=WOOD;m.box(s*1.51f,1.72f+n*1.43f,2.61f,.056f,.94f,.066f,NIGHT);
                m.box(s*1.51f,1.72f+n*1.43f,2.61f,.71f,.056f,.066f,NIGHT);
            }
            m.mat=TILE;
            m.quad(0,h+2.42f,-2.91f,s*2.71f,h,-2.91f,s*2.71f,h,2.91f,0,h+2.42f,2.91f,roof);
            m.mat=PLASTER;m.tri(-2.51f,h,2.57f*s,2.51f,h,2.57f*s,0,h+2.42f,2.57f*s,wall);
            m.mat=WOOD;m.beam(0,h+2.42f,2.91f,s*2.74f,h,2.91f,.12f,.09f,5,0x683728);
            m.box(s*1.68f,1.19f,3.29f,.08f,2.38f,.08f,NIGHT);
        }
        if(town==2){m.mat=STEEL;m.oval(0,h+1.5f,0,2,1.91f,2,10,BRASS);}
        m.mat=PLAIN;
        for(int n=0;n<7;n++){
            float x=n*.49f-1.715f;
            m.quad(x,2.65f,2.61f,x+.49f,2.65f,2.61f,x+.49f,2.24f,3.46f,x,2.24f,3.46f,n%2==0?FLAG[town]:IVORY);
        }
        m.mat=LAMP;m.oval(0,h+.89f,2.62f,.34f,.34f,.12f,8,BRASS);m.reset();
    }
    static void ridge(Mesh m,Game g,int town){
        for(int i=0;i<31;i++){
            float a=i*TAU/31,x=sin(a)*49,z=cos(a)*49,h=11+7*sin(31.52*i)+6*cos(i*24);
            m.mat=CLIFF;m.pillar(x,-4,z,15,.8f,h+4,7,town==2?0xb9703e:town==3?0x483e53:0x74848e);
            if(town<2&&h>12)m.pillar(x,h*.71f,z,5.2f,.34f,h*.34f,7,0xe7e6ec);
        }
        if(town==3){
            m.mat=CLIFF;m.pillar(-15,-4,-41,18,4,27,12,0x423340);
            m.mat=EMBER;m.pillar(-15,22.9f,-41,4.5f,3,.59f,12,0xff4720);
            for(int i=0;i<28;i++){
                float h=(g.time*2+i*.81f)%9;
                m.beam(-15+sin(i*4)*h*.4f,23+h,-39,-15+sin(i*4)*h*.4f,23.24f+h,-39,.12f,0,4,0xff952d);
            }
        }
    }
    static void gate(Mesh m,Game g,float z,int town,boolean closed,int owner){
        for(int s:S){
            m.mat=STONE;m.box(13.45f*s,2.54f,z,21.5f,5.1f,1.3f,STONEWORK[town]);
            m.box(13.45f*s,5.13f,z,21.5f,.42f,1.56f,STONEWORK[town]);
            for(int i=0;i<12;i++)m.box(s*(3.28f+i*1.79f),5.73f,z,.87f,.94f,1.4f,STONEWORK[town]);
            spire(m,4.6f*s,0,z,1.08f,town,owner,g.time);
            if(closed){
                m.mat=WOOD;m.box(1.36f*s,2.17f,z,2.72f,4.34f,.64f,0x6b4030);
                m.mat=STEEL;
                for(int i=0;i<3;i++)m.box(1.36f*s,.53f+i*1.45f,z+.34f,2.74f,.24f,.13f,NIGHT);
                m.oval(.48f*s,2,z+.43f,.145f,.23f,.16f,7,BRASS);
            }
            m.mat=PLAIN;
            m.box(7.5f*s,3.69f,z+.77f,1.53f,3.17f,.09f,FLAG[owner]);
            m.tri(7.5f*s-.77f,2.12f,z+.84f,7.5f*s+.77f,2.12f,z+.84f,7.5f*s,1.26f,z+.89f,FLAG[owner]);
            m.mat=STEEL;
            for(int a:S)m.beam(7.5f*s,4.69f,z+.86f,7.5f*s+.46f*a,3.77f,z+.86f,.08f,.055f,4,BRASS);
        }
        m.mat=STONE;m.box(0,5.3f,z,6.3f,2.1f,1.45f,STONEWORK[town]);
        m.mat=TILE;m.pillar(0,6.22f,z,3.38f,.74f,1.83f,6,ROOF[town]);
        m.mat=STEEL;m.oval(0,5.18f,z+.84f,.72f,.72f,.12f,12,BRASS);
        m.mat=GLOW;m.oval(0,5.18f,z+.98f,.38f,.49f,.07f,8,town==3?0xff5322:FROST);m.reset();
    }
    static void tree(Mesh m,Game g,int i,int town){
        Reign r=g.realm;float[] p=GROVE[i];
        m.frame(p[0],0,p[1],i*.4f,.94f+.12f*sin(i*8));m.mat=BARK;
        if(!r.tree(i)){m.pillar(0,0,0,.28f,.22f,.43f,6,0x443329);m.reset();return;}
        m.pillar(0,0,0,.29f,.16f,3.86f,7,0x705038);
        int color=FOLIAGE[town];
        for(int n=0;n<(g.detail?9:5);n++){
            float u=sin(n*2.4)*1.51f,v=cos(n*2.4)*1.51f,h=3.19f+n*.26f;
            m.mat=BARK;m.beam(0,2+n*.14f,0,u,h,v,.114f,.041f,5,0x6c4832);
            m.mat=LEAF;m.oval(u,h,v,1.58f,1.08f,1.49f,6,tint(color,.73f+.046f*n));
            if(r.fire[i]>0){m.mat=EMBER;m.beam(u*.68f,h-1,v*.68f,u,h+1+sin(g.time*8+n),v,.57f,0,6,0xff5d18);}
        }
        m.reset();
    }
    static void landmarks(Mesh m,Game g,int town){
        float t=g.time;
        for(int s:S){
            if(town==1){
                // High branches form a vaulted avenue. Hanging lanterns move out of phase.
                for(int i=0;i<3;i++){
                    float z=3-5.5f*i;
                    for(int n=0;n<12;n++){
                        float a=n*PI/24,b=a+PI/24;
                        m.mat=BARK;m.beam(5*s*cos(a),6.6f*sin(a),z,5*s*cos(b),6.6f*sin(b),z,.37f-n*.021f,.34f-n*.021f,7,0x885631);
                        if(n>4){
                            m.mat=LEAF;m.oval(5*s*cos(a),6.6f*sin(a)+.21f,z,.9f,.53f,.91f,6,0xff87a6);
                        }
                    }
                    float x=s*2.9f+.12f*sin(t+i);
                    m.mat=STEEL;m.beam(s*3,5.3f,z,x,3.8f,z,.024f,.024f,4,BRASS);
                    m.mat=EMBER;m.oval(x,3.72f,z,.19f,.32f,.19f,7,0x59efea);
                }
            }
            if(town==2){
                for(int i=0;i<7;i++){
                    float z=7-i*2.9f,h=4.4f+.41f*sin(i+t);
                    m.mat=PLAIN;
                    for(int j=0;j<7;j++){
                        float u=j*.82f,v=u+.82f,a=h+.056f*u*u,b=h+.056f*v*v;
                        m.quad(s*u,a,z,s*v,b,z,s*v,b+.23f,z-1.6f,s*u,a+.23f,z-1.6f,i%2==0?0xc84327:0xf9bd57);
                    }
                    m.mat=STEEL;m.beam(s*5.7f,0,z,s*5.7f,6.6f,z,.086f,.056f,6,BRASS);
                }
                for(int i=0;i<5;i++){
                    m.mat=PLAIN;m.oval(s*(4.1f+i*.32f),.41f,7.8f,.29f,.42f,.31f,8,0xc45c38);
                }
            }
            if(town==3){
                for(int i=0;i<4;i++){
                    float x=s*(4.2f+.5f*sin(i*9)),z=7-i*6;
                    m.mat=CLIFF;m.beam(x,0,z,x*.66f,4.4f+i,z,.92f,.008f,5,0x322c40);
                    m.mat=EMBER;m.beam(x,.12f,z+.74f,x*.69f,3.8f+i,z+.15f,.063f,.018f,4,0xff5711);
                    for(int n=0;n<6;n++){
                        float a=(n*.33f+t*.42f)%1;
                        m.oval(x+.53f*sin(n*34+t),a*4,z+.51f*cos(n*9),.056f,.118f,.057f,4,BRASS);
                    }
                }
            }
            if(town==0)for(int i=0;i<3;i++){
                float x=s*3.93f,z=8-i*8;
                m.mat=STEEL;m.pillar(x,0,z,.083f,.073f,3.51f,7,NIGHT);
                m.beam(x,3.49f,z,x-s*.89f,3.24f,z,.06f,.042f,6,BRASS);
                m.mat=LAMP;m.oval(x-s*.84f,2.96f,z,.19f,.3f,.19f,6,0xffb345);
                flag(m,x,.1f,z,1,FLAG[0],t);
            }
        }
        if(g.detail&&town>0)for(int n=0;n<112;n++){
            float u=sin(43*n+t*.24f)*8,z=cos(n*7.9)*14,h=(122+n*.52f-t*.64f%100)%9;
            m.mat=town==3?EMBER:PLAIN;
            m.tri(u,h,z,u+.06f,h+.053f,z,u+.088f,h-.025f,z+.059f,town==1?0xffaac5:town==2?IVORY:0xff9a32);
        }
        m.reset();
    }
    static void city(Mesh m,Game g){
        Reign r=g.realm;int k=r.country;
        ridge(m,g,k);
        landmarks(m,g,k);
        m.mat=GROUND;m.box(0,-.52f,-10.05f,60,1.04f,40.1f,0x6d9163);m.box(0,-.52f,22,60,1.04f,16.4f,0x70ac5e);
        m.mat=r.freeze>0?STEEL:WATER;m.box(0,r.freeze>0?-.048f:-.17f,11.9f,58,.09f,3.82f,r.freeze>0?0x93dfff:0x2a667e);
        m.mat=WOOD;
        for(int i=0;i<14;i++)m.box(0,-.093f,9.75f+i*.33f,4.72f,.24f,.31f,i%2==0?0xbc8a58:0xb9844b);
        for(int s:S){
            m.mat=WOOD;m.box(2.27f*s,.64f,11.9f,.09f,.1f,4.23f,NIGHT);
            for(int i=0;i<3;i++){
                m.mat=WOOD;m.pillar(2.27f*s,0,9.8f+i*2.11f,.14f,.101f,.89f,6,NIGHT);
                m.mat=LAMP;m.oval(2.27f*s,.97f,9.8f+i*2.11f,.15f,.19f,.15f,6,0xffab43);
            }
            for(int i=0;i<4;i++)spire(m,s*(10+4*i),0,-24+i%2,1.2f+.31f*cos(i*9+s),k,r.owner[k],g.time);
            for(int i=0;i<2;i++){
                m.mat=STONE;m.box(24*s,1.3f,14*(2*i-1),.7f,2.6f,21,STONEWORK[k]);
                flag(m,23*s,0,(2*i-1)*3,1.5f,FLAG[k^1],g.time);
            }
        }
        spire(m,0,0,-23,1.89f,k,r.owner[k],g.time);
        gate(m,g,-17,k,true,r.owner[k]);
        for(int i=0;i<8;i++)cottage(m,g,i,k);
        if(r.home==k&&r.lot==3&&r.alive(0)){
            for(int s:S)spire(m,-9,0,7+s*1.58f,.67f,k,4,g.time);
            flag(m,-7,4.9f,7,1.12f,FLAG[4],g.time);
        }
        for(int i=0;i<GROVE.length;i++)tree(m,g,i,k);
        if(!r.sleeping())for(Valley.Site p:r.locals)if(len(p.x-g.x,p.z-g.z)<22)Actors.villager(m,p,g.time,len(p.x-g.x,p.z-g.z)<6);
        if(!r.sleeping())for(int i=0;i<2;i++){
            Valley.Site p=r.locals[i];m.mat=GLOW;m.oval(p.x,2.23f+.12f*sin(g.time*3+i),p.z,.073f,.161f,.073f,5,BRASS);
        }
        if(g.detail)for(int i=0;i<(g.ultra?510:140);i++){
            float x=sin(i*2.4)*19,z=cos(i*2.4)*18;
            if(Math.abs(x)<4||Math.abs(z-12)<2)continue;
            m.mat=GRASS;m.tri(x-.1f,0,z,x+.1f,0,z,x+.08f,.32f,z+.07f,FOLIAGE[k]);
            if(i%3==0){m.mat=PLAIN;m.oval(x,.32f,z,.07f,.05f,.06f,4,IVORY);}
        }
        m.reset();
    }
    static void hall(Mesh m,Game g){
        Reign r=g.realm;
        m.mat=FLOOR;m.box(0,-.15f,0,38,.3f,38,0x9b9ba0);
        if(r.area()==CRYPT){
            Vault v=r.vault;int color=Grimoire.COLOR[r.monster];
            m.mat=STONE;m.box(0,5.86f,0,36,.24f,36,0x323346);
            for(int i=0;i<v.count;i++){
                float[] p=v.walls[i];m.mat=STONE;m.box(p[0],2.96f,p[1],p[2]*2,6,p[3]*2,0x706582);
                m.mat=STEEL;m.box(p[0],.47f,p[1],p[2]*2+.07f,.11f,p[3]*2+.07f,0x9f7753);
                if(len(p[0]-g.x,p[1]-g.z)>14)continue;
                m.mat=STONE;m.pillar(p[0],0,p[1],.48f,.4f,5.1f,7,0x938292);
                m.mat=EMBER;m.pillar(p[0],1.7f,p[1],.51f,.51f,.24f,7,color);
            }
            Effects.glyph(m,Vault.x(v.goal),Vault.z(v.goal),2.73f,g.time*.24f,BRASS,true);
        }else if(r.area()==GAOL){
            for(int s:S){m.mat=STONE;m.box(s*7,3,0,.31f,6,14,0x55495e);m.box(0,3,s*7,14,6,.31f,0x55495e);}
            m.mat=STEEL;for(int i=-14;i<=14;i++)if(!r.escape||Math.abs(i)>2)m.pillar(i*.5f,0,0,.08f,.08f,6,7,NIGHT);
            if(!r.escape){m.mat=EMBER;m.ring(-5,.05f,3,1,.062f,18,BRASS);m.pillar(-5,.36f,3,.13f,.069f,.52f,6,BRASS);}
        }else{
            ridge(m,g,0);
            for(int s:S)for(int i=-3;i<=3;i++){
                m.mat=STONE;m.pillar(s*8,0,i*6,.63f,.44f,7.2f,10,IVORY);
                for(int k=0;k<4;k++){m.mat=STEEL;m.pillar(s*8,k*2,i*6,.71f,.71f,.16f,10,BRASS);}
                m.mat=STONE;m.beam(s*8,7.2f,i*6,0,10,i*6,.48f,.22f,7,IVORY);
                flag(m,8*s,4.3f,i*6,1,FLAG[0],g.time);
                if(i%2==0)spire(m,15*s,0,i*6,.99f,1,0,g.time);
            }
            gate(m,g,-18,0,true,0);
            for(int i=0;i<4;i++)Effects.glyph(m,0,0,2+i*1.46f,g.time*(i%2==1?.06f:-.1f),i%2==1?BRASS:FROST,i==3);
        }
        m.reset();
    }

    static void guard(Mesh m,float x,float y,float z,float a,float k,float t,int cloth,int armor,float swing){
        if(m.cast!=null){m.cast.soldier(m,x,y,z,a,k,t,cloth,armor,swing);return;}
        m.frame(x,y,z,a,k);
        for(int s:S){
            float q=.34f*sin(t*6)*s;
            m.mat=STEEL;m.beam(s*.16f,.86f,0,s*.18f,.46f,.14f+q*.5f,.14f,.12f,6,armor);
            m.beam(s*.18f,.46f,.14f+q*.5f,s*.2f,.09f,q,.115f,.09f,6,NIGHT);
            m.box(s*.2f,.08f,q+.07f,.19f,.17f,.31f,NIGHT);
            m.oval(s*.34f,1.3f,0,.19f,.18f,.21f,6,armor);
            m.beam(s*.31f,1.27f,0,s*.4f,1.03f+swing*.32f,.34f,.134f,.09f,6,NIGHT);
        }
        m.mat=PLAIN;m.pillar(0,.51f,0,.36f,.25f,.42f,8,cloth);
        m.mat=STEEL;m.pillar(0,.86f,0,.21f,.36f,.53f,8,armor);
        m.pillar(0,.89f,0,.28f,.28f,.083f,8,BRASS);
        m.oval(0,1.59f,0,.235f,.29f,.22f,8,armor);m.box(0,1.62f,.208f,.39f,.104f,.044f,NIGHT);
        m.box(0,1.59f,.24f,.044f,.36f,.046f,BRASS);
        m.oval(.37f,1,.41f,.34f,.49f,.096f,8,cloth);m.box(.37f,1,.52f,.062f,.73f,.046f,BRASS);
        m.box(.37f,1.1f,.52f,.52f,.067f,.046f,BRASS);
        m.beam(-.4f,1.03f+swing*.32f,.34f,-.58f,1.24f+swing,.99f,.056f,.062f,5,IVORY);
        m.beam(-.58f,1.24f+swing,.99f,-.64f,1.38f+swing*1.21f,1.49f,.073f,0,5,IVORY);
        m.mat=GLOW;m.box(0,1.62f,.236f,.26f,.038f,.04f,cloth==FLAG[4]?FROST:0xff6833);m.reset();
    }
    static void siege(Mesh m,Game g){
        Reign r=g.realm;int k=r.select;ridge(m,g,k);
        m.mat=GROUND;m.box(0,-.2f,0,63,.4f,63,0xad875a);
        gate(m,g,-2,k,r.gate>0,r.owner[k]);
        for(int i=-3;i<=3;i++)spire(m,i*5.7f,0,-18,1.52f+.42f*sin(i*9.34+2),k,r.owner[k],g.time);
        for(int s:S){
            for(int i=0;i<6;i++)flag(m,s*(6+i*.74f),0,3+i*3,1.54f,FLAG[4],g.time);
            m.mat=STONE;m.box(24*s,1.7f,0,1,3.4f,48,STONEWORK[k]);
            for(int i=0;i<5;i++){
                m.mat=WOOD;m.box(s*10,.42f,i*4,2,.8f,1.22f,0x56372d);
                m.mat=EMBER;for(int u=0;u<7;u++)m.beam(s*10+.68f*sin(u),.75f,i*4+.4f*cos(u),s*10,1.86f+.61f*sin(u+g.time*6),i*4,.24f,0,4,0xff6423);
            }
        }
        if(r.allyHealth>0)for(int i=0;i<r.forces();i++){
            float z=r.soldiers[i];
            float funnel=1-ease((Math.abs(z+2)-1)/2.8f);
            float x=(i%2==0?1:-1)*(2.78f-1.6f*funnel+i/2*(1.17f-.69f*funnel));
            float forward=(z-g.z)*cos(g.yaw)-(x-g.x)*sin(g.yaw);
            float side=(x-g.x)*cos(g.yaw)+(z-g.z)*sin(g.yaw);
            if(forward>0&&forward<g.zoom+.4f&&Math.abs(side)<.78f+.28f*forward)continue;
            guard(m,x,0,z,PI,1,g.time+i,FLAG[4],0xa7b7c9,sat(1-r.volley));
        }
    }
    static void ocean(Mesh m,Game g){
        m.mat=WATER;m.box(0,-.26f,0,155,.34f,155,0x347898);Isles.boat(m,g);
        for(int i=0;i<18;i++){
            float x=cos(i*2.39f)*55,z=sin(i*2.39f)*55;
            m.mat=CLIFF;m.pillar(x,-4,z,10,3,13+7*cos(i*27),8,0x4c676d);
            if(i%4==0)spire(m,x,4,z,1.24f,1,1,g.time);
        }
        m.reset();
    }
    static void draw(Mesh m,Game g){
        Reign r=g.realm;float t=g.time;
        if(r.city())city(m,g);
        else if(r.area()==SIEGE)siege(m,g);
        else if(r.area()==SEA)ocean(m,g);
        else hall(m,g);
        for(Game.Fox f:g.foxes)if(f.hp>0){
            boolean boss=g.foxes[0]==f&&!r.city();int k=r.monster;
            float y=g.floor(f.x,f.z);
            if(boss&&(r.area()==SEA||r.area()==CRYPT&&k==4))Isles.whale(m,f.x,1,f.z,f.angle,.88f,t,false);
            else if(boss&&r.area()==CRYPT&&k==0)Isles.dragon(m,f.x,1.4f,f.z,f.angle,.82f,t,0xa2332a);
            else if(r.city()&&f.species==0){
                Actors.fox(m,f,t);m.frame(f.x,y,f.z,f.angle,1);
                for(int s:S)m.beam(.14f*s,.81f,.42f,.38f*s,1.41f,.12f,.064f,.01f,5,IVORY);m.reset();
            }else if(r.area()==COLLEGE||boss&&r.area()==CRYPT&&k%2==1)Isles.sentinel(m,g,f,t);
            else{
                if(r.area()==SEA){m.mat=WOOD;m.oval(f.x,.13f,f.z,1.09f,.42f,2,7,0x6a4132);y=.49f;}
                guard(m,f.x,y,f.z,f.angle,boss?1.39f:1,t*sat(f.speed),r.area()==SIEGE?FLAG[r.owner[r.select]]:0x9a3428,
                    f.hurt>0?0xff906b:f.plate>0?0x8597ae:0x635260,f.wind>0?sat(1-f.wind):0);
            }
            if(r.area()==CRYPT&&boss){
                int c=Grimoire.COLOR[k];m.mat=GLOW;
                for(int n=0;n<3+k;n++){
                    float a=TAU*n/(3+k)+t;
                    m.oval(f.x+cos(a),2.74f+.22f*sin(t*3+a),f.z+sin(a),.067f,.167f,.067f,5,c);
                }
                if(r.skillTime>0||r.storm>0||r.hot>0)Effects.glyph(m,f.x,f.z,2.4f,t,c,true);
            }
            m.reset();
        }
    }
    static void room(Mesh m,Game g){
        Reign r=g.realm;if(g.j.view<CITY)return;
        boolean home=g.j.view==CITY+r.home&&r.houseDoor==0;
        int n=home?r.furniture:r.houseDoor%4,c=home?Arts.DYE[r.seat]:FLAG[g.j.view-CITY];
        m.mat=PLAIN;m.box(0,.014f,0,4.14f,.03f,5.63f,c);
        m.mat=STEEL;m.ring(0,.041f,0,1.82f,.066f,36,BRASS);
        for(int s:S){
            float x=2.3f*s,z=n%2==0?0:1.55f;
            if(n>=2){x=1.1f*s;z=1.9f;}
            m.mat=WOOD;m.box(x,.46f,z,.8f,.17f,.8f,c);m.box(x,.82f,z+.31f,.8f,.99f,.12f,c);
            for(int u:S)m.box(x+.26f*u,.23f,z,.12f,.46f,.61f,NIGHT);
            m.mat=PLAIN;m.box(3.84f*s,3,-5.7f,1.2f,3.7f,.06f,c);
        }
        if(home&&r.lot>=2){
            m.mat=STONE;m.box(4,1,-2,2,2,2,0x635455);
            m.mat=EMBER;m.oval(4,2,-2,.66f,.32f,.63f,8,0xff6830);
            if(r.lot==3)for(int i=0;i<4;i++){m.mat=STEEL;m.pillar(0,1.51f+i*.19f,-.2f,.44f-i*.082f,.42f-i*.082f,.13f,8,BRASS);}
        }
        m.reset();
    }
    static void extra(Mesh m,Game g){
        Arts a=g.art;Reign r=g.realm;
        if(g.j.area==Journey.HALL)room(m,g);
        if(r.companion>=0&&g.j.command!=2){
            Valley.Site p=r.escort;p.x=g.x+1.47f*cos(g.yaw);p.z=g.z+1.47f*sin(g.yaw);
            p.heading=g.facing;p.walk=g.pace;p.phase=g.stride;
            if(!g.blocked(p.x,p.z,.18f))Actors.villager(m,p,g.time,true);
        }
        if(a.raise>0)for(int n=0;n<a.undead;n++)guard(m,g.x+1.5f*sin(n*1.57),g.y,g.z+1.5f*cos(n*1.57),g.facing,.79f,g.time,0x298269,0x48585c,0);
        if(a.portal)Effects.glyph(m,a.portalX,a.portalZ,1.48f,g.time,FROST,true);
        if(a.sigil>0)Effects.glyph(m,g.x,g.z,2.71f,g.time,Grimoire.COLOR[g.battle.current().school],true);
        if(g.detail&&(g.weather==2||g.j.season==3||g.j.area==Journey.ICE||r.wet(g.x,g.z)))for(float[] p:a.steps)if(p[3]>0){
            float x=p[0],z=p[1],h=g.floor(x,z)+.027f;
            m.frame(x,h,z,p[2],1);m.mat=PLAIN;
            if(r.wet(x,z)&&r.freeze<=0)m.ring(0,.28f,0,.21f+(7-p[3])*.13f,.016f,12,0x85d7df);
            else m.oval(p[4],0,0,.078f,.012f,.154f,6,g.weather==2?0x463c35:0x859aaa);
        }
        m.reset();
    }
}
