package com.cbferz.mushokutensei;

import java.util.Map;
import java.util.HashMap;
import static com.cbferz.mushokutensei.Math3.*;

/** One atomic preferences edit. Keep v2 untouched so returning to the old branch remains possible. */
final class Progress {
    static Map<String,Object> encode(Game g){
        Map<String,Object> m=new HashMap<>();
        m.put("schema",3);m.put("active",g.started);m.put("x",g.x);m.put("z",g.z);m.put("yaw",g.yaw);
        m.put("pitch",g.pitch);m.put("zoom",g.zoom);m.put("health",g.health);m.put("mana",g.mana);
        m.put("experience",g.xp);m.put("herbs",g.herbs);m.put("crystals",g.gems);m.put("gold",g.gold);
        m.put("potions",g.potions);m.put("power",g.power);m.put("taken",g.taken);m.put("heard",g.heard);
        m.put("weather",g.weather);m.put("weatherLeft",g.weatherTimer);m.put("hour",g.day);m.put("time",g.time);
        m.put("sound",g.sound);m.put("detail",g.detail);m.put("fast",g.fast);
        m.put("waypoint",g.waypoint);m.put("wx",g.wx);m.put("wz",g.wz);
        for(int i=0;i<g.crates.length;i++){m.put("cx"+i,g.crates[i][0]);m.put("cz"+i,g.crates[i][1]);}
        for(int i=0;i<g.foxes.length;i++){m.put("hp"+i,g.foxes[i].hp);m.put("wait"+i,g.foxes[i].wait);}
        return m;
    }
    static float num(Map<String,?> m,String k,float initial,float min,float max){
        Object o=m.get(k);float v=o instanceof Number?((Number)o).floatValue():initial;
        return Float.isFinite(v)?clamp(v,min,max):initial;
    }
    static int amount(Map<String,?> m,String key,int fallback){return (int)num(m,key,fallback,0,999999);}
    static boolean flag(Map<String,?> m,String k,boolean fallback){return m.get(k) instanceof Boolean?(boolean)m.get(k):fallback;}
    static Game decode(Map<String,?> m){
        Game g=new Game();boolean old=!m.containsKey("schema");
        g.started=flag(m,"active",old&&m.containsKey("player_x"));
        g.health=num(m,"health",100,1,100);g.mana=num(m,"mana",100,0,100);
        g.gems=amount(m,"crystals",0);g.herbs=amount(m,"herbs",0);g.potions=amount(m,"potions",3);
        g.xp=amount(m,"experience",0);g.gold=amount(m,"gold",30);
        if(old){g.xp=Math.max(g.xp,((int)num(m,"level",1,1,99)-1)*100);return g;}
        float x=num(m,"x",0,-50,50),z=num(m,"z",13,-50,50);
        if(!g.world.blocked(x,z,.32f)){g.x=x;g.z=z;g.y=Valley.ground(x,z);}
        g.yaw=num(m,"yaw",0,-TAU,TAU);g.facing=PI-g.yaw;
        g.pitch=num(m,"pitch",.17f,-.15f,1.15f);g.zoom=num(m,"zoom",5.1f,2.25f,8.5f);
        g.power=amount(m,"power",0);g.heard=amount(m,"heard",0);
        if(m.get("taken") instanceof Long)g.taken=(long)m.get("taken");
        g.day=num(m,"hour",9.6f,0,24);g.time=num(m,"time",0,0,10000000);
        g.weather=(int)num(m,"weather",0,0,3);g.weatherTimer=num(m,"weatherLeft",90,0,95);
        g.sound=flag(m,"sound",true);g.detail=flag(m,"detail",true);g.fast=flag(m,"fast",false);
        g.waypoint=flag(m,"waypoint",false);g.wx=num(m,"wx",0,-50,50);g.wz=num(m,"wz",0,-50,50);
        for(int i=0;i<g.crates.length;i++){
            float[] c=g.crates[i];float a=num(m,"cx"+i,c[0],-50,50),b=num(m,"cz"+i,c[1],-50,50);
            if(!g.world.blocked(a,b,.52f)){c[0]=a;c[1]=b;}
        }
        for(int i=0;i<g.foxes.length;i++){
            g.foxes[i].hp=num(m,"hp"+i,70,0,70);g.foxes[i].wait=num(m,"wait"+i,0,0,90);
        }
        g.updateFocus();return g;
    }
}
