package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Journey.*;

/** Four walled capitals. The court, expedition and war council share a treasury and a calendar. */
final class Reign {
    static final int CITY=10,COLLEGE=14,CRYPT=15,SIEGE=16,GAOL=17,SEA=18;
    static final String[] PEOPLE={"Люди","Эльфы","Зверолюди","Демоны"};
    static final String[] COUNTRY={"Тальвен","Сильва","Харран","Моркар","Корона долины"};
    static final String[] NAMES={"Ивар","Веста","Лиара","Киран","Таис","Роан","Эйра","Нокс"};
    static final String[] JOBS={"Кузнец","Лекарь","Следопыт","Маг","Капитан","Егерь","Алхимик","Рыцарь"};
    static final String[] BOSSES={"Древний дракон","Хранитель часов","Пожиратель маны","Бессмертный рыцарь","Левиафан",
        "Владыка бездны","Зеркальный демон","Небесный титан","Король нежити","Забытая богиня"};
    static final String[] DANGER={"Оставляет пламя на земле","Возвращает здоровье","Поглощает слабые чары","Привыкает к оружию","Заливает зал водой",
        "Притягивает к себе","Копирует последние чары","Топот сбивает с ног","Поднимает стражу","Чередует лёд и огонь"};
    static final String[] CLASSES={"Поток","Клинок","Дуэт","Выпуск"};
    static final String[] TASKS={"Попади заряженной сферой","Победи ударом оружия","Соедини огонь и воду","Одолей ректора"};
    static final String[] GOODS={"Пшеница","Шёлк","Пряности","Обсидиан"};
    static final String[] ORDERS={"Натиск","Прикрытие","Обстрел"};
    static final int[] FLAG={0x1d5794,0x126a5e,0xab572d,0x762558,0x306657};
    static final float[][] HOMES19={{-9,7},{9,7},{-9,-4},{9,-4},{-17,-14},{17,-14},{-18,14},{18,14}};
    static final float[][] GROVE={{-5,3},{5,3},{-5,-8},{5,-8},{-15,0},{15,0},{-15,7},{15,7},{-6,16},{6,16},{-20,6},{20,6}};
    final Game g;
    final Vault vault=new Vault();
    Valley.Site escort=new Valley.Site(Valley.PERSON,6,-1,0,0);
    final Valley.Site[] locals=new Valley.Site[4];
    final int[] owner={0,1,2,3},defence={5,6,7,8},favor=new int[4],trust=new int[8],promises=new int[8],
        memory=new int[8],ruin=new int[4],trees=new int[4],fire=new int[12],fortified=new int[4];
    int country,select,friend,companion=-1,tax=1,cargo=-1,alliance,commander,order,turn,trial,
        seed=1,monster,depth=1,records,academy,exam,grade,romance=-1,lot,furniture,seat,houseDoor,
        home=-1,fish,meat,stock,alarm,report=-1,invader,page,confirmed=-1;
    float arrest,gate,allyHealth,volley,castleCd,examTime,storm,bossCd,skillTime,freeze,hot,train,lantern;
    boolean wonSiege,passed,escape,firstFire;
    final float[] soldiers=new float[6];
    Reign(Game game){
        g=game;
        for(int i=0;i<4;i++)locals[i]=new Valley.Site(Valley.PERSON,6+i,-1,0,0);
    }
    boolean city(){return g.j.area>=CITY&&g.j.area<COLLEGE;}
    int area(){return g.j.area;}
    boolean here(){return area()>=CITY&&area()<=SEA;}
    int shields(){return Integer.bitCount(alliance);}
    int lands(){int n=0;for(int k:owner)if(k==4)n++;return n;}
    boolean king(){return lands()==4;}
    int price(int i,int p){return (i==p?4:9+((p-i+4)%4)*3)+g.j.season+(owner[p]==4?-1:0);}
    int wall(){return 55+defence[select]*9;}
    int bonus(){return commander*4+shields()*2+Math.min(10,g.j.army/3);}
    int forces(){return Math.min(6,Math.max(1,(g.j.army+1)/2));}
    float size(){return area()==GAOL?7:area()==CRYPT?17.46f:area()==COLLEGE?17:area()==SEA?36:24;}
    int index(){return city()?area()-CITY:country;}
    String name(){return Journey.NAMES[CITY+select];}
    boolean wet(float x,float z){return city()&&Math.abs(z-11.9f)<1.9f&&Math.abs(x)>2.35f;}
    float floor(float x,float z){return wet(x,z)&&freeze<=0?-.42f:0;}
    boolean alive(int i){return (ruin[index()]&(1<<i))==0;}
    boolean tree(int i){return (trees[index()]&(1<<i))==0;}
    boolean near(float x,float z,float r){return len(g.x-x,g.z-z)<r;}
    int doorstep(){
        for(int i=0;i<8;i++){
            float[] p=HOMES19[i];
            if(alive(i)&&Math.max(Math.abs(g.x-p[0]),Math.abs(g.z-p[1]))<4.2f)return i;
        }
        return -1;
    }
    boolean solid(float x,float z,float r){
        if(area()==CRYPT)return vault.solid(x,z,r);
        if(area()==GAOL)return Math.abs(z)<.18f+r&&(Math.abs(x)>1-r||!escape);
        if(area()==SIEGE){
            if(len(Math.abs(x)-4.6f,z+2)<1.86f+r)return true;
            if(len(x-Math.round(x/5.7f)*5.7f,z+18)<3.54f+r&&Math.abs(x)<20)return true;
            return Math.abs(z+2)<.68f+r&&(Math.abs(x)>2.75f-r||gate>0);
        }
        if(area()==COLLEGE)return Math.abs(x)>13-r||Math.abs(Math.abs(x)-8)<.58f+r&&Math.abs(z-Math.round(z/6)*6)<.58f+r;
        if(!city())return false;
        if(z< -16+r)return true;
        for(int i=0;i<8;i++){
            float[] h=HOMES19[i];
            if(alive(i)&&Math.abs(x-h[0])<2.64f+r&&Math.abs(z-h[1])<2.23f+r)return true;
        }
        for(int i=0;i<GROVE.length;i++)if(tree(i)&&len(x-GROVE[i][0],z-GROVE[i][1])<.24f+r)return true;
        return false;
    }
    void enter(int a){
        if(a>=CITY&&a<COLLEGE){
            country=a-CITY;
            java.util.Arrays.fill(fire,0);
            for(int i=0;i<4;i++){
                Valley.Site p=locals[i]=new Valley.Site(Valley.PERSON,6+country*2+i,-1,0,0);
                p.x=(i%2==0?-1:1)*2.9f;p.z=i<2?6:-4;p.gesture=0;
            }
        }
        if(a==CRYPT)vault.build(seed);
        if(a==GAOL){arrest=0;g.z=4;escape=false;g.battle.poison=g.battle.scorch=0;}
        if(a==SEA)g.z=21;
        if(a==SIEGE){
            gate=wall();allyHealth=Math.min(300,g.j.army*16+bonus()*3);
            java.util.Arrays.fill(soldiers,15);wonSiege=false;volley=1;castleCd=3;
        }
        if(a==COLLEGE){g.z=10;examTime=75;passed=firstFire=false;}
        bossCd=5;skillTime=storm=freeze=hot=0;
    }
    Fox foe(float x,float z,int species,int hp){
        Fox f=new Fox(new float[]{x,z});f.species=species;f.extra=hp-70-species*24;
        f.plate=area()==SIEGE||area()==CRYPT&&species>1?44:0;f.hp=f.maxHp();f.wait=1.6f;return f;
    }
    void resetFoes(){
        int a=area();
        if(city()){
            g.foxes=new Fox[]{foe(-14,-8,1,88),foe(14,-8,0,81),foe(1,-12,2,105)};
        }else if(a==CRYPT){
            g.foxes=new Fox[5];int c=vault.goal;
            g.foxes[0]=foe(Vault.x(c),Vault.z(c),monster%2+2,200+40*depth+monster*16);
            int k=1;
            for(int i=0;i<25&&k<5;i++){
                int cell=(i*7+seed)%25;
                if(vault.dist[cell]<2||cell==c)continue;
                g.foxes[k]=foe(Vault.x(cell),Vault.z(cell),k%3,48+depth*18);k++;
            }
        }else if(a==SIEGE){
            g.foxes=new Fox[5+Math.min(3,defence[select]/4)];
            for(int i=0;i<g.foxes.length;i++){
                g.foxes[i]=foe(i==0?0:(i%2==1?-1:1)*(2+i%4),i==0?-12:i<3?5:i<5?-6:-10,
                    i==0?3:i<3?0:i%3, i==0?154+defence[select]*8:49+defence[select]*3);
            }
        }else if(a==COLLEGE)g.foxes=new Fox[]{foe(0,0,exam==3?3:0,exam==3?232:exam==1?86:350)};
        else if(a==SEA)g.foxes=new Fox[]{foe(0,-5,2,340),foe(6,8,2,85),foe(-6,8,3,85)};
        else g.foxes=new Fox[0];
    }
    String foeName(Fox f){
        boolean first=g.foxes[0]==f;
        if(city())return f.species==0?"Степной олень":"Разбойник";
        if(area()==CRYPT)return first?BOSSES[monster]:"Хранитель костей";
        if(area()==COLLEGE)return exam==3?"Ректор Верен":"Учебный голем";
        if(area()==SEA)return first?"Левиафан":"Корсар";
        return first?"Комендант":"Страж крепости";
    }
    void travel(int a){
        if(area()==GAOL&&!escape){g.note("Вскрой замок или внеси залог");return;}
        g.j.go(a);
    }
    void menu(int n){
        if(area()==GAOL){msg("Отопри решётку ключом у левой стены");return;}
        page=n;confirmed=-1;g.show(Screen.CROWNS);
    }
    void msg(String s){g.note(s);g.dirty=true;}
    void season(){
        turn++;
        for(int i=0;i<4;i++){
            if(owner[i]==4){
                g.gold+=4+tax*6+(fortified[i]*2);
                favor[i]=Math.max(-10,Math.min(10,favor[i]+1-tax));
            }
            defence[i]=Math.min(14,defence[i]+(owner[i]!=4||tax==0?1:0));
        }
        if(area()==SIEGE||turn%2!=0||king())return;
        int from=(turn/2-1)%4,to=(from+(turn%4==0?3:1))%4;
        if(owner[from]==4||owner[from]==owner[to]||(alliance&(1<<from))!=0)return;
        if(owner[to]==4&&fortified[to]>0){fortified[to]--;return;}
        if(owner[to]==4&&favor[to]>=0&&g.j.army+bonus()>=defence[from])return;
        if(defence[from]+turn%3>=defence[to]||favor[to]<-4){
            owner[to]=owner[from];defence[to]=Math.max(3,defence[from]-3);
            alliance&=~(1<<to);report=to;invader=owner[from];favor[to]=0;
        }
    }
    void siege(){
        if(area()==SIEGE){msg("Сначала закончи осаду или отступи");return;}
        if(owner[select]==4){msg("Город уже твой");return;}
        if(g.j.army<5){msg("Найми хотя бы 5 бойцов");return;}
        if((alliance&(1<<select))!=0){
            alliance&=~(1<<select);favor[select]=-6;
            for(int i=select*2;i<select*2+2;i++)trust[i]=Math.max(-6,trust[i]-4);
            if(companion>=0&&companion/2==select)companion=-1;
        }
        g.j.go(SIEGE);msg("Разбей ворота, затем победи коменданта");
    }
    void ram(float amount){
        if(area()!=SIEGE||gate<=0)return;
        gate=Math.max(0,gate-amount);g.sfx=10;g.burst(0,1,-1.2f,0xffb773);
        if(gate==0)msg("Брешь! Прорывайся к коменданту");
    }
    void army(float dt){
        if(wonSiege)return;
        float dest=gate>0?1:-8;
        for(int i=0;i<forces();i++)soldiers[i]=Math.max(dest+(i%2),soldiers[i]-dt*(2.5f+.18f*i));
        if((castleCd-=dt)<=0&&allyHealth>0){
            castleCd=3.1f;allyHealth=Math.max(0,allyHealth-(order==1?4:11));
            g.battle.ray(-5,5,-2,0,1,soldiers[0],0xff6822);
        }
        if((volley-=dt)>0||allyHealth<=0)return;
        volley=order==2?1.18f:1.75f;
        if(gate>0){
            if(soldiers[0]<4||order==2){ram((order==0?18:9)+bonus());g.battle.ray(1,1,soldiers[0],0,1,-1,0xfdbc42);}
        }else{
            Fox f=g.battle.nearest(0,soldiers[0],order==2?23:10,false);
            if(f!=null){g.battle.ray(1,1,soldiers[0],f.x,1,f.z,0x88ffff);g.battle.damage(f,11+bonus(),0xffeaae);}
        }
        if(order==1)g.ward=Math.max(g.ward,.75f);
    }
    void killed(Fox f){
        if(companion>=0&&g.j.command!=2&&g.j.kills%4==0)trust[companion]=Math.min(99,trust[companion]+1);
        if(city()){favor[country]=Math.min(10,favor[country]+1);if(f.species==0){meat++;msg("Свежая дичь для костра");}}
        if(f!=g.foxes[0])return;
        if(area()==SIEGE&&!wonSiege&&gate<=0){
            wonSiege=true;owner[select]=4;defence[select]=5;favor[select]=1;
            g.j.army=Math.max(0,g.j.army-(allyHealth>0?2:5));g.gold+=60;g.gems+=3;
            msg(king()?"Четыре короны объединены!":"Город взят!  +60 золота  ·  +3 кристалла");
        }
        if(area()==CRYPT){records|=1<<monster;g.gems+=2;stock++;msg("Печать снята  ·  Руда и два кристалла");}
        if(area()==COLLEGE&&!passed){
            if(exam==3||exam==1&&g.art.melee)pass();
            else msg("Задание не выполнено. Начни заново");
        }
    }
    void pass(){
        if(passed||examTime<=0||area()!=COLLEGE)return;
        passed=true;g.foxes[0].hp=0;
        if(academy==exam){academy++;g.gold+=18;g.gems++;g.reward(50);grade+=Math.max(1,(int)examTime);}
        msg(exam==3?"Диплом магистра  ·  Чары усилены":"Зачёт  ·  +18 золота и кристалл");
    }
    void startExam(){
        trial=g.battle.melds;exam=Math.min(3,academy);g.j.go(COLLEGE);g.health=100;g.battle.stamina=100;g.battle.chill=g.battle.scorch=g.battle.poison=0;g.mana=g.capacity();
        if(exam==0||exam==2){g.battle.assign(0,0);g.battle.switchSlot(0);if(exam==2)g.battle.assign(1,7);}
        msg(TASKS[exam]);
    }
    void descend(){
        seed=(seed%900000)+1;g.j.go(CRYPT);msg("Золотой знак на плане ведёт к стражу");
    }
    void tick(float dt){
        if(area()==COLLEGE&&!passed&&examTime>0&&(examTime-=dt)<=0){g.foxes[0].hp=0;msg("Время вышло. Повтори испытание");}
        if(area()==SIEGE)army(dt);
        if(city())streets(dt);
        if(area()==CRYPT&&g.foxes[0].hp>0)boss(dt);
        if(companion>=0&&g.j.command!=2&&(train-=dt)<=0){
            train=3.8f;Fox f=g.battle.nearest(g.x,g.z,12,false);
            if(f!=null){
                if(companion==1||companion==6)g.battle.heal(7);
                else if(companion==0||companion==7)f.plate=Math.max(0,f.plate-17);
                else if(companion==2||companion==5)f.slow=1.6f;
                else if(companion==3)g.mana=Math.min(g.capacity(),g.mana+6);
                else if(companion==4)g.battle.stamina=Math.min(100,g.battle.stamina+9);
                g.battle.ray(g.x+cos(g.yaw),g.y+1,g.z+sin(g.yaw),f.x,g.centre(f),f.z,0x57f8cf);
                g.battle.damage(f,9+trust[companion],0x57f8cf);
            }
        }
        freeze-=dt;hot-=dt;skillTime-=dt;storm-=dt;lantern-=dt;
        if(city()&&wet(g.x,g.z)&&freeze<=0&&g.y<.3f)g.battle.scorch=0;
    }
    void boss(float dt){
        Fox f=g.foxes[0];float d=len(f.x-g.x,f.z-g.z);
        if(d>11||!g.battle.clear(f.x,f.z,g.x,g.z)||f.freeze>0||g.battle.stop>0)return;
        if(monster==5&&d>2){
            float x=g.x+(f.x-g.x)*dt*.42f,z=g.z+(f.z-g.z)*dt*.42f;
            if(!solid(x,z,.32f)){g.x=x;g.z=z;}
        }
        if(hot>0&&d<2.4f&&g.ward<=0)g.battle.scorch=Math.max(g.battle.scorch,1.2f);
        if((bossCd-=dt)>0)return;
        bossCd=6;skillTime=2;
        Battle b=g.battle;
        switch(monster){
            case 0:hot=5;if(g.ward<=0)b.scorch=6;break;
            case 1:f.hp=Math.min(f.maxHp(),f.hp+28);break;
            case 2:g.mana=Math.max(0,g.mana-14);break;
            case 3:f.wind=.52f;break;
            case 4:storm=6;b.chill=3;break;
            case 5:if(!g.j.free())g.dy=6;break;
            case 6:b.ray(f.x,1,f.z,g.x,1,g.z,Grimoire.ALL[b.lastId].color);
                if(g.ward<=0&&!g.blade.defend(f))g.health-=Math.min(22,Grimoire.ALL[b.lastId].cost);break;
            case 7:if(g.y<.3f&&g.ward<=0){g.dy=5;g.health-=9;}break;
            case 8:for(Fox dead:g.foxes)if(dead.hp<=0){dead.hp=44;dead.x=f.x;dead.z=f.z;break;}break;
            case 9:if(hot>0){hot=0;freeze=7;b.chill=4;}else{hot=7;freeze=0;b.scorch=4;}break;
        }
        g.burst(f.x,1,f.z,0xff885c);msg(DANGER[monster]);
    }

