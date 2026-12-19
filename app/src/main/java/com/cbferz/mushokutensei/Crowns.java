package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Hud.*;
import static com.cbferz.mushokutensei.Reign.*;
import static com.cbferz.mushokutensei.Arts.*;
import static com.cbferz.mushokutensei.Math3.*;

/** The campaign book. All buttons use the same coordinates for hit tests and paint. */
final class Crowns {
    static final int OPEN=400,LEFT_HAND=401,SECTION=410,ACT=430;
    static final String[] TABS={"Материки","Город","Знакомства","Академия","Склепы","Война","Арсенал","Лагерь","Левая рука","Путь героя"};
    static final String[] TAX={"Льготы","Оброк","Дань"};
    static final String[] HOUSE={"Купить дом","Усадьба","Мастерская","Замок"};
    static final String[] COATS={"Рубин","Лазурь","Нефрит","Аметист","Янтарь","Оникс"};
    static final String[] SUITS={"Кожа","Кольчуга","Латы","Дракон"};
    static final int TEAL=0xff174349, PANEL=0xff1a3141;
    static void fit(Hud h,String s,float x,float y,float max,float size,int color){
        h.center(s,x,y,Math.min(size,size*max/Math.max(1,h.measure(s,size))),color);
    }
    static void button(Hud h,int n,float x,float y,float w,String title,String desc,boolean on){
        h.rect(x-w/2,y-54,w,108,11,on?TEAL:PANEL);
        h.line(x-w/2+12,y-51,x+w/2-12,y-51,on?2:1,on?GOLD:0x55668384);
        fit(h,title,x,y-14,w-20,22,on?GOLD:PAPER);
        fit(h,desc,x,y+21,w-18,17,on?Hud.SEA:DIM);h.zone(ACT+n,x,y,w/2,54);
    }
    static void grid(Hud h,int current,String... lines){
        for(int i=0;i<lines.length/2;i++)button(h,i,h.mid-153+258*(i%3),266+i/3*129,246,lines[2*i],lines[2*i+1],i==current);
    }
    static void header(Hud h,String s){fit(h,s,h.mid+105,166,746,21,Hud.SEA);}
    static void footer(Hud h,String s){fit(h,s,h.mid+105,607,760,19,DIM);}
    static void draw(Hud h,Game g){
        Reign r=g.realm;Journey j=g.j;Arts a=g.art;
        float x=h.mid-528,c=h.mid+105;
        h.rect(-20,-260,h.w+40,1280,0,0x9907111b);h.rect(x,18,1056,684,20,0xfa0b1c29);
        h.line(x+25,20,x+1030,20,2,HALO);
        h.diamond(x+53,73,23,GOLD);h.diamond(x+53,73,11,Hud.SEA);
        h.label("Четыре короны",x+98,74,38,GOLD,0,true);
        h.text("Год "+j.year+"   ·   "+Journey.SEASONS[j.season],x+461,74,19,PAPER);
        fit(h,g.gold+" зол.    "+g.gems+" крист.    "+r.stock+" руды",x+817,73,285,19,Hud.SEA);
        h.close(x+1000,72);h.line(x+20,115,x+1035,115,1,HALO);
        for(int i=0;i<TABS.length;i++){
            float y=154+i*54;
            if(r.page==i){h.rect(x+20,y-25,202,50,8,TEAL);h.diamond(x+37,y,6,GOLD);}
            h.text(TABS[i],x+53,y,20,i==r.page?GOLD:DIM);h.zone(SECTION+i,x+120,y,100,26);
        }
        h.line(x+232,129,x+232,671,1,HALO);
        int i=r.select,t=r.country,k=r.friend;
        switch(r.page){
            case 0:
                header(h,"Элиор   ·   Западные земли                             Нара   ·   Восточные земли");
                for(int l=0;l<4;l++){
                    float u=c+(l/2==0?-193:193),y=269+l%2*128;
                    button(h,l,u,y,368,Journey.NAMES[CITY+l]+"    ·    "+PEOPLE[l],COUNTRY[r.owner[l]]+"   /   Гарнизон "+r.defence[l],r.owner[l]==4||j.area==CITY+l);
                    h.line(u-172,y-35,u-172,y+34,8,0xff000000|FLAG[r.owner[l]]);
                }
                button(h,4,c-258,526,246,"Академия","Зачёты  "+r.academy+" / 4",r.academy==0);
                button(h,5,c,526,246,"Склепы","Печати  "+Integer.bitCount(r.records)+" / 10",false);
                button(h,6,c+258,526,246,"Осада","Земли  "+r.lands()+" / 4",false);
                footer(h,"Выбери город. Боковые ворота ведут к соседям, корабль пересекает пролив.");break;
            case 1:
                if(!r.city()){
                    header(h,"Ты за пределами столиц");grid(h,0,"В город",r.name(),"Все земли","Открыть карту","Порт","Сразиться в море");
                    footer(h,"У каждого города свои цены, жители и правитель.");break;
                }
                header(h,Journey.NAMES[j.area]+"   ·   Слава "+r.favor[t]+"   ·   Розыск "+r.alarm+" / 3   ·   "+COUNTRY[r.owner[t]]);
                grid(h,0,NAMES[t*2],JOBS[t*2],NAMES[t*2+1],JOBS[t*2+1],
                    r.cargo<0?"Взять товар":GOODS[r.cargo],r.cargo<0?GOODS[t]+"  ·  "+r.price(t,t)+" зол.":r.cargo==t?"Продай в другом городе":"Продать за "+r.price(r.cargo,t),
                    "Совет","Владения и войска","Снять розыск",r.alarm*6+" зол.","Ремонт","Дома и роща  ·  12 зол.",
                    "В порт","Через пролив","Лагерь","Дом и зелья","Караван","В город "+Journey.NAMES[CITY+(t^1)]);
                footer(h,"Лови рыбу у канала, охоться на западе. К домам можно подойти и войти.");break;
            case 2:
                if(!r.city()){header(h,"Личные встречи проходят в городе");grid(h,0,"Найти жителей","В город "+r.name());break;}
                if(k/2!=t)k=r.friend=t*2;
                header(h,NAMES[k]+"   ·   "+JOBS[k]+"   ·   Дружба "+r.trust[k]+"   ·   Помощь "+r.memory[k]+"   ·   Возраст героя "+j.age);
                grid(h,0,r.promises[k]==0?"Поручение":"К награде",r.promises[k]==0?"Победи двух врагов":Math.min(2,j.kills+1-r.promises[k])+" из 2",
                    "Подарок","7 зол.  ·  Дружба +1",r.companion==k?"Попрощаться":"В отряд","Дружба 2","Свидание","Дружба 4  ·  18+",
                    "Обокрасть","9 зол.  ·  Розыск +1","Обучение",k%2==0?"Школа +6  ·  6 зол.":"Клинок +2  ·  6 зол.",
                    r.romance==k?"Расстаться":"Слухи",r.romance==k?"Завершить отношения":"Спросить о городе","Площадь","К другим жителям","Продолжить","Выйти из меню");
                footer(h,r.sleeping()?"Жители спят. В лагере можно дождаться утра.":r.trust[k]<0?"«Тебе здесь не рады. Верни доверие делом»":r.memory[k]>0?"«Я помню твою помощь. Дороги стали безопаснее»":k%2==0?"«Нужен кто-то, кто очистит дороги от разбойников»":"«У меня к тебе дело. Вечером встретимся у канала»");break;
            case 3:
                header(h,"Школа полевых магов   ·   Зачёты "+r.academy+" / 4   ·   Очки "+r.grade);
                for(int n=0;n<4;n++){
                    float y=234+78*n;
                    h.rect(c-380,y-33,760,66,8,n==r.academy?TEAL:PANEL);h.diamond(c-351,y,9,n<r.academy?Hud.SEA:GOLD);
                    h.text(CLASSES[n],c-318,y,20,PAPER);h.text(TASKS[n],c-153,y,19,DIM);
                    h.center(n<r.academy?"Зачёт":n==r.academy?"Сейчас":"Позже",c+318,y,18,n<=r.academy?Hud.SEA:DIM);
                }
                h.btn(ACT,r.academy==4?"Матч с ректором":"Начать испытание",c,556,365,true);
                footer(h,r.academy==4?"Диплом магистра усиливает атакующие чары на 18%.":"На испытание 75 секунд. На третьем уроке используй I и II подряд.");break;
            case 4:
                header(h,"Этаж "+r.depth+"   ·   "+BOSSES[r.monster]+"   ·   "+Integer.bitCount(r.records)+" / 10 печатей");
                if(j.area==CRYPT){
                    plan(h,g,c-160,380);
                    button(h,0,c+207,279,332,g.foxes[0].hp<=0?"Забрать реликвию":"Продолжить","Склеп "+r.seed,true);
                    button(h,1,c+207,410,332,"Отступить","Вернуться в город",false);
                    h.center("Золото — страж",c+207,509,18,GOLD);h.center("Бирюза — герой",c+207,543,18,Hud.SEA);
                }else{
                    grid(h,0,"Войти","Новая планировка","Сменить босса","Следующая печать","Подготовиться","Оружие и броня");
                    h.label(BOSSES[r.monster],c,415,36,GOLD,1,true);h.center(DANGER[r.monster],c,472,22,PAPER);
                    h.center("Реликвия  ·  "+WEAPON[(r.monster+r.depth)%8]+"  /  "+METAL[1+r.depth%4],c,535,20,Hud.SEA);
                }
                footer(h,"Победи главного стража, чтобы получить предмет и открыть следующий этаж.");break;
            case 5:
                header(h,r.king()?"Все четыре короны твои":r.name()+"   ·   "+COUNTRY[r.owner[i]]+"   ·   Гарнизон "+r.defence[i]+"   ·   Армия "+j.army+"   ·   Союзы "+r.shields());
                grid(h,7,"Сменить цель",r.name(),"Нанять отряд","5 бойцов  ·  15 зол.","Маршал",r.commander>0?"Служит короне":"24 зол.  ·  Сила +4",
                    r.owner[i]==4?"Укрепить":(r.alliance&(1<<i))!=0?"Разорвать союз":"Заключить союз",r.owner[i]==4?"Стены +1  ·  12 зол.":"Договор  ·  19 зол.",
                    "Налоги",TAX[r.tax]+"  ·  "+(4+6*r.tax)+" зол. / город","Приказ",ORDERS[r.order],"Сменить сезон","Доход и война",
                    r.confirmed==7?"Объявить войну":"Начать осаду",r.confirmed==7?"Договор будет разорван":"Нужно 5 бойцов",j.area==SIEGE&&!r.wonSiege?"Отступить":"Посетить город",j.area==SIEGE&&!r.wonSiege?"Потери  ·  2 бойца":"Открыть портал");
                footer(h,r.report<0?"Каждые два сезона соседи воюют. Высокие налоги снижают лояльность.":"Известия  ·  "+COUNTRY[r.invader]+" занимает "+Journey.NAMES[CITY+r.report]);break;
            case 6:
                header(h,a.legend()+"   ·   Навык "+a.skill+" / 100   ·   В руках  "+a.name()+"   ·   "+PERK[a.weapon]);
                grid(h,3,WEAPON[a.chosen],PERK[a.chosen],METAL[a.alloy],"Сплав  ·  +"+(12*a.alloy)+"% урона",SIGIL[a.etched],"Сменить печать",
                    a.owned()?"Экипировать":"Выковать",a.owned()?"В коллекции":Math.max(2,5+a.alloy*4+a.etched-(r.lot>=2?5:0))+" зол.  ·  "+(a.alloy+(a.etched>0?1:0))+" руды или крист.",
                    "Плащ",COATS[a.cape],SUITS[a.gear],"Защита "+a.gear*7+"%","Левая рука",LEFT[a.left],"Техники","Выбрать заклинание","Справочник","Боевые жесты");
                footer(h,"Нажимай на оружие, сплав и печать для выбора. Ковка сохраняет предмет.");break;
            case 7:
                header(h,"Рыба "+r.fish+"   ·   Дичь "+r.meat+"   ·   Мята "+g.herbs+"   ·   "+(r.lot==0?"Нет земли":HOUSE[r.lot]));
                grid(h,2,"Ужин у костра","Рыба или дичь","Эликсир","Мята и кристалл",r.home<0?"Купить дом":"Домой",r.home<0?"22 золота":Journey.NAMES[CITY+r.home],
                    "Улучшить дом",r.lot==0?"Нужна земля":r.lot==3?"Замок построен":HOUSE[r.lot+1]+"  ·  "+20*r.lot+" зол.","Мебель","Расстановка "+(r.furniture+1),"Обивка","Цвет "+(r.seat+1),
                    "Купить мяту","3 зол.","Ночлег","4 зол.  ·  До утра","Кузница","Оружие и печати");
                footer(h,"Мастерская снижает цену ковки. Ужин восстанавливает здоровье и даёт силу.");break;
            case 8:
                header(h,"Чары левой руки   ·   "+LEFT[a.left]+"   ·   Души "+a.souls);
                for(int n=0;n<8;n++)button(h,n,c-258+258*(n%3),266+129*(n/3),246,LEFT[n]+"  ·  "+COST[n],INFO[n],a.left==n);
                button(h,8,c+258,524,246,r.confirmed==8?"Разрушить квартал?":"Звездопад",r.confirmed==8?"Повтори  ·  Розыск":"68 маны  ·  25 ОЗ",r.confirmed==8);
                footer(h,"Двойная руна срабатывает при касте. Другие чары запускай кнопкой слева.");break;
            case 9:
                header(h,"Путь героя   ·   "+r.lands()+" / 4 корон");
                String[] tips={"Зажми руну и замкни круг пальцем для усиления чар.",
                    "С мечом веди вверх, вбок или вниз. Чередуй приёмы для комбо.",
                    "Перехвати дальнюю атаку мечом в последние 0,24 секунды.",
                    "Подожги рощу огнём или заморозь городской канал льдом.",
                    "Собери реликвии в склепах и надень их через арсенал.",
                    "Найми бойцов. На осаде разбей ворота и убей коменданта."};
                for(int n=0;n<tips.length;n++){h.diamond(c-361,234+n*51,6,GOLD);h.text(tips[n],c-335,234+n*51,18,PAPER);}
                h.btn(ACT,"Открыть Атлас",c-180,566,334,false);h.btn(ACT+1,"К испытаниям",c+180,566,334,true);
                footer(h,"Окно «Короны» доступно во время игры под шкалой оружия.");break;
        }
    }
    static void plan(Hud h,Game g,float x,float y){
        Vault v=g.realm.vault;
        h.rect(x-186,y-186,372,372,10,0xff142837);
        for(int i=0;i<v.count;i++){
            float[] b=v.walls[i];float u=x+10*b[0],z=y+10*b[1];
            h.line(u-b[2]*10,z-b[3]*10,u+b[2]*10,z+b[3]*10,4,0xff9aafb1);
        }
        for(Game.Fox f:g.foxes)if(f.hp>0)h.diamond(x+10*f.x,y+10*f.z,f==g.foxes[0]?12:6,f==g.foxes[0]?GOLD:RED);
        float u=x+10*g.x,z=y+10*g.z;h.circle(u,z,7,0,Hud.SEA);h.line(u,z,u+sin(g.yaw)*19,z-cos(g.yaw)*19,3,Hud.SEA);
    }
    static void action(Game g,int id){
        Reign r=g.realm;g.hintTime=0;g.dirty=true;
        if(id==BACK){g.back();return;}
        if(id>=SECTION&&id<SECTION+10){r.menu(id-SECTION);return;}
        int n=id-ACT;if(n<0||n>8)return;
        if(n!=7&&n!=8)r.confirmed=-1;
        switch(r.page){
            case 0:if(n<4){if(r.area()!=SIEGE)r.select=n;r.travel(CITY+n);}else r.menu(n-1);break;
            case 1:if(!r.city()){if(n==0)r.travel(CITY+r.select);if(n==1)r.menu(0);if(n==2)r.travel(Reign.SEA);}else r.market(n);break;
            case 2:if(!r.city())r.travel(CITY+r.select);else r.talk(n);break;
            case 3:r.startExam();break;
            case 4:
                if(r.area()==CRYPT){if(n==1)r.travel(CITY+r.country);else if(g.foxes[0].hp<=0)r.use();else g.back();}
                else if(n==0)r.descend();else if(n==1)r.monster=(r.monster+1)%10;else r.menu(6);break;
            case 5:r.council(n);break;
            case 6:g.art.smith(n);break;
            case 7:r.camp(n);break;
            case 8:if(n==8){
                if(r.confirmed!=8){r.confirmed=8;g.note("Разрушает дома и вызывает стражу. Нажми ещё раз для каста");}
                else{r.confirmed=-1;g.art.meteor();}
            }else{g.art.left=n;g.show(Game.Screen.PLAY);g.note(LEFT[n]);}break;
            case 9:if(n==0)Atlas.open(g,0);else r.menu(3);break;
        }
    }
}
