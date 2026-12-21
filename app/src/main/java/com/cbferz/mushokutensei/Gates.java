package com.cbferz.mushokutensei;

import java.util.Map;
import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Game.Screen.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Progress.*;

/** Sixteen journeys, four independent trails. Bit positions never change between saves. */
final class Gates {
    static final int AREA=19;
    static final String[] REGIONS={"Изумрудный бор","Край северного сияния","Янтарные пески","Земли затмения"};
    static final String[] NAMES={"Тропа светляков","Камни эха","Сердце дубравы","Белый рог",
        "Звон льда","Снежный дозор","Последний фонарь","Трон вьюги",
        "Пыльный тракт","Семь клинков","Чаша оазиса","Суд полудня",
        "Кузница пепла","Бег по углям","Круг угасания","Чёрное солнце"};
    static final String[] LORE={"Лес прячет ворота в корнях старых кедров.","Подо льдом ещё горит свет погибшей башни.",
        "Город стёрт с карт. Ключи остались у каравана.","В кузнице отлили цепь для самого солнца."};
    static final String[] BOSSES={"Олень тысячи ветвей","Ледяная гарпия","Скорпион султана","Пожиратель солнца"};
    static final String[] DANGER={"Корни! Уйди из круга","Разлом! Уйди с креста","Волна! Прыгай","Метеоры! Смени позицию"};
    static final String[] MINIONS={"Каменный жук","Коготь чащи","Чародей льда","Пепельный глаз"};
    static final String[] RELICS={"Зелёный янтарь","Ледяная призма","Зуб скорпиона","Уголь затмения"};
    static final String[] PERKS={"+12 здоровья за победу над врагом","+6 маны за попадание мечом","+20% к урону меча","+18% к силе заклинаний"};
    static final int BEACON=0,SEQUENCE=1,HOLD=2,BOSS=3,CAST=4,HUNT=5,ESCORT=6,RACE=7;
    static final int[] TYPES={BEACON,SEQUENCE,HOLD,BOSS, CAST,HUNT,ESCORT,BOSS, RACE,HUNT,SEQUENCE,BOSS, CAST,RACE,HOLD,BOSS};
    static final String[] TEXT={"Разбуди три алтаря у дороги.","Коснись трёх рун в указанном порядке.",
        "Удерживай три круга, пока идёт заряд.","Победи стража у дальних врат.",
        "Примени нужную стихию у каждой печати.","Победи всех врагов на тропе.",
        "Проводи огонёк до врат. Держись рядом.","Пройди три арки до истечения времени."};
    static final int[][] ORDER={{2,1,3},{2,1,3},{1,3,2},{3,1,2}};
    static final int[][] ELEMENTS={{0,1,2},{0,3,0},{1,2,3},{1,2,1}};
    final Game g;
    int id,chapter,cleared,caches,relic=-1,stage,mastered;
    boolean done,hard,treasure;
    float time,hold,follower,warning,recovery,px,pz;
    int volley;
    Screen from=TITLE;
    Gates(Game game){g=game;}
    boolean here(){return g.j.area==AREA;}
    static int bit(int n){return 1<<n;}
    boolean open(int n){return n%4==0||(cleared&bit(n-1))!=0;}
    int type(){return TYPES[id];}
    int zone(){return id/4;}
    int point(){return stage>=3?4:type()==SEQUENCE?ORDER[zone()][stage]:stage+1;}
    float x(int p){return Trail.ROUTES[id][p];}
    float z(int p){return Trail.z(p);}
    float cacheX(){return id%2==0?32:-32;}
    float cacheZ(){return 15-(id%4)*10;}
    float distance(float x,float z){return len(g.x-x,g.z-z);}
    float dist(int p){return distance(x(p),z(p));}
    boolean found(){return (caches&bit(id))!=0;}
    boolean boss(Fox f){return type()==BOSS&&g.foxes.length>0&&g.foxes[0]==f;}
    int tint(){return GateScene.LIGHT[zone()];}
    String foe(Fox f){return boss(f)?BOSSES[zone()]:MINIONS[f.species];}
    int required(){return ELEMENTS[zone()][Math.min(2,stage)];}
    float limit(){return (zone()==3?30:37)*(hard?.76f:1);}
    void menu(){
        from=g.screen==TITLE?TITLE:PLAY;
        chapter=zone();g.show(GATES);
    }
    void close(){g.show(from);}
    void launch(int n,boolean elite){
        if(n<0||n>15||!open(n)||elite&&(cleared&bit(n))==0||g.j.area==Reign.GAOL)return;
        id=n;chapter=zone();hard=elite;
        g.j.go(AREA);
        g.yaw=(float)Math.atan2(x(1),19);g.facing=PI-g.yaw;g.pitch=.115f;
        guide();
        g.day=new float[]{9.35f,17.92f,16.9f,18.19f}[zone()];
        g.weather=0;g.weatherTimer=120;
        g.note(TEXT[type()]);
    }
    void reset(){
        stage=volley=0;time=hold=warning=0;recovery=2.4f;done=treasure=false;follower=z(0);
        g.x=0;g.z=z(0);
    }
    void spawn(){
        int count=type()==BOSS?3:type()==HUNT?7:type()==RACE?3:6;
        g.foxes=new Fox[count];
        for(int i=0;i<count;i++){
            boolean chief=i==0&&type()==BOSS;
            int p=type()==BOSS?i==0?4:i:1+i%3;
            float a=x(p)+(chief?0:i%2==0?-2.65f:2.65f),b=z(p)+(i==6?-9:i<3?-2:3);
            if(g.blocked(a,b,.33f))a=Trail.road(id,b);
            Fox f=g.foxes[i]=new Fox(new float[]{a,b});
            f.species=chief?zone()==2?1:zone()==1?2:zone()==3?3:0:(i+id)%4;
            f.extra=(chief?260+55*zone():zone()*12)+(hard?(chief?260:70):0);
            f.hp=f.maxHp();f.wait=1.1f+i*.12f;
            f.plate=chief||hard&&i%2==0?44:0;
        }
    }
    Fox closest(){
        Fox best=null;float d=9999;
        for(Fox f:g.foxes)if(f.hp>0&&distance(f.x,f.z)<d){best=f;d=distance(f.x,f.z);}
        return best;
    }
    void earn(){
        if(done)return;
        done=true;warning=0;treasure=false;
        boolean first=(cleared&bit(id))==0;
        boolean newStar=hard&&(mastered&bit(id))==0;
        cleared|=bit(id);if(hard)mastered|=bit(id);
        int pay=newStar?100:first?45:12;
        g.gold+=pay;g.reward(newStar?140:first?80:15);
        if(first||newStar){g.gems+=newStar?6:3;g.potions++;g.j.ore++;}
        if(first&&type()==BOSS)relic=zone();
        g.health=100;g.mana=g.capacity();g.ward=6;g.dirty=true;g.sfx=3;
        g.fx.emit(7,g.x,g.y+1,g.z,3,1);
        g.note(first&&type()==BOSS?"Надето  ·  "+RELICS[zone()]:"Пройдено  ·  +"+pay+" золота");
    }
    void killed(Fox f){if(boss(f)||type()==HUNT&&g.j.live()==0)earn();}
    void attune(){
        if(stage>=3)return;
        int p=point();
        g.burst(x(p),g.floor(x(p),z(p))+1,z(p),tint());
        stage++;hold=0;g.dirty=true;g.sfx=3;
        if(stage==3)earn();
        else {g.mana=Math.min(g.capacity(),g.mana+18);g.note("Печать снята   ·   "+stage+" / 3");}
    }
    void cast(int school){
        if(!here()||done||type()!=CAST||dist(point())>4.5f)return;
        if(school==required())attune();else g.note("Нужная школа  ·  "+Grimoire.SCHOOL[required()]);
    }
    int near(){
        for(int p=1;p<=3;p++)if(dist(p)<3.35f)return p;
        return -1;
    }
    String useLabel(){
        if(!found()&&distance(cacheX(),cacheZ())<3.2f)return "Открыть сундук";
        if(done)return id%4==3?"Карта врат":"Следующая тропа";
        if(type()==BEACON&&dist(point())<3.35f)return "Зажечь алтарь";
        if(type()==SEQUENCE&&near()>0)return "Руна "+near();
        return "";
    }
    void use(){
        if(!found()&&distance(cacheX(),cacheZ())<3.2f){
            caches|=bit(id);treasure=false;g.potions+=2;g.j.ore+=2;g.gold+=30;g.dirty=true;g.sfx=3;
            g.note("Тайник  ·  2 зелья, 2 руды и 30 золота");return;
        }
        if(done){if(id%4==3)menu();else launch(id+1,false);return;}
        if(type()==BEACON&&dist(point())<3.35f)attune();
        else if(type()==SEQUENCE&&near()>0){
            if(near()==point())attune();
            else {stage=0;g.note("Порядок нарушен. Начни с руны "+point());}
        }
    }
    String objective(){
        if(done)return "Победа  ·  "+(found()?"Тайник найден":"Остался тайник");
        switch(type()){
            case BOSS:return warning>0?DANGER[zone()]:BOSSES[zone()];
            case ESCORT:return distance(Trail.road(id,follower),follower)>6?"Вернись к огоньку":"Проводи огонёк  ·  "+(int)((40-follower)*100/76)+"%";
            case CAST:return "У печати  ·  "+Grimoire.SCHOOL[required()]+"  "+stage+"/3";
            case SEQUENCE:int[] order=ORDER[zone()];return "Руны   "+order[0]+" → "+order[1]+" → "+order[2]+"    ·    "+stage+"/3";
            case HUNT:return "Охота  ·  Осталось "+g.j.live();
            case RACE:return "Арки   "+stage+"/3   ·   "+(int)Math.ceil(limit()-time)+" с";
            case HOLD:return "Защита "+stage+"/3  ·  "+(int)(hold/5*100)+"%";
            default:return "Зажги алтари  ·  "+stage+"/3";
        }
    }
    void guide(){
        float a=x(point()),b=z(point());
        if(type()==BOSS){a=g.foxes[0].x;b=g.foxes[0].z;}
        if(type()==HUNT){Fox f=closest();if(f!=null){a=f.x;b=f.z;}}
        if(type()==ESCORT){a=Trail.road(id,follower);b=follower;}
        if(done){a=x(4);b=z(4);}
        if(treasure&&!found()){a=cacheX();b=cacheZ();}
        g.wx=a;g.wz=b;g.waypoint=!done||treasure;
    }
    void tick(float dt){
        if(!here())return;
        if(!done){
            time+=dt;
            switch(type()){
                case HOLD:
                    hold=clamp(hold+dt*(dist(point())<=3.7f?1:-.42f),0,5);
                    if(hold>=5)attune();break;
                case ESCORT:
                    if(distance(Trail.road(id,follower),follower)<=6)follower=Math.max(-36,follower-2.4f*dt);
                    if(follower<=-36&&dist(4)<5)earn();break;
                case RACE:
                    if(time>limit()){stage=0;time=0;g.x=0;g.z=z(0);g.y=g.floor(g.x,g.z);g.motion.reset();g.note("Время вышло  ·  Новый забег");}
                    else if(dist(point())<2.9f)attune();break;
                case BOSS:hazard(dt);break;
            }
        }
        guide();
    }
    static final float[] DX={0,3.8f,-3.8f,0,0},DZ={0,0,0,3.8f,-3.8f};
    boolean struck(float x,float z){
        float a=Math.abs(x-px),b=Math.abs(z-pz),d=len(a,b);
        switch(zone()){
            case 0:return d<3.15f;
            case 1:return Math.min(a,b)<1.17f&&Math.max(a,b)<9;
            case 2:return d<6.2f&&g.y<g.floor(x,z)+.46f;
            default:for(int i=0;i<5;i++)if(len(x-px-DX[i],z-pz-DZ[i])<1.86f)return true;return false;
        }
    }
    void hazard(float dt){
        Fox f=g.foxes[0];
        if(f.hp<=0){earn();return;}
        if(f.freeze>0||f.broken>0||g.battle.stop>0){warning=0;recovery=2;return;}
        if(warning>0){
            warning-=dt;
            if(warning<=0){
                g.fx.emit(zone(),px,g.floor(px,pz)+.51f,pz,4.7f,.63f);g.burst(px,g.floor(px,pz)+.6f,pz,tint());
                if(struck(g.x,g.z)&&g.battle.roll<=0&&g.hit<=0)g.battle.incoming(f);
                recovery=f.hp<f.maxHp()*.5f?2.16f:3.72f;
            }
        }else if(distance(f.x,f.z)<20&&(recovery-=dt)<=0){
            px=g.x;pz=g.z;warning=hard?.84f:1.26f;volley++;
        }
    }
    void write(Map<String,Object> m){
        m.put("gate.id",id);m.put("gate.won",cleared);m.put("gate.hard",hard);
        m.put("gate.chests",caches);m.put("gate.relic",relic);m.put("gate.stars",mastered);
        m.put("gate.stage",stage);m.put("gate.time",time);m.put("gate.hold",hold);
        m.put("gate.light",follower);m.put("gate.done",done);
        for(int i=0;i<7;i++){
            Fox f=here()&&i<g.foxes.length?g.foxes[i]:null;
            m.put("gate.hp"+i,f==null?0f:f.hp);m.put("gate.x"+i,f==null?0f:f.x);m.put("gate.z"+i,f==null?0f:f.z);
        }
    }
    void load(Map<String,?> m){
        cleared=(int)num(m,"gate.won",0,0,65535);caches=(int)num(m,"gate.chests",0,0,65535);
        mastered=(int)num(m,"gate.stars",0,0,65535)&cleared;
        id=(int)num(m,"gate.id",0,0,15);chapter=zone();
        if(!open(id))id=chapter*4;
        hard=flag(m,"gate.hard",false)&&(cleared&bit(id))!=0;
        relic=(int)num(m,"gate.relic",-1,-1,3);
        if(relic>=0&&(cleared&bit(relic*4+3))==0)relic=-1;
    }
    void resume(Map<String,?> m){
        if(!here())return;
        done=flag(m,"gate.done",false)&&(cleared&bit(id))!=0;
        stage=(int)num(m,"gate.stage",0,0,done?3:2);
        time=num(m,"gate.time",0,0,999999);hold=num(m,"gate.hold",0,0,5);
        follower=num(m,"gate.light",40,-36,40);
        for(int i=0;i<g.foxes.length;i++){
            Fox f=g.foxes[i];
            f.hp=num(m,"gate.hp"+i,f.maxHp(),0,f.maxHp());
            float a=num(m,"gate.x"+i,f.x,-50,50),b=num(m,"gate.z"+i,f.z,-50,50);
            if(!g.blocked(a,b,.32f)){f.x=a;f.z=b;}
        }
        guide();
    }
}
