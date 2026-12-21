package com.cbferz.mushokutensei;

import java.util.Map;

/** Extension of schema 4. A missing c.* value always keeps its pre-campaign default. */
final class Chronicle {
    static void write(Game g,Map<String,Object> m){
        Reign r=g.realm;Arts a=g.art;
        m.put("c.ultra",g.ultra);m.put("c.music",g.music);
        for(int i=0;i<8;i++){
            boolean active=r.here()&&i<g.foxes.length;
            m.put("c.x"+i,active?g.foxes[i].x:0f);
            m.put("c.z"+i,active?g.foxes[i].z:0f);
            m.put("c.plate"+i,active?g.foxes[i].plate:0f);
        }
        for(int i=0;i<r.soldiers.length;i++)m.put("c.troop"+i,r.soldiers[i]);
        m.put("c.country",r.country);
        m.put("c.select",r.select);
        m.put("c.companion",r.companion);
        m.put("c.tax",r.tax);
        m.put("c.cargo",r.cargo);
        m.put("c.alliance",r.alliance);
        m.put("c.commander",r.commander);
        m.put("c.order",r.order);
        m.put("c.turn",r.turn);
        m.put("c.trial",r.trial);
        m.put("c.seed",r.seed);
        m.put("c.monster",r.monster);
        m.put("c.depth",r.depth);
        m.put("c.records",r.records);
        m.put("c.academy",r.academy);
        m.put("c.exam",r.exam);
        m.put("c.grade",r.grade);
        m.put("c.romance",r.romance);
        m.put("c.lot",r.lot);
        m.put("c.furniture",r.furniture);
        m.put("c.seat",r.seat);
        m.put("c.houseDoor",r.houseDoor);
        m.put("c.home",r.home);
        m.put("c.fish",r.fish);
        m.put("c.meat",r.meat);
        m.put("c.stock",r.stock);
        m.put("c.alarm",r.alarm);
        m.put("c.report",r.report);
        m.put("c.invader",r.invader);
        m.put("c.wonSiege",r.wonSiege);
        m.put("c.passed",r.passed);
        m.put("c.escape",r.escape);
        m.put("c.gate",r.gate);
        m.put("c.allyHealth",r.allyHealth);
        m.put("c.examTime",r.examTime);
        m.put("c.freeze",r.freeze);
        for(int i=0;i<r.owner.length;i++)m.put("c.owner"+i,r.owner[i]);
        for(int i=0;i<r.defence.length;i++)m.put("c.defence"+i,r.defence[i]);
        for(int i=0;i<r.favor.length;i++)m.put("c.favor"+i,r.favor[i]);
        for(int i=0;i<r.trust.length;i++)m.put("c.trust"+i,r.trust[i]);
        for(int i=0;i<r.promises.length;i++)m.put("c.promises"+i,r.promises[i]);
        for(int i=0;i<r.memory.length;i++)m.put("c.memory"+i,r.memory[i]);
        for(int i=0;i<r.ruin.length;i++)m.put("c.ruin"+i,r.ruin[i]);
        for(int i=0;i<r.trees.length;i++)m.put("c.trees"+i,r.trees[i]);
        for(int i=0;i<r.fire.length;i++)m.put("c.fire"+i,r.fire[i]);
        for(int i=0;i<r.fortified.length;i++)m.put("c.fortified"+i,r.fortified[i]);
        for(int i=0;i<a.collection.length;i++)m.put("c.collection"+i,a.collection[i]);
        m.put("c.weapon",a.weapon);
        m.put("c.metal",a.metal);
        m.put("c.seal",a.seal);
        m.put("c.chosen",a.chosen);
        m.put("c.alloy",a.alloy);
        m.put("c.etched",a.etched);
        m.put("c.skill",a.skill);
        m.put("c.left",a.left);
        m.put("c.cape",a.cape);
        m.put("c.gear",a.gear);
        m.put("c.souls",a.souls);
    }
    static void read(Game g,Map<String,?> m){
        Reign r=g.realm;Arts a=g.art;
        g.music=Progress.flag(m,"c.music",true);
        g.ultra=g.detail&&Progress.flag(m,"c.ultra",false);
        r.country=(int)Progress.num(m,"c.country",r.country,0,3);
        r.select=(int)Progress.num(m,"c.select",r.select,0,3);
        r.companion=(int)Progress.num(m,"c.companion",r.companion,-1,7);
        r.tax=(int)Progress.num(m,"c.tax",r.tax,0,2);
        r.cargo=(int)Progress.num(m,"c.cargo",r.cargo,-1,3);
        r.alliance=(int)Progress.num(m,"c.alliance",r.alliance,0,15);
        r.commander=(int)Progress.num(m,"c.commander",r.commander,0,1);
        r.order=(int)Progress.num(m,"c.order",r.order,0,2);
        r.turn=(int)Progress.num(m,"c.turn",r.turn,0,999999);
        r.trial=(int)Progress.num(m,"c.trial",r.trial,0,999999);
        r.seed=(int)Progress.num(m,"c.seed",r.seed,1,900001);
        r.monster=(int)Progress.num(m,"c.monster",r.monster,0,9);
        r.depth=(int)Progress.num(m,"c.depth",r.depth,1,50);
        r.records=(int)Progress.num(m,"c.records",r.records,0,1023);
        r.academy=(int)Progress.num(m,"c.academy",r.academy,0,4);
        r.exam=(int)Progress.num(m,"c.exam",r.exam,0,3);
        r.grade=(int)Progress.num(m,"c.grade",r.grade,0,300);
        r.romance=(int)Progress.num(m,"c.romance",r.romance,-1,7);
        r.lot=(int)Progress.num(m,"c.lot",r.lot,0,3);
        r.furniture=(int)Progress.num(m,"c.furniture",r.furniture,0,3);
        r.seat=(int)Progress.num(m,"c.seat",r.seat,0,2);
        r.houseDoor=(int)Progress.num(m,"c.houseDoor",r.houseDoor,0,7);
        r.home=(int)Progress.num(m,"c.home",r.home,-1,3);
        r.fish=(int)Progress.num(m,"c.fish",r.fish,0,999);
        r.meat=(int)Progress.num(m,"c.meat",r.meat,0,999);
        r.stock=(int)Progress.num(m,"c.stock",r.stock,0,999);
        r.alarm=(int)Progress.num(m,"c.alarm",r.alarm,0,3);
        r.report=(int)Progress.num(m,"c.report",r.report,-1,3);
        r.invader=(int)Progress.num(m,"c.invader",r.invader,0,4);
        for(int i=0;i<r.owner.length;i++)r.owner[i]=(int)Progress.num(m,"c.owner"+i,r.owner[i],0,4);
        for(int i=0;i<r.defence.length;i++)r.defence[i]=(int)Progress.num(m,"c.defence"+i,r.defence[i],1,14);
        for(int i=0;i<r.favor.length;i++)r.favor[i]=(int)Progress.num(m,"c.favor"+i,r.favor[i],-10,10);
        for(int i=0;i<r.trust.length;i++)r.trust[i]=(int)Progress.num(m,"c.trust"+i,r.trust[i],-6,99);
        for(int i=0;i<r.promises.length;i++)r.promises[i]=(int)Progress.num(m,"c.promises"+i,r.promises[i],0,1000000);
        for(int i=0;i<r.memory.length;i++)r.memory[i]=(int)Progress.num(m,"c.memory"+i,r.memory[i],0,99999);
        for(int i=0;i<r.ruin.length;i++)r.ruin[i]=(int)Progress.num(m,"c.ruin"+i,r.ruin[i],0,255);
        for(int i=0;i<r.trees.length;i++)r.trees[i]=(int)Progress.num(m,"c.trees"+i,r.trees[i],0,4095);
        for(int i=0;i<r.fortified.length;i++)r.fortified[i]=(int)Progress.num(m,"c.fortified"+i,r.fortified[i],0,9);
        for(int i=0;i<a.collection.length;i++)a.collection[i]=(int)Progress.num(m,"c.collection"+i,a.collection[i],0,63);
        a.weapon=(int)Progress.num(m,"c.weapon",a.weapon,0,7);
        a.metal=(int)Progress.num(m,"c.metal",a.metal,0,4);
        a.seal=(int)Progress.num(m,"c.seal",a.seal,0,5);
        a.chosen=(int)Progress.num(m,"c.chosen",a.chosen,0,7);
        a.alloy=(int)Progress.num(m,"c.alloy",a.alloy,0,4);
        a.etched=(int)Progress.num(m,"c.etched",a.etched,0,5);
        a.skill=(int)Progress.num(m,"c.skill",a.skill,0,100);
        a.left=(int)Progress.num(m,"c.left",a.left,0,7);
        a.cape=(int)Progress.num(m,"c.cape",a.cape,0,5);
        a.gear=(int)Progress.num(m,"c.gear",a.gear,0,3);
        a.souls=(int)Progress.num(m,"c.souls",a.souls,0,30);
        for(int i=0;i<8;i++)a.collection[i*5]|=1;
        if(r.companion>=0)r.escort=new Valley.Site(Valley.PERSON,6+r.companion,-1,0,0);
        if(g.j.family||g.j.age<18)r.romance=-1;
    }
    // go() resets combat and builds geometry. Restore transient obstacles before checking the spawn.
    static void resume(Game g,Map<String,?> m){
        Reign r=g.realm;
        r.wonSiege=Progress.flag(m,"c.wonSiege",r.wonSiege);
        r.passed=Progress.flag(m,"c.passed",r.passed);
        r.escape=Progress.flag(m,"c.escape",r.escape);
        r.gate=Progress.num(m,"c.gate",r.gate,0,181);
        r.allyHealth=Progress.num(m,"c.allyHealth",r.allyHealth,0,300);
        if(r.here())for(int i=0;i<g.foxes.length;i++){
            Game.Fox f=g.foxes[i];
            float x=Progress.num(m,"c.x"+i,f.x,-36,36),z=Progress.num(m,"c.z"+i,f.z,-36,36);
            if(!g.blocked(x,z,.32f)){f.x=x;f.z=z;}
            f.plate=Progress.num(m,"c.plate"+i,f.plate,0,44);
        }
        for(int i=0;i<r.soldiers.length;i++)r.soldiers[i]=Progress.num(m,"c.troop"+i,r.soldiers[i],-8,15);
        r.examTime=Progress.num(m,"c.examTime",r.examTime,0,75);
        r.freeze=Progress.num(m,"c.freeze",r.freeze,0,30);
        for(int i=0;i<r.fire.length;i++)r.fire[i]=(int)Progress.num(m,"c.fire"+i,r.fire[i],0,420);
    }
}
