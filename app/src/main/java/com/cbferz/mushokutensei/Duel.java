package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Math3.*;

/** A duel is optional. Victory unlocks the next opponent, with no reset of the valley. */
final class Duel {
    static final String[] NAMES={"Сэр Каэл","Искра бурь","Рыцарь зимы","Владыка пепла"};
    static final int[] GEMS={0xffac47,0x49efcd,0x68ceff,0xff5436};
    static final String[] ATTACK={"Рубящий удар","Прорыв","Печать","Кольцо огня"};
    final Game g;
    int level,wins,pattern,move;
    float wind,length,angle,impact,x,z,fall,reach,manual;
    boolean enraged;
    Duel(Game game){g=game;}
    boolean here(){return g.j.area==Journey.DUEL;}
    void create(){
        Fox f=new Fox(new float[]{0,-3});
        f.species=3;f.extra=34+level*80;f.hp=f.maxHp();f.wait=1.25f;f.lift=.38f;
        g.foxes=new Fox[]{f};pattern=0;manual=wind=impact=fall=0;enraged=false;
    }
    void victory(){
        wind=0;fall=1;wins++;g.blade.rank=Math.max(g.blade.rank,level+1);
        g.gold+=22+level*9;g.gems+=2;g.blade.focus=Math.min(100,g.blade.focus+30);
        g.note("Победа  ·  Клинок +"+g.blade.rank+"   ·   "+(31+level*9)+" золота");g.sfx=3;
    }
    void next(){
        if(g.foxes[0].hp>0){g.j.go(0);return;}
        level=(level+1)%4;g.j.go(Journey.DUEL);
        g.health=100;g.mana=g.capacity();g.battle.stamina=100;
    }
    void follow(float dt){
        if(!here()||g.foxes[0].hp<=0)return;
        manual-=dt;
        Fox f=g.foxes[0];
        if(g.aim.manual||manual>0)return;
        float a=(float)Math.atan2(f.x-g.x,g.z-f.z);
        g.yaw=turn(g.yaw,a,.12f)%TAU;
        if(!g.aim.held&&g.pace<.1f&&g.battle.slash<=0)g.facing=PI-g.yaw;
    }
    void update(Fox f,float d,float dt){
        Battle b=g.battle;
        if(!enraged&&f.hp<=.46f*f.maxHp()){
            enraged=true;g.burst(f.x,1,f.z,GEMS[level]);g.note("Вторая фаза  ·  Темп растёт");
        }
        float dir=(float)Math.atan2(g.x-f.x,g.z-f.z);
        if(wind>0){
            wind-=dt;f.angle=angle;f.speed=0;
            if(wind>0)return;
            f.wait=enraged?.78f:1.2f;impact=.44f;
            float u=g.x-x,v=g.z-z,forward=u*sin(angle)+v*cos(angle);
            boolean touch;
            if(move==0)touch=d<3.6f&&forward>-.27f;
            else if(move==1){
                touch=forward>-.4f&&forward<reach+1&&Math.abs(u*cos(angle)-v*sin(angle))<1.38f;
                float travel=touch?Math.max(0,forward-2.24f):reach;
                f.x=clamp(x+sin(angle)*travel,-13,13);f.z=clamp(z+cos(angle)*travel,-13,13);
            }else if(move==2){
                touch=len(u,v)<2.95f;b.ray(x,14,z,x,0,z,GEMS[level]);g.burst(x,.3f,z,GEMS[level]);
            }else touch=d<6.7f&&d>1.84f;
            if(touch&&g.hit<=0&&g.y<1.08f){
                float health=g.health;b.incoming(f);
                if(g.health<health&&b.immune<=0){
                    if(level!=3)b.scorch=0;
                    if(level==1)b.stamina=Math.max(0,b.stamina-18);
                    if(level==2)b.chill=3.7f;
                }
            }
            return;
        }
        f.angle=turn(f.angle,dir,.16f);
        if(f.wait<=0&&(d<10||level>0)){
            int cycle=pattern++%4;
            move=d>3.18f?(cycle%2==0?1:2):cycle==0?0:cycle==1?level==0?1:3:cycle==2?2:0;
            if(level==1&&cycle%2==1)move=1;
            if(level==2&&cycle%2==0)move=2;
            if(level==3&&enraged&&cycle%2==0&&d<6.7f)move=3;
            x=move==2?g.x:f.x;z=move==2?g.z:f.z;
            reach=Math.min(10,d+1.6f);angle=dir;f.speed=0;
            length=wind=(move==0?.79f:move==1?level==1?.64f:.88f:1.18f)*(enraged?.77f:1);
            return;
        }
        float a=d>2.42f?dir:dir+((pattern%2==0?1:-1)*1.78f);
        float speed=(d>4?3.15f:1.83f)*(enraged?1.33f:1)*(f.slow>0?.36f:1);
        f.speed=speed;f.x=clamp(f.x+sin(a)*speed*dt,-13,13);f.z=clamp(f.z+cos(a)*speed*dt,-13,13);
    }
}
