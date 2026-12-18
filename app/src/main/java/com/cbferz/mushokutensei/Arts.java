package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Grimoire.*;

/** Independent left-hand spell and equipment bonuses, shared by every map. */
final class Arts {
    static final String[] WEAPON={"Меч","Парные мечи","Катана","Двуручник","Копьё","Кинжалы","Лук","Коса"};
    static final String[] PERK={"Парирование","Двойной удар","Кровотечение","Ломает броню","Дальность 4,8 м","Удар в спину","Стрела до 24 м","Похищение жизни"};
    static final float[] MULT={1,.72f,1.14f,1.72f,1.1f,.77f,1.24f,1.04f};
    static final float[] SPEED={1,.82f,.91f,1.58f,1.12f,.63f,1.36f,1.16f};
    static final String[] LEFT={"Пусто","Двойная руна","Поток маны","Некромантия","Врата","Кровавая луна","Часы","Сингулярность"};
    static final String[] INFO={"Выбери чары","Стихия ячейки II","Кража маны","Призвать павших","Поставить / вернуться","Обменять 18 ОЗ на мощь","Замедлить врагов","Притянуть врагов"};
    static final int[] COST={0,14,0,20,11,0,21,19};
    static final String[] METAL={"Железо","Серебро","Мифрил","Сумрак","Звёздная сталь"};
    static final String[] SIGIL={"Без печати","Раскол","Вампир","Пламя","Иней","Азарт"};
    static final int[] DYE={0x962639,0x2366a8,0x196549,0x543b89,0xc48328,0x293040};
    final Game g;
    // 8 weapons x 5 alloys x 6 seals, stored as 40 bitmasks, never as random strings.
    final int[] collection=new int[40];
    int weapon,metal,seal,chosen,alloy,etched,skill,left,cape,gear,souls,undead,lastMove=-1,adapt=-1,repeat,combo;
    float portalX,portalZ,cooldown,raise,beat,cinema,finalYaw,timer,sigil,drain,echo;
    float path,angle,startYaw,startElevation,tx,tz,shade,cloth,velocity;
    boolean portal,melee,circle;
    final float[][] steps=new float[22][5];
    int foot,trailCount;
    final float[] trailX=new float[64],trailY=new float[64];
    Arts(Game game){g=game;for(int i=0;i<8;i++)collection[i*5]=1;}
    String name(){return WEAPON[weapon];}
    String legend(){return skill>=100?"Бог меча":skill>=60?"Мастер":skill>=20?"Рыцарь":"Ученик";}
    boolean owned(){return (collection[chosen*5+alloy]&(1<<etched))!=0;}
    void loot(int type,int tier){
        chosen=(type+tier)%8;alloy=1+tier%4;etched=1+type%5;
        collection[chosen*5+alloy]|=1<<etched;
    }
    void smith(int n){
        switch(n){
            case 0:chosen=(chosen+1)%8;break;
            case 1:alloy=(alloy+1)%5;break;
            case 2:etched=(etched+1)%6;break;
            case 3:
                if(!owned()){
                    int price=Math.max(2,5+alloy*4+etched-(g.realm.lot>=2?5:0));
                    int gems=alloy+(etched>0?1:0);
                    if(!g.j.pay(price,Math.max(0,gems-g.realm.stock)))return;
                    g.realm.stock=Math.max(0,g.realm.stock-gems);collection[chosen*5+alloy]|=1<<etched;
                }
                weapon=chosen;metal=alloy;seal=etched;g.show(Screen.PLAY);g.note(name()+"  ·  "+PERK[weapon]);break;
            case 4:cape=(cape+1)%DYE.length;break;
            case 5:gear=(gear+1)%4;break;
            case 6:left=(left+1)%LEFT.length;break;
            case 7:g.realm.menu(8);break;
            case 8:g.realm.menu(9);break;
        }
    }
    float strength(){
        return MULT[weapon]*(1+.12f*metal+.005f*skill+(skill>=100?.22f:0))*(g.y>g.floor(g.x,g.z)+.49f?1.26f:1);
    }
    float reach(){return weapon==4?4.8f:weapon==3||weapon==7?3.7f:weapon==5?2.36f:2.94f;}
    void move(int kind){
        if(timer>0&&kind!=lastMove)combo=Math.min(3,combo+1);else combo=0;
        lastMove=kind;timer=2.3f;
        if(g.realm.area()==Reign.SIEGE&&g.realm.near(0,-2,4))g.realm.ram(kind==0?16:31);
    }
    float hit(Fox f,float power,boolean heavy){
        Battle b=g.battle;
        if(weapon==7||seal==2)b.heal(heavy?6:3);
        if(weapon==2||seal==3)f.burn=Math.max(f.burn,2.4f);
        if(weapon==5&&sin(f.angle)*(g.x-f.x)+cos(f.angle)*(g.z-f.z)<0)power*=2.6f;
        if(seal==4)f.slow=3;
        if(seal==5){power*=1.34f;g.health=Math.max(1,g.health-2);}
        if(f.plate>0){
            f.plate=Math.max(0,f.plate-(weapon==3||seal==1?50:heavy?27:12));
            if(f.plate>0)power*=.61f;else g.note("Броня разбита");
        }
        if(g.j.area==Reign.CRYPT&&g.realm.monster==3&&g.foxes[0]==f){
            repeat=adapt==weapon?Math.min(4,repeat+1):0;adapt=weapon;power*=1-.15f*repeat;
        }
        power*=1+.17f*combo;
        if(weapon==1){power*=1.77f;b.ray(g.x+cos(g.facing)*.38f,g.y+1,g.z-sin(g.facing)*.38f,f.x,g.centre(f),f.z,g.blade.tint());}
        skill=Math.min(100,skill+1);
        if(power>=f.hp&&(heavy||combo>=2)&&!g.j.first&&g.detail){
            finalYaw=(float)Math.atan2(f.x-g.x,g.z-f.z);
            g.j.slow=Math.max(g.j.slow,.65f);
            // Do not orbit through a wall, even if the victim is behind the hero.
            cinema=.53f;
            for(int i=1;i<=8;i++){
                float view=turn(g.yaw,finalYaw+.43f,i/8f);
                for(float d=.35f;d<3.6f;d+=.3f){
                    if(g.obscured(g.x-sin(view)*d,g.y+1,g.z+cos(view)*d)){cinema=0;break;}
                }
                if(cinema==0)break;
            }
        }
        return power;
    }
    void intercept(Fox f){
        if(f.species>=2&&len(g.x-f.x,g.z-f.z)>2.35f){
            g.battle.ray(g.x,g.y+1,g.z,f.x,g.centre(f),f.z,0x55ffff);
            g.battle.damage(f,35+g.level(),0x66eeff);g.note("Чары отражены");
        }
    }
    void down(){trailCount=1;trailX[0]=g.aim.fromX;trailY[0]=g.aim.fromY;path=angle=tx=tz=0;circle=false;startYaw=g.yaw;startElevation=g.aim.elevation;}
    void trace(float x,float y){
        Aim a=g.aim;float u=x-a.lastX,v=y-a.lastY,d=len(u,v);
        if(d<2)return;
        if(trailCount<64&&len(x-trailX[trailCount-1],y-trailY[trailCount-1])>=6){
            trailX[trailCount]=x;trailY[trailCount++]=y;
        }
        if(path>0)angle+=(float)Math.atan2(tx*v-tz*u,tx*u+tz*v);
        path+=d;tx=u;tz=v;
        if(path>184&&Math.abs(angle)>4.85&&len(x-a.fromX,y-a.fromY)<30)circle=true;
    }
    void cast(Spell s,float q,float x,float z){
        if(circle){sigil=1.6f;g.battle.heal(7);g.note("Круг завершён  ·  Сила ×1,6");}
        if(s.form!=Form.SHOT&&s.form!=Form.SPRAY&&s.form!=Form.BURST)g.realm.terrain(s.school,x,z,q);
        if(g.realm.area()==Reign.COLLEGE&&g.realm.exam==2&&s.school==WATER&&g.battle.melds>g.realm.trial&&g.realm.firstFire)g.realm.pass();
        if(g.realm.area()==Reign.COLLEGE)g.realm.firstFire=s.school==FIRE;
        if(left==1&&cooldown<=0&&g.mana>=14)offhand();
    }
    void meteor(){
        if(!g.realm.city()){g.note("Печать действует только в столице");return;}
        if(g.health<=25||g.mana<68){g.note("Нужно 68 маны и больше 25 здоровья");return;}
        g.show(Screen.PLAY);g.spend(68);g.health-=25;
        g.battle.zone(ALL[76],g.x,g.z,13,6,1.5f,0);g.weather=1;g.weatherTimer=8;
        for(int i=0;i<8;i++){
            float[] p=Reign.HOMES19[i];
            if(g.realm.near(p[0],p[1],13)){
                g.realm.terrain(FIRE,p[0],p[1],1);
                g.battle.ray(p[0]+5,18,p[1]+4,p[0],0,p[1],0xff6828);
            }
        }
        g.blade.shake=.38f;g.sfx=10;g.realm.arrest=3;g.realm.alarm=Math.max(2,g.realm.alarm);g.note("Запретная магия  ·  Городская стража в пути");
    }
    void offhand(){
        if(left==0){g.realm.menu(8);return;}
        if(cooldown>0||g.mana<COST[left]){g.note(cooldown>0?"Чары восстанавливаются":"Не хватает маны");return;}
        Battle b=g.battle;
        Fox f=b.nearest(g.x,g.z,19,true);
        if((left==1||left==2)&&f==null){g.note("Нужна цель впереди");return;}
        if(left==5&&g.health<=18){g.note("Нужно больше 18 здоровья");return;}
        if(left==3&&souls==0){g.note("Сначала победи врага");return;}
        if(left==4&&portal&&g.blocked(portalX,portalZ,.32f)){portal=false;g.note("Путь закрыт");return;}
        if(COST[left]>0)g.spend(COST[left]);cooldown=left==1?1.25f:5;echo=.62f;g.sfx=2;
        switch(left){
            case 1:
                Spell s=ALL[b.slots[1]/7*7];
                b.ray(g.x+.4f,g.y+1,g.z,f.x,g.centre(f),f.z,s.color);
                b.impact(f,s,.84f);break;
            case 2:b.damage(f,13,0x67ffff);b.ray(f.x,g.centre(f),f.z,g.x,g.y+1,g.z,0x67ffff);
                g.mana=Math.min(g.capacity(),g.mana+22);break;
            case 3:undead=Math.min(4,souls);souls-=undead;raise=28;beat=0;break;
            case 4:if(portal)b.teleport(portalX,portalZ);else{portalX=g.x;portalZ=g.z;}
                portal=!portal;cooldown=.9f;break;
            case 5:g.health-=18;b.bless=16;drain=12;break;
            case 6:b.eye=7;cooldown=11;break;
            case 7:b.zone(ALL[81],g.x,g.z,10,5,.46f,0);break;
        }
        g.dirty=true;g.burst(g.x,g.y+1,g.z,0x55ffff);g.note(LEFT[left]);
    }
    void reset(){
        portal=false;cinema=raise=timer=echo=sigil=0;combo=repeat=0;adapt=-1;
        for(float[] p:steps)p[3]=0;
    }
    void tick(float dt){
        cooldown-=dt;raise-=dt;cinema-=dt;timer-=dt;sigil-=dt;drain-=dt;echo-=dt;
        if(raise>0&&(beat-=dt)<=0){
            beat=1.55f;Fox f=g.battle.nearest(g.x,g.z,13,false);
            if(f!=null)for(int i=0;i<undead&&f.hp>0;i++){
                g.battle.ray(g.x+sin(1.57*i)*1.5f,g.y+1,g.z+cos(1.57*i)*1.5f,f.x,g.centre(f),f.z,0x92f496);
                g.battle.damage(f,8,0x92f496);
            }
        }
        velocity+=(g.pace-cloth)*dt*52-velocity*dt*9;cloth+=velocity*dt;
        for(float[] p:steps)p[3]-=dt;
        if(!g.detail||g.j.free()||g.y>g.floor(g.x,g.z)+.07f||g.pace<.27f)return;
        float[] prev=steps[(foot+21)%22];
        if(prev[3]>0&&len(g.x-prev[0],g.z-prev[1])<.77f)return;
        float[] p=steps[foot++%22];p[0]=g.x;p[1]=g.z;p[2]=g.facing;p[3]=7;p[4]=foot%2==0?-.11f:.11f;
    }
}
