package com.cbferz.mushokutensei;

import java.util.Map;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Game.Screen.*;

/** Separate world instances share the hero, loadout and calendar. */
final class Journey {
    static final int SKY=1,DEEP=2,SONG=3,LAND=4,RUINS=5,HALL=6,SAND=7,ICE=8,DUEL=9;
    static final String[] NAMES={"Долина","Архипелаг","Библиотека","Песнь кита","Владения","Лабиринт","Дом","Дюны","Ледник","Цитадель","Астервик","Лунолесье","Солнцеград","Вулкан","Академия","Склеп","Осада","Темница","Пролив","Врата"};
    static final String[] EVENTS={"Перенос","Метеорит","Пробуждение","Зима","Разлом","Извержение"};
    static final String[] SEASONS={"Весна","Лето","Осень","Зима"};
    static final String[] RANKS={"F","E","D","C","B","A","S"};
    static final String[] TITLES={"Пустошь","Деревня","Город","Столица"};
    static final String[] PETS={"Яйцо","Детёныш","Дракон","Древний дракон"};
    static final float[][] TOMES={{0,5},{-9,-6},{9,-6}};
    static final float[][] HOMES={{-8,3},{8,3},{-8,-7},{8,-7},{0,-14}};
    static final float[][] MAZE={{-7,6,9,.55f},{10,6,6,.55f},{-11,-4,5,.55f},{7,-4,9,.55f},{-1,-12,.55f,4}};
    static final int[] MELODY={0,2,1,2};
    static final String[] NOTES={"До","Ми","Соль"};
    final Game g;
    final Forge forge;
    Fox[] valley;
    int area,tab,depth=1,books,year=1,age=16,generation=1,season,dragon,won,army,town,allies,
        history,damage,renown,contract,partner=-1,bond,command,festival,staff,ore,melody,transport;
    int kills,confirm,view,quest,questBase;
    float returnX,returnZ=13,altitude,seasonTime,shield=50,petCd,flow,ice,tide,cool,food=100,rest=100,slow;
    boolean academy,fort,family,armor,first,flight,crouch,rift,language;
    final float[][] pits=new float[12][4];
    int pitIndex;
    final Valley.Site[] residents=new Valley.Site[9];
    Journey(Game game){
        g=game;forge=new Forge(g);
        for(int i=0;i<residents.length;i++)residents[i]=new Valley.Site(Valley.PERSON,i,-1,0,0);
    }
    int population(){return area==LAND?Math.max(0,2*town-Integer.bitCount(damage))+(army>0?1:0):0;}
    void streets(float dt){
        for(int i=0;i<population();i++){
            Valley.Site p=residents[i];float t=g.time*.23f+i*1.52f;
            float lane=p.id%2==0?1:-1;
            float x=lane*(3.25f+sin(t*.72f)),z=sin(t)*9;
            if(rift){x=lane*4;z=10+i*.67f;}
            if(g.day>20||g.day<6)z*=.55f;
            float d=len(x-p.x,z-p.z);
            if(d>12){p.x=x;p.z=z;}
            p.gesture=Math.max(0,p.gesture-dt);
            if(len(p.x-g.x,p.z-g.z)<2.1f&&!rift){
                p.heading=turn(p.heading,(float)Math.atan2(g.x-p.x,g.z-p.z),.14f);
                if(!p.greeted){p.gesture=1.3f;p.greeted=true;}
                p.walk=0;continue;
            }
            p.greeted=false;
            if(d<.02f){p.walk=0;continue;}
            float step=Math.min(d,dt*(rift?4.7f:1.55f));
            p.heading=(float)Math.atan2(x-p.x,z-p.z);
            p.x+=step*sin(p.heading);p.z+=step*cos(p.heading);
            p.phase+=step*6;p.walk=sat(step/dt);
        }
    }
    boolean portalBlocked(float x,float z,float r){
        if(area!=SKY)return false;
        return len(x+15,z+9)<2.6f+r||len(x-15,z+16)<2.6f+r||len(x-1,z+35)<2.2f+r;
    }
    boolean aerial(){return area==SKY||area==SONG||flight;}
    boolean free(){return area==SKY||area==SONG||area==DEEP||flight;}
    boolean boss(Fox f){if(area==Gates.AREA)return g.gates.boss(f);return area!=0&&!g.realm.city()&&g.foxes.length>0&&g.foxes[0]==f&&area!=HALL;}
    boolean open(){return area==LAND||area==SAND||area==ICE;}
    float size(){if(area==Gates.AREA)return 50;return g.realm.here()?g.realm.size(): area==DUEL?14:area==RUINS?16:area==HALL?6:area==DEEP?23:area==SONG?37:area==SKY?54:31;}
    int rank(){return Math.min(6,renown/4);}
    float floor(float x,float z){
        if(area==Gates.AREA)return Trail.height(g.gates.id,x,z);
        if(g.realm.here())return g.realm.floor(x,z);
        if(area==0)return Valley.ground(x,z);
        if(area==SKY||area==SONG)return 0;
        if(!open())return 0;
        float y=0;
        for(float[] p:pits)if(p[2]>0&&p[3]==area){
            float d=len(p[0]-x,p[1]-z)/p[2];
            if(d<1)y=Math.min(y,-.43f*p[2]*ease(1-d));
        }
        return y;
    }
    boolean solid(float x,float z,float r){
        if(area==0)return g.world.blocked(x,z,r);
        if(Math.max(Math.abs(x),Math.abs(z))>size()-r)return true;
        if(area==Gates.AREA)return GateScene.solid(g.gates,x,z,r);
        if(g.realm.here())return g.realm.solid(x,z,r);
        if(portalBlocked(x,z,r))return true;
        if(area==RUINS)for(float[] w:MAZE)if(Math.abs(x-w[0])<w[2]+r&&Math.abs(z-w[1])<w[3]+r)return true;
        if(area==HALL&&(Math.abs(x)<1.5f+r&&Math.abs(z)<1+r||Math.abs(x+4)<1+r&&Math.abs(z+2)<2+r))return true;
        if(area==DEEP&&Math.abs(Math.abs(x)-14)<.8f+r&&Math.abs(z)<21+r)return true;
        if(area==DEEP&&Math.abs(Math.abs(x)-6)<.8f+r&&Math.abs(z-Math.round(z/6)*6)<.8f+r)return true;
        if(open())for(int i=0;i<buildings();i++)if(standing(i)&&nearHome(i,x,z,2.4f+r))return true;
        return false;
    }
    boolean standing(int i){return area!=LAND||(damage&(1<<i))==0;}
    int buildings(){return area==LAND?(town==0?0:town+1)+(academy&&town==3?1:0):4;}
    boolean nearHome(int i,float x,float z,float d){return Math.max(Math.abs(x-HOMES[i][0]),Math.abs(z-HOMES[i][1]))<d;}
    void crater(float x,float z,float r){
        if(!open()||r<1)return;
        for(int i=0;i<buildings();i++)if(nearHome(i,x,z,2.4f+r*.4f)){
            if(area==LAND){damage|=1<<i;g.note("Постройка разрушена");g.dirty=true;}else return;
        }
        float[] p=pits[pitIndex++%pits.length];p[0]=x;p[1]=z;p[2]=Math.min(6,r);p[3]=area;g.dirty=true;
    }
    void resetFoes(){
        if(area==Gates.AREA){g.gates.spawn();return;}
        if(g.realm.here()){g.realm.resetFoes();return;}
        if(area==DUEL){g.duel.create();return;}
        if(area==0){g.foxes=valley;return;}
        int n=area==HALL||area==SONG?0:area==RUINS?depth+2:area==LAND?(rift?4:0):area==SKY||area==DEEP?1:3;
        g.foxes=new Fox[n];
        for(int i=0;i<n;i++){
            float x=i==0?(area==SKY?4.3f:area==DEEP?3.5f:0):i%2==1?-5:5,z=i==0?(area==SKY?-3:area==DEEP?-7:area==RUINS?-8:-18):i<=2?1:10;
            Fox f=g.foxes[i]=new Fox(new float[]{x,z});
            f.species=i==0?(area==DEEP||area==ICE?2:3):i%3;
            f.extra=i==0?(area==RUINS?depth*80:150):10;
            f.lift=area==SKY?2.7f:area==DEEP?1.9f:0;
            f.hp=(won&(1<<area))!=0&&n==1?0:f.maxHp();f.wait=f.hp==0?9999:1;
        }
    }
    void go(int id){
        if(area==Reign.GAOL&&id!=Reign.GAOL&&!g.realm.escape){
            g.note("Сначала выйди из темницы");return;
        }
        if(area==Reign.SIEGE&&!g.realm.wonSiege&&id!=Reign.SIEGE)army=Math.max(0,army-2);
        g.art.reset();
        if(area==0){returnX=g.x;returnZ=g.z;valley=g.foxes;}
        g.blade.travel();area=id;transport=id==SKY?0:1;flight=false;first=false;melody=0;altitude=id==SKY?2.2f:id==SONG?3:id==DEEP?1:0;
        g.x=id==0?returnX:0;g.z=id==0?returnZ:id==DUEL?7:id==HALL?4:id==DEEP?11:13;
        if(id==Gates.AREA)g.gates.reset();else if(id>=Reign.CITY)g.realm.enter(id);
        if(id==LAND)for(int i=0;i<residents.length;i++){
            residents[i].x=i%2==0?3:-3;residents[i].z=i*2-7;
        }
        if(solid(g.x,g.z,.32f)){g.x=0;g.z=id==HALL?4:13;}
        g.y=floor(g.x,g.z)+altitude;g.yaw=g.dy=g.pace=0;g.facing=PI;g.pitch=id==SKY||id==SONG?.06f:.16f;
        g.waypoint=false;g.talking=null;g.cast=g.castCd=0;tide=flow=ice=0;g.ward=id==DUEL?0:3;
        g.fx.clear();g.motion.reset();g.battleMusic=0;
        for(Bolt b:g.bolts)b.life=0;
        for(Spark p:g.sparks)p.life=0;
        Battle b=g.battle;for(Battle.Zone q:b.zones)q.life=0;
        for(Battle.Ray r:b.rays)r.life=0;
        b.precision=b.mirror=b.echoDelay=b.spirits=b.storm=b.roll=b.sealTime=b.combineLeft=0;
        resetFoes();g.show(PLAY);g.dirty=true;
    }
    String foe(Fox f){
        if(area==Gates.AREA)return g.gates.foe(f);
        if(g.realm.here())return g.realm.foeName(f);
        if(area==DUEL)return Duel.NAMES[g.duel.level];
        if(!boss(f))return area==RUINS?"Дозорный печати":area==LAND?"Тень разлома":Battle.FOES[f.species];
        return area==SKY?"Алый дракон":area==DEEP?"Левиафан":area==RUINS?"Страж печати":area==LAND?"Демон разлома":area==ICE?"Белый великан":"Князь песка";
    }
    void kill(Fox f){
        renown++;kills++;g.dirty=true;g.art.souls=Math.min(30,g.art.souls+1);
        if(g.gates.relic==0)g.battle.heal(12);
        if(area==Gates.AREA){g.gates.killed(f);return;}
        if(g.realm.here()){g.realm.killed(f);return;}
        if(area!=0)f.wait=9999;
        if(area==DUEL){g.duel.victory();return;}
        if(!boss(f))return;
        if(area==LAND)rift=false;
        if((won&(1<<area))==0){
            won|=1<<area;g.gold+=35;g.gems+=3;renown+=2;
            if(area==SKY)dragon=Math.max(1,dragon);
            g.note(area==SKY?"Дракон побеждён  ·  Яйцо согрелось":foe(f)+"  ·  +35 золота  +3 кристалла");
        }
    }
    int tome(){
        for(int i=0;i<3;i++)if(len(g.x-TOMES[i][0],g.z-TOMES[i][1])<3&&g.y<4)return i;
        return -1;
    }
    int live(){int k=0;for(Fox f:g.foxes)if(f.hp>0)k++;return k;}
    String nearby(){
        if(area==Gates.AREA)return g.gates.useLabel();
        if(g.realm.here())return g.realm.useLabel();
        if(area==DUEL)return live()>0?"В долину":g.duel.level==3?"Новый турнир":"Следующий бой";
        if(area==0){
            for(float[] p:Valley.HOUSES)if(len(g.x-p[0],g.z-p[1])<4.2f)return "Войти в дом";
            return "";
        }
        if(area==SKY)return transport==0?"Полететь на ветру":"На корабль";
        if(area==DEEP)return tome()>=0?"Читать книгу":"Купол воздуха";
        if(area==SONG)return contract>0?(transport==2?"Сойти с кита":"Оседлать кита"):"Сыграть киту";
        if(area==RUINS)return live()==0?(depth==3?"Забрать реликвию":"Спуск ниже"):"Осталось врагов  "+live();
        if(area==HALL)return "Выйти из дома";
        if(open()){
            if(area==LAND)for(int i=0;i<population();i++)if(len(g.x-residents[i].x,g.z-residents[i].z)<2.1f)
                return "Поговорить";
            for(int i=0;i<buildings();i++)if(standing(i)&&nearHome(i,g.x,g.z,4))return "Войти в дом";
            if(area==LAND&&(history&2)!=0&&len(g.x+12,g.z-11)<4&&ore==0)return "Взять метеорит";
            return area==LAND?"Совет города":"Караван";
        }
        return "";
    }
    void use(){
        if(area==Gates.AREA){g.gates.use();return;}
        if(g.realm.here()){g.realm.use();return;}
        if(area==DUEL){g.duel.next();return;}
        if(area==SKY){transport=transport==0?1:0;return;}
        if(area==DEEP){
            int i=tome();
            if(i<0){if(g.mana>=15){g.spend(15);shield=60;g.note("Воздух восстановлен");}else g.note("Нужно 15 маны");return;}
            if((books&(1<<i))==0){books|=1<<i;g.power++;g.gems+=language?2:1;g.reward(language?80:40);}
            g.note(new String[]{"Гримуар прилива  ·  Цунами","Холод глубин  ·  Лёд","Бездна  ·  Водоворот"}[i]);return;
        }
        if(area==SONG&&contract>0){transport=transport==2?1:2;g.note(transport==2?"Кит несёт тебя":"Свободный полёт");return;}
        if(area==SONG){tab=5;g.show(ATLAS);return;}
        if(area==RUINS){
            if(live()>0){g.note("Победи стражей этажа");return;}
            if(depth==3){depth=1;staff++;g.gold+=60;go(LAND);g.note("Реликвия  ·  Посох усилен");}
            else{depth++;go(RUINS);}return;
        }
        if(area==HALL){go(view);return;}
        if(area==LAND&&nearby().equals("Поговорить")){
            if(rift)g.note("Страж разлома к северу от башни. Помоги нам!");
            else if(damage!=0)g.note("Нужен ремонт. Совет возьмёт 10 монет.");
            else if((history&2)!=0&&ore==0)g.note("Метеорит упал на юго-западе. Ищи золотой камень.");
            else g.note(academy?"В академии учат выбранной школе за 10 монет.":"Караван идёт в дюны. Возьми груз в гильдии.");
            return;
        }
        if(nearby().equals("Войти в дом")){view=area;go(HALL);return;}
        if(area==LAND&&(history&2)!=0&&len(g.x+12,g.z-11)<4&&ore==0){ore=1;staff+=2;g.note("Метеоритная руда  ·  Посох +2");return;}
        tab=area==LAND?2:4;g.show(ATLAS);
    }
    void tune(int n){
        g.sfx=n+5;
        if(MELODY[melody]!=n){melody=0;g.note("Начни мелодию снова");return;}
        if(++melody==4){
            contract=1;transport=2;melody=0;g.show(PLAY);g.note("Договор звёзд  ·  Кит принял песню");g.dirty=true;
        }
    }
    boolean pay(int gold,int gems){
        if(g.gold<gold||g.gems<gems){g.note("Нужно золота "+gold+"  ·  кристаллов "+gems);return false;}
        g.gold-=gold;g.gems-=gems;g.dirty=true;return true;
    }
    void disaster(int n){
        history|=1<<n;g.dirty=true;
        switch(n){
            case 0:
                for(Valley.Site p:g.world.sites)if(p.type==Valley.PERSON){
                    float x=-p.homeX,z=p.homeZ+4;
                    if(!g.world.blocked(x,z,.4f)){p.x=p.homeX=x;p.z=p.homeZ=z;}
                }break;
            case 1:crater(-12,11,6);break;
            case 2:if(town>0)damage|=1;won&=~(1<<SKY);rift=true;break;
            case 3:season=3;food=Math.max(5,food-30);g.weather=1;g.weatherTimer=90;break;
            case 4:rift=true;won&=~(1<<LAND);break;
            case 5:crater(13,-14,5);if(town>0)damage|=2;break;
        }
        if(area==LAND&&rift)resetFoes();
        g.note(EVENTS[n]+"   ·   "+new String[]{"Жители перемещены","Руда у кратера","Налёт на город","Запасы тают","Враги у столицы","Лава на востоке"}[n]);
    }
    void season(){
        seasonTime=0;g.realm.season();
        if(++season==4){season=0;age++;year++;}
        int income=Math.max(0,8*town+4*allies-4*Integer.bitCount(damage));
        g.gold+=income;food=clamp(food+town*8-4,0,100);rest=100;
        g.note(SEASONS[season]+"   ·   Доход "+income+" монет");g.dirty=true;
    }
    void inherit(){
        if(!family||age<40){g.note("Нужны семья и возраст от 40 лет");return;}
        g.realm.romance=-1;age=16;generation++;family=false;partner=-1;bond=0;renown/=2;g.battle.ally=-1;command=0;
        g.xp/=2;g.spent/=2;g.health=100;g.mana=g.capacity();
        for(int i=0;i<12;i++)g.battle.practice[i]/=2;
        go(LAND);g.note("Наследник   ·   Поколение "+generation);
    }
    void tick(float dt){
        if(area==SONG&&festival!=year&&len(g.x+10,g.z+11)<4&&Math.abs(g.y-5)<4){
            festival=year;g.gems+=3;g.reward(60);g.note("Дар золотого кита  ·  3 кристалла");
        }
        if(area==LAND)streets(dt);
        if((seasonTime+=dt)>=165)season();
        food=Math.max(0,food-dt*.043f);rest=Math.max(0,rest-dt*(g.sprint?.13f:.035f));
        flow-=dt;ice-=dt;tide-=dt;cool-=dt;slow-=dt;
        if(area==DEEP){
            shield=Math.max(0,shield-dt);
            if(shield==0&&g.ward<=0)g.health-=dt*4;
        }
        if(area==LAND&&(history&32)!=0&&len(g.x-13,g.z+14)<4&&g.y<.4f&&ice<=0&&g.ward<=0)g.health-=dt*13;
        if(armor&&g.mana<.05f)armor=false;
        if(armor&&g.mana>0){g.battle.armor=1;g.mana=Math.max(0,g.mana-2*dt);}
        if((petCd-=dt)<=0&&(dragon>=1||command==1&&g.battle.ally>=6)){
            Fox f=g.battle.nearest(g.x,g.z,13,false);
            if(f!=null){petCd=2.8f;g.battle.ray(g.x+1,g.y+1.6f,g.z,f.x,g.floor(f.x,f.z)+.75f+f.lift,f.z,0xffac55);
                g.battle.damage(f,8+dragon*5,0xff965d);}
        }
        if(free()){
            float desired=floor(g.x,g.z)+altitude;
            if(area==SKY){
                if(len(g.x-15,g.z+16)<9)desired=Math.max(desired,2.1f+sin(g.time*.19)*(1+g.weather));
                if(len(g.x-1,g.z+35)<7)desired=Math.max(desired,4.1f);
            }
            g.y+=(desired-g.y)*Math.min(1,dt*6);g.dy=0;
        }
    }
    float speed(){
        if(area==SKY&&transport==0)return 1.65f+.23f*cos(g.yaw-g.time*.08)+.12f*g.weather;
        if(free())return transport==2?2.5f:area==DEEP?1.25f:transport==0?1.8f:1.55f;
        return crouch?.46f:food<=0||rest<=0?.67f:1;
    }
    boolean sandbox,cargo;
    Map<String,Object> before;
    int price(){return (area==SAND?14:7)+season+allies;}
    void council(int n){
        switch(n){
            case 0:if(town<3&&pay(20+town*25,0)){town++;go(LAND);g.note(TITLES[town]+" основана");}break;
            case 1:
                if(town<2){g.note("Сначала построй город");return;}
                if(academy){if(pay(10,0)){g.battle.practice(g.battle.current().school,8);g.note("Практика школы +8");}}
                else if(pay(50,0)){academy=true;g.note("Академия открыта");}break;
            case 2:if(pay(15,0))army+=5;break;
            case 3:if(allies>=3)g.note("Все договоры подписаны");else if(pay(25,0)){allies++;renown++;}break;
            case 4:
                if(army<5){g.note("Нужно 5 бойцов");break;}
                boolean win=army+allies*3>=7+season*2;
                army-=win?2:5;
                if(win){renown+=3;g.gold+=27;g.gems++;g.note("Победа  ·  27 золота и кристалл");}
                else g.note("Поражение  ·  Потеряно 5 бойцов");break;
            case 5:if(damage==0)g.note("Все постройки целы");else if(pay(10,0)){damage=0;go(LAND);}break;
            case 6:if(fort||pay(0,4)){fort=true;go(SKY);g.x=-15;g.z=-3;}break;
            case 7:season();break;
            case 8:tab=6;break;
        }
    }
    void fly(int mode){
        if(area==Gates.AREA||area==HALL||area==RUINS||area==DUEL||area==DEEP||g.realm.here()&&!g.realm.city()){g.note("Нужно открытое небо");return;}
        flight=!flight;transport=flight?mode:1;altitude=flight?3:0;g.show(PLAY);
    }
    void life(int n){
        switch(n){
            case 0:if(pay(4,0)){food=rest=g.health=100;g.mana=g.capacity();g.note("Силы восстановлены");}break;
            case 1:for(int i=0;i<4;i++)season();break;
            case 2:if(dragon==3)g.note("Высшая ступень");else if(pay(0,2)){dragon++;g.note(PETS[dragon]);}break;
            case 3:
                if(g.battle.ally<6){g.note("Возьми наставника в отряд");return;}
                if(family&&partner!=g.battle.ally){g.note("Семья уже создана");return;}
                if(pay(3,0)){if(partner!=g.battle.ally)bond=0;partner=g.battle.ally;bond++;g.note("Совместная тренировка  ·  Дружба +1");}break;
            case 4:if(age>=18&&bond>=3&&partner>=6&&g.realm.romance<0){family=true;g.note("Семья основана");}else g.note("Нужны 18 лет и дружба 3");break;
            case 5:if(!family||age<40)g.note("Нужны семья и возраст от 40 лет");else g.show(SUCCESSION);break;
            case 6:command=(command+1)%3;break;
            case 7:if(dragon>=2)fly(3);else g.note("Сначала вырасти дракона");break;
            case 8:tab=5;break;
        }
    }
    void trade(int n){
        switch(n){
            case 0:if(quest==0){quest=1;questBase=kills;g.note("Заказ принят");}
                else if(kills-questBase>=3){quest=0;g.gold+=40;g.gems+=2;g.note("Заказ выполнен  ·  +40 золота");}break;
            case 1:if(!cargo){if(area==SAND)g.note("Возьми груз в другом регионе");else if(pay(5,0)){cargo=true;g.note("Доставь товар в дюны");}}
                else if(area==SAND){cargo=false;g.gold+=26;renown++;g.note("Товар доставлен  ·  +26 золота");}
                else g.note("Открой портал в дюны");break;
            case 2:if(pay(0,2)){staff++;g.note("Сила посоха +4");}break;
            case 3:armor=!armor;break;
            case 4:if(!language&&pay(8,0)){language=true;g.note("Изучен язык глубин");}break;
            case 5:
                if(!sandbox){before=Progress.encode(g);sandbox=true;g.mana=g.capacity();g.show(PLAY);g.note("Песочница  ·  Мана без ограничений");}
                break;
            case 6:g.weather=(g.weather+1)%4;g.weatherTimer=95;break;
            case 7:if(g.gems>0){g.gems--;g.gold+=price();}else g.note("Нет кристаллов");break;
            case 8:if(pay(3,0)){g.herbs++;g.note("Мята +1");}break;
        }
    }
    void ocean(int i){
        if((books&(1<<i))==0){g.note("Отыщи книгу в библиотеке");return;}
        if(g.mana<20){g.note("Не хватает маны");return;}
        g.show(PLAY);g.spend(20);g.note(Atlas.MAGIC[i]);
        if(i==0){tide=2;g.battle.area(Grimoire.ALL[9],g.x,g.z,14,2,false);}
        if(i==1){ice=25;g.battle.area(Grimoire.ALL[34],g.x,g.z,12,1,false);}
        if(i==2){flow=9;g.battle.zone(Grimoire.ALL[26],g.x,g.z,9,9,.5f,0);}
    }
}