    boolean sleeping(){return g.day<6||g.day>21;}
    String rumor(){
        if(king())return "Весь материк говорит о новом монархе. Город вывесил твои знамёна.";
        if(alarm>0)return "Стража ищет тебя. На площади можно заплатить штраф.";
        if(report>=0)return COUNTRY[invader]+" захватил город "+Journey.NAMES[CITY+report]+". Границы изменились.";
        if(ruin[country]!=0)return "Квартал в руинах. На площади собирают 12 монет на ремонт.";
        if(academy==4)return "Ректор вспоминает твой выпускной бой. Возьми к нам ученика!";
        return "У ворот меняют караул. Ищи проход на востоке или западе от площади.";
    }
    int nearbyNpc(){
        if(sleeping())return -1;
        if(city())for(int i=0;i<2;i++)if(near(locals[i].x,locals[i].z,2.4f))return country*2+i;
        return -1;
    }
    void streets(float dt){
        if(alarm>=3&&(arrest-=dt)<=0){g.j.go(GAOL);alarm=0;msg("Арест  ·  Найди ключ у левой стены");return;}
        for(int i=0;i<4;i++){
            Valley.Site p=locals[i];float s=(i%2==0?-1:1);
            float x=s*2.9f,z=(i<2?5:-5)+2*sin(g.time*.26+i);
            if(sleeping()){x=s*5.7f;z=i<2?7:-4;}
            else if(g.day>17)z=10+i*.29f;
            float d=len(x-p.x,z-p.z);p.walk=0;
            if(near(p.x,p.z,2.1f)){p.heading=(float)Math.atan2(g.x-p.x,g.z-p.z);p.gesture=1;}
            else if(d>.04f){
                p.gesture=0;float k=Math.min(d,dt*1.52f);p.heading=(float)Math.atan2(x-p.x,z-p.z);
                p.walk=1;p.phase+=k*5;p.x+=k*(x-p.x)/d;p.z+=k*(z-p.z)/d;
            }
        }
        for(int i=0;i<fire.length;i++)if(fire[i]>0){
            float[] p=GROVE[i];
            if(g.weather==2){fire[i]=0;continue;}
            if(near(p[0],p[1],1.8f)&&g.ward<=0)g.battle.scorch=3;
            if(--fire[i]==0){trees[country]|=1<<i;g.dirty=true;}
        }
        if(Math.abs(g.x)>22&&Math.abs(g.z)<3){
            float side=Math.signum(g.x);
            g.j.go(CITY+(country^1));g.x=-20*side;g.z=0;g.yaw=side*PI/2;g.facing=PI-g.yaw;
            msg(Journey.NAMES[area()]+"  ·  "+PEOPLE[country]);
        }
    }
    void terrain(int school,float x,float z,float q){
        if(area()==SIEGE&&len(x,z+2)<4)ram(10+q*34);
        if(!city())return;
        if(school==Grimoire.FROST&&Math.abs(z-12)<5){freeze=30;msg("Канал замёрз на 30 секунд");}
        if(school==Grimoire.FIRE&&Math.abs(z-12)<4)freeze=0;
        for(int i=0;i<GROVE.length;i++){
            float[] p=GROVE[i];if(!tree(i)||len(x-p[0],z-p[1])>2+q*2)continue;
            if(school==Grimoire.FIRE&&g.weather!=2)fire[i]=420;
            if(school==Grimoire.WATER||school==Grimoire.FROST)fire[i]=0;
            if(school==Grimoire.EARTH&&q>.5f){trees[country]|=1<<i;stock++;}
        }
        if((school==Grimoire.EARTH||school==Grimoire.FIRE)&&q>.74f)
            for(int i=0;i<8;i++)if(alive(i)&&len(x-HOMES19[i][0],z-HOMES19[i][1])<4.4f){
                ruin[country]|=1<<i;crime();msg("Дом разрушен  ·  Розыск "+alarm);
            }
    }
    String useLabel(){
        switch(area()){
            case COLLEGE:return passed?(academy>=4?"К выпускникам":"Следующий урок"):examTime<=0||g.j.live()==0?"Пересдать":"Условие урока";
            case CRYPT:return g.foxes[0].hp<=0?"Забрать реликвию":"План склепа";
            case SIEGE:return wonSiege?"Войти в город":gate>0&&near(0,-2,4)?"Ударить тараном":"Сменить приказ";
            case GAOL:return escape?(g.z<0?"Побег":"Пройди решётку"):g.x< -3?"Взять ключ":"Залог  ·  15 зол.";
            case SEA:return g.foxes[0].hp<=0?"В порт":"Курс на порт";
            default:
                int i=nearbyNpc();
                if(i>=0)return NAMES[i]+"  ·  Беседа";
                if(doorstep()>=0)return "Войти в дом";
                if(Math.abs(g.z-12)<2.1f)return "Ловить рыбу";
                if(near(0,-15,4))return "Аудиенция";
                return "Площадь города";
        }
    }
    void use(){
        switch(area()){
            case COLLEGE:
                if(passed&&academy>=4)menu(3);
                else if(passed||examTime<=0||g.j.live()==0)startExam();
                else msg(TASKS[exam]);return;
            case CRYPT:
                if(g.foxes[0].hp<=0){
                    g.gold+=22+6*depth;g.art.loot(monster,depth);depth=Math.min(50,depth+1);
                    monster=(monster+1)%10;g.j.go(CITY+country);msg("Новая реликвия  ·  Открой арсенал");
                }else menu(4);return;
            case SIEGE:
                if(wonSiege)g.j.go(CITY+select);
                else if(gate>0&&near(0,-2,4)){if(g.battle.stamina>=18){ram(35);g.battle.stamina-=18;}else msg("Нужно 18 выносливости");}
                else {order=(order+1)%3;msg(ORDERS[order]);}return;
            case GAOL:
                if(!escape&&g.x< -3){escape=true;msg("Решётка открыта");}
                else if(escape){if(g.z<0){g.j.go(CITY+country);msg("Побег из темницы");}}
                else if(g.j.pay(15,0)){escape=true;g.j.go(CITY+country);};return;
            case SEA:
                if(g.foxes[0].hp<=0){g.gold+=30;country^=2;g.j.go(CITY+country);msg("Другой материк  ·  +30 золота");}
                else msg("Сначала победи Левиафана");return;
        }
        int i=nearbyNpc();
        if(i>=0){friend=i;menu(2);}
        else if(doorstep()>=0){houseDoor=doorstep();g.j.view=area();g.j.go(HALL);}
        else if(Math.abs(g.z-12)<2.1f){
            if(freeze>0)msg("Растопи лёд огнём");
            else if(near(0,12,24)&&lantern<=0){fish++;lantern=6;msg("Рыба +1  ·  Приготовь в лагере");}
            else msg("Рыба ещё не клюёт");
        }else {select=country;menu(near(0,-15,4)?5:1);}
    }
    void crime(){
        alarm++;favor[country]=Math.max(-10,favor[country]-2);
        for(int i=2*country;i<2*country+2;i++)trust[i]=Math.max(-6,trust[i]-1);
        msg("Розыск "+alarm+" / 3  ·  Слава падает");
        if(alarm>=3&&g.screen!=Screen.PLAY){alarm=0;g.j.go(GAOL);msg("Арест  ·  Ключ у левой стены");}
    }
    void talk(int act){
        int i=friend;
        if(sleeping()){msg("Жители спят. Переночуй в лагере");return;}
        if(!city()||i/2!=country){msg("Сначала посети родной город");return;}
        if(act==0){
            if(promises[i]==0){promises[i]=g.j.kills+1;msg("Победи двух врагов и вернись за наградой");}
            else if(g.j.kills+1-promises[i]>=2){
                trust[i]=Math.min(99,trust[i]+2);promises[i]=0;g.gold+=18;memory[i]++;favor[country]=Math.min(10,favor[country]+1);
                msg("Поручение выполнено  ·  Дружба +2");
            }else msg("Осталось врагов  "+(promises[i]+1-g.j.kills));
        }
        if(act==1&&g.j.pay(7,0)){trust[i]=Math.min(99,trust[i]+1);msg("Подарок принят  ·  Дружба +1");}
        if(act==2){
            if(companion==i){companion=-1;msg("До встречи");}
            else if(trust[i]>=2){companion=i;escort=new Valley.Site(Valley.PERSON,6+companion,-1,0,0);g.j.command=1;msg(NAMES[i]+" теперь в отряде");}
            else msg("Нужна дружба 2");
        }
        if(act==3){
            if(g.j.age<18||trust[i]<4||g.j.family||romance>=0&&romance!=i)msg("Нужны возраст 18+, дружба 4 и свободное сердце");
            else {romance=i;trust[i]=Math.min(99,trust[i]+1);msg(NAMES[i]+"  ·  Свидание у реки");g.day=18;g.battle.heal(25);}
        }
        if(act==4){g.gold+=9;crime();}
        if(act==5){
            if(trust[i]<1){msg("Сначала подружись");return;}
            if(g.j.pay(6,0)){
                if(i%2==0)g.battle.practice(i,6);else g.art.skill=Math.min(100,g.art.skill+2);
                msg(i%2==0?"Практика школы +6":"Владение оружием +2");
            }
        }
        if(act==6){if(romance==i){romance=-1;trust[i]=1;msg("Вы расстались");}else msg(rumor());}
        if(act==7)menu(1);
        if(act==8)g.show(Screen.PLAY);
    }
    void market(int n){
        if(!city()){g.j.go(CITY+select);return;}
        switch(n){
            case 0:case 1:friend=country*2+n;menu(2);break;
            case 2:
                if(cargo<0){if(g.j.pay(price(country,country),0)){cargo=country;msg("Груз взят. Вези в другой город");}}
                else if(cargo==country)msg("Нужен другой город");
                else {int p=price(cargo,country);g.gold+=p;cargo=-1;msg("Продано за "+p+" золота");}break;
            case 3:select=country;menu(5);break;
            case 4:if(alarm>0&&g.j.pay(6*alarm,0)){alarm=0;msg("Розыск снят");}break;
            case 5:if((ruin[country]!=0||trees[country]!=0)&&g.j.pay(12,0)){
                ruin[country]=trees[country]=0;g.j.go(CITY+country);msg("Город восстановлен");}break;
            case 6:g.j.go(SEA);break;
            case 7:menu(7);break;
            case 8:g.j.go(CITY+(country^1));break;
        }
    }
    void council(int n){
        if(area()==SIEGE&&n!=5&&n!=8){msg("Закончи осаду или отступи");return;}
        int i=select;
        switch(n){
            case 0:select=(i+1)%4;break;
            case 1:g.j.council(2);break;
            case 2:if(commander==0&&g.j.pay(24,0)){commander=1;msg("Маршал в строю");}break;
            case 3:
                if(owner[i]==4){if(g.j.pay(12,0))fortified[i]=Math.min(9,fortified[i]+1);}
                else if((alliance&(1<<i))!=0){alliance&=~(1<<i);favor[i]=-3;msg("Договор расторгнут");}
                else if(favor[i]<0)msg("Сначала восстанови репутацию");
                else if(g.j.pay(19,0)){alliance|=1<<i;favor[i]=3;msg("Подписан договор");}break;
            case 4:tax=(tax+1)%3;break;
            case 5:order=(order+1)%3;break;
            case 6:g.j.season();if(report>=0)msg(COUNTRY[invader]+" захватил город "+Journey.NAMES[CITY+report]);break;
            case 7:if(confirmed!=7){confirmed=7;msg("Повтори для объявления войны");return;}confirmed=-1;siege();break;
            case 8:g.j.go(CITY+i);break;
        }
    }
    void camp(int n){
        switch(n){
            case 0:if(meat+fish==0){msg("Поймай рыбу или добудь дичь");break;}
                if(fish>0)fish--;else meat--;g.j.food=100;g.battle.heal(40);g.show(Screen.PLAY);g.battle.bless=36;msg("Ужин  ·  Сила на 36 секунд");break;
            case 1:if(g.herbs<1||g.gems<1)msg("Нужны мята и кристалл");
                else{g.herbs--;g.gems--;g.show(Screen.PLAY);g.battle.haste=48;g.mana=g.capacity();msg("Эликсир скорости");}break;
            case 2:if(home<0){if(!g.j.pay(22,0))return;home=country;lot=1;}
                g.j.view=CITY+home;houseDoor=0;g.j.go(HALL);break;
            case 3:if(lot==0)msg("Сначала купи дом");else if(lot<3&&g.j.pay(20*lot,0)){lot++;msg(lot==3?"Замок построен":"Открыта мастерская");}break;
            case 4:if(lot>0){furniture=(furniture+1)%4;msg("Расстановка мебели "+(furniture+1));}else msg("Нужен дом");break;
            case 5:if(lot>0){seat=(seat+1)%3;msg("Цвет обивки изменён");}else msg("Нужен дом");break;
            case 6:if(g.j.pay(3,0)){g.herbs++;msg("Мята +1");}break;
            case 7:if(g.gold>=4){g.j.life(0);g.day=8;}else {g.day=6;msg("До рассвета у городских ворот");}break;
            case 8:menu(6);break;
        }
    }
}
