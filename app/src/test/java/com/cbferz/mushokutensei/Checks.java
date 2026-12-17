package com.cbferz.mushokutensei;

import java.util.*;
import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Game.Screen.*;
import static com.cbferz.mushokutensei.Valley.*;

public final class Checks {
    static int checks;
    static void expect(boolean v,String description){
        if(!v)throw new AssertionError(description);
        ++checks;
    }
    static void ticks(Game g,int n){for(int i=0;i<n;i++)g.advance(STEP);}
    static Game play(){Game g=new Game();g.show(PLAY);return g;}
    static void map(){
        Game g=play();
        expect(!g.world.blocked(g.x,g.z,.32f),"spawn");
        expect(g.world.blocked(6,1,.32f),"river");
        expect(g.world.blocked(0,-17,.32f),"fountain");
        expect(g.world.blocked(2.2f,1,.32f),"bridge railing");
        for(float[] h:HOUSES)expect(g.world.blocked(h[0],h[1],.32f),"house");
        for(float[] p:DENS)expect(!g.world.blocked(p[0],p[1],.31f),"fox "+Arrays.toString(p));
        g.stickY=1;ticks(g,386);
        expect(g.z< -7,"can walk from spawn into town");
        expect(g.y>=ground(g.x,g.z)-.001f,"walkable surface");
        g.stickY=0;g.action(JUMP);ticks(g,12);float dy=g.dy;
        expect(g.y>.72f,"jumps");g.action(JUMP);expect(g.dy==dy,"no double jump");
        ticks(g,72);expect(g.dy==0,"landed");
        // Flood-fill the playable surface and verify every interaction radius is reachable.
        boolean[][] seen=new boolean[201][201];ArrayDeque<Integer> q=new ArrayDeque<>();
        q.add(100*201+126);
        while(!q.isEmpty()){
            int k=q.remove(),a=k/201,b=k%201;
            if(a<=0||a>=200||b<=0||b>=200||seen[a][b])continue;
            if(g.world.blocked(a*.5f-50,b*.5f-50,.32f))continue;
            seen[a][b]=true;q.add(k-1);q.add(k+1);q.add(k+201);q.add(k-201);
        }
        Set<Integer> ids=new HashSet<>();
        for(Site p:g.world.sites){
            boolean reached=false;
            for(int i=0;i<=200;i++)for(int j=0;j<=200;j++)if(seen[i][j]&&Math3.len(i*.5f-50-p.x,j*.5f-50-p.z)<2.4f)reached=true;
            expect(reached,"reach "+p.name()+" at "+p.x+" "+p.z);
            if(p.bit>=0)expect(p.bit<64&&ids.add(p.bit),"unique save slot");
        }
    }
    static void fight(){
        Game g=play();g.action(WARD);g.action(WARD);expect(g.mana==75,"ward cooldown");
        g.action(CAST);g.action(CAST);expect(g.mana==63,"one projectile");
        g.show(PAUSE);ticks(g,120);expect(g.mana==63&&g.ward==4,"pause freezes simulation");
        g.show(PLAY);ticks(g,60);expect(g.mana>67&&g.mana<69,"mana recovery");
        g=play();g.x=-21;g.z=15;g.y=ground(g.x,g.z);
        g.action(WARD);
        for(int i=0;i<3;i++){g.action(CAST);ticks(g,39);}
        expect(g.foxes[0].hp<=0&&g.gold==39&&g.gems==1,"projectile kill reward");
        g=play();g.x=-21;g.z=11;g.y=ground(g.x,g.z);g.action(WARD);ticks(g,58);
        expect(g.health==100,"ward absorbs hit");g.ward=0;ticks(g,136);expect(g.health<100,"unshielded hit");
        g.health=0;ticks(g,1);expect(g.health==100&&g.x==0&&g.z==13,"respawn");
        g=play();g.x=-3.5f;g.z=-9.2f;g.y=ground(g.x,g.z);g.action(CAST);ticks(g,10);
        expect(g.crates[0][1]<-10.7f,"magic impulse");
    }
    static void economy(){
        Game g=play();g.x=1.9f;g.z=8;g.updateFocus();Site before=g.focus;
        g.action(TAKE);g.action(TAKE);expect(g.gems==1&&g.gone(before),"collect once");
        g.show(BAG);g.herbs=2;g.action(BREW);g.action(BREW);
        expect(g.herbs==0&&g.potions==4,"recipe cost");
        g.gems=3;int d=g.damage();g.action(UPGRADE);expect(g.gems==0&&g.damage()==d+7,"upgrade");
        g.health=71;g.action(DRINK);g.action(DRINK);expect(g.potions==3&&g.health==100,"clamped potion");
        g.show(PLAY);g.x=3.6f;g.z=-14;g.updateFocus();g.action(TAKE);
        expect(g.screen==DIALOG&&g.talking.id==1,"merchant interaction");
        g.action(BUY);g.action(BUY);g.action(BUY);
        expect(g.gold==6&&g.potions==5,"cannot overdraw");
        g.gems=1;g.action(SELL);g.action(SELL);expect(g.gold==14&&g.gems==0,"no infinite sale");
        g.back();g.x=-4;g.z=9;g.updateFocus();g.action(TAKE);g.health=10;g.action(REST);
        expect(g.day==7.5f&&g.health==100&&g.screen==PLAY,"rest at camp");
    }
    static void progress(){
        Game g=play();g.x=1.9f;g.z=8;g.updateFocus();g.action(TAKE);
        g.taken|=1L<<57;g.day=21;g.gold=491;g.weather=2;g.sound=false;g.xp=239;g.foxes[1].hp=0;g.foxes[1].wait=51;
        Map<String,Object> m=Progress.encode(g);Game h=Progress.decode(m);
        expect(h.started&&h.x==g.x&&h.taken==g.taken&&h.gems==1&&h.level()==3,"progress and high bits");
        expect(h.day==21&&h.weather==2&&h.gold==491&&!h.sound&&h.foxes[1].wait==51,"world and options");
        m.put("x",Float.NaN);m.put("z",-17f);m.put("gold",-10);
        h=Progress.decode(m);expect(h.z==13&&h.x==0&&h.gold==0,"repair blocked save");
        m.clear();m.put("player_x",998f);m.put("level",4);m.put("mana",34f);m.put("herbs",11);
        h=Progress.decode(m);expect(h.started&&h.level()==4&&h.mana==34&&h.herbs==11&&h.x==0,"v2 import");
        g.weatherTimer=.01f;g.day=23.9999f;ticks(g,10);expect(g.day<.1f&&g.weather==3,"midnight and weather");
    }
    static class Layout extends Hud {
        void rect(float a,float b,float c,float d,float e,int f){}
        void line(float a,float b,float c,float d,float e,int f){}
        void circle(float a,float b,float c,float d,int e){}
        void label(String s,float a,float b,float c,int d,int e,boolean f){}
        void fade(float a,int b,int c){}
        float measure(String s,float a){return s.length()*a*.54f;}
    }
    static void touch(){
        Controls c=new Controls();Layout ui=new Layout();Game g=new Game();
        for(int width:new int[]{1120,1280,1600}){
            ui.draw(g,width);expect(ui.find(Math.max(269,width*.228f),383)==Hud.START,"start");
            g.show(PLAY);ui.draw(g,width);
            c.down(g,ui,0,154,480);c.down(g,ui,1,width/2f,350);c.down(g,ui,2,width-122,565);
            c.move(g,1,width/2f+70,367);expect(g.stickY>.9f&&g.yaw>0&&g.cast>0,"movecast with camera");
            c.down(g,ui,3,width/2f+140,367);float zoom=g.zoom;c.move(g,3,width/2f+210,367);
            expect(g.zoom<zoom,"pinch");c.release(g);
            expect(g.stickY==0&&!g.sprint,"cancel releases input");
            c.down(g,ui,0,width-244,67);expect(g.screen==MAP,"open map");
            ui.draw(g,width);c.down(g,ui,0,ui.mapX,ui.mapY+ui.mapK*8);
            expect(g.screen==PLAY&&g.waypoint&&Math.abs(g.wz-8)<.01f,"waypoint");
            g=new Game();
        }
    }
    static void geometry(){
        final int[] vertices={0};
        new Scenery().bake(new Valley(),(mesh,x,z,layer)->{
            expect(mesh.count%3==0&&mesh.data.position()==mesh.count*Mesh.BYTES,"vertex stride");
            vertices[0]+=mesh.count;
        });
        expect(vertices[0]>100000&&vertices[0]<1500000,"static mesh budget");
        Game g=play();Mesh mesh=new Mesh();g.action(WARD);g.weather=2;
        for(int i=0;i<60;i++){ticks(g,5);mesh.clear();Actors.build(mesh,g,false);expect(mesh.count<96000,"dynamic mesh budget");}
    }
    public static void main(String[] args){
        checks=0;map();fight();economy();progress();touch();geometry();
        System.out.println("Passed "+checks+" checks.");
    }
}
