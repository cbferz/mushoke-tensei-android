package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Grimoire.*;
import static com.cbferz.mushokutensei.Math3.*;

/** The sword hand owns a contact independently of the movement stick.
 * Press to intercept a blow, release to commit one cut. A cancel never attacks. */
final class Blade {
    static final int CUT=0,THRUST=1,SPIN=2,WAVE=3;
    static final String[] MOVES={"Тяжёлый удар","Выпад","Вихрь стали","Волна клинка"};
    static final String[] WEAPONS={"Рассвет","Зимняя грань","Сокол"};
    final Game g;
    boolean held;
    float startX,startY,hold,charge,imbue,focus,riposte,burst,shock,shake,lastTime,grace;
    float waveX,waveZ,waveYaw,waveRange;
    int direction,school,move,rank,lastDamage,lastColor;
    Blade(Game game){g=game;}
    void cancel(){held=false;hold=0;direction=0;}
    void travel(){
        cancel();imbue=riposte=burst=shock=shake=lastTime=grace=0;
        g.battle.slash=g.battle.parry=g.battle.thrown=g.battle.combo=0;
    }
    void infuse(int element,float seconds){school=element;imbue=seconds;}
    int tint(){return imbue>0?COLOR[school]:g.battle.style==0?0xffbe53:g.battle.style==1?0x70d7ff:0x9dffc3;}
    boolean ready(){return focus>=100;}
    float power(){return sat((hold-.16f)/.77f);}
    void press(float x,float y){
        Battle b=g.battle;
        if(held||g.aim.held||b.roll>0||g.cast>.26f||b.slashCd>.11f||b.stamina<8)return;
        held=true;startX=x;startY=y;hold=0;direction=0;
        g.facing=PI-g.yaw;
    }
    void steer(float x,float y){
        if(!held)return;
        float u=x-startX,v=y-startY;
        direction=len(u,v)<48?CUT:Math.abs(u)>Math.abs(v)?SPIN:v<0?THRUST:WAVE;
    }
    void release(){
        if(!held)return;
        int kind=direction;float force=power();cancel();
        if(g.screen!=Screen.PLAY)return;
        if(riposte>0&&kind==CUT&&force<.34f)g.battle.slashCd=0;
        if(force<.34f&&kind==CUT){g.battle.strike();return;}
        special(kind,force);
    }
    void step(float facing,float distance){
        for(float d=0;d<distance;d+=.14f){
            float s=Math.min(.14f,distance-d),x=g.x+sin(facing)*s,z=g.z+cos(facing)*s;
            if(g.blocked(x,z,.32f)||g.battle.wall(x,z))break;
            g.x=x;g.z=z;
        }
        if(!g.j.free())g.y=Math.max(g.floor(g.x,g.z),g.y);
        g.updateFocus();
    }
    void special(int kind,float q){
        Battle b=g.battle;
        if(b.slashCd>0||b.roll>0||g.cast>.26f)return;
        boolean ultimate=ready()&&q>=.96f;
        int cost=ultimate?0:kind==CUT?21:25;
        if(b.stamina<cost){g.note("Не хватает выносливости");return;}
        if(imbue<=0&&g.mana>=12){g.spend(12);infuse(b.current().school,7);}
        if(ultimate){focus=0;shock=.82f;infuse(b.current().school,12);kind=SPIN;g.note("Звёздный раскол");}
        b.stamina-=cost;move=kind;charge=q;
        g.art.move(kind+1);
        float a=PI-g.yaw;
        Fox target=b.nearest(g.x,g.z,kind==THRUST?7:4,true);
        if(target!=null)a=(float)Math.atan2(target.x-g.x,target.z-g.z);
        g.facing=a;
        waveX=g.x;waveZ=g.z;waveYaw=a;waveRange=kind==WAVE?13:kind==THRUST?5:ultimate?10:4;
        if(kind==THRUST){
            float distance=target==null?4.7f:Math.max(0,len(target.x-g.x,target.z-g.z)-1.22f);
            step(a,distance);grace=.23f;
        }
        burst=.49f;b.chain=kind==SPIN?1:2;b.slash=.39f;b.combo=0;b.slashCd=.63f;
        g.sfx=10;shake=.12f;
        for(Fox f:g.foxes)if(f.hp>0){
            float x=f.x-g.x,z=f.z-g.z,d=len(x,z),front=x*sin(a)+z*cos(a);
            if(!b.clear(g.x,g.z,f.x,f.z)||Math.abs(g.centre(f)-g.y-1)>3.6f)continue;
            if(kind==WAVE){if(d>13||front<0||Math.abs(x*cos(a)-z*sin(a))>1.3f+d*.17f)continue;}
            else if(kind==THRUST){
                float across=(f.x-waveX)*cos(a)-(f.z-waveZ)*sin(a);
                if(Math.abs(across)>1.55f||front>3||front< -6)continue;
            }else if(d>waveRange||kind==CUT&&front<.29f*d)continue;
            float mult=ultimate?5.3f:kind==CUT?2.45f:kind==WAVE?1.32f:1.75f;
            hit(f,attack()*mult*(.9f+.71f*q),true);
            if(f.hp>0){b.push(f,g.x,g.z,ultimate?21:7);b.interrupt(f,ultimate?1.5f:.42f);}
        }
    }
    float attack(){return g.art.strength()*(16+g.level()*2+g.power*3+rank*3)*(g.battle.bless>0?1.85f:1);}
    void pressure(Fox f,float n){
        if(f.hp<=0||f.broken>0||g.j.area==Reign.SIEGE&&f==g.foxes[0]&&g.realm.gate>0)return;
        f.lockAge=1.48f;
        f.strain+=n*(g.j.boss(f)?.63f:1);
        if(f.strain>=100){
            f.strain=0;f.broken=1.67f;f.wind=f.ritual=0;f.wait=1.91f;
            if(g.duel.here())g.duel.wind=0;
            g.fx.emit(GUARD,f.x,g.centre(f),f.z,1.93f,.52f);
            g.note("Стойка сломана  ·  Ударь мечом");
        }
    }
    void hit(Fox f,float amount,boolean heavy){
        Battle b=g.battle;
        g.fx.emit(imbue>0?school:Grimoire.HOLY,f.x,g.centre(f),f.z,heavy?1.23f:.71f,heavy?.47f:.29f);
        if(g.gates.relic==1)g.mana=Math.min(g.capacity(),g.mana+6);
        if(g.gates.relic==2)amount*=1.2f;
        if(f.mark>0)b.heal(7);
        if(f.broken>0){
            f.broken=f.strain=0;
            amount*=heavy?2.64f:2.08f;
            focus=Math.min(100,focus+19);b.stamina=Math.min(100,b.stamina+16);
            g.fx.emit(HOLY+12,f.x,g.centre(f),f.z,2.08f,.48f);g.note("Добивание");
        }else pressure(f,heavy?63:b.chain==2?49:32);
        if(riposte>0){amount*=2.15f;riposte=0;g.note("Ответный удар");}
        if(imbue>0){
            amount*=1.24f;
            switch(school){
                case FIRE:if(f.wet>0){amount*=1.6f;f.wet=0;}f.burn=4;break;
                case WATER:f.wet=8;f.burn=0;b.heal(4);break;
                case EARTH:b.interrupt(f,heavy?.84f:.31f);break;
                case WIND:b.push(f,g.x,g.z,13);b.stamina=Math.min(100,b.stamina+6);break;
                case FROST:b.interrupt(f,f.wet>0?2.2f:.64f);f.wet=f.burn=0;break;
                case CURE:b.heal(9);break;
                case CLEANSE:b.poison=b.scorch=b.chill=0;b.immune=3;break;
                case HOLY:amount*=f.species>=2?1.48f:1.11f;break;
                case GUARD:g.ward=Math.max(g.ward,.72f);break;
                case CALL:g.mana=Math.min(g.capacity(),g.mana+6);break;
                case MIX:f.burn=3;f.slow=4;break;
                case ARCANE:g.j.slow=1.36f;break;
            }
        }
        if(shock<=0)focus=Math.min(100,focus+(heavy?18:12));
        g.art.melee=true;b.damage(f,g.art.hit(f,amount,heavy),tint());g.art.melee=false;shake=heavy?.21f:.085f;
        g.sfx=heavy?10:8;
    }
    boolean defend(Fox f){
        Battle b=g.battle;
        if(grace>0||b.roll>0){
            if(b.roll>.24f){g.j.slow=1.45f;focus=Math.min(100,focus+22);g.note("Точное уклонение");}
            return true;
        }
        if(!held)return false;
        if(hold<=.24f&&b.stamina>=8){
            g.fx.emit(Grimoire.GUARD+12,g.x,g.y+1,g.z,1.64f,.51f);
            b.stamina=Math.min(100,b.stamina+18);focus=Math.min(100,focus+38);riposte=1.6f;
            pressure(f,64);g.art.intercept(f);b.interrupt(f,1.15f);g.j.slow=.83f;g.sfx=9;shake=.12f;
            g.burst(g.x,g.y+1,g.z,0xffe4a4);g.note("Парирование  ·  Отпусти меч");return true;
        }
        if(b.stamina>=15){
            b.stamina-=15;g.sfx=9;g.burst(g.x,g.y+1,g.z,0x9ddeff);return true;
        }
        cancel();g.note("Защита пробита");return false;
    }
    void tick(float dt){
        if(held)hold=Math.min(2,hold+dt);
        imbue-=dt;burst-=dt;shake-=dt;shock-=dt;riposte-=dt;grace-=dt;lastTime-=dt;
    }
}
