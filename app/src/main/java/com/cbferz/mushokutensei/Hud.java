package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Game.Screen.*;
import static com.cbferz.mushokutensei.Valley.*;

/** Shared logical pixels for artwork and touch targets. Only the UI thread owns this object. */
abstract class Hud {
    static final int PAPER=0xfffff5db, GOLD=0xffffd499, HALO=0x85e2b875, DARK=0xf8111823,
        GLASS=0xb3131c28, SEA=0xff84e5ef, DIM=0xffbcced2, INK=0xff162331, RED=0xffff8067;
    static final int START=20,PAUSE_GAME=21,OPEN_MAP=22,OPEN_BAG=23,BACK=24,SETTINGS_BTN=25,HELP_BTN=26,
        HOME=27,NEW=28,CONFIRM=29,AUDIO=30,QUALITY=31,FPS=32,MAP_MARK=33,SPRINT=34,UNMARK=35,MUSIC=403;
    static final int[][] ICONS={
        {0,-18,14,0,0,18,-14,0,0,-18,0,18},
        {-15,6,-3,-9,4,-3,15,-18,10,1,1,5,4,10,-8,17,-16,15,-15,6},
        {0,-16,15,-10,13,6,0,18,-13,6,-15,-10,0,-16,0,11},
        {-14,-1,0,-16,14,-1,0,-10,0,16},
        {-12,13,-15,0,-9,3,-7,-13,-2,-13,0,0,3,-16,8,-14,7,0,13,-8,16,-4,12,10,5,16,-12,13},
        {-6,-17,6,-17,6,-6,14,5,11,15,-11,15,-14,5,-6,-6,-6,-17},
        {-16,-12,-5,-16,5,-12,16,-16,16,12,5,16,-5,12,-16,16,-16,-12},
        {-14,14,-14,-8,14,-8,14,14,-14,14,-14,0,14,0},
        {-6,-14,-6,14,-6,-14,6,-14,6,14},
        {-15,8,2,-9,-9,-9,-5,-15,13,-15,10,-1,6,-5,-9,12,-15,8}
    };
    final int[] ids=new int[64];
    final float[] zones=new float[256];
    int count;
    float logicalHeight=720;
    float w,mid,mapX,mapY,mapK;
    void art(int i,float x,float y,float width,float height){}
    void element(int school,float x,float y,float radius){
        Book.rune(this,school,x,y,radius/16,0xff000000|Grimoire.COLOR[school]);
    }
    void arc(float x,float y,float radius,float progress,float thickness,int color){
        int steps=40;
        for(int i=0;i<steps*progress;i++){
            float a=TAU*i/steps,b=TAU*Math.min((i+1f)/steps,progress);
            line(x+radius*sin(a),y-radius*cos(a),x+radius*sin(b),y-radius*cos(b),thickness,color);
        }
    }
    abstract void rect(float x,float y,float width,float height,float radius,int color);
    abstract void line(float x,float y,float a,float b,float stroke,int color);
    abstract void circle(float x,float y,float radius,float stroke,int color);
    abstract void label(String s,float x,float y,float size,int color,int align,boolean serif);
    abstract void fade(float to,int left,int right);
    abstract float measure(String text,float size);
    void text(String s,float x,float y,float size,int color){label(s,x,y,size,color,0,false);}
    void center(String s,float x,float y,float size,int color){label(s,x,y,size,color,1,false);}
    void diamond(float x,float y,float r,int c){
        line(x-r,y,x,y-r,2,c);line(x,y-r,x+r,y,2,c);line(x+r,y,x,y+r,2,c);line(x,y+r,x-r,y,2,c);
    }
    void icon(int i,float x,float y,float k,int c){
        int[] a=ICONS[i];for(int j=2;j<a.length;j+=2){
            if(i==8&&j==6)continue;
            line(x+a[j-2]*k,y+a[j-1]*k,x+a[j]*k,y+a[j+1]*k,2.7f*k,c);
        }
        if(i==6){line(x-5,y-14,x-5,y+11,2,c);line(x+5,y-10,x+5,y+14,2,c);}
        if(i==7){line(x-6,y-9,x-6,y-15,2,c);line(x-6,y-15,x+6,y-15,2,c);line(x+6,y-15,x+6,y-9,2,c);}
        if(i==5)line(x-10,y+5,x+10,y+5,3,c);
    }
    void zone(int id,float x,float y,float a,float b){
        int p=count*4;zones[p]=x;zones[p+1]=y;zones[p+2]=a;zones[p+3]=b;ids[count++]=id;
    }
    int find(float x,float y){
        for(int i=count-1;i>=0;i--){
            int j=i*4;if(Math.abs(x-zones[j])<=zones[j+2]&&Math.abs(y-zones[j+1])<=zones[j+3])return ids[i];
        }return 0;
    }
    void btn(int id,String name,float x,float y,float width,boolean primary){
        int fg=primary?INK:PAPER;
        rect(x-width/2,y-31,width,62,9,primary?GOLD:0xff716455);
        rect(x-width/2+2,y-29,width-4,58,8,primary?0xfff3ce89:0xff202c39);
        if(primary){diamond(x-width/2+26,y,6,INK);diamond(x+width/2-26,y,6,INK);}
        center(name,x,y,23,fg);zone(id,x,y,width/2,34);
    }
    void orb(int id,int glyph,float x,float y,float r,int c,boolean ready){
        circle(x,y,r,0,ready?GLASS:0xa40f1925);circle(x,y,r,2,ready?c:0x75bec7cb);
        if(r>=40)circle(x,y,r-5,1,HALO);
        icon(glyph,x,y,r/36,ready?c:DIM);zone(id,x,y,r+6,r+6);
    }
    void draw(Game g,float width){
        w=width;mid=w/2;count=0;
        switch(g.screen){
            case GATES:GateMenu.draw(this,g);break;
            case CROWNS:Crowns.draw(this,g);break;
            case ATLAS:Atlas.draw(this,g);break;
            case SUCCESSION:case LOAD:
                boolean heir=g.screen==SUCCESSION;
                panel(heir?"Передать наследство":"Загрузить сохранение",840,392);
                center(heir?"Город и вещи останутся. Опыт, практика и слава уменьшатся вдвое.":"Выбранный файл заменит текущий прогресс после проверки.",mid,326,21,PAPER);
                btn(Atlas.CAST,heir?"Передать":"Выбрать файл",mid-177,431,306,true);
                btn(BACK,"Отмена",mid+177,431,306,false);break;
            case TITLE:title(g);break;
            case BOOK:Book.draw(this,g);break;
            case PLAY:controls(g);break;
            case BAG:bag(g);break;
            case MAP:map(g);break;
            case DIALOG:dialog(g);break;
            case PAUSE:
                panel("Пауза",576,542);btn(START,"Продолжить игру",mid,262,404,true);
                btn(SETTINGS_BTN,"Настройки",mid,344,404,false);btn(HELP_BTN,"Управление",mid,426,404,false);
                btn(HOME,g.j.sandbox?"Выйти из песочницы":"Сохранить и выйти",mid,508,404,false);break;
            case RESET:
                panel("Новая игра",670,384);
                center("Заменить текущее сохранение?",mid,329,25,PAPER);
                btn(CONFIRM,"Начать заново",mid-137,434,254,true);btn(BACK,"Отмена",mid+137,434,254,false);break;
            case SETTINGS:
                panel("Настройки",720,610);
                option("Эффекты",g.sound?"Вкл":"Выкл",AUDIO,234);
                option("Музыка",g.music?"Вкл":"Выкл",MUSIC,327);
                option("Детализация мира",g.ultra?"Ультра":g.detail?"Высокие":"Низкие",QUALITY,420);
                option("Частота кадров",g.fast?"60 кадров/с":"30 кадров/с",FPS,513);break;
            case HELP:
                panel("Управление",900,606);
                String[] a={"Движение","Обзор","Атлас","Заклинания","Магия","Меч","Жест мечом","Защита","Сила клинка"};
                String[] b={"Стик слева. Для бега отведи его до края","Веди пальцем, двумя меняй масштаб",
                    "Название места вверху открывает порталы","Выбери чары и ячейку I–IV. Смахни вверх для каста",
                    "Отпусти на золотой отметке для бонуса к силе","Касание — удар. Удержание — блок и заряд",
                    "Вверх — выпад, вбок — вихрь, вниз — волна","Нажми меч перед ударом, отпусти для ответа",
                    "Сломай стойку врага и ударь для добивания"};
                for(int i=0;i<a.length;i++){text(a[i],mid-392,201+49*i,22,GOLD);text(b[i],mid-197,201+49*i,22,PAPER);}
                break;
        }
        if(g.hintTime>0){
            float len=Math.min(w-32,measure(g.hint,22)+60);
            float cy=g.screen==PLAY?267:648;
            rect(mid-len/2,cy-27,len,55,18,DARK);Crowns.fit(this,g.hint,mid,cy,len-36,22,GOLD);
        }
    }
    void option(String what,String current,int id,float y){
        text(what,mid-288,y,25,PAPER);btn(id,current,mid+175,y,227,false);
    }
    void title(Game g){
        float t=g.skyTime,x=62;
        fade(w*.68f,0xff08141f,0x0012222d);
        rect(0,-350,w,398,0,0x780a141c);
        rect(0,648,w,455,0,0xc407101a);
        for(int i=0;i<34;i++){
            float a=(i*41+t*(7+i%5))%640;
            circle(w*.43f+(i*79)%(w*.53f)+9*sin(a*.031f),652-a,1+i%3,0,0x78ffd193);
        }
        text("A E T H E R    /    2.1",x,26,15,GOLD);
        text("О Д И Н О Ч Н А Я   И Г Р А",w-288,26,14,DIM);
        line(x,109,x+48,109,2,GOLD);diamond(x+56,109,5,GOLD);
        text("В Р А Т А    З А К А Т А",x+76,109,17,GOLD);
        label("Долина",x,180,82,PAPER,0,true);
        label("Эфира",x,261,87,PAPER,0,true);
        float span=425;
        rect(x,345,span,76,8,0xffe6bf78);
        rect(x+3,348,span-6,70,6,0xfff9d99a);
        diamond(x+34,383,10,INK);
        text(g.started?"Продолжить":"Начать путешествие",x+65,382,27,INK);
        line(x+375,383,x+395,383,2,INK);
        line(x+387,375,x+395,383,2,INK);line(x+387,391,x+395,383,2,INK);
        zone(START,x+span/2,383,span/2,40);
        if(g.started){
            text("Уровень "+g.level()+"    /    "+Journey.NAMES[g.j.area],x,453,20,PAPER);
            menuLine(NEW,"Новая игра",x,526,335);
        }else text("12 школ магии     /     96 заклинаний",x,461,20,DIM);
        menuLine(SETTINGS_BTN,"Настройки",x,595,335);
        menuLine(HELP_BTN,"Управление",x,681,335);
        rect(w-434,435,394,92,10,0xf3132a36);
        art(4,w-427,442,117,78);
        text("Врата заката",w-292,468,26,GOLD);
        text("Кампания   ·   "+Integer.bitCount(g.gates.cleared)+" / 16",w-292,502,19,SEA);
        zone(GateMenu.OPEN,w-237,481,197,46);
        rect(w-434,544,394,80,10,0xeb102431);
        diamond(w-387,584,13,GOLD);diamond(w-387,584,7,INK);
        text("Четыре короны",w-350,583,25,PAPER);
        zone(Crowns.OPEN,w-237,584,197,40);
        menuLine(Atlas.ARENA,"Турнир в Цитадели",w-402,681,347);
    }
    void menuLine(int action,String label,float left,float y,float width){
        line(left,y-27,left+width,y-27,1,HALO);
        text(label,left+4,y,23,PAPER);diamond(left+width-13,y,6,GOLD);
        zone(action,left+width*.5f,y,width*.5f,31);
    }
    void close(float x,float y){
        circle(x,y,25,1,HALO);
        line(x-8,y-8,x+8,y+8,2,PAPER);line(x+8,y-8,x-8,y+8,2,PAPER);zone(BACK,x,y,38,38);
    }
    void panel(String name,float width,float height){
        rect(0,-300,w,1320,0,0x77101a28);float x=mid-width/2,y=360-height/2;
        rect(x,y,width,height,18,DARK);
        line(x+24,y+2,x+width-24,y+2,2,HALO);diamond(mid,y+2,7,GOLD);
        label(name,mid,y+63,42,PAPER,1,true);close(x+width-58,y+57);
        line(x+46,y+111,x+width-46,y+111,1,HALO);
    }
    void bar(float x,float y,float width,float v,int color){
        rect(x,y,width,10,5,0xbf081721);if(v>0)rect(x,y,width*sat(v),10,5,color);
    }
    void controls(Game g){
        if(g.hit>0&&!g.detail)fade(w*.3f,0x77de3322,0x00de3322);
        rect(30,26,318,90,20,GLASS);diamond(79,71,34,GOLD);center(""+g.level(),79,70,26,GOLD);
        bar(129,52,146,g.health/100,0xffff8169);bar(129,82,119,g.mana/g.capacity(),SEA);
        center(""+(int)g.health,308,57,19,PAPER);center((int)g.mana+"/"+g.capacity(),297,87,17,SEA);
        orb(OPEN_MAP,6,w-244,67,34,GOLD,true);orb(OPEN_BAG,7,w-155,67,34,GOLD,true);orb(PAUSE_GAME,8,w-66,67,34,PAPER,true);
        String place=g.j.area==0?PLACE_NAMES[g.world.place(g.x,g.z)]:Journey.NAMES[g.j.area];
        rect(mid-151,24,302,76,23,GLASS);
        label("Атлас  ›  "+place,mid,48,21,PAPER,1,true);zone(Atlas.OPEN,mid,62,151,38);
        int minute=(int)(g.day*60)%60;
        center(g.duel.here()?"Поединок  "+(g.duel.level+1)+"  /  4":(int)g.day+":"+(minute<10?"0":"")+minute+"   ·   "+WEATHER[g.weather],mid,78,18,GOLD);
        if(g.waypoint){
            float a=(float)Math.atan2(g.wx-g.x,g.z-g.wz)-g.yaw;
            rect(mid-68,108,136,44,22,DARK);
            line(mid-40,129,mid-40+12*sin(a),129-12*cos(a),3,SEA);
            diamond(mid-40+12*sin(a),129-12*cos(a),4,SEA);center((int)len(g.wx-g.x,g.wz-g.z)+" м",mid+17,129,20,SEA);
        }
        if(g.j.free()||g.j.sandbox){
            String travel=g.j.area==Journey.DEEP?"Воздух "+(int)g.j.shield+" с":"Высота "+(int)g.j.altitude+" м";
            rect(30,124,324,44,13,GLASS);
            center(g.j.sandbox?"Песочница  ·  ∞ маны":travel+"   ·   Прыжок ↑   Рывок ↓",192,146,16,SEA);
        }
        float nearest=g.j.area==0?12:21;Fox focus=null;
        for(Fox f:g.foxes){float d=len(f.x-g.x,f.z-g.z);if(f.hp>0&&d<nearest){focus=f;nearest=d;}}
        if(focus!=null){
            rect(mid-142,163,284,58,12,GLASS);
            if(g.duel.here()&&g.duel.wind>0){
                float progress=1-g.duel.wind/g.duel.length;
                rect(mid-142,110,284,47,10,DARK);
                center(Duel.ATTACK[g.duel.move]+(g.duel.wind<.24f?"  ·  Блок!":""),mid,129,20,g.duel.wind<.24f?GOLD:RED);
                bar(mid-124,143,248,progress,RED);
            }
            center(focus.broken>0?"Добивание  ·  Меч":focus.ritual>0?"Выйди из круга!":focus.wind>0?(focus.wind<.24f?"Парируй!":focus.pattern==1?"Выпад  ·  Уйди вбок":focus.pattern==2?"Сотрясение  ·  Прыжок":"Замах"):g.j.foe(focus),mid,181,20,focus.wind>0||focus.ritual>0?RED:PAPER);
            bar(mid-96,199,192,focus.hp/focus.maxHp(),RED);
            if(focus.plate>0)bar(mid-96,211,192,focus.plate/44,SEA);
            if(focus.strain>0||focus.broken>0)bar(mid-96,222,192,focus.broken>0?focus.broken/1.67f:focus.strain/100,GOLD);
        }
        Blade sword=g.blade;
        if(sword.lastTime>0){
            float d=1-sword.lastTime/.69f;
            center("−"+sword.lastDamage,mid+75,327-49*d,31,0xb3000000);
            center("−"+sword.lastDamage,mid+74,325-49*d,31,0xff000000|sword.lastColor);
        }
        if(!g.j.free()&&!g.j.sandbox){
            rect(38,124,300,42,12,GLASS);
            text(sword.imbue>0?Grimoire.SCHOOL[sword.school]+"  "+(int)Math.ceil(sword.imbue)+" с":g.art.weapon==0?Blade.WEAPONS[g.battle.style]+"  +"+sword.rank:g.art.name(),53,144,18,0xff000000|sword.tint());
            bar(206,139,112,sword.focus/100,sword.ready()?SEA:GOLD);
            if(sword.ready())center("Зажми меч",260,144,16,INK);
        }
        if(sword.held){
            rect(mid-190,460,380,72,16,DARK);
            String next=sword.riposte>0?"Контратака":sword.ready()&&sword.power()>.95f?"Звёздный раскол":
                sword.direction==0&&sword.power()<.34f?"Блок  ·  ↑  ↔  ↓":Blade.MOVES[sword.direction];
            center(next,mid,484,22,GOLD);bar(mid-160,506,320,sword.power(),SEA);
        }
        circle(154,552,94,0,0x4c0f2335);circle(154,552,94,2,0x99ffe7b0);circle(154,552,70,1,0x77ffe7b0);
        float sx=154+g.stickX*68,sy=552-g.stickY*68;
        circle(sx,sy,38,0,0xab1b3444);circle(sx,sy,38,2,PAPER);diamond(sx,sy,13,GOLD);
        orb(SPRINT,9,154,375,38,g.sprint||g.pace>1.1f?SEA:GOLD,true);
        orb(DRINK,5,302,621,35,RED,g.health<100&&g.potions>0);circle(330,648,17,0,DARK);center(""+g.potions,330,648,17,PAPER);
        Book.toolbar(this,g);
        if(g.gates.here())GateMenu.hud(this,g);
        else if(!g.aim.held&&g.j.area!=Reign.GAOL){
            rect(38,198,169,54,16,DARK);diamond(64,225,11,SEA);center("Врата",132,225,20,SEA);
            zone(GateMenu.OPEN,122,225,84,27);
            rect(38,270,169,54,16,DARK);diamond(64,297,11,GOLD);center("Короны",132,297,20,GOLD);
            zone(Crowns.OPEN,122,297,84,27);
        }
        if(g.art.left>0){
            orb(Crowns.LEFT_HAND,0,277,373,40,SEA,g.art.cooldown<=0);
            if(g.art.cooldown>0){circle(277,373,20,0,DARK);center(""+(int)Math.ceil(g.art.cooldown),277,373,18,PAPER);}
        }
        if(g.aim.held&&g.aim.manual){
            Arts a=g.art;
            for(int i=1;i<a.trailCount;i++)line(a.trailX[i-1],a.trailY[i-1],a.trailX[i],a.trailY[i],a.circle?4:2,a.circle?GOLD:0x9687e2ff);
        }
        Reign r=g.realm;
        String status=g.aim.held&&g.art.circle?"Круг  ×1,6":g.art.timer>0&&g.art.combo>0?"Серия  ×"+(1+g.art.combo):null;
        if(g.j.area==Reign.SIEGE)status=r.wonSiege?"Победа":(r.gate>0?"Ворота "+(int)Math.ceil(r.gate):"Прорыв")+"  ·  Отряд "+(int)Math.ceil(r.allyHealth)+"  ·  "+Reign.ORDERS[r.order];
        if(g.j.area==Reign.COLLEGE)status=r.passed?"Зачёт":Reign.CLASSES[r.exam]+"  ·  "+(int)Math.max(0,r.examTime)+" с";
        if(r.city()&&r.alarm>0)status="Розыск  "+r.alarm+" / 3";
        if(status!=null&&!g.gates.here()&&!g.waypoint&&!g.duel.here()){
            rect(mid-171,111,342,42,12,GLASS);Crowns.fit(this,status,mid,132,325,18,GOLD);
        }
        orb(WARD,2,w-271,609,46,SEA,g.wardCd<=0&&g.mana>=25);
        if(g.wardCd>0){circle(w-241,579,19,0,DARK);center(""+(int)Math.ceil(g.wardCd),w-241,579,19,SEA);}
        orb(JUMP,3,w-77,411,43,PAPER,true);
        String extra=g.j.nearby();
        if(g.focus!=null||!extra.isEmpty()){
            String action=g.focus==null?extra:g.focus.name();float tw=measure(action,21)+99;
            rect(w-40-tw,262,tw,66,33,DARK);icon(4,w-2-tw,294,1,GOLD);
            center(action,w-16-tw/2,294,21,PAPER);zone(g.focus==null?Atlas.USE:TAKE,w-40-tw/2,294,tw/2,35);
        }
    }
    void bag(Game g){
        panel("Сумка путника",870,577);
        center("Уровень "+g.level()+"     ·     Опыт "+(g.xp%100)+" / 100     ·     Урон "+g.damage()+"     ·     Золото "+g.gold,mid,226,23,GOLD);
        String mana=g.capacity()==Game.MAX_MANA?"Запас маны достиг предела":
            "До следующего увеличения потрать "+(Game.MANA_STEP-g.spent%Game.MANA_STEP)+" маны";
        center("Запас маны  "+g.capacity()+"    ·    "+mana,mid,620,19,SEA);
        String[] names={"Зелье исцеления","Лунная мята","Кристалл эфира"};
        String[] notes={"+45 здоровья","2 веточки на зелье","3 кристалла дают +7 урона"};
        int[] amounts={g.potions,g.herbs,g.gems},actions={DRINK,BREW,UPGRADE};String[] verbs={"Выпить","Сварить","Усилить чары"};
        for(int i=0;i<3;i++){
            int y=311+i*106;
            rect(mid-387,y-43,774,89,13,0x662e485a);
            icon(i==0?5:0,mid-344,y,1.22f,i==0?RED:i==1?0xffeeaafa:SEA);
            text(names[i]+"   × "+amounts[i],mid-296,y-15,24,PAPER);text(notes[i],mid-296,y+18,19,DIM);
            btn(actions[i],verbs[i],mid+249,y,231,false);
        }
    }
    void dialog(Game g){
        Site site=g.talking;boolean camp=site.type==CAMP,trade=!camp&&site.id==1;
        rect(mid-435,316,870,291,21,DARK);line(mid-401,318,mid+401,318,2,HALO);
        label(site.name(),mid-382,373,38,GOLD,0,true);close(mid+371,370);
        boolean mentor=!camp&&site.id>=6;
        String line=camp?"У огня можно восстановить здоровье и ману. Отдохнуть до утра?":mentor?Guild.NOTES[site.id-6]:LINES[site.id];
        if(!camp&&!trade)text(Guild.ROLES[site.id],mid-138,374,21,SEA);
        int cut=line.length();while(cut>0&&measure(line.substring(0,cut),23)>755)cut=line.lastIndexOf(' ',cut-1);
        if(cut>0){text(line.substring(0,cut),mid-382,430,23,PAPER);if(cut<line.length())text(line.substring(cut+1),mid-382,463,23,PAPER);}
        if(mentor){
            boolean learned=(g.battle.lessonMask&(1<<(site.id-6)))!=0;
            btn(Book.TRAIN,learned?"Открыть школу":"Обучение  +5",mid-191,536,353,true);
            btn(Book.TEAM,g.battle.ally==site.id?"Попрощаться":"Взять в отряд",mid+191,536,361,false);
        }else if(trade){
            text(g.gold+" монет  ·  "+g.gems+" крист.",mid+55,374,21,SEA);
            btn(BUY,"Зелье за 12 монет",mid-191,536,353,false);btn(SELL,"Продать кристалл за 8",mid+191,536,361,false);
        }else btn(camp?REST:BACK,camp?"Отдохнуть":"До встречи",mid,536,334,true);
    }
    void map(Game g){
        panel("Карта долины",982,652);
        mapX=mid-186;mapY=404;mapK=4.56f;
        float x=mapX,y=mapY,k=mapK;
        circle(x,y,50*k,0,0xff264b49);circle(x,y,50*k,2,HALO);
        for(float[] t:g.world.trees)if(len(t[0],t[1])<48)circle(x+t[0]*k,y+t[1]*k,6,0,0xff3f6652);
        for(int i=-49;i<50;i++)line(x+i*k,y+river(i)*k,x+(i+1)*k,y+river(i+1)*k,26,0xff529eac);
        line(x,y-34*k,x,y+44*k,7,0xffbc9866);line(x-39*k,y+6*k,x+33*k,y+19*k,6,0xffbc9866);
        for(float[] h:HOUSES)rect(x+(h[0]-2)*k,y+(h[1]-1.7f)*k,4*k,3.4f*k,3,0xffe6ab72);
        for(Site p:g.world.sites)if(!g.gone(p)){
            float a=x+p.x*k,b=y+p.z*k;
            if(p.type==PERSON){if(p.id>=6)diamond(a,b,7,0xff000000|Grimoire.COLOR[p.id-6]);else circle(a,b,5,0,PAPER);}
            if(p.type==Valley.STONE)diamond(a,b,10,SEA);
            if(p.type==CAMP)diamond(a,b,7,GOLD);
        }
        for(Fox f:g.foxes)if(f.hp>0)circle(x+f.x*k,y+f.z*k,5,0,RED);
        float px=x+k*g.x,py=y+k*g.z;
        circle(px,py,11,0,INK);circle(px,py,7,0,SEA);line(px,py,px+sin(g.yaw)*18,py-cos(g.yaw)*18,4,SEA);
        if(g.battle.marked)diamond(x+g.battle.anchorX*k,y+g.battle.anchorZ*k,11,0xffc299f5);
        if(g.waypoint)diamond(x+g.wx*k,y+g.wz*k,13,0xffffffff);
        zone(MAP_MARK,x,y,k*50,k*50);
        float left=mid+105;
        label("Ориентиры",left,218,30,GOLD,0,true);
        String[] names={"Герой","Жители","Противники","Костры","Камни ветра"};
        int[] colors={SEA,PAPER,RED,GOLD,SEA};
        for(int i=0;i<5;i++){
            if(i<3)circle(left+8,273+i*42,6,0,colors[i]);else diamond(left+8,273+i*42,8,colors[i]);
            text(names[i],left+38,273+i*42,23,PAPER);
        }
        diamond(left+8,483,7,0xffc694f8);text("Наставники школ",left+38,483,23,PAPER);text("Касание ставит метку",left,537,21,DIM);
        if(g.waypoint)btn(UNMARK,"Убрать метку",left+149,598,298,false);
    }
}
