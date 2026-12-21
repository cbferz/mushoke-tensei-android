package com.cbferz.mushokutensei;

import java.util.Map;
import static com.cbferz.mushokutensei.Progress.*;

/** Persistent world data. Recreate an expedition only after restoring the valley and its inhabitants. */
final class Ledger {
    static void write(Game g,Map<String,Object> m){
        Journey j=g.j;
        m.put("area",j.area);g.gates.write(m);Chronicle.write(g,m);
        m.put("tournament",g.duel.level);m.put("trophies",g.duel.wins);
        m.put("blade",g.blade.rank);m.put("focus",g.blade.focus);
        m.put("j.depth",j.depth);
        m.put("j.books",j.books);
        m.put("j.year",j.year);
        m.put("j.age",j.age);
        m.put("j.generation",j.generation);
        m.put("j.season",j.season);
        m.put("j.dragon",j.dragon);
        m.put("j.won",j.won);
        m.put("j.army",j.army);
        m.put("j.town",j.town);
        m.put("j.allies",j.allies);
        m.put("j.history",j.history);
        m.put("j.damage",j.damage);
        m.put("j.renown",j.renown);
        m.put("j.contract",j.contract);
        m.put("j.partner",j.partner);
        m.put("j.bond",j.bond);
        m.put("j.command",j.command);
        m.put("j.festival",j.festival);
        m.put("j.staff",j.staff);
        m.put("j.ore",j.ore);
        m.put("j.transport",j.transport);
        m.put("j.view",j.view);
        m.put("j.quest",j.quest);
        m.put("j.questBase",j.questBase);
        m.put("j.kills",j.kills);
        m.put("j.pitIndex",j.pitIndex);
        m.put("j.returnX",j.returnX);
        m.put("j.returnZ",j.returnZ);
        m.put("j.altitude",j.altitude);
        m.put("j.seasonTime",j.seasonTime);
        m.put("j.shield",j.shield);
        m.put("j.food",j.food);
        m.put("j.rest",j.rest);
        m.put("j.academy",j.academy);
        m.put("j.fort",j.fort);
        m.put("j.family",j.family);
        m.put("j.armor",j.armor);
        m.put("j.first",j.first);
        m.put("j.flight",j.flight);
        m.put("j.crouch",j.crouch);
        m.put("j.rift",j.rift);
        m.put("j.language",j.language);
        m.put("j.cargo",j.cargo);
        m.put("runeSlot",j.forge.slot);
        for(int i=0;i<Forge.LIMIT.length;i++)m.put("rune"+i,j.forge.v[i]);
        for(int i=0;i<j.pits.length;i++)for(int k=0;k<4;k++)m.put("pit"+i+"."+k,j.pits[i][k]);
        for(Valley.Site p:g.world.sites)if(p.type==Valley.PERSON){
            m.put("homeX"+p.id,p.homeX);m.put("homeZ"+p.id,p.homeZ);
        }
        if(j.area!=0)for(int i=0;i<g.foxes.length;i++)m.put("expHp"+i,g.foxes[i].hp);
    }
    static void read(Game g,Map<String,?> m){
        Journey j=g.j;
        g.gates.load(m);
        int area=num(m,"area",0,0,999999)==Gates.AREA?Gates.AREA:(int)num(m,"area",0,0,Reign.SEA);
        g.duel.level=(int)num(m,"tournament",0,0,3);g.duel.wins=amount(m,"trophies",0);
        g.blade.rank=(int)num(m,"blade",0,0,4);g.blade.focus=num(m,"focus",0,0,100);
        j.depth=(int)num(m,"j.depth",j.depth,1,3);
        j.books=(int)num(m,"j.books",j.books,0,7);
        j.year=(int)num(m,"j.year",j.year,1,999999);
        j.age=(int)num(m,"j.age",j.age,16,999999);
        j.generation=(int)num(m,"j.generation",j.generation,1,999999);
        j.season=(int)num(m,"j.season",j.season,0,3);
        j.dragon=(int)num(m,"j.dragon",j.dragon,0,3);
        j.won=(int)num(m,"j.won",j.won,0,511);
        j.army=(int)num(m,"j.army",j.army,0,999999);
        j.town=(int)num(m,"j.town",j.town,0,3);
        j.allies=(int)num(m,"j.allies",j.allies,0,3);
        j.history=(int)num(m,"j.history",j.history,0,63);
        j.damage=(int)num(m,"j.damage",j.damage,0,31);
        j.renown=(int)num(m,"j.renown",j.renown,0,999999);
        j.contract=(int)num(m,"j.contract",j.contract,0,1);
        j.partner=(int)num(m,"j.partner",j.partner,-1,17);
        j.bond=(int)num(m,"j.bond",j.bond,0,999999);
        j.command=(int)num(m,"j.command",j.command,0,2);
        j.festival=(int)num(m,"j.festival",j.festival,0,999999);
        j.staff=(int)num(m,"j.staff",j.staff,0,99999);
        j.ore=(int)num(m,"j.ore",j.ore,0,1);
        j.transport=(int)num(m,"j.transport",j.transport,0,3);
        j.view=(int)num(m,"j.view",j.view,0,13);
        j.quest=(int)num(m,"j.quest",j.quest,0,1);
        j.questBase=(int)num(m,"j.questBase",j.questBase,0,999999);
        j.kills=(int)num(m,"j.kills",j.kills,0,999999);
        j.pitIndex=(int)num(m,"j.pitIndex",j.pitIndex,0,9999999);
        j.returnX=num(m,"j.returnX",j.returnX,-50,50);
        j.returnZ=num(m,"j.returnZ",j.returnZ,-50,50);
        j.altitude=num(m,"j.altitude",j.altitude,0,15);
        j.seasonTime=num(m,"j.seasonTime",j.seasonTime,0,165);
        j.shield=num(m,"j.shield",j.shield,0,60);
        j.food=num(m,"j.food",j.food,0,100);
        j.rest=num(m,"j.rest",j.rest,0,100);
        j.academy=flag(m,"j.academy",j.academy);
        j.fort=flag(m,"j.fort",j.fort);
        j.family=flag(m,"j.family",j.family);
        j.armor=flag(m,"j.armor",j.armor);
        j.first=flag(m,"j.first",j.first);
        j.flight=flag(m,"j.flight",j.flight);
        j.crouch=flag(m,"j.crouch",j.crouch);
        j.rift=flag(m,"j.rift",j.rift);
        j.language=flag(m,"j.language",j.language);
        j.cargo=flag(m,"j.cargo",j.cargo);
        if(j.partner<6){j.family=false;j.partner=-1;}
        if(j.view==Journey.HALL||j.view==9)j.view=0;
        j.forge.slot=(int)num(m,"runeSlot",-1,-1,3);
        for(int i=0;i<Forge.LIMIT.length;i++)j.forge.v[i]=(int)num(m,"rune"+i,j.forge.v[i],0,Forge.LIMIT[i]-1);
        j.forge.build();
        for(int i=0;i<j.pits.length;i++)for(int k=0;k<4;k++)
            j.pits[i][k]=num(m,"pit"+i+"."+k,0,k>=2?0:-31,k==2?6:k==3?8:31);
        for(Valley.Site p:g.world.sites)if(p.type==Valley.PERSON){
            float a=num(m,"homeX"+p.id,p.homeX,-50,50),b=num(m,"homeZ"+p.id,p.homeZ,-50,50);
            if(!g.world.blocked(a,b,.4f)){p.x=p.homeX=a;p.z=p.homeZ=b;}
        }
        Chronicle.read(g,m);
        if(area!=0){
            float yaw=g.yaw,pitch=g.pitch,alt=j.altitude;
            boolean first=j.first,flight=j.flight,started=g.started;int mount=j.transport;
            g.x=j.returnX;g.z=j.returnZ;j.go(area);Chronicle.resume(g,m);
            j.flight=flight&&area!=Gates.AREA&&(!g.realm.here()||g.realm.city())&&area!=Journey.DUEL&&area!=Journey.HALL&&area!=Journey.RUINS;j.altitude=alt;j.first=first;j.transport=mount;
            float a=num(m,"x",g.x,-54,54),b=num(m,"z",g.z,-54,54);
            if(!j.solid(a,b,.32f)){g.x=a;g.z=b;}
            for(int i=0;i<g.foxes.length;i++){
                Game.Fox f=g.foxes[i];f.hp=num(m,"expHp"+i,f.hp,0,f.maxHp());
            }
            g.gates.resume(m);
            g.yaw=yaw;g.pitch=pitch;g.facing=Math3.PI-yaw;
            g.started=started;g.screen=Game.Screen.TITLE;g.dirty=false;
        }
        if(j.free()||j.first)g.pitch=num(m,"pitch",g.pitch,-1.35f,1.15f);
        g.y=g.floor(g.x,g.z)+(j.free()?j.altitude:0);
    }
}
