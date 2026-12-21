package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Gates.*;
import static com.cbferz.mushokutensei.Hud.*;
import static com.cbferz.mushokutensei.Game.Screen.*;

final class GateMenu {
    static final int OPEN=900,TRACK=901,CHAPTER=910,LEVEL=920,ELITE=930,EQUIP=940,LEAVE=941;
    static final String[] ROMAN={"I","II","III","IV"};
    static void action(Game g,int action){
        Gates a=g.gates;
        if(action==OPEN){a.menu();return;}
        if(action==TRACK){a.treasure=!a.treasure&&!a.found();a.guide();return;}
        if(action==BACK){a.close();return;}
        if(action==LEAVE){g.j.go(0);return;}
        if(action>=CHAPTER&&action<CHAPTER+4){a.chapter=action-CHAPTER;return;}
        int c=a.chapter;
        if(action==EQUIP){
            if((a.cleared&bit(c*4+3))!=0){a.relic=a.relic==c?-1:c;g.dirty=true;}
            else g.note("Победи стража этой главы");return;
        }
        boolean elite=action>=ELITE;
        int n=c*4+action-(elite?ELITE:LEVEL);
        if(n<0||n>15)return;
        if(!a.open(n)){g.note("Пройди предыдущую тропу");return;}
        if(!elite&&a.here()&&n==a.id&&!a.done&&!a.hard)g.show(PLAY);
        else a.launch(n,elite);
    }
    static void draw(Hud h,Game g){
        Gates a=g.gates;int c=a.chapter;
        float w=Math.min(1230,h.w-52),x=h.mid-w/2,r=x+w,l=x+w*.43f;
        h.rect(0,-360,h.w,1440,0,0xe107101c);
        h.label("Врата заката",x,69,46,PAPER,0,true);
        h.text("Тропы   "+Integer.bitCount(a.cleared)+" / 16        Тайники   "+Integer.bitCount(a.caches)+" / 16",r-396,69,19,GOLD);
        h.close(r-26,67);
        for(int i=0;i<4;i++){
            int ink=c==i?GOLD:DIM;
            float dx=x+w*i/4;
            if(c==i)h.rect(dx,115,w/4-5,56,7,0xff253848);
            Crowns.fit(h,ROMAN[i]+"    "+REGIONS[i],dx+w/8,142,w/4-18,20,ink);
            h.line(dx,172,dx+w/4-5,172,c==i?3:1,c==i?GOLD:HALO);
            h.zone(CHAPTER+i,dx+w/8,145,w/8-3,32);
        }
        float ww=l-x-21;
        h.art(4+c,x,193,ww,ww*2/3);
        float y=193+ww*2/3;
        h.rect(x,y-48,ww,48,0,0xc80a1823);Crowns.fit(h,LORE[c],x+ww/2,y-24,ww-26,18,PAPER);
        h.rect(x,y+8,ww,87,7,0xff192935);
        h.text(RELICS[c],x+17,y+34,22,GOLD);
        h.text(PERKS[c],x+17,y+68,17,DIM);
        String button=(a.cleared&bit(c*4+3))==0?"Закрыто":a.relic==c?"Снять":"Надеть";
        h.rect(l-152,y+18,115,35,6,0xff2e4751);h.center(button,l-94,y+35,17,SEA);
        h.zone(EQUIP,x+ww*.5f,y+51,ww*.5f,43);
        for(int i=0;i<4;i++){
            int n=c*4+i;boolean ok=a.open(n),won=(a.cleared&bit(n))!=0;
            float top=193+107*i;
            boolean selected=a.here()&&a.id==n&&!a.done;
            h.rect(l,top,r-l,99,9,selected?0xf4214249:ok?0xf41d3041:0xdd152533);
            if(ok)h.rect(l,top+14,3,71,1,won?SEA:GOLD);
            h.diamond(l+42,top+49,23,won?SEA:ok?GOLD:HALO);
            h.center(""+(i+1),l+42,top+49,19,won?SEA:ok?GOLD:DIM);
            h.text(NAMES[n],l+85,top+29,24,ok?PAPER:DIM);
            String desc=i==3?"Страж  ·  "+BOSSES[c]:TEXT[TYPES[n]];
            h.text(desc,l+85,top+68,Math.min(18,18*(r-l-174)/Math.max(1,h.measure(desc,18))),DIM);
            h.zone(LEVEL+i,(r+l)/2,top+49,(r-l)/2,49);
            if(won){
                h.rect(r-93,top+9,84,81,8,0xff273b4d);
                h.diamond(r-51,top+30,9,(a.mastered&bit(n))!=0?GOLD:HALO);
                h.center("Элита",r-51,top+63,17,GOLD);h.zone(ELITE+i,r-51,top+49,42,41);
            }else if(ok)h.center(selected?"В игре":"В путь",r-53,top+47,18,SEA);
            else h.icon(7,r-52,top+48,.79f,DIM);
        }
        if(a.here())h.btn(LEAVE,"В долину",r-102,663,202,false);
        h.text("За первую победу даются кристаллы, руда и зелье.",x,664,17,DIM);
        h.text("Элита  ·  сильнее враги и выше награда",l,664,17,GOLD);
    }
    static void hud(Hud h,Game g){
        Gates a=g.gates;
        h.rect(32,183,300,75,11,GLASS);
        h.text((a.hard?"★ ":"")+NAMES[a.id],48,205,20,GOLD);
        Crowns.fit(h,a.objective(),182,236,281,18,a.warning>0?RED:PAPER);
        h.rect(32,270,144,52,10,DARK);h.center("Тропы",104,296,19,GOLD);
        h.zone(OPEN,104,296,72,26);
        if(!a.found()){
            h.rect(184,270,148,52,10,DARK);h.center(a.treasure?"К цели":"Тайник",258,296,19,SEA);
            h.zone(TRACK,258,296,74,26);
        }
    }
}
