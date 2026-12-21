package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Valley.*;
import static com.cbferz.mushokutensei.Architecture.*;

/** Articulated villagers, wildlife and transient world effects, drawn as one streamed mesh. */
final class Actors {
    static final int[] COAT={0x227e73,0x854150,0x456479,0x935039,0x5d428c,0x36587c,0xa73729,0x2965a4,0x9b6928,0x27887f,0x48467e,0x439c73,0x7d8036,0xc17d30,0x29707f,0x59337a,0x89344c,0x3e456e};
    static final int[] HAIR={0xa84b29,0x422f28,0x344055,0x633e31,0xcac0d5,0xe9ca83,0x412b2a,0x8e613b,0x544238,0xa33234,0xd1a561,0x723e2f,0xb9ae8e,0x342f3d,0x744452,0x6a7798,0xc47942,0x613326};
    static final float[] HEIGHT={.95f,1.04f,1.01f,1.12f,.93f,1.07f,1.08f,1.02f,.93f,.96f,1.06f,.94f,.99f,1.1f,1.03f,1.04f,1.02f,1.09f};
    static final int SKIN=0xffc18c,CREAM=0xffefcf,INK=0x302635,TEAL=0x48fff2;
    static final int[] SIDES={-1,1};
    static void villager(Mesh m,Site p,float t,boolean close){
        if(m.cast!=null){m.cast.person(m,p,t,close);return;}
        int i=p.id,coat=COAT[i],hair=HAIR[i];
        float step=sin(p.phase)*p.walk;
        float greet=sat(p.gesture*3),idle=.5f+.5f*sin(t*1.72f+i*8);
        float breath=.014f*sin(2*t+i)+.021f*step*step-.037f*greet*idle;
        float nod=sin(p.gesture*5)*greet*.024f;
        boolean blink=(t+i*.738f)%4.7f<.12f;
        boolean robe=i==0||i==4||i==7||i==11||i==15||i==16,broad=i==1||i==3||i==8||i==13;
        float chest=broad?.276f:.213f;
        m.frame(p.x,m.floor(p.x,p.z),p.z,p.heading,HEIGHT[i]);
        for(int s:SIDES){
            float a=s*.108f,dz=s*step*.196f,foot=Math.max(0,s*cos(p.phase))*.11f*p.walk;
            float reach=len(.712f-foot,dz);
            float bend=(float)Math.sqrt(Math.max(.0016f,.37f*.37f-.25f*reach*reach));
            float ky=.464f+foot*.5f+bend*dz/reach,kz=dz*.5f+bend*(.712f-foot)/reach;
            m.beam(a,.82f,0,a,ky,kz,.107f,.079f,7,INK);
            m.beam(a,ky+.02f,kz,a,.108f+foot,dz,.085f,.064f,7,OAK);
            m.oval(a,.087f+foot,dz+.04f,.095f,.089f,.161f,6,0x432d29);
            m.pillar(a,ky-.048f,kz,.096f,.097f,.056f,8,BRASS);
        }
        m.pillar(0,robe?.19f:.59f,0,robe?.36f:chest+.055f,.176f,robe?.73f:.33f,10,coat);
        m.pillar(0,robe?.194f:.59f,0,robe?.367f:chest+.06f,robe?.36f:chest+.05f,.046f,10,BRASS);
        m.pillar(0,.84f,0,.171f,chest,.436f+breath,10,coat);
        m.pillar(0,.84f,0,.21f,.206f,.095f,10,TRIM);
        m.box(0,.89f,.211f,.114f,.083f,.028f,BRASS);
        m.pillar(0,1.26f,0,.093f,.08f,.18f,8,SKIN);
        m.pillar(0,1.21f+breath,0,chest+.05f,.119f,.13f,10,i==2?0xa9bbc0:CREAM);
        m.oval(0,1.511f+breath,nod,.194f,.223f,.19f,10,SKIN);
        m.oval(0,1.606f+breath,-.038f,.212f,.186f,.202f,10,hair);
        for(int s:SIDES){
            if(m.game!=null&&m.game.realm.city()){
                int town=m.game.realm.country;
                if(town==1)m.beam(.12f*s,1.53f+breath,0,.39f*s,1.64f+breath,-.11f,.068f,0,6,SKIN);
                if(town==2)m.beam(.12f*s,1.66f+breath,0,.22f*s,1.91f+breath,-.08f,.106f,0,5,hair);
                if(town==3)m.beam(.16f*s,1.66f+breath,0,.31f*s,1.96f+breath,.16f,.093f,0,6,0xe6a24e);
            }
            float a=s*(chest-.024f),swing=-s*step*.139f;
            float wave=s<0?greet:0;
            float job=s>0&&i==3?Math.max(0,sin(t*4))*.45f:0;
            float hand=i==4&&s==1?.36f:.102f+swing+wave*.18f+job*.34f;
            float elbowX=a*1.52f+wave*s*.139f;
            float elbowY=.995f+wave*.289f+job*.45f;
            float handX=a*1.64f+wave*s*(.161f+.099f*sin(t*11));
            float handY=.776f+hand*.36f+wave*.662f+job;
            if(i%3==1&&s>0)handY+=.095f*idle;
            m.beam(a,1.224f+breath,0,elbowX,elbowY,-.044f+swing*.54f+wave*.17f,.115f,.085f,8,coat);
            m.beam(elbowX,elbowY,-.044f+swing*.54f+wave*.17f,handX,handY,hand,.085f,.055f,8,i==3?SKIN:CREAM);
            m.oval(handX,handY-.025f+wave*.067f,hand,.064f,.086f,.061f,6,SKIN);
            if(i==3&&s==1){
                m.beam(handX,handY-.06f,hand-.11f,handX,handY+.12f+job,hand+.27f,.027f,.027f,6,OAK);
                m.box(handX,handY+.12f+job,hand+.27f,.28f,.135f,.14f,0x616377);
            }
            if(close){
                m.oval(s*.072f,1.523f+breath,.176f+nod,.027f,blink?.007f:.045f,.017f,8,INK);
                if(!blink)m.oval(s*.077f,1.542f+breath,.19f+nod,.011f,.013f,.009f,6,CREAM);
                m.beam(.046f*s,1.587f+breath,.173f,.108f*s,1.592f+breath,.16f,.011f,.009f,5,hair);
                m.beam(.137f*s,1.656f+breath,.075f,(.187f+.026f*sin(t*4+s))*s,(robe?1.19f:1.415f)+breath,.09f-.042f*p.walk,.084f,.018f,6,hair);
                m.beam(.129f*s,1.696f+breath,.095f,.017f*s,1.573f+breath,.191f,.068f,.007f,6,hair);
                m.beam(0,1.424f+breath,.18f,s*.031f,1.433f+breath+.012f*greet*sin(t*16),.167f,.006f,.004f,4,0xa54e43);
                m.beam(.16f*s,1.504f+breath,0,.232f*s,1.546f+breath,0,.05f,.017f,7,SKIN);
            }
        }
        if(i>=6){
            int k=i-6,rune=Grimoire.COLOR[k];
            // Personal regalia: capes, hoods, armour, braids and floating school emblems.
            m.quad(-chest,1.28f,-.134f,chest,1.28f,-.134f,.32f,.42f,-.33f-.1f*idle,-.32f,.42f,-.34f-.1f*idle,tint(coat,.67f));
            m.beam(-chest,1.24f,.08f,.167f,.846f,.161f,.04f,.035f,5,BRASS);
            if(k==0||k==5||k==11){
                m.oval(0,1.595f+breath,-.11f,.255f,.271f,.253f,10,tint(coat,.8f));
                m.pillar(0,1.707f+breath,0,.233f,.149f,.096f,10,BRASS);
            }else if(k==1||k==3||k==10){
                for(int s:SIDES){
                    for(int j=0;j<5;j++)m.oval(.207f*s+.042f*sin(t*2+j*.4),1.53f-j*.103f,-.084f,.075f,.096f,.078f,6,hair);
                    m.oval(.198f*s,1.619f+breath,.047f,.05f,.078f,.044f,6,BRASS);
                }
            }else if(k==4||k==6||k==9){
                m.pillar(0,1.693f+breath,0,.34f,.33f,.048f,12,INK);
                m.beam(0,1.74f+breath,0,.16f,1.97f+k*.024f,-.1f,.229f,.033f,9,coat);
                m.pillar(0,1.733f+breath,0,.224f,.219f,.044f,10,BRASS);
            }else{
                for(int s:SIDES)m.oval(s*chest,1.236f+breath,0,.16f,.122f,.178f,8,k==7?BRASS:0x78818b);
                m.pillar(0,1.64f+breath,-.019f,.226f,.134f,.18f,9,0x58596b);
                m.beam(0,1.76f+breath,0,0,1.953f,-.16f,.105f,.026f,6,coat);
            }
            m.mat=GLOW;
            m.oval(0,1.186f+breath,chest+.025f,.042f,.069f,.04f,6,rune);
            float a=t*1.43f+i;
            m.oval(.48f*cos(a),1.93f+.062f*sin(t*2+i),.48f*sin(a),.041f,.082f,.041f,6,rune);
            m.ring(0,1.95f+.062f*sin(t*2+i),0,.16f,.013f,12,rune);
        }else if(i==0){
            m.oval(0,1.494f+breath,-.183f,.135f,.161f,.143f,8,hair);
            m.pillar(0,1.684f+breath,0,.229f,.173f,.065f,12,CREAM);
            m.oval(.17f,1.69f+breath,.112f,.055f,.059f,.056f,6,0xf69030);
            m.box(0,.706f,.242f,.28f,.42f,.042f,CREAM);
        }else if(i==1||i==3){
            m.beam(0,1.428f+breath,.12f,0,1.22f+breath,.185f,.147f,.017f,8,hair);
            if(i==1){m.oval(0,1.737f+breath,0,.255f,.151f,.251f,10,coat);m.pillar(0,1.68f+breath,0,.246f,.249f,.051f,12,BRASS);}
            else {m.box(0,.862f,.257f,.39f,.68f,.05f,0x53302b);}
        }else if(i==4){
            m.pillar(0,1.699f+breath,0,.43f,.39f,.045f,14,INK);
            m.beam(0,1.722f+breath,0,-.17f,2.14f+breath,-.06f,.264f,.043f,10,coat);
            m.pillar(.335f,0,.36f,.023f,.031f,1.57f,6,OAK);m.mat=GLOW;
            m.oval(.335f,1.638f,.36f,.073f,.124f,.076f,6,TEAL);
        }else if(i==2){
            m.oval(0,1.666f+breath,-.05f,.222f,.161f,.221f,10,0x90a7b3);
            m.pillar(0,1.633f+breath,0,.245f,.241f,.045f,12,BRASS);
            m.beam(0,1.81f,0,0,1.912f,-.29f,.08f,.03f,7,0xa92e33);
            m.pillar(-.35f,.04f,.18f,.024f,.025f,1.8f,6,OAK);m.pillar(-.35f,1.84f,.18f,.087f,0,.29f,6,0xa7bec9);
        }else{
            m.pillar(0,1.686f+breath,0,.38f,.34f,.038f,12,BRASS);
            m.pillar(0,1.713f+breath,0,.226f,.137f,.14f,12,0xeac585);
        }
        m.reset();
    }
    static void fox(Mesh m,Game.Fox f,float t){
        if(m.cast!=null){m.cast.beast(m,f,t);return;}
        int fur=f.hurt>0?0xff7851:f.freeze>0?0x77c8ea:Battle.FUR[f.species];
        if(f.freeze>0)t=0;
        float a=sin(t*9)*Math.min(1,f.speed),b=.045f*sin(t*4)+.04f*Math.abs(a);
        float lunge=f.wind>0?sat((.24f-f.wind)*5):0;
        b-=.12f*sat(f.wind*5);b+=.13f*lunge;
        m.frame(f.x+.46f*lunge*sin(f.angle),m.floor(f.x,f.z),f.z+.46f*lunge*cos(f.angle),f.angle,1+f.species*.071f);
        if(f.species>0){
            m.mat=GLOW;
            for(int i=0;i<f.species;i++)m.pillar(0,.801f+b,-.25f+i*.183f,.078f,0,.29f+i*.059f,5,
                    f.species==1?0x94ff64:f.species==2?0x88eaff:0xff7139);
            m.mat=PLAIN;
        }
        m.oval(0,.609f+b,0,.307f,.311f,.59f,8,fur);
        m.beam(0,.59f+b,-.4f,.22f*sin(t*3),.87f,-1.07f,.109f,.222f,7,fur);
        m.beam(.22f*sin(t*3),.87f,-1.07f,.24f*sin(t*3),1.22f,-1.41f,.226f,.02f,7,0xb997ec);
        m.oval(0,.765f+b,.436f,.353f,.31f,.29f,8,0xc9bbda);
        m.oval(0,.93f+b,.554f,.312f,.267f,.269f,8,fur);
        m.beam(0,.888f+b,.65f,0,.809f+b,.981f,.178f,.058f,7,0xffe6d6);
        for(int s:SIDES){
            m.beam(s*.149f,1.04f+b,.509f,s*.279f,1.439f+b,.46f,.133f,.004f,6,fur);
            m.beam(s*.154f,1.064f+b,.608f,s*.262f,1.365f+b,.5f,.069f,0,6,0xe27076);
            for(int d:SIDES){
                float foot=d*(.326f+a*s*.169f);
                m.beam(.164f*s,.59f+b,d*.32f,.187f*s,.106f,foot,.133f,.068f,6,fur);
                m.oval(.187f*s,.068f,foot+.044f,.093f,.067f,.144f,6,INK);
            }
            m.mat=GLOW;m.beam(s*.084f,.946f+b,.797f,s*.219f,1.008f+b,.744f,.039f,.014f,6,0xff5836);m.mat=PLAIN;
        }
        if(f.wind>0){m.scale=1;m.mat=GLOW;m.ring(0,.092f,0,2.24f,.071f,32,0xff3420);m.ring(0,.102f,0,2.26f-2.9f*f.wind,.077f,32,0xff9928);}
        m.reset();
    }
    static void build(Mesh m,Game g,boolean title){
        float t=g.skyTime,x=title?0:g.x,z=title?13:g.z;
        m.game=title?null:g;
        if(!title&&g.gates.here())GateScene.draw(m,g);
        else if(!title&&g.duel.here())Sanctum.court(m,g);
        else if(!title&&g.realm.here())CrownScene.draw(m,g);
        else if(!title&&g.j.area!=0)Isles.draw(m,g);
        else{
            mill(m,true,t);
            for(int i=0;i<g.world.sites.size();i++){
                Site p=g.world.sites.get(i);float d=len(p.x-x,p.z-z);
                if(g.gone(p)||d>31)continue;
                if(p.type==PERSON){villager(m,p,t,d<10);continue;}
                m.frame(p.x,ground(p.x,p.z),p.z,t*.85f,1);
                if(p.type==CRYSTAL||p.type==Valley.STONE){
                    float k=p.type==CRYSTAL?.17f:.41f,h=k*3.5f+.18f+sin(t*2+p.x)*.115f;
                    m.pillar(0,h-k*1.81f,0,0,k,k*1.81f,6,0x1eaca6);m.mat=GLOW;
                    m.pillar(0,h,0,k,0,k*1.65f,6,TEAL);m.ring(0,h,0,k*1.38f,.016f,18,0xfde397);
                    for(int s:SIDES)m.oval(s*k*1.67f,h+.19f*sin(t*3+s),0,.031f,.076f,.031f,4,0xffe78b);
                }else if(p.type==HERB){
                    for(int j=0;j<6;j++){
                        m.mat=PLAIN;float a=j*TAU/6;
                        m.beam(0,0,0,.232f*cos(a),.324f,.232f*sin(a),.099f,.008f,5,0x23705b);
                        m.mat=GLOW;m.oval(.118f*cos(a),.411f+.09f*sin(j*4),.118f*sin(a),.063f,.123f,.062f,6,0xdd8af7);
                    }
                }else if(p.type==CACHE){
                    m.frame(p.x,ground(p.x,p.z),p.z,.48f,1);
                    m.mat=WOOD;m.box(0,.289f,0,1,.569f,.61f,OAK);m.box(0,.56f,0,1.04f,.106f,.67f,BRASS);
                    for(int s:SIDES)m.box(.387f*s,.33f,0,.085f,.66f,.69f,BRASS);
                    m.mat=GLOW;m.box(0,.48f,.346f,.123f,.159f,.05f,0xffd66d);
                }else{
                    m.mat=GLOW;
                    for(int j=0;j<5;j++)m.beam(.2f*cos(j*2.4),.06f,.2f*sin(j*2.4),.12f*sin(t*5+j),.71f+.204f*sin(t*7+j),0,.177f,0,6,j%2==0?0xff6524:0xffbf43);
                }
                m.reset();
            }
            for(float[] p:g.crates){
                m.frame(p[0],ground(p[0],p[1]),p[1],0,1);m.mat=WOOD;
                m.box(0,.441f,0,.882f,.882f,.882f,0xa06a3c);
                for(int s:SIDES){
                    m.box(0,.435f+s*.381f,0,.934f,.11f,.933f,OAK);
                    m.beam(-.39f,.09f,s*.45f,.39f,.79f,s*.45f,.058f,.058f,5,0xd18d4e);
                }m.reset();
            }
            for(Game.Fox f:title&&g.j.area!=0?g.j.valley:g.foxes)if(f.hp>0&&len(f.x-x,f.z-z)<25)fox(m,f,t);
            for(int i=0;i<9;i++){
                float a=t*.22f+i*47,u=sin(a)*21,v=-22+cos(a)*14,h=10+i*.63f+sin(a*2);
                for(int s:SIDES)m.tri(u,h,v,u+.16f,h,v+.22f,u+s*.66f,h+.244f*sin(t*5+i),v+.27f,INK);
            }
        }
        if(title)return;
        CrownScene.extra(m,g);Isles.travel(m,g);
        m.mat=GLOW;
        for(Game.Bolt p:g.bolts)if(p.life>0){
            int color=p.coat>=0?Grimoire.COLOR[p.coat]:p.spell.color;
            float size=(p.size>0?p.size:p.spell.form==Grimoire.Form.BURST?.268f:.164f)*(1+p.charge);
            if(p.spell.school==Grimoire.EARTH)m.mat=Mesh.STONE;
            m.oval(p.x,p.y,p.z,size,size,size,8,p.spell.color);
            if(p.coat>=0||p.spin>0){
                float a=t*(3+p.spin*5);
                m.ring(p.x,p.y,p.z,size*1.29f,.038f,12,color);
                m.oval(p.x+cos(a)*size*1.4f,p.y,p.z+sin(a)*size*1.4f,.078f,.078f,.078f,5,color);
            }
            m.mat=EMBER;
            if(g.detail){
                float spin=t*(8+p.spin*5);
                for(int i=1;i<=9;i++){
                    float a=spin+i*1.72f,d=.009f*i,r=size*(.81f-i*.068f);
                    float u=p.x-p.vx*d+cos(a)*size,v=p.y-p.vy*d+sin(a)*size,w=p.z-p.vz*d;
                    m.oval(u,v,w,r,r,r,4,i%3==0?0xffefcb:color);
                }
            }
            m.beam(p.x,p.y,p.z,p.x-p.vx*.085f,p.y-p.vy*.085f,p.z-p.vz*.085f,size*.82f,.015f,6,color);
        }
        for(Game.Spark p:g.sparks)if(p.life>0){
            float k=.078f*sat(p.life*3);m.oval(p.x,p.y,p.z,k,k,k,4,p.color);
        }
        if(g.ward>0){
            m.ring(x,g.y+.062f,z,1.09f,.052f,38,TEAL);
            for(int i=0;i<12;i++){
                float a=i*TAU/12+t,u=x+cos(a),v=z+sin(a);
                m.oval(u,g.y+.77f+.47f*sin(a*2+t),v,.046f,.153f,.049f,4,TEAL);
            }
        }
        if(g.battle.spirits>0)for(int i=0;i<3;i++){
            float a=3*t+TAU*i/3;m.mat=GLOW;
            m.oval(g.x+cos(a),g.y+1.52f+.18f*sin(2*a),g.z+sin(a),.089f,.146f,.089f,7,Grimoire.COLOR[9]);
        }
        if(g.detail)g.fx.particles(m);
        Effects.draw(m,g);
        if(g.weather==2&&g.j.area!=Journey.DEEP&&g.j.area!=Journey.HALL&&g.j.area!=Journey.RUINS&&g.j.area!=Reign.CRYPT&&g.j.area!=Reign.GAOL){
            for(int i=0;i<265;i++){
                float u=x+8*sin(i*34.7),v=z+8*cos(i*24.8),h=g.y+7-(i*11.37f+t*9)%7;
                m.tri(u,h,v,u+.016f,h,v+.016f,u+.077f,h+.38f,v,0x86a2bb);
            }
        }
        m.reset();
    }
}
