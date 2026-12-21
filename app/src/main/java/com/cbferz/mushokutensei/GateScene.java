package com.cbferz.mushokutensei;

import java.util.Random;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Gates.*;

/** Static landmark geometry is uploaded once per destination, creatures animate separately. */
final class GateScene {
    static final int[] LIGHT={0x66ffe0,0x71d9ff,0xffcb55,0xff5d23};
    static final int[] WALL={0xa2ae92,0xa9d0ec,0xffb56b,0x695466};
    static final int[] MOUNTAIN={0x486766,0xc3e7ff,0xba6454,0x4b3147};
    static final int[] TRIM={0xca9751,0xbfecff,0xffda73,0xde6635};
    static final int[] SIGN={-1,1};
    static boolean solid(Gates a,float x,float z,float r){
        for(int p=1;p<=4;p++)for(int s:SIGN){
            float d=p==4?5.8f:4.65f;
            if(len(x-a.x(p)-s*d,z-a.z(p))<(p==4?1.06f:.56f)+r)return true;
        }
        for(int i=0;i<18;i++){
            float v=36-i*4.5f;
            if(Math.abs(z-v)<1.17f+r&&len(x-sideX(a,i,v),z-v)<.72f+r)return true;
        }
        return false;
    }
    static float sideX(Gates a,int i,float z){
        return Trail.road(a.id,z)+(i%2==0?1:-1)*(8+2.6f*sin(i*7.7+a.id));
    }
    static void bake(Mesh m,Game g){
        Gates a=g.gates;int c=a.zone();m.reset();m.game=g;
        Random r=new Random(731+a.id);
        m.mat=19;
        for(int x=-56;x<56;x++)for(int z=-56;z<56;z++){
            float y=g.floor(x,z),b=g.floor(x+1,z),d=g.floor(x,z+1),f=g.floor(x+1,z+1);
            m.quad(x,y,z,x,d,z+1,x+1,f,z+1,x+1,b,z,0xffffff);
        }
        for(int i=0;i<62;i++){
            float angle=TAU*i/62,dist=61+r.nextFloat()*17;
            float x=sin(angle)*dist,z=cos(angle)*dist;
            float ht=9+r.nextFloat()*(c==2?13:29);
            m.mat=CLIFF;
            m.beam(x,-6,z,x+sin(7*i)*6,ht,z+cos(4*i)*5,13,c==2?7:1,7,tint(MOUNTAIN[c],.68f+r.nextFloat()*.52f));
            if(c==1)m.pillar(x,ht*.55f,z,7,.1f,ht*.55f,7,0xf4faff);
            if(i%4==0&&c!=0)tower(m,x,ht-1,z,.65f+r.nextFloat()*.74f,c);
        }
        for(int i=0;i<18;i++){
            float z=36-i*4.5f,x=sideX(a,i,z);
            landmark(m,a,x,g.floor(x,z),z,.9f+r.nextFloat()*.5f,i);
        }
        for(int i=0;i<182;i++){
            float x=r.nextFloat()*108-54,z=r.nextFloat()*108-54;
            if(Math.abs(x-Trail.road(a.id,z))<10||len(x-a.cacheX(),z-a.cacheZ())<4)continue;
            float y=g.floor(x,z);
            if(Math.abs(x)<49&&Math.abs(z)<49){
                m.mat=CLIFF;
                m.pillar(x,y-.27f,z,.4f+r.nextFloat()*.73f,.16f,r.nextFloat()*.63f+.21f,5,MOUNTAIN[c]);
                if(i%3==0&&c==0)tree(m,x,y,z,1.3f+r.nextFloat(),i,false);
                else if(i%4==1&&c!=0)crystals(m,x,y,z,.58f,c);
            }else if(c==0)tree(m,x,y,z,2+r.nextFloat(),i,true);
            else if(i%2==0)tower(m,x,y,z,1+r.nextFloat(),c);
        }
        for(int i=0;i<1850;i++){
            float z=r.nextFloat()*95-48,x=Trail.road(a.id,z)+(r.nextBoolean()?1:-1)*(2.18f+r.nextFloat()*13);
            float y=g.floor(x,z)-.06f;
            if(c==0){
                m.mat=GRASS;
                float ht=.17f+r.nextFloat()*.42f;
                for(int s:SIGN)m.tri(x-.08f,y,z,x+.08f,y,z+.04f*s,x+.12f*s,y+ht,z+.16f*s,i%3==0?0x94bb40:0x5ca054);
                if(i%5==1){m.mat=i%10==1?GLOW:PLAIN;m.oval(x,y+ht-.04f,z,.082f,.064f,.078f,4,i%10==1?0xffbc47:0xf8ffd5);}
            }else{
                m.mat=c==1&&i%7==0?STEEL:CLIFF;
                float v=.08f+r.nextFloat()*.18f;
                m.tri(x-v,y,z,x+v,y,z+.07f,x+v*.54f,y+v*(c==1?2:1),z+.11f,i%6==0?WALL[c]:MOUNTAIN[c]);
            }
        }
        for(int p=1;p<=4;p++){
            float x=a.x(p),z=a.z(p),y=g.floor(x,z);
            for(int s:SIGN){
                float u=x+s*(p==4?5.8f:4.65f);
                tower(m,u,g.floor(u,z),z,p==4?1.32f:.64f,c);
            }
            if(p==4||a.type()==RACE){
                m.frame(x,y,z,0,p==4?1.72f:1.04f);
                arch(m,c);m.reset();
            }
            if(p<4&&a.type()!=RACE){
                m.mat=STONE;m.pillar(x,y-.13f,z,.93f,.78f,.36f,12,WALL[c]);
                m.mat=STEEL;m.pillar(x,y+.21f,z,.77f,.76f,.07f,12,TRIM[c]);
                m.mat=STONE;m.pillar(x,y+.28f,z,.61f,.41f,.36f,8,MOUNTAIN[c]);
            }
        }
        for(int i=0;i<7;i++){
            float x=a.x(4)+(i-3)*6,z=-49-Math.abs(i-3);
            tower(m,x,g.floor(x,z)-1,z,(4-Math.abs(i-3)*.65f)*(1+(a.id%4)*.06f),c);
        }
        m.reset();
    }
    static void landmark(Mesh m,Gates a,float x,float y,float z,float k,int i){
        switch(a.zone()){
            case 0: tree(m,x,y,z,k,i,true);break;
            case 1: crystals(m,x,y,z,1.24f*k,1);break;
            case 2:
                m.mat=STONE;m.pillar(x,y-.3f,z,.87f,.52f,7*k,4,0xfac37d);
                m.mat=STEEL;m.pillar(x,y+7*k-.3f,z,.58f,0,1.17f,4,0xffb849);
                for(int j=1;j<=6;j++){m.mat=j==5?GLOW:PLAIN;m.box(x,y+j*k,z+.59f,.24f,.27f,.071f,0xffbb5b);}
                m.mat=VELVET;m.tri(x,y+5*k,z,x,y+3*k,z,x+2.9f,y+4.31f*k,z+.52f,0xbd4029);break;
            default: tower(m,x,y,z,k,3);crystals(m,x,y,z,k*.72f,3);
        }
    }
    static void tree(Mesh m,float x,float y,float z,float k,int i,boolean trunk){
        m.mat=BARK;
        m.beam(x,y-.42f,z,x+.42f*k,y+6.6f*k,z,(trunk?.61f:.29f)*k,.28f*k,8,0x492f20);
        for(int j=0;j<5;j++){
            float a=j*2.39f+i*5.31f,dx=k*sin(a),dz=k*cos(a),h=y+k*(4.46f+j*.97f);
            if(trunk){
                m.mat=BARK;m.beam(x+.22f,h-k*1.9f,z,x+dx*2.16f,h,z+dz*2.16f,.31f*k,.094f*k,6,0x59432b);
                m.beam(x,y+k*1.5f,z,x+dx*1.87f,y-.11f,z+dz*1.87f,.44f*k,.084f*k,5,0x422f23);
            }
            m.mat=LEAF;m.oval(x+dx*1.93f,h,z+dz*1.93f,k*2.47f,k*1.67f,k*2.29f,7,
                j%2==1?0x368560:i%3==0?0x709a38:0x24785a);
        }
    }
    static void crystals(Mesh m,float x,float y,float z,float k,int c){
        for(int i=-2;i<=2;i++){
            float u=x+i*.73f*k,v=y+(3.8f-Math.abs(i))*k;
            m.mat=STEEL;m.beam(x,y-.23f,z,u,v,z+i*.15f,.52f*k,.25f*k,5,c==1?0x73c2ff:0x933146);
            m.mat=GLOW;m.beam(u,v,z+i*.15f,u+.16f*i,v+.62f*k,z+i*.15f,.26f*k,0,5,LIGHT[c]);
        }
    }
    static void tower(Mesh m,float x,float y,float z,float k,int c){
        m.frame(x,y,z,0,k);m.mat=STONE;
        m.pillar(0,-.8f,0,1.1f,.88f,1.65f,8,MOUNTAIN[c]);
        m.pillar(0,.81f,0,.81f,.71f,5.51f,8,WALL[c]);
        for(int j=0;j<4;j++){
            m.mat=STEEL;m.pillar(0,j<2?.83f+j*.36f:5.7f+(j-2)*.57f,0,.98f,.96f,.148f,8,TRIM[c]);
            float a=PI*.5f*j;
            m.mat=GLOW;m.pillar(.78f*sin(a),1.72f,.78f*cos(a),.073f,.041f,3.83f,5,LIGHT[c]);
        }
        m.mat=STONE;m.pillar(0,6.42f,0,.78f,1.23f,.69f,8,WALL[c]);
        if(c==2){m.mat=STEEL;m.oval(0,7.16f,0,1.2f,1.27f,1.2f,10,TRIM[c]);}
        else {m.mat=c==0?TILE:STEEL;m.pillar(0,7.1f,0,1.27f,0,c==0?1.93f:4.86f,8,c==0?0x315556:MOUNTAIN[c]);}
        m.mat=GLOW;m.pillar(0,c==0?8.7f:c==2?8.2f:11.49f,0,.115f,0,1.12f,6,LIGHT[c]);m.reset();
    }
    static void arch(Mesh m,int c){
        for(int i=0;i<44;i++){
            float a=TAU*i/44,b=a+TAU/44;
            m.mat=STONE;
            m.beam(3.35f*cos(a),2.56f+3.35f*sin(a),0,3.35f*cos(b),2.56f+3.35f*sin(b),0,.41f,.4f,7,i%3==0?WALL[c]:MOUNTAIN[c]);
            m.mat=GLOW;
            m.beam(2.98f*cos(a),2.56f+2.98f*sin(a),.12f,2.98f*cos(b),2.56f+2.98f*sin(b),.12f,.079f,.079f,5,LIGHT[c]);
            if(i%2==1){m.mat=STEEL;m.beam(3.5f*cos(a),2.56f+3.5f*sin(a),.27f,4.2f*cos(a),2.56f+4.2f*sin(a),.31f,.23f,0,5,TRIM[c]);}
        }
    }
    static void draw(Mesh m,Game g){
        Gates a=g.gates;float t=g.time;int c=a.zone();
        for(int i=1;i<=4;i++){
            float x=a.x(i),z=a.z(i),y=g.floor(x,z);
            boolean on=i==a.point()&&!a.done;
            if(a.type()==SEQUENCE&&i<4||on||i==4){
                m.mat=GLOW;int tint=on?0xffdf83:a.tint();
                for(int k=0;k<(a.type()==SEQUENCE?i:1);k++){
                    float u=x+(k-(i-1)*.5f)*(a.type()==SEQUENCE?.57f:0);
                    float v=y+1.6f+.16f*sin(t*2.9+k);
                    m.pillar(u,v,z,.23f,0,.48f,5,tint);m.pillar(u,v-.46f,z,0,.23f,.46f,5,tint);
                }
                if(on){
                    float size=a.type()==HOLD?3.7f:2.65f;
                    Effects.glyph(m,x,z,size,t*.64f,tint,true);
                    for(int k=0;k<14;k++){
                        float ang=t*.83f+k*2.41f;
                        m.oval(x+cos(ang)*.73f,y+.7f+(k*.61f+t*.76f)%3.2f,z+sin(ang)*.73f,.036f,.085f,.036f,5,tint);
                    }
                }
            }
        }
        if(a.type()==ESCORT){
            float z=a.follower,x=Trail.road(a.id,z),y=g.floor(x,z)+1.62f+.13f*sin(t*3);
            m.mat=GLOW;m.oval(x,y,z,.21f,.31f,.21f,10,0xffe6be);
            for(int k=0;k<8;k++)m.oval(x+.27f*sin(t*4+k),y+.24f*cos(t*4+k),z+.12f*k,.048f,.048f,.048f,5,0xffb93c);
        }
        if(!a.found()){
            float x=a.cacheX(),z=a.cacheZ(),y=g.floor(x,z);
            m.mat=WOOD;m.box(x,y+.41f,z,1.45f,.85f,.81f,0x8c4c29);
            m.mat=STEEL;for(int s:SIGN)m.box(x+s*.46f,y+.44f,z,.13f,.89f,.85f,0xffc566);
            m.mat=GLOW;m.box(x,y+.62f,z,1.48f,.05f,.84f,0xffbb51);
            if(a.treasure)m.pillar(x,y+.9f,z,.047f,.012f,8,5,0xffcf5a);
        }
        if(a.warning>0){
            float x=a.px,z=a.pz;
            if(c==1){
                for(int j=-9;j<9;j++)for(int s:SIGN){
                    Effects.stroke(m,x+j,z+1.17f*s,x+j+1,z+1.17f*s,.09f,0xff3f37);
                    Effects.stroke(m,x+1.17f*s,z+j,x+1.17f*s,z+j+1,.09f,0xff3f37);
                }
            }else for(int i=0;i<(c==3?5:1);i++){
                float r=c==0?3.15f:c==2?6.2f:1.86f;
                Effects.glyph(m,x+DX[i],z+DZ[i],r,t*2,0xff3e29,true);
                Effects.glyph(m,x+DX[i],z+DZ[i],r*sat(a.warning/(a.hard?.84f:1.26f)),t,0xffb73c,false);
            }
        }
        for(Game.Fox f:g.foxes)if(f.hp>0&&a.distance(f.x,f.z)<39)creature(m,g,f);
        m.reset();m.mat=EMBER;
        for(int i=0;i<(g.detail?170:55);i++){
            float x=g.x+17*sin(i*3.71)+sin(t*.72+i),z=g.z+17*cos(i*4.92);
            float h=(1000+(c==1?-1:1)*t*.96f+3.58f*i)%9;
            float s=.014f+.018f*(.5f+.5f*sin(t*3.1+i));
            m.oval(x,g.y+h,z,s,c==3?s*3:s,s,4,c==0?0xf9ea85:LIGHT[c]);
        }
        m.reset();
    }
    static void creature(Mesh m,Game g,Game.Fox f){
        Gates a=g.gates;boolean chief=a.boss(f);int c=chief?a.zone():f.species;
        float t=g.time,walk=sat(f.speed),stride=t*8.6f+f.homeZ,beat=sin(t*5+f.homeX);
        int color=chief?LIGHT[c]:c==0?0xaff945:c==1?0xa9d7fc:c==2?0x64efff:0xfe8969;
        int hide=f.hurt>0?0xffaa92:f.freeze>0?0x9adcfe:c==0?0x315049:c==1?0x4c5c97:c==2?0x803e2c:0x5b2438;
        int gold=chief?TRIM[c]:0xb1784f;
        float y=g.floor(f.x,f.z),pose=f.wind>0?.25f*sin(PI*sat(f.wind/.67f)):0;
        float h=chief?1.32f:c==3?1.14f:.68f;
        m.frame(f.x,y+f.lift,f.z,f.angle,chief?1.27f:.83f);
        if(c==2||!chief&&c==0){
            float body=.72f+beat*.04f;
            for(int j=0;j<4;j++){
                m.mat=STEEL;m.oval(0,body,-.75f+j*.43f,.65f-.044f*j,.42f,.44f,10,hide);
                m.mat=GLOW;m.oval(0,body+.35f,-.75f+j*.43f,.18f,.11f,.19f,6,color);
                for(int s:SIGN){
                    float z=-.75f+j*.43f,step=sin(stride+s*j*2.7)*walk;
                    m.mat=PLAIN;m.beam(s*.38f,body,z,s*.92f,.85f+step*.15f,z,.13f,.106f,6,gold);
                    m.beam(s*.92f,.85f+step*.15f,z,s*1.24f,.08f+.19f*Math.max(0,step),z+.23f*step,.13f,.034f,5,hide);
                }
            }
            if(c==2){
                float x=0,v=.71f,z=-.96f;
                for(int j=1;j<=9;j++){
                    float ang=j*.35f,u=.26f*sin(t*2+j*.24f),b=1.69f-cos(ang)*.95f,d=-1-sin(ang)*1.01f+.3f*pose;
                    m.mat=STEEL;m.beam(x,v,z,u,b,d,.21f,.164f,8,hide);m.oval(u,b,d,.21f,.21f,.21f,7,gold);
                    x=u;v=b;z=d;
                }
                m.mat=GLOW;m.beam(x,v,z,x,v-.53f,z+.84f,.27f,0,6,color);
            }
            for(int s:SIGN){
                m.mat=STEEL;m.beam(.3f*s,body,.18f,s*.86f,body+pose,.91f,.18f,.13f,7,hide);
                m.oval(.86f*s,body+pose,1.14f,.34f,.23f,.47f,9,gold);
                for(int p:SIGN)m.beam(.86f*s+p*.14f,body+pose,1.29f,.86f*s+p*.06f,body,1.96f,.15f,0,6,hide);
                m.mat=GLOW;m.oval(.164f*s,body+.09f,.91f,.075f,.068f,.067f,7,color);
            }
        }else if(c==0||!chief&&c==1){
            float v=h+.073f*beat;
            m.mat=VELVET;m.oval(0,v,0,.47f,.54f,.98f,12,hide);
            m.beam(0,v,.5f,0,v+.78f-pose,.91f,.43f,.26f,10,hide);
            m.oval(0,v+.77f-pose,1.04f,.31f,.33f,.49f,12,hide);
            m.mat=STEEL;m.oval(0,v+.69f-pose,1.39f,.236f,.184f,.214f,8,gold);
            for(int s:SIGN){
                for(int front:SIGN){
                    float step=walk*sin(stride+(s*front==1?0:PI)),z=front*.59f,foot=.07f+Math.max(0,step)*.29f;
                    m.mat=VELVET;m.beam(s*.246f,v,z,s*.34f,h*.52f,z+step*.21f-front*.12f,.189f,.12f,7,hide);
                    m.mat=STEEL;m.beam(s*.34f,h*.52f,z+step*.21f-front*.12f,s*.34f,foot,z+.34f*step,.106f,.081f,6,gold);
                }
                m.mat=GLOW;m.oval(.218f*s,v+.86f-pose,1.29f,.076f,.048f,.094f,7,color);
                float y0=v+1-pose;
                m.mat=STEEL;m.beam(.21f*s,y0,.92f,.58f*s,y0+.38f,.46f,.15f,.05f,7,gold);
                if(chief)for(int j=0;j<5;j++){
                    float u=.34f+j*.24f,b=y0+.19f+j*.23f;
                    m.mat=STEEL;m.beam(s*u,b,.77f,s*(u+.26f),b+.26f,.77f,.089f,.071f,7,gold);
                    m.mat=GLOW;m.beam(s*u,b,.77f,s*(u-.14f),b+.51f,.69f,.056f,0,6,color);
                }
            }
        }else{
            float v=h+beat*.172f+pose;
            m.mat=STEEL;m.oval(0,v,0,.46f,.7f,.44f,12,hide);
            m.pillar(0,v-.22f,0,.67f,.33f,.69f,8,gold);
            m.mat=GLOW;m.oval(0,v+.18f,.42f,.174f,.22f,.13f,9,color);
            m.mat=STEEL;m.oval(0,v+.72f,0,.34f,.37f,.31f,10,hide);
            for(int s:SIGN){
                m.mat=GLOW;m.oval(s*.13f,v+.78f,.29f,.116f,.037f,.065f,7,color);
                m.mat=STEEL;m.beam(s*.18f,v+.91f,0,s*.48f,v+1.6f,-.31f,.144f,0,7,gold);
                for(int j=0;j<8;j++){
                    float d=.37f+.14f*j,u=v+.27f+j*.136f+beat*(.04f*j);
                    m.mat=STEEL;m.beam(s*.33f,v+.36f,0,s*d,u,-j*.12f,.12f,.07f,5,gold);
                    m.mat=j%3==0?GLOW:VELVET;
                    m.beam(s*d,u,-j*.12f,s*(d+.31f+.076f*j),u-.88f+j*.079f+beat*.3f,-.66f-j*.128f,.185f,0,6,j%3==0?color:hide);
                }
            }
            if(c==3)for(int j=0;j<10;j++){
                float b=t*1.18f+j*TAU/10;
                m.mat=GLOW;m.beam(cos(b),v+.67f+sin(b),-.36f,cos(b)*1.3f,v+.67f+sin(b)*1.3f,-.36f,.063f,0,5,color);
            }
        }
        m.reset();
    }
}
