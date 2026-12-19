package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Hud.*;
import static com.cbferz.mushokutensei.Grimoire.*;
import static com.cbferz.mushokutensei.Math3.*;

/** Layout and hit targets for the magic and sword folios. */
final class Book {
    static final int OPEN=36, NEXT=37, TRAIN=38, TEAM=39, STYLE_TAB=40, MAGIC_TAB=41, MIX_TAB=42, GUIDE=43, CANCEL=44, PAIR_ID=110,
            SCHOOL_ID=50, SPELL_ID=70, SLOT_ID=80, QUICK=90, STYLE_ID=100;
    static final String[] ROMAN={"I","II","III","IV"};
    static final int SELECT=0xff2e4a55;
    static void rune(Hud h,int school,float x,float y,float k,int c){
        float r=13*k;
        switch(school){
            case FIRE:
                h.line(x-r,y+3*k,x,y-1.3f*r,2*k,c);h.line(x,y-1.3f*r,x+r,y+3*k,2*k,c);
                h.line(x-r,y+3*k,x,y+r,2*k,c);h.line(x+r,y+3*k,x,y+r,2*k,c);
                h.diamond(x,y+3*k,5*k,c);break;
            case WATER:case WIND:
                for(int i=-1;i<2;i++){
                    float a=y+8*i*k;
                    h.line(x-r,a,x-r/3,a-3*k,2*k,c);h.line(x-r/3,a-3*k,x+r/3,a+3*k,2*k,c);h.line(x+r/3,a+3*k,x+r,a,2*k,c);
                }
                if(school==WIND)h.circle(x+r,y-r*.63f,k*4,2*k,c);
                break;
            case EARTH:
                h.line(x-r,y+r*.67f,x+r,y+r*.67f,2*k,c);h.line(x-r,y+r*.67f,x,y-r,2*k,c);
                h.line(x+r,y+r*.67f,x,y-r,2*k,c);h.line(x-6*k,y+4*k,x+6*k,y+4*k,2*k,c);break;
            case FROST:case HOLY:
                h.diamond(x,y,6*k,c);
                for(int i=0;i<6;i++){
                    float a=i*PI/3;h.line(x+cos(a)*r*.61f,y+sin(a)*r*.61f,x+cos(a)*r*1.1f,y+sin(a)*r*1.1f,2*k,c);
                }
                if(school==HOLY)h.circle(x,y,r*.83f,k,c);break;
            case CURE:case CLEANSE:
                h.line(x-r,y,x+r,y,4*k,c);h.line(x,y-r,x,y+r,4*k,c);
                if(school==CLEANSE)h.diamond(x,y,10*k,c);break;
            case GUARD:h.icon(2,x,y,.81f*k,c);break;
            case CALL:h.circle(x,y,r,1.8f*k,c);h.diamond(x,y,r*.76f,c);h.circle(x,y,2.4f*k,0,c);break;
            case MIX:h.diamond(x-5*k,y,9*k,c);h.diamond(x+5*k,y,9*k,c);break;
            default:h.diamond(x,y,r,c);h.circle(x,y,5*k,2*k,c);break;
        }
    }
    static void blade(Hud h,float x,float y,int c){
        h.line(x-17,y+17,x+16,y-16,4,c);h.line(x-19,y+1,x-1,y+19,3,c);
        h.line(x+16,y-16,x+5,y-12,3,c);h.line(x+16,y-16,x+12,y-5,3,c);
    }
    static void wrap(Hud h,String s,float x,float y,float width,float size,int color){
        while(!s.isEmpty()){
            int cut=s.length();
            while(cut>0&&h.measure(s.substring(0,cut),size)>width)cut=s.lastIndexOf(' ',cut-1);
            if(cut<1)cut=s.length();
            h.text(s.substring(0,cut),x,y,size,color);y+=size*1.38f;
            s=cut==s.length()?"":s.substring(cut+1);
        }
    }
    static void draw(Hud h,Game g){
        Battle b=g.battle;float x=h.mid-535;
        h.rect(-300,-350,h.w+600,1420,0,0x82101b25);
        h.rect(x,22,1070,676,22,0xfa10212e);
        h.line(x+29,23,x+1041,23,2,HALO);
        h.label("Гримуар",x+39,79,40,b.swords||b.mixes?DIM:GOLD,0,true);h.zone(MAGIC_TAB,x+132,77,107,43);
        h.label("Клинок",x+276,79,38,b.swords?GOLD:DIM,0,true);h.zone(STYLE_TAB,x+362,77,106,43);
        h.label("Слияние",x+490,79,38,b.mixes?GOLD:DIM,0,true);h.zone(MIX_TAB,x+585,77,104,43);
        h.line(x+38,127,x+1032,127,1,HALO);
        float start=x+(b.swords?274:b.mixes?488:38);
        h.line(start,127,start+166,127,3,GOLD);h.diamond(start+83,127,5,GOLD);
        h.close(x+1016,76);
        if(b.swords){swords(h,g,x);return;}
        if(b.mixes){mixes(h,g,x);return;}
        h.center("12 школ  ·  84 заклинания",x+831,78,19,DIM);
        int startSchool=b.page/6*6;
        for(int i=0;i<6;i++){
            int school=startSchool+i,color=0xff000000|COLOR[school];float y=180+68*i;
            boolean selected=school==b.page;
            h.rect(x+27,y-29,232,58,9,selected?SELECT:0x55233c4b);
            h.element(school,x+56,y,21);
            h.text(SCHOOL[school],x+84,y,21,selected?PAPER:DIM);
            if(selected)h.rect(x+27,y-21,4,42,2,color);
            h.zone(SCHOOL_ID+school,x+143,y,116,32);
        }
        h.btn(NEXT,startSchool==0?"Школы  7–12  ›":"‹  Школы  1–6",x+143,602,232,false);
        h.line(x+278,151,x+278,654,1,0x48488388);
        Spell chosen=ALL[b.cursor];int tint=0xff000000|chosen.color;
        for(int i=0;i<7;i++){
            int index=b.page*7+i;Spell s=ALL[index];float y=180+65*i;
            if(index==b.cursor)h.rect(x+297,y-29,367,58,9,SELECT);
            else if(i!=6)h.line(x+308,y+33,x+649,y+33,1,0x33488388);
            boolean on=false;for(int slot:b.slots)if(index==slot)on=true;
            if(on)h.diamond(x+314,y,5,GOLD);
            float font=h.measure(s.name,21)>270?18:21;
            h.text(s.name,x+329,y,font,index==b.cursor?tint:PAPER);
            h.center(""+b.cost(s),x+632,y,19,SEA);
            h.zone(SPELL_ID+i,x+480,y,183,31);
        }
        h.line(x+683,151,x+683,654,1,0x48488388);
        int rank=b.rank(b.page),xp=b.practice[b.page];
        h.text("Ранг   ·   "+RANK[rank],x+305,631,19,GOLD);
        h.bar(x+305,655,301,rank==6?1:(xp-THRESHOLD[rank])/(float)(THRESHOLD[rank+1]-THRESHOLD[rank]),tint);
        if(rank<6)h.center(xp+"/"+THRESHOLD[rank+1],x+627,631,17,DIM);
        float cx=x+868;
        h.circle(cx,207,48,1,HALO);h.circle(cx,207,41,1,tint);h.element(b.page,cx,207,39);
        h.label(chosen.name,cx,292,h.measure(chosen.name,27)>320?22:27,PAPER,1,true);
        h.center(b.cost(chosen)+" маны   ·   "+(chosen.original?"Авторская магия":"Адаптация"),cx,331,18,tint);
        wrap(h,chosen.description,x+716,371,308,19,PAPER);
        h.center("Назначить на ячейку",cx,514,20,GOLD);
        for(int i=0;i<4;i++){
            float u=cx+(i-1.5f)*81;
            h.rect(u-35,541,70,94,10,b.slots[i]==b.cursor?SELECT:0xff1d3848);
            rune(h,b.slots[i]/7,u,571,1.07f,0xff000000|ALL[b.slots[i]].color);
            h.center(ROMAN[i],u,610,18,b.active==i?GOLD:PAPER);
            h.zone(SLOT_ID+i,u,589,38,53);
        }
        String name=Guild.NAMES[b.page];
        h.rect(cx-156,443,312,44,9,0xff203b49);
        h.center(b.ally==b.page+6?name+" в отряде":"На карте  ·  "+name,cx,465,20,SEA);
        h.zone(GUIDE,cx,465,156,25);
    }
    static void mixes(Hud h,Game g,float x){
        h.center("Слияний  ·  "+g.battle.melds,x+831,78,20,DIM);
        h.center("Примени две стихии в любом порядке за 3,25 секунды. Цветная полоска покажет время.",h.mid,172,20,PAPER);
        int n=0;
        for(int a=0;a<4;a++)for(int b=a+1;b<4;b++){
            float cx=x+199+n%3*336,y=298+n/3*196;
            int id=Battle.PAIRS[a][b];
            h.rect(cx-153,y-88,306,176,14,0xff1a3142);
            rune(h,a,cx-44,y-48,1.12f,0xff000000|COLOR[a]);
            rune(h,b,cx+44,y-48,1.12f,0xff000000|COLOR[b]);
            h.center("+",cx,y-48,24,DIM);
            h.center(SCHOOL[a]+"  +  "+SCHOOL[b],cx,y-4,19,DIM);
            h.label(ALL[id].name,cx,y+43,26,GOLD,1,true);
            h.zone(PAIR_ID+a*4+b,cx,y,153,88);n++;
        }
        h.center("Коснись пары, чтобы поставить два базовых заклинания в ячейки I и II.",h.mid,635,21,SEA);
    }
    static void swords(Hud h,Game g,float x){
        h.center("3 школы фехтования",x+831,78,19,DIM);
        for(int i=0;i<3;i++){
            float cx=x+199+i*336;int c=i==0?GOLD:i==1?0xff7dc7ff:SEA;
            h.rect(cx-153,164,306,395,14,i==g.battle.style?SELECT:0xff1a3142);
            h.circle(cx,231,41,2,c);blade(h,cx,231,c);
            h.label(Battle.STYLES[i],cx,312,30,PAPER,1,true);
            wrap(h,Battle.STYLE_INFO[i],cx-126,366,254,21,DIM);
            h.btn(STYLE_ID+i,i==g.battle.style?"Выбрано":"Выбрать",cx,497,236,i==g.battle.style);
        }
        h.center("Коснись для удара или удерживай для блока. Заклинание заряжает меч своей стихией.",h.mid,609,20,GOLD);
        h.center("На кнопке меча проведи вверх для выпада, вбок для вихря, вниз для волны.",h.mid,647,19,SEA);
    }
    static void toolbar(Hud h,Game g){
        Battle b=g.battle;float w=h.w,x=h.mid;
        Spell s=b.current();int c=0xff000000|s.color;
        float bookX=w-337;
        h.circle(bookX,67,35,0,GLASS);h.circle(bookX,67,35,2,GOLD);
        for(int sign:Actors.SIDES){
            h.line(bookX,55,bookX+sign*17,51,2,GOLD);h.line(bookX,81,bookX+sign*17,77,2,GOLD);
            h.line(bookX+sign*17,51,bookX+sign*17,77,2,GOLD);
        }
        h.line(bookX,55,bookX,81,2,GOLD);h.zone(OPEN,bookX,67,42,42);
        Aim aim=g.aim;
        float spacing=clamp((w-720)/4,88,108);
        float extent=spacing*1.5f+48;
        int price=aim.held?aim.price():b.cost(s);
        boolean enough=g.mana>=price,ready=g.castCd<=0&&enough;
        // The entire lower row is one slide target, with enough space for both thumbs.
        h.rect(x-extent-3,588,extent*2+6,119,38,0xc006101a);
        h.rect(x-extent,591,extent*2,113,36,0xe0141e2d);
        h.line(x-extent+26,593,x+extent-26,593,1,HALO);
        h.line(x-extent+27,702,x+extent-27,702,1,HALO);
        float span=clamp(h.measure(s.name,20)+84,198,extent*2-24);
        h.rect(x-span/2,545,span,44,21,0xee0b1420);
        h.diamond(x-span/2+17,567,5,c);h.diamond(x+span/2-17,567,5,c);
        Crowns.fit(h,s.name,x,567,span-54,21,PAPER);
        for(int i=0;i<4;i++){
            boolean active=i==b.active;
            Spell item=g.j.forge.slot==i?g.j.forge.spell:ALL[b.slots[i]];
            int cost=active?price:b.cost(item),col=0xff000000|item.color;
            float u=x+(i-1.5f)*spacing,cy=active?631:636,r=active?36:31;
            h.circle(u,cy,r+7,0,0xff09101c);
            if(active)h.circle(u,cy,r+6,4,(col&0xffffff)|0x7d000000);
            h.circle(u,cy,r+3,active?2.8f:1.6f,active?col:0xff967a50);
            h.element(item.school,u,cy,r);
            if(g.mana<cost)h.circle(u,cy,r,0,0x99091220);
            if(g.castCd>0){
                h.circle(u,cy,r,0,0x77091622);
                h.arc(u,cy,r+2,1-sat(g.castCd/b.cooldownLength),3,0xffe6d09b);
            }
            if(active&&aim.held)h.arc(u,cy,r+7,aim.charge(),4,PAPER);
            if(active){h.diamond(u,cy-r-5,5,GOLD);h.line(u-21,699,u+21,699,3,col);}
            h.circle(u-28,cy-23,12,0,0xff101823);
            h.circle(u-28,cy-23,12,1,active?GOLD:HALO);
            h.center(ROMAN[i],u-28,cy-23,13,active?GOLD:PAPER);
            h.diamond(u-14,685,4.6f,g.mana<cost?RED:SEA);
            h.center(""+cost,u+6,685,18,g.mana<cost?RED:active?PAPER:DIM);
            if(g.j.forge.slot==i)h.diamond(u+28,cy-23,7,GOLD);
            h.zone(QUICK+i,u,647,spacing*.5f,56);
        }
        float a=w-122,y=565;
        h.circle(a,y,69,0,0xeb09101c);h.circle(a,y,66,2,ready?c:DIM);
        h.element(s.school,a,y,56);
        h.circle(a,y,59,1.5f,HALO);
        if(!ready)h.circle(a,y,57,0,0xaa081523);
        if(g.castCd>0){
            h.arc(a,y,63,1-sat(g.castCd/b.cooldownLength),5,GOLD);
            h.center(((int)Math.ceil(g.castCd*10))/10f+"",a,y,26,PAPER);
        }
        if(aim.held)h.arc(a,y,64,aim.charge(),5,enough?c:RED);
        h.zone(Game.CAST,a,y,72,72);
        if(aim.held){
            float q=aim.charge();
            h.rect(57,256,194,61,23,GLASS);h.center("Отменить",154,286,22,PAPER);
            h.zone(CANCEL,154,286,97,35);
            h.rect(x-147,475,294,60,15,DARK);
            h.bar(x-126,515,252,q,c);
            String state=!enough?"Мало маны":g.castCd>0?"Откат":q>=1?"Полный заряд":"Заряд  "+Math.round(q*100)+"%";
            h.center(state+"   ·   "+price+" маны",x,496,19,ready?PAPER:RED);
            if(aim.aimed()&&(aim.manual||aim.time>.16f)){
                float u=x+aim.reticleX*x,v=360+aim.reticleY*h.logicalHeight*.5f;
                int tint=aim.hit!=null||aim.target>=0?0xffff8c68:0xfffaffef;
                float radius=21-q*8;
                h.circle(u,v,radius,4,0x99061222);h.circle(u,v,radius,1.8f,tint);
                h.circle(u,v,3,0,tint);
                for(int sign:Actors.SIDES){
                    h.line(u+sign*(radius-4),v,u+sign*(radius+7),v,2,tint);
                    h.line(u,v+sign*(radius-4),u,v+sign*(radius+7),2,tint);
                }
            }
        }
        h.circle(w-246,488,43,0,GLASS);h.circle(w-246,488,43,g.blade.held?5:2,0xff000000|g.blade.tint());blade(h,w-246,488,b.slashCd>0?DIM:0xff000000|g.blade.tint());h.zone(Game.MELEE,w-246,488,48,48);
        h.orb(Game.ROLL,9,w-166,380,36,SEA,b.rollCd<=0&&b.stamina>=22);
        h.bar(129,103,146,b.stamina/100,0xfff2c160);
        if(b.combineLeft>0&&b.previousSchool>=0){
            int element=0xff000000|COLOR[b.previousSchool];
            h.rect(x-81,581,162,4,2,INK);h.rect(x-81,581,162*sat(b.combineLeft/3.25f),4,2,element);
        }
        String effect=b.stop>0?"Остановка времени":b.eye>0?"Предвидение":b.poison>0?"Яд":b.chill>0?"Озноб":b.scorch>0?"Ожог":
                b.regen>0?"Исцеление":b.revive>0?"Второе сердце":b.haste>0?"Попутный ветер":b.immune>0?"Иммунитет":
                b.bless>0?"Клятва рассвета":b.armor>0?"Панцирь маны":b.surge>0?"Перелив маны":b.summon>0?ALL[b.pet+63].name:null;
        if(effect!=null){
            h.rect(38,171,300,42,14,GLASS);h.center(effect,188,192,20,b.poison>0||b.chill>0||b.scorch>0?RED:SEA);
        }
        if(b.ally>=6&&g.j.area==0){
            float row=effect==null?192:238;h.rect(38,row-20,300,41,14,GLASS);h.center("Спутник  ·  "+Guild.NAMES[b.ally-6],188,row,20,GOLD);
        }
    }
}
