package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Journey.*;

/** Procedural expedition geometry, with articulated wings, tails and sails. */
final class Isles {
    static final int GOLD=0xffbd54,TEAL=0x5fffe3,IVORY=0xffe6be,INK=0x263552,BLUE=0x335278;
    static final int[] SIDES={-1,1};
    static void island(Mesh m,float x,float y,float z,float r,boolean castle,float t){
        m.frame(x,y,z,0,r);
        m.mat=STONE;m.pillar(0,-1.47f,0,.07f,.93f,1.35f,11,0x59617a);
        m.mat=PLAIN;m.pillar(0,-.17f,0,.92f,1,.17f,12,0x89b852);
        for(int i=0;i<9;i++){
            float a=i*TAU/9,u=.77f*cos(a),v=.77f*sin(a);
            m.mat=STONE;m.pillar(u,-.41f,v,.09f,.24f,.36f,5,i%2==0?0x767486:0x9c8b80);
            m.mat=LEAF;m.oval(u,-.016f,v,.25f,.092f,.23f,6,0x78a949);
            if(i%3==0)m.pillar(u,0,v,.105f,0,.34f,6,0x227258);
        }
        m.mat=WATER;m.pillar(.51f,-2.14f,.8f,.029f,.093f,2.13f,6,0x8feaff);
        if(castle){
            for(int i=0;i<7;i++){
                float a=i*TAU/7,u=cos(a)*.58f,v=sin(a)*.58f,h=.29f+.12f*sin(i*7);
                m.mat=PLAIN;m.pillar(u,0,v,.17f,.17f,h,6,IVORY);
                m.mat=TILE;m.pillar(u,h,v,.22f,0,.29f,6,i%2==0?0xbe5234:0x216492);
                m.mat=LAMP;m.box(u,h*.6f,v+.15f,.05f,.093f,.035f,GOLD);
            }
            m.mat=PLAIN;m.pillar(0,0,0,.28f,.17f,1.18f,9,IVORY);
            m.mat=TILE;m.pillar(0,1.18f,0,.25f,0,.4f,8,0xb6442e);
            for(int i=0;i<4;i++){
                float a=t*.72f+i*PI/2,u=cos(a),v=sin(a);
                m.mat=WOOD;m.beam(0,1,.31f,u*.66f,1+v*.66f,.31f,.021f,.02f,4,INK);
                m.mat=PLAIN;m.quad(u*.21f,1+v*.21f,.31f,u*.66f,1+v*.66f,.31f,u*.66f-v*.12f,1+v*.66f+u*.12f,.31f,u*.21f-v*.1f,1+v*.21f+u*.1f,.31f,IVORY);
            }
        }
        m.reset();
    }
    static void boat(Mesh m,Game g){
        m.frame(g.x,g.y-.1f,g.z,PI-g.yaw,1);
        m.mat=WOOD;m.box(0,0,0,1.47f,.18f,2.52f,0xbc6c38);
        for(int s:SIDES){
            m.beam(s*.63f,.08f,-1.23f,s*.63f,.08f,1.2f,.095f,.095f,6,INK);
            m.beam(s*.63f,.08f,1.2f,0,.38f,2,.1f,.03f,5,GOLD);
            m.beam(0,-.52f,-1.05f,s*.65f,0,1.15f,.31f,.15f,6,0x85472e);
        }
        m.pillar(1.02f,.03f,.64f,.045f,.035f,3.8f,6,INK);
        m.beam(.55f,0,.64f,1.14f,.4f,.64f,.065f,.052f,6,GOLD);
        m.mat=PLAIN;
        for(int i=0;i<8;i++){
            float a=i/8f,b=(i+1)/8f;
            m.quad(1.04f,.6f+3*a,.65f,2.61f-1.54f*a,.6f+3*a,.64f+.6f*sin(a*PI),
                2.61f-1.54f*b,.6f+3*b,.64f+.6f*sin(b*PI),1.04f,.6f+3*b,.65f,i==0||i==4?0xfd8e36:IVORY);
        }
        m.tri(1,3.86f,.64f,1,3.53f,.64f,1.84f,3.67f,.55f,0xb62335);m.reset();
    }
    static void whale(Mesh m,float x,float y,float z,float a,float k,float t,boolean rare){
        int skin=rare?0xf2ab4b:0x3f69a7,wing=rare?0xffd770:0x9898ec;
        m.frame(x,y,z,a,k);m.oval(0,0,.2f,1.5f,1.18f,2.75f,14,skin);
        m.oval(0,-.39f,.55f,1.43f,.85f,2.44f,14,0xc0e9fa);
        m.oval(0,-.15f,2.13f,1.14f,.12f,.765f,12,INK);
        float sway=sin(t*1.6f)*.65f;
        m.beam(0,0,-.8f,0,sway,-4.8f,1.23f,.25f,10,skin);
        for(int s:SIDES){
            m.oval(s*1.22f,.01f,1.64f,.105f,.127f,.165f,8,INK);
            m.mat=GLOW;m.oval(s*1.278f,.058f,1.685f,.078f,.077f,.121f,8,GOLD);
            for(int i=0;i<22;i++){
                float u=i*.25f-2.7f,l=(float)Math.sqrt(Math.max(.04,1-u*u/7.56));
                m.oval(s*1.42f*l,.44f*l+.07f*sin(i*8),u+.2f,.036f,.039f,.046f,4,IVORY);
            }
            m.mat=PLAIN;
            for(int i=0;i<6;i++){
                float b=sin(t*1.6f+i*.21f)*.54f;
                m.beam(1.25f*s,-.22f,.81f-i*.24f,(3.86f-i*.23f)*s,b,-1.7f-i*.34f,.23f,.014f,5,i%2==0?wing:0xb1ddff);
            }
            m.tri(0,sway,-4.2f,2*s,sway+.37f,-5.62f,0,sway,-5.25f,wing);
        }
        m.reset();
    }
    static void dragon(Mesh m,float x,float y,float z,float a,float scale,float t,int skin){
        m.frame(x,y,z,a,scale);
        m.oval(0,0,0,.64f,.66f,1.48f,10,skin);
        m.oval(0,-.16f,.44f,.56f,.59f,1.06f,8,0xe2a14f);
        m.beam(0,.15f,.74f,0,.76f,1.6f,.49f,.31f,7,skin);
        m.oval(0,.82f,1.68f,.44f,.39f,.6f,8,skin);
        m.oval(0,.68f,2.09f,.35f,.2f,.49f,8,0x693849);
        m.beam(0,0,-.83f,sin(t)*.67f,.31f,-3.46f,.49f,.036f,7,skin);
        for(int s:SIDES){
            m.mat=GLOW;m.oval(s*.31f,.94f,2,.086f,.073f,.091f,6,GOLD);
            m.mat=PLAIN;m.beam(s*.24f,.99f,1.58f,s*.55f,1.66f,1.04f,.156f,0,6,IVORY);
            float h=.69f+.9f*sin(t*4);
            m.beam(s*.42f,.34f,.3f,s*1.8f,h+.46f,.42f,.18f,.081f,6,skin);
            for(int i=0;i<4;i++){
                float u=s*(3.74f-i*.72f),v=s*(3.02f-i*.72f),w=h*1.42f-.38f;
                m.tri(s*1.8f,h+.46f,.42f,u,w,-.36f-i*.56f,v,w-.061f,-.92f-i*.56f,i%2==0?skin:0x9b4958);
                m.beam(s*1.8f,h+.46f,.42f,u,w,-.36f-i*.56f,.069f,0,5,INK);
            }
            m.tri(s*.38f,.34f,.45f,s*1.8f,h+.46f,.42f,s*.66f,h*1.42f-.41f,-2.4f,skin);
            for(int j=0;j<2;j++)m.beam(s*.33f,-.26f,j-.52f,s*.51f,-.91f,j-.9f,.19f,.065f,5,skin);
        }
        m.reset();
    }
    static void deep(Mesh m,Game g,float t){
        m.mat=FLOOR;m.box(0,-.26f,0,55,.52f,55,0x457a88);
        for(int s:SIDES)for(int i=-3;i<=3;i++){
            float x=s*6,z=i*6;
            m.mat=STONE;m.pillar(x,0,z,.74f,.46f,8,8,0x83a59c);
            for(int k=0;k<4;k++)m.pillar(x,k*2,z,.79f,.79f,.16f,8,GOLD);
            m.beam(x,7.8f,z,0,10,z,.49f,.23f,6,0x7daca9);
            m.mat=WOOD;m.box(s*14,3,z,1,6,5.7f,0x382a41);
            for(int r=0;r<6;r++){
                m.box(s*13.4f,1+r,z,.45f,.104f,5.81f,0xaf7552);
                for(int k=0;k<9;k++)m.box(s*13.5f,.5f+r,z+(k-4)*.565f,.62f,.81f,.46f,
                    k%3==0?0x956346:k%2==0?0x277889:0x863e4f);
            }
        }
        for(int i=0;i<3;i++){
            float x=TOMES[i][0],z=TOMES[i][1];
            m.frame(x,0,z,0,1);m.mat=STONE;m.pillar(0,0,0,.75f,.41f,1.15f,8,INK);
            m.mat=GLOW;int c=(g.j.books&(1<<i))==0?GOLD:TEAL;
            m.ring(0,.04f,0,1.62f,.07f,40,c);
            for(int s:SIDES){
                float h=1.6f+.12f*sin(t);
                m.quad(0,h,0,s*.86f,h+.21f,0,s*.86f,h+.78f,-.56f,0,h+.64f,-.56f,c);
                m.beam(0,h,0,.85f*s,h+.17f,0,.049f,.052f,5,0xff7844);
            }
            m.reset();
        }
        if(g.j.shield>0){
            m.mat=GLOW;
            for(int i=0;i<8;i++){
                float a=i*PI/4;
                for(int k=0;k<12;k++){
                    float v=k*PI/24,w=(k+1)*PI/24;
                    m.beam(g.x+cos(a)*3*cos(v),g.y+3.45f*sin(v),g.z+sin(a)*3*cos(v),
                           g.x+cos(a)*3*cos(w),g.y+3.45f*sin(w),g.z+sin(a)*3*cos(w),.009f,.009f,4,0x4ab6bc);
                }
            }
            m.ring(g.x,g.y+.06f,g.z,3,.04f,48,TEAL);m.reset();
        }
        for(int i=0;i<40;i++){
            float x=sin(i*4.8+t*.28)*14,z=cos(i*32.9)*17,h=4+3*sin(i*2.7+t*.61);
            m.oval(x,h,z,.29f,.119f,.08f,6,i%2==0?GOLD:0x71ffd4);
            m.tri(x-.21f,h,z,x-.43f,h+.13f,z,x-.43f,h-.13f,z,GOLD);
        }
    }
    static void tower(Mesh m,float x,float z,int color){
        m.mat=STONE;m.pillar(x,0,z,1.85f,1.46f,6.21f,9,0xc7ae9c);
        m.mat=TILE;m.pillar(x,6.21f,z,2.02f,0,3.3f,9,color);
        m.mat=LAMP;for(int i=0;i<8;i++){float a=i*PI/4;m.oval(x+cos(a)*1.57f,4,z+sin(a)*1.57f,.23f,.7f,.23f,6,GOLD);}
        m.reset();
    }
    static void land(Mesh m,Game g,float t){
        Journey j=g.j;int a=j.area;boolean snow=a==ICE||j.season==3;
        int color=snow?0xc0deec:a==SAND?0xe1ad62:0x86b35a;
        m.mat=PLAIN;
        m.mat=a==LAND?GROUND:CLIFF;
        for(int i=-32;i<32;i+=2)for(int k=-32;k<32;k+=2){
            float h=j.floor(i,k),b=j.floor(i+2,k),c=j.floor(i+2,k+2),d=j.floor(i,k+2);
            m.quad(i,h,k,i+2,b,k,i+2,c,k+2,i,d,k+2,
                h+b+c+d<-.1f?0x80504a:tint(color,.93f+.06f*sin(i*.36f+k*.25f)));
        }
        m.mat=CLIFF;
        for(int i=0;i<35;i++){
            float u=i*TAU/35,h=9+sin(i*31.1)*7;
            m.pillar(cos(u)*44,-5,sin(u)*44,11,0,h+5,6,snow?0xd7e9ef:a==SAND?0xad654a:0x4f7179);
        }
        for(int i=0;i<j.buildings();i++){
            float x=HOMES[i][0],z=HOMES[i][1];
            if(!j.standing(i)){for(int k=0;k<6;k++)m.box(x+sin(k*4)*1.6f,.33f,z+cos(k*3)*1.4f,1,.72f,1,0x614d53);continue;}
            if(i==4){tower(m,x,z,0x554284);continue;}
            m.mat=STONE;m.box(x,1.76f,z,4.7f,3.52f,4.7f,a==SAND?0xd38956:IVORY);
            m.mat=TILE;m.pillar(x,3.52f,z,3.83f,.41f,2.77f,4,snow?0xeaffff:i%2==0?0xa33731:0x236a74);
            m.mat=WOOD;m.box(x,1.14f,z+2.36f,1.2f,2.3f,.11f,INK);
            for(int s:SIDES)Architecture.window(m,x+s*1.51f,1.77f,z+2.41f);
            m.reset();
        }
        if(a==LAND){
            for(int i=0;i<j.population();i++){
                Valley.Site p=j.residents[i];
                Actors.villager(m,p,t,len(g.x-p.x,g.z-p.z)<8);
            }
            if(j.academy&&j.town==2)tower(m,0,-14,0x633995);
            if((j.history&32)!=0){m.mat=GLOW;m.pillar(13,-3,-14,4,4,3.05f,18,j.ice>0?TEAL:0xff4a12);}
            if((j.history&2)!=0&&j.ore==0){m.mat=GLOW;m.oval(-12,.46f,11,.75f,1.4f,.75f,6,0xffba57);}
            if(j.rift){m.mat=GLOW;for(int k=0;k<27;k++)m.oval(3*cos(k*.24f),3.7f+3*sin(k*.24f),-21,.38f,.38f,.31f,6,0xbb6dff);}
        }
        m.reset();
        for(int k=0;k<100;k++){
            float x=sin(k*43)*30,z=cos(k*21.31)*30;
            if(snow){m.mat=GLOW;m.oval(x,(k*2.13f+100-t%10)%10,z,.046f,.064f,.046f,4,0xcbefff);}
            else if(Math.abs(x)>14){m.mat=LEAF;m.pillar(x,0,z,.61f,.07f,1.8f+sin(k*2),6,a==SAND?0x619657:0x216354);}
        }
        m.reset();
    }
    static void dungeon(Mesh m,Game g,float t){
        float r=g.j.size();boolean house=g.j.area==HALL;
        m.mat=house?WOOD:FLOOR;m.box(0,-.2f,0,r*2,.4f,r*2,house?0xc79159:0x635067);
        for(int s:SIDES){
            m.box(s*r,3,0,.38f,6,r*2,0x504556);m.box(0,3,s*r,r*2,6,.38f,0x504556);
        }
        if(house){
            m.box(0,5.95f,0,12,.3f,12,0x623029);m.box(0,1,0,3,.21f,2,0x854626);
            for(int s:SIDES){m.box(s*1.21f,.5f,0,.28f,1,.33f,INK);Architecture.window(m,s*2.7f,2.65f,-5.72f);}
            m.box(-4,.34f,-2,2,.68f,4,0x824154);m.box(-4,.73f,-3,1.9f,.24f,.99f,IVORY);
            m.mat=GLOW;m.pillar(0,1.12f,0,.15f,.12f,.56f,7,GOLD);
        }else{
            for(float[] p:MAZE)m.box(p[0],1.85f,p[1],p[2]*2,3.7f,p[3]*2,0x4e566e);
            for(int i=-3;i<=3;i++)for(int s:SIDES){
                m.mat=STONE;m.pillar(14*s,0,i*5,1,.73f,5.2f,7,0x827993);
                m.mat=GLOW;m.oval(14*s,5.3f,i*5,.34f,.53f,.34f,6,g.j.depth==3?0xff5523:TEAL);
            }
        }m.reset();
    }
    static void sentinel(Mesh m,Game g,Game.Fox f,float t){
        boolean boss=g.j.boss(f);int a=g.j.area;
        int body=f.hurt>0?0xff9671:a==ICE?0x6593bc:a==SAND?0xb0533a:a==LAND?0x382452:0x455472;
        int light=a==ICE?TEAL:a==LAND?0xe684ff:GOLD;
        if(!boss&&m.cast!=null){m.cast.soldier(m,f.x,g.floor(f.x,f.z),f.z,f.angle,1,t*sat(f.speed),body,light,sat(f.ritual*3));return;}
        float step=sin(5*t)*sat(f.speed),lift=.09f*sin(3*t);
        m.frame(f.x,g.floor(f.x,f.z),f.z,f.angle,boss?1.57f:.87f);
        m.mat=STONE;
        m.pillar(0,.71f+lift,0,.26f,.58f,.72f,7,body);
        m.pillar(0,1.39f+lift,0,.54f,.43f,.12f,7,GOLD);
        m.box(0,1.68f+lift,0,.57f,.51f,.49f,body);
        for(int s:SIDES){
            m.mat=STONE;
            m.beam(s*.22f,.79f+lift,0,s*.27f,.16f,.32f*s*step,.17f,.21f,6,body);
            m.box(s*.27f,.13f,.32f*s*step+.07f,.38f,.26f,.55f,INK);
            m.oval(s*.61f,1.3f+lift,0,.31f,.29f,.33f,6,body);
            float swing=f.ritual>0?1.09f:s*step*.32f;
            m.beam(s*.63f,1.26f+lift,0,s*.76f,.58f+lift+swing,.27f+swing*.55f,.15f,.23f,6,body);
            m.mat=GLOW;
            m.box(s*.13f,1.71f+lift,.252f,.17f,.054f,.034f,light);
            if(boss)m.beam(s*.23f,1.85f+lift,0,s*.43f,2.32f+lift,-.21f,.134f,.008f,5,light);
        }
        m.oval(0,1.14f+lift,.48f,.119f,.23f,.135f,6,light);
        m.reset();
    }
    static void draw(Mesh m,Game g){
        Journey j=g.j;int a=j.area;float t=g.time;
        if(a==SKY||a==SONG){
            for(int i=0;i<20;i++){
                float x=cos(i*2.4)*43,z=sin(i*2.4)*43;
                island(m,x,sin(i*3.48+t*.23)*5-3,z,3.5f+2*cos(i*24),i%4==0,t);
            }
            if(a==SKY){
                island(m,-15,-.3f,-9,j.fort?12:9,true,t);
                island(m,15,2+sin(t*.19)*(1+g.weather),-16,9,true,t);
                island(m,1,4,-35,7,true,t);
                if(j.fort)for(int k=0;k<5;k++)tower(m,-15+cos(k*1.256)*7,-9+sin(k*1.256)*7,0x8a4729);
            }else{
                float wx=2+sin(t*.4)*3,wz=-6;
                float high=6+sin(t)+8*(1-sat((len(g.x-wx,g.z-wz)-6)/9));
                if(j.transport!=2&&len(g.x-wx,g.z-wz)>5)whale(m,wx,high,wz,-1.02f,2.83f,t,false);
                if(j.festival!=j.year)whale(m,-10,5,-11,.44f,1.2f,t,true);
                for(int i=0;i<6;i++)whale(m,-25+i*8,12+i,-25-i*4,1.2f,1.3f,t+i,false);
            }
        }else if(a==DEEP)deep(m,g,t);
        else if(a==HALL||a==RUINS)dungeon(m,g,t);
        else land(m,g,t);
        for(Game.Fox f:g.foxes)if(f.hp>0){
            float h=g.centre(f);int c=f.hurt>0?0xff9267:0xad3a36;
            if(j.boss(f)&&a==DEEP)whale(m,f.x,h,f.z,f.angle,1.49f,t,false);
            else if(a==SKY)dragon(m,f.x,h+.4f,f.z,f.angle,1.3f,t,c);
            else if(!j.boss(f)&&(a==SAND||a==ICE))Actors.fox(m,f,t);
            else sentinel(m,g,f,t);
        }
    }
    static void travel(Mesh m,Game g){
        Journey j=g.j;float t=g.time;
        if(j.aerial()){
            if(j.transport==2)whale(m,g.x,g.y-1.23f,g.z,PI-g.yaw,1,t,false);
            else if(j.transport==3)dragon(m,g.x,g.y-.68f,g.z,PI-g.yaw,1,t,0x854593);
            else if(j.transport==0)boat(m,g);
            else {m.mat=GLOW;for(int i=0;i<4;i++)m.ring(g.x,g.y-.1f*i,g.z,.58f+.11f*sin(i+t*3),.028f,24,TEAL);m.reset();}
        }
        if(j.dragon>0&&!(j.aerial()&&j.transport==3))dragon(m,g.x+1.6f*cos(t),g.y+1.65f+.22f*sin(t*3),g.z+sin(t),-t,.17f+j.dragon*.066f,t*2,0x854593);
        if(j.tide>0||j.ice>0||j.armor){
            m.mat=GLOW;
            if(j.tide>0)for(int i=0;i<9;i++)m.ring(g.x,g.y+i*.22f,g.z,(2-j.tide)*7+i*.16f,.18f,36,0x54b8ff);
            if(j.ice>0)m.pillar(g.x,g.y-.095f,g.z,5,5,.11f,14,0x87cbe1);
            if(j.armor)for(int i=0;i<7;i++)m.ring(g.x,g.y+.52f+i*.113f,g.z,.38f,.027f,10,0x869bff);
            m.reset();
        }
    }
}
