package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Game.Screen.*;
import static com.cbferz.mushokutensei.Hud.*;
import static com.cbferz.mushokutensei.Journey.*;
import static com.cbferz.mushokutensei.Math3.*;

final class Atlas {
    static final int OPEN=200,USE=201,CAST=202,ARENA=203,TRAVEL=220,TAB=240,CHOICE=250,ACT=270;
    static final String[] TABS={"Миры","Чары","Владения","Род","Гильдия","Песнь","Стихии","Игра"};
    static final String[] HINTS={"Управляй парусником и сразись с алым драконом.",
        "Найди три книги и следи за запасом воздуха.","Повтори мелодию звёзд и оседлай небесного кита."};
    static final String[] ORDERS={"Рядом","Атака","Ждать"};
    static final String[] MAGIC={"Цунами","Ледяное поле","Водоворот"};
    static void open(Game g,int tab){g.j.tab=tab;g.j.confirm=0;g.show(ATLAS);}
    static void card(Hud h,int id,float cx,float y,float width,String name,String desc,boolean on){
        h.rect(cx-width/2,y-46,width,92,12,on?0xff285356:0xff1d3848);
        h.label(name,cx,y-14,h.measure(name,24)>width-25?19:24,on?GOLD:PAPER,1,true);
        h.center(desc,cx,y+20,h.measure(desc,18)>width-22?15:18,on?SEA:DIM);
        h.zone(id,cx,y,width/2,46);
    }
    static void grid(Hud h,String[] names,String[] details){
        for(int i=0;i<names.length;i++)card(h,ACT+i,h.mid-326+326*(i%3),292+i/3*109,310,names[i],details[i],false);
    }
    static void draw(Hud h,Game g){
        Journey j=g.j;float x=h.mid-529,c=h.mid;
        h.rect(-40,-400,h.w+80,1600,0,0xa609131f);h.rect(x,19,1058,682,22,0xfa0e202e);
        h.line(x+28,21,x+1030,21,2,HALO);
        h.label("Атлас Эфира",x+37,73,41,GOLD,0,true);
        h.text("Год "+j.year+"   ·   "+SEASONS[j.season],x+385,74,21,PAPER);
        h.text(g.gold+" зол.     "+g.gems+" крист.",x+706,74,20,SEA);h.close(x+1000,70);
        for(int i=0;i<TABS.length;i++){
            float u=x+85+i*127;
            if(j.tab==i)h.rect(u-60,116,120,56,11,0xff284953);
            h.center(TABS[i],u,144,20,j.tab==i?GOLD:DIM);h.zone(TAB+i,u,144,61,31);
        }
        h.line(x+29,185,x+1029,185,1,HALO);
        int town=j.town;
        switch(j.tab){
            case 0:
                for(int i=0;i<3;i++){
                    float u=c-331+331*i;
                    h.rect(u-158,206,316,262,12,0xff203847);h.art(i,u-158,206,316,156);
                    h.label(NAMES[i+1],u,390,27,GOLD,1,true);
                    Book.wrap(h,HINTS[i],u-141,424,289,17,PAPER);h.zone(TRAVEL+i+1,u,337,158,131);
                }
                int[] ids={0,DUEL,4,5,7,8};
                String[] notes={"Старый мост","Бой "+(g.duel.level+1)+" / 4",TITLES[town],"Этаж "+j.depth,"Караваны","Север"};
                for(int i=0;i<6;i++)card(h,TRAVEL+ids[i],c+(i-2.5f)*165,538,155,NAMES[ids[i]],notes[i],j.area==ids[i]||i==1);
                h.center("Цитадель   ·   Победи четверых рыцарей и закали клинок. Побед в турнире   "+g.duel.wins,c,620,19,DIM);
                break;
            case 1:
                Forge f=j.forge;
                for(int i=0;i<8;i++){
                    float u=c+(i%2==0?-248:248),y=239+i/2*76;
                    h.rect(u-238,y-30,476,62,11,0xff1d3848);h.text(Forge.LABELS[i],u-216,y,20,DIM);
                    h.center(f.value(i),u+71,y,20,PAPER);
                    for(int s:Actors.SIDES){h.center(s<0?"‹":"›",u+71+s*132,y,35,GOLD);h.zone(CHOICE+i*2+(s+1)/2,u+71+s*132,y,38,33);}
                }
                h.center(f.spell.name+"   ·   "+g.battle.cost(f.spell)+" маны   ·   "+Math.round(f.spell.strength*g.damage())+" базового урона за удар",c,527,21,SEA);
                h.btn(ACT,"На ячейку "+Book.ROMAN[g.battle.active],c-194,594,354,true);
                h.btn(ACT+1,"Снять руну",c+194,594,354,false);break;
            case 2:
                h.center(TITLES[town]+"    ·    Армия "+j.army+"    ·    Союзы "+j.allies+"    ·    Разрушено "+Integer.bitCount(j.damage),c,214,21,SEA);
                grid(h,new String[]{town==3?"Столица":"Строить",j.academy?"Учиться":"Академия","Нанять отряд","Заключить союз","Поход","Ремонт",j.fort?"В крепость":"Воздушный форт","Смена сезона","Катастрофы"},
                    new String[]{town==3?"Высший уровень":(20+town*25)+" золота",j.academy?"10 зол. за урок":"Город и 50 зол.", "15 зол. за 5 бойцов","25 золота","Риск и добыча","10 зол. за всё",j.fort?"Портал в небо":"4 кристалла","Собрать доход","Выбрать событие"});break;
            case 3:
                h.center("Поколение "+j.generation+"   ·   Возраст "+j.age+"   ·   Сытость "+(int)j.food+"   ·   Отдых "+(int)j.rest,c,214,20,SEA);
                String ally=g.battle.ally<6?"Нужен спутник":Guild.NAMES[g.battle.ally-6];
                grid(h,new String[]{"Еда и отдых","Прожить год","Воспитать дракона","Дружба",j.family?"Семья":"Создать семью","Наследование","Приказ спутнику",j.dragon>=2?"Полёт на драконе":"Верховая езда","Договор с китом"},
                    new String[]{"4 золота","Смена четырёх сезонов",PETS[j.dragon]+"  ·  2 крист.",ally+"   ·   "+j.bond,j.family?Guild.NAMES[j.partner-6]:"18 лет и дружба 3","Семья и 40 лет",ORDERS[j.command],j.dragon>=2?"Взлететь / спешиться":"Вырасти дракона",j.contract>0?"Договор заключён":"Открыть песнь"});break;
            case 4:
                h.center("Ранг "+RANKS[j.rank()]+"   ·   Слава "+j.renown+"   ·   Посох +"+j.staff+"   ·   Победы над стражами "+Integer.bitCount(j.won),c,214,20,SEA);
                grid(h,new String[]{"Заказ гильдии","Караван","Посох","Магическая броня","Язык глубин","Песочница","Погода","Кристалл","Лечебная трава"},
                    new String[]{j.quest==0?"Победи 3 врагов":Math.min(3,j.kills-j.questBase)+" / 3  ·  Получить","Отвезти товар в дюны","2 кристалла",j.armor?"Снять":"2 маны в секунду",j.language?"Переводчик":"8 золота",j.sandbox?"Выйти без сохранения":"Бесконечная мана",Game.WEATHER[g.weather],"Продать за "+j.price(),"Купить за 3 зол."});break;
            case 5:
                h.art(2,x+34,209,480,338);h.label("Договор звёзд",c+245,254,35,GOLD,1,true);
                h.center(j.contract>0?"Кит уже знает твою песню":"До   ·   Соль   ·   Ми   ·   Соль",c+245,325,24,PAPER);
                for(int i=0;i<4;i++)h.diamond(c+162+55*i,380,12,i<j.melody?SEA:HALO);
                if(j.area!=SONG||j.contract>0)h.btn(TRAVEL+SONG,"К небесному киту",c+245,478,356,true);
                else for(int i=0;i<3;i++)h.btn(ACT+i,NOTES[i],c+95+i*150,478,135,false);
                h.center("Раз в год в небе появляется золотой кит. Подлети к нему за даром.",c,597,20,DIM);break;
            case 6:
                h.center("Первые шесть событий меняют владения. Три заклинания хранятся в библиотеке.",c,214,19,SEA);
                for(int i=0;i<9;i++){
                    String[] d={"Переселение жителей","Кратер с рудой","Атака дракона","Холод и голод","Нападение демонов","Лавовое озеро"};
                    card(h,ACT+i,c-326+326*(i%3),292+i/3*109,310,i<6?EVENTS[i]:MAGIC[i-6],
                        j.confirm==i+1?"Повтори для запуска":i<6?d[i]:(j.books&(1<<(i-6)))!=0?"Применить  ·  20 маны":"Найди книгу",j.confirm==i+1);
                }break;
            case 7:
                h.center("Управление и сохранения",c,214,22,SEA);
                grid(h,new String[]{"Камера","Стойка","Магия ветра","Экспорт","Импорт","Обучение","Новая эпоха","Портал домой","Летопись"},
                     new String[]{j.first?"От первого лица":"От третьего лица",j.crouch?"Красться":"Стоять",j.flight?"Приземлиться":"Лететь","Сохранить в файл","Из файла","Управление","Пропустить 5 лет","В долину","Событий "+Integer.bitCount(j.history)+" / 6"});break;
        }
    }
    static void action(Game g,int id){
        Journey j=g.j;Forge f=j.forge;
        if(id==BACK){g.back();return;}
        if(id>=TRAVEL&&id<TAB){j.go(id-TRAVEL);return;}
        if(id>=TAB&&id<TAB+8){j.tab=id-TAB;j.confirm=0;g.hintTime=0;return;}
        if(id>=CHOICE&&id<CHOICE+16){
            int i=(id-CHOICE)/2;f.v[i]=(f.v[i]+(id%2==0?-1:1)+Forge.LIMIT[i])%Forge.LIMIT[i];f.build();g.dirty=true;return;
        }
        if(id<ACT)return;
        int n=id-ACT;g.dirty=true;
        switch(j.tab){
            case 1:f.slot=n==0?g.battle.active:-1;g.show(PLAY);g.note(g.battle.current().name);break;
            case 2:j.council(n);break;
            case 3:j.life(n);break;
            case 4:j.trade(n);break;
            case 5:j.tune(n);break;
            case 6:
                if(n>=6){j.ocean(n-6);break;}
                if(j.confirm!=n+1){j.confirm=n+1;return;}
                j.confirm=0;if(j.area!=LAND)j.go(LAND);else g.show(PLAY);
                j.disaster(n);break;
            case 7:
                switch(n){
                    case 0:j.first=!j.first;g.show(PLAY);break;
                    case 1:j.crouch=!j.crouch;g.show(PLAY);break;
                    case 2:j.fly(1);break;
                    case 3:case 4:if(j.sandbox)g.note("Сначала выйди из песочницы");else if(n==4)g.show(LOAD);else g.fileRequest=n;break;
                    case 5:g.show(HELP);break;
                    case 6:for(int i=0;i<20;i++)j.season();break;
                    case 7:j.go(0);break;
                    case 8:j.tab=6;break;
                }break;
        }
    }
}
