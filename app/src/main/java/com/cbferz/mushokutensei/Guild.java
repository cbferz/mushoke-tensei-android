package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Valley.*;

/** Teachers have distinct specialities. One of them can travel with the player. */
final class Guild {
    static final String[] ROLES={"Травница","Торговец","Стражница","Кузнец","Исследовательница","Пастух",
        "Пиромант","Гидромант","Землевед","Вестница","Грозовой маг","Лекарь",
        "Алхимик","Экзорцист","Хранительница","Призыватель","Мастер стихий","Картограф"};
    static final String[] NAMES={"Ярвен","Саэль","Брант","Элви","Кайр","Алира","Мирон","Теон","Эвра","Нэй","Ирия","Сольд"};
    static final String[] NOTES={
        "Сначала намочи цель, потом выпусти огонь. Пар на мгновение оглушит врага.",
        "Вызови дождь перед грозой. Разряд по мокрой цели наносит двойной урон.",
        "Если зверь бежит прямо к тебе, поставь стену. Сквозь неё можно вести огонь.",
        "Попутный ветер усилит прыжок. А вихрь собирает врагов в одном месте.",
        "Лёд держится дольше на мокрой шерсти. Заморозь врага и расколи лёд копьём.",
        "Заклинание второго сердца один раз вернёт тебя в бой даже после смертельного удара.",
        "Зелёные лисы ядовиты. Держи под рукой очищение или белую печать.",
        "Голубые звери у руин — духи. Святая магия против них вдвое сильнее.",
        "Поставь отражающий барьер перед атакой, и враг получит свой удар обратно.",
        "Призванный дух может лечить или атаковать. Новый призыв заменяет предыдущего.",
        "Свяжи воду с землёй и получишь трясину. Затем накрой врагов лавой.",
        "Сначала начерти якорь. Телепортация вернёт тебя к нему из любой точки долины."
    };
    static final float[][] HOME={{-4.9f,-20.4f},{4.8f,-7.3f},{-17.4f,-13.7f},{-8.6f,10.8f},
        {14.3f,-11.8f},{5.4f,-21.5f},{-8.3f,29.3f},{-13.6f,20.6f},{2.4f,-26.4f},
        {16.9f,14.2f},{9.5f,19.7f},{-5.8f,-24.4f}};
    static void populate(Valley v){
        for(int i=0;i<HOME.length;i++){
            float x=HOME[i][0],z=HOME[i][1];
            for(int j=0;j<90&&v.blocked(x,z,.49f);j++){
                x=HOME[i][0]+cos(j*2.4f)*j*.045f;z=HOME[i][1]+sin(j*2.4f)*j*.045f;
            }
            v.sites.add(new Site(PERSON,6+i,-1,x,z));
        }
    }
    static void locate(Game g,int school){
        if(g.j.area!=0)g.j.go(0);
        for(Site p:g.world.sites)if(p.type==PERSON&&p.id==school+6){
            g.show(Game.Screen.PLAY);
            if(p.id==g.battle.ally||len(p.x-g.x,p.z-g.z)<2.4f){g.note(p.name()+" рядом");return;}
            g.waypoint=true;g.wx=p.x;g.wz=p.z;g.dirty=true;
            g.note(p.name()+"   ·   "+Grimoire.SCHOOL[school]);
            return;
        }
    }
    static void talk(Game g,boolean partner){
        Site site=g.talking;
        if(g.screen!=Game.Screen.DIALOG||site==null||site.type!=PERSON||site.id<6)return;
        Battle b=g.battle;int school=site.id-6;
        if(partner){
            b.ally=b.ally==site.id?-1:site.id;
            b.allyCd=0;g.show(Game.Screen.PLAY);g.note(b.ally<0?"Спутник возвращается домой":site.name()+" теперь с тобой");
        }else{
            int bit=1<<school;
            if((b.lessonMask&bit)==0){
                b.lessonMask|=bit;b.practice(school,5);g.reward(16);
            }
            b.mixes=b.swords=false;b.page=school;b.cursor=school*7;g.show(Game.Screen.BOOK);
        }
        g.dirty=true;
    }
    static void update(Game g,float dt){
        Battle b=g.battle;b.allyCd-=dt;
        for(int i=0;i<g.world.sites.size();i++){
            Site p=g.world.sites.get(i);if(p.type!=PERSON)continue;
            boolean follows=b.ally==p.id;
            float d=len(g.x-p.x,g.z-p.z),phase=g.time*.34f+p.id;
            float x=p.homeX,z=p.homeZ;
            p.gesture=Math.max(0,p.gesture-dt);
            if(follows&&b.ally==p.id&&g.j.command==2){p.walk=0;continue;}
            if(follows){
                x=g.x-1.42f*cos(g.yaw)-.84f*sin(g.yaw);z=g.z-1.42f*sin(g.yaw)+.84f*cos(g.yaw);
                if(d>8){
                    if(g.world.blocked(x,z,.23f)){x=g.x;z=g.z;}
                    p.x=x;p.z=z;g.burst(x,ground(x,z)+.6f,z,0x88faff);
                }
                if(b.allyCd<=0){
                    Game.Fox enemy=b.nearest(p.x,p.z,11,false);int school=p.id-6;
                    if(school==Grimoire.CURE&&g.health<95){
                        b.heal(12);support(g,p);b.allyCd=4;
                    }else if(school==Grimoire.CLEANSE&&(b.poison>0||b.chill>0||b.scorch>0)){
                        b.cleanse(Grimoire.ALL[45]);support(g,p);b.allyCd=3;
                    }else if(enemy!=null){
                        p.heading=(float)Math.atan2(enemy.x-p.x,enemy.z-p.z);p.gesture=.68f;
                        b.ray(p.x,ground(p.x,p.z)+1.2f,p.z,enemy.x,ground(enemy.x,enemy.z)+.68f,enemy.z,Grimoire.COLOR[school]);
                        if(school==Grimoire.GUARD)g.ward=Math.max(g.ward,1.1f);
                        if(school==Grimoire.ARCANE)b.interrupt(enemy,.86f);
                        b.impact(enemy,Grimoire.ALL[school*7],.52f);b.allyCd=2.65f;
                    }
                }
            }else if(d<2.6f){
                p.heading=turn(p.heading,(float)Math.atan2(g.x-p.x,g.z-p.z),.075f);p.walk=0;
                if(!p.greeted){p.gesture=1.6f;p.greeted=true;}
                continue;
            }else{
                if(d>3.7f)p.greeted=false;
                if(p.id!=1&&g.day>6&&g.day<22){
                    x+=1.35f*sin(phase);z+=.82f*cos(phase);
                }
                if(len(x-p.x,z-p.z)>9){p.x=p.homeX;p.z=p.homeZ;}
            }
            float dist=len(x-p.x,z-p.z);
            p.walk=0;
            if(dist>(follows?.39f:.008f)){
                float step=Math.min(1,(follows?5.8f:1.04f)*dt/dist);
                float nx=p.x+(x-p.x)*step,nz=p.z+(z-p.z)*step;
                if(p.gesture<=0)p.heading=turn(p.heading,(float)Math.atan2(x-p.x,z-p.z),.12f);
                float oldX=p.x,oldZ=p.z;
                if(!g.world.blocked(nx,p.z,.23f))p.x=nx;
                if(!g.world.blocked(p.x,nz,.23f))p.z=nz;
                float moved=len(p.x-oldX,p.z-oldZ);
                p.walk=Math.min(1,moved*50);p.phase+=moved*(follows?3:6);
            }
            if(follows&&dist<=.39f&&p.gesture<=0)p.heading=turn(p.heading,g.facing,.11f);
        }
    }
    static void support(Game g,Site p){
        p.gesture=.68f;
        g.battle.ray(p.x,ground(p.x,p.z)+1.2f,p.z,g.x,g.y+1,g.z,0x86ff9a);
    }
}
