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
    static void gates(){
        Game g=new Game();Layout h=new Layout();Controls c=new Controls();
        h.draw(g,1280);c.down(g,h,1,1050,484);
        expect(g.screen==GATES,"discover campaign");
        g.back();expect(g.screen==TITLE&&!g.started,"campaign back before new game");
        g.gates.launch(3,false);expect(!g.started,"locked boss");
        Mesh mesh=new Mesh(240000);
        for(int n=0;n<16;n++){
            Gates a=g.gates;
            a.launch(n,false);expect(a.here()&&n==a.id&&g.screen==PLAY,"enter stage "+n);
            expect(!g.realm.here()&&g.foxes.length>0&&g.musicTrack()<19,"separate terrain "+n);
            for(int i=0;i<153;i++){
                float z=40-i*.5f,x=Trail.road(n,z);
                expect(!g.blocked(x,z,.32f)&&Float.isFinite(g.floor(x,z)),"traversable path "+n+" at "+z);
            }
            mesh.clear();GateScene.bake(mesh,g);
            expect(mesh.count>75000&&mesh.count<248000&&mesh.count%3==0,"scene budget "+n);
            mesh.clear();Actors.build(mesh,g,false);expect(mesh.count<96000,"creature budget "+n);
            int gold=g.gold;
            g.x=a.cacheX();g.z=a.cacheZ();expect(!g.blocked(g.x,g.z,.32f),"cache access "+n);
            g.j.use();g.j.use();expect(a.found()&&g.gold==gold+30,"finite chest "+n);
            if(a.type()==Gates.HUNT){
                for(Fox f:g.foxes)g.battle.damage(f,9999,0);
            }else if(a.type()==Gates.BOSS){
                Fox f=g.foxes[0];g.x=f.x;g.z=f.z+2;g.y=g.floor(g.x,g.z);a.hazard(3);
                expect(a.warning>0&&a.struck(g.x,g.z),"hazard active "+n);
                expect(!a.struck(g.x+11,g.z+13),"dodgeable "+n);
                g.battle.damage(f,9999,0);
                expect(a.relic==n/4,"equip cleared boss");
            }else if(a.type()==Gates.ESCORT){
                for(int i=0;i<2040;i++){g.x=Trail.road(n,a.follower);g.z=a.follower;a.tick(STEP);}
            }else{
                if(a.type()==Gates.RACE){a.stage=1;a.tick(100);expect(a.stage==0&&g.z==40,"race retry");}
                if(a.type()==Gates.SEQUENCE){g.x=a.x(3);g.z=a.z(3);a.use();expect(a.stage==0,"wrong rune");}
                for(int i=0;i<3;i++){
                    g.x=a.x(a.point());g.z=a.z(a.point());g.y=g.floor(g.x,g.z);
                    if(a.type()==Gates.CAST){
                        a.cast(9);expect(a.stage==i,"wrong element");
                        g.castCd=0;g.mana=100;g.battle.assign(0,a.required()*7);g.battle.switchSlot(0);g.action(CAST);
                    }else if(a.type()==Gates.RACE||a.type()==Gates.HOLD)a.tick(5.1f);
                    else g.j.use();
                    expect(a.stage==i+1,"mission step "+n+"/"+i);
                    if(i==0){g=Progress.decode(Progress.encode(g));a=g.gates;g.show(PLAY);expect(a.stage==1&&a.found(),"stage saved");}
                }
            }
            expect(a.done&&a.found(),"stage won "+n);
            gold=g.gold;a.earn();expect(gold==g.gold,"no double reward");
            g=Progress.decode(Progress.encode(g));a=g.gates;
            expect(a.done&&a.id==n&&a.found(),"return to completed map");
            a.launch(n,true);expect(a.hard&&!a.done,"elite unlocked");
            g.j.go(0);expect(!a.here()&&g.foxes.length==DENS.length,"valley remains intact");
        }
        expect(g.gates.cleared==65535&&g.gates.caches==65535,"entire campaign");
        Map<String,Object> fields=Progress.encode(g);
        fields.keySet().removeIf(k->k.startsWith("gate."));
        Game legacy=Progress.decode(fields);expect(legacy.gates.cleared==0&&legacy.gates.relic==-1,"2.0 migration");
    }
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
            c.move(g,1,width/2f+70,367);expect(g.stickY>.9f&&g.yaw>0&&g.aim.held,"movecast with camera");
            c.down(g,ui,3,width/2f+140,367);float zoom=g.zoom;c.move(g,3,width/2f+210,367);
            expect(g.zoom<zoom,"pinch");c.release(g);
            expect(g.stickY==0&&!g.sprint,"cancel releases input");
            c.down(g,ui,0,width-244,67);expect(g.screen==MAP,"open map");
            ui.draw(g,width);c.down(g,ui,0,ui.mapX,ui.mapY+ui.mapK*8);
            expect(g.screen==PLAY&&g.waypoint&&Math.abs(g.wz-8)<.01f,"waypoint");
            g=new Game();
        }
    }
    static void spells(){
        Set<String> names=new HashSet<>();
        Mesh mesh=new Mesh();
        expect(Grimoire.ALL.length==96,"spell count");
        for(int i=0;i<Grimoire.ALL.length;i++){
            Grimoire.Spell s=Grimoire.ALL[i];
            expect(s!=null&&s.id==i&&s.school==(i<84?i/7:i-84)&&names.add(s.name),"stable, unique spell "+i);
            Game g=play();Battle b=g.battle;
            b.cursor=i;b.equip(3);g.mana=s.cost-1;g.action(CAST);
            expect(g.mana==s.cost-1&&b.practice[s.school]==0&&g.cast==0,"mana check "+s.name);
            g.mana=100;g.x=-21;g.z=15;g.y=ground(g.x,g.z);g.action(CAST);
            expect(g.mana==100-s.cost&&b.lastId==i&&b.practice[s.school]==1,"cast "+s.name);
            ticks(g,7);mesh.clear();Actors.build(mesh,g,false);
            expect(mesh.count>0&&mesh.count<96000&&Float.isFinite(g.y),"mesh "+s.name);
            Game h=Progress.decode(Progress.encode(g));
            expect(h.battle.current()==s&&h.battle.practice[s.school]==1,"reload "+s.name);
            ticks(g,81);expect(g.health>0&&g.mana>=0&&g.mana<=g.capacity(),"survives "+s.name);
        }
        for(int i=0;i<4;i++)for(int j=0;j<4;j++)if(i!=j){
            Game g=play();Battle b=g.battle;b.prepare(i,j);
            expect(b.slots[0]==i*7&&b.slots[1]==j*7,"pair assigned");
            g.action(CAST);ticks(g,46);b.switchSlot(1);g.action(CAST);
            expect(b.melds==1&&b.previousSchool==-1&&g.hint.contains(Grimoire.ALL[Battle.PAIRS[j][i]].name),"pair "+i+" "+j);
        }
        Game g=play();Battle b=g.battle;b.prepare(1,2);
        g.action(CAST);ticks(g,201);b.switchSlot(1);g.action(CAST);expect(b.melds==0,"expired pair");
        b.practice(2,110);expect(b.rank(2)==6&&b.cost(Grimoire.ALL[14])==3,"max rank discount");
        g=play();b=g.battle;Fox f=g.foxes[0];f.hp=500;
        b.impact(f,Grimoire.ALL[7],.5f);float before=f.hp;
        b.impact(f,Grimoire.ALL[32],1);expect(before-f.hp==2*g.damage()&&f.freeze>0,"wet lightning");
        b.impact(f,Grimoire.ALL[0],1);expect(f.burn>0,"burn");
        b.impact(f,Grimoire.ALL[7],1);expect(f.burn==0&&f.wet>0,"water extinguishes");
        b.poison=b.scorch=b.chill=4;b.slots[0]=45;g.action(CAST);
        expect(b.poison==0&&b.scorch==0&&b.chill==0&&b.immune>0,"purify");
        g=play();b=g.battle;b.slots[0]=16;g.action(CAST);
        expect(b.wall(0,10.65f)&&!b.wall(0,12),"earth wall collider");
        ticks(g,430);expect(!b.wall(0,10.65f),"wall expires");
        g=play();b=g.battle;b.slots[0]=79;g.z=10;g.action(CAST);ticks(g,60);
        g=Progress.decode(Progress.encode(g));g.show(PLAY);b=g.battle;
        b.slots[0]=80;g.z=15;g.action(CAST);
        expect(g.z==10&&b.marked&&g.ward>0,"saved return circle");
        g=play();g.health=10;g.battle.slots[0]=64;g.action(CAST);ticks(g,2);
        expect(g.health==18&&g.battle.pet==1,"healing spirit");
        g=play();g.battle.slots[0]=41;g.action(CAST);g.health=0;ticks(g,1);
        expect(g.health==80&&g.battle.revive==0,"one resurrection");
    }
    static void swordAndParty(){
        Game g=play();Battle b=g.battle;Fox f=g.foxes[0];
        g.x=-21;g.z=12;g.y=ground(g.x,g.z);
        g.action(MELEE);ticks(g,23);g.action(MELEE);ticks(g,23);g.action(MELEE);
        expect(f.hp<=0&&b.chain==2&&b.stamina<100,"sword combo");
        g=play();b=g.battle;f=g.foxes[0];b.style=1;g.action(MELEE);b.incoming(f);
        expect(f.hp==22&&g.health==100,"counterattack");
        g=play();b=g.battle;g.x=-21;g.z=15;g.y=ground(g.x,g.z);
        b.style=2;g.action(MELEE);expect(b.thrown>0&&g.foxes[0].freeze>0,"throw");
        g=play();g.action(ROLL);g.battle.incoming(g.foxes[0]);ticks(g,35);
        expect(g.health==100&&g.z<10&&g.battle.roll<=0,"dodge");
        int teachers=0;g=play();b=g.battle;
        for(Site p:g.world.sites)if(p.type==PERSON&&p.id>=6){
            teachers++;int school=p.id-6;
            for(int i=0;i<2;i++){
                g.talking=p;g.show(DIALOG);Guild.talk(g,false);
                expect(g.screen==BOOK&&b.page==school&&b.practice[school]==5,"one lesson "+school);
            }
            g.talking=p;g.show(DIALOG);Guild.talk(g,true);
            expect(b.ally==p.id,"recruit "+school);
        }
        expect(teachers==12&&b.lessonMask==4095,"every school");
        b.ally=11;b.style=2;g.health=45;ticks(g,1);expect(g.health==57,"party heal");
        Game h=Progress.decode(Progress.encode(g));
        expect(h.battle.ally==11&&h.battle.style==2&&h.battle.lessonMask==4095,"party save");
        Map<String,Object> m=Progress.encode(g);
        m.put("activeSpell",99);m.put("slot3",999);m.put("ally",2);m.put("style",-3);
        h=Progress.decode(m);
        expect(h.battle.current().id==95&&h.battle.ally==-1&&h.battle.style==0,"corrupt loadout");
    }
    static void bookTouch(){
        Controls c=new Controls();Layout ui=new Layout();
        for(int w:new int[]{1120,1280,1600}){
            Game g=play();float x=w*.5f-535;
            ui.draw(g,w);c.down(g,ui,0,w-337,67);expect(g.screen==BOOK,"book touch");
            ui.draw(g,w);c.down(g,ui,0,x+868,465);
            expect(g.waypoint&&g.screen==PLAY&&g.wz<0,"mark school mentor");
            ui.draw(g,w);c.down(g,ui,0,w-337,67);
            ui.draw(g,w);c.down(g,ui,0,x+143,602);ui.draw(g,w);c.down(g,ui,0,x+143,520);
            ui.draw(g,w);c.down(g,ui,0,x+480,506);
            expect(g.battle.cursor==83,"last spell reachable");
            ui.draw(g,w);c.down(g,ui,0,x+990,589);
            expect(g.screen==PLAY&&g.battle.slots[3]==83,"slot assigned");
            ui.draw(g,w);c.down(g,ui,0,w*.5f-117,654);expect(g.battle.active==0,"quick select");
            ui.draw(g,w);c.down(g,ui,0,w-337,67);ui.draw(g,w);c.down(g,ui,0,x+585,77);
            ui.draw(g,w);c.down(g,ui,0,x+199,494);
            expect(g.screen==PLAY&&g.battle.slots[0]==7&&g.battle.slots[1]==14,"mix preset");
            ui.draw(g,w);c.down(g,ui,0,w-337,67);ui.draw(g,w);c.down(g,ui,0,x+362,77);
            ui.draw(g,w);c.down(g,ui,0,x+871,497);
            expect(g.screen==PLAY&&g.battle.style==2,"choose blade");
            ui.draw(g,w);c.down(g,ui,0,w-122,565);ticks(g,80);c.up(g,0);
            expect(g.battle.practice[1]==1&&!g.aim.held,"charge and release");
        }
    }
    static void freeCast(){
        Controls c=new Controls();Layout ui=new Layout();Game g=play();
        ui.draw(g,1280);c.down(g,ui,3,1158,565);ticks(g,153);
        expect(g.aim.held&&g.mana==100&&g.battle.practice[0]==0&&g.bolts[0].life==0,"no automatic discharge");
        expect(g.aim.price()==24&&g.aim.charge()==1,"full charge preview");
        c.up(g,3);c.up(g,3);
        expect(!g.aim.held&&g.mana==76&&g.spent==24&&g.battle.practice[0]==1,"one release");
        expect(g.bolts[0].power==2.5f&&g.bolts[0].target==null,"charge multiplier");
        g.action(WARD);g.action(WARD);
        expect(g.spent==49&&g.capacity()==101,"pay once for ward");
        ticks(g,2400);expect(g.mana==101,"regenerate to expanded maximum");
        g.action(CAST);expect(g.spent==61&&g.capacity()==102,"remainder counts");
        g.reward(100);expect(g.mana==102,"level refill");
        Game h=Progress.decode(Progress.encode(g));
        expect(h.spent==61&&h.mana==102&&h.capacity()==102,"persist reserve above 100");
        Map<String,Object> save=Progress.encode(g);save.remove("spentMana");
        h=Progress.decode(save);expect(h.mana==100&&h.capacity()==100,"old reserve");
        save.put("spentMana",Integer.MAX_VALUE);
        expect(Progress.decode(save).capacity()==999,"bounded reserve");
        g=play();ui.draw(g,1280);c.down(g,ui,1,1158,565);ticks(g,30);c.release(g);
        expect(!g.aim.held&&g.spent==0,"OS cancellation");
        c.down(g,ui,1,1158,565);ticks(g,30);ui.draw(g,1280);c.down(g,ui,2,154,286);c.up(g,1);
        expect(!g.aim.held&&g.spent==0,"cancel button");
        ui.draw(g,1280);c.down(g,ui,1,1158,565);ticks(g,30);g.show(PAUSE);c.up(g,1);
        expect(!g.aim.held&&g.spent==0,"pause cancels");
        g=play();g.aim.start(0,0);ticks(g,125);g.mana=15;
        expect(g.aim.price()==15&&g.aim.charge()==.25f,"partial charge when low");
        g.aim.release();expect(g.mana==0&&g.spent==15,"exact partial debit");
        g=play();g.mana=4;g.aim.start(0,0);g.aim.release();expect(g.spent==0,"failed cast");
        g=play();g.x=-21;g.z=15;g.y=ground(g.x,g.z);g.aim.start(0,0);g.aim.release();
        expect(g.bolts[0].target==g.foxes[0]&&g.spent==12,"tap assist");
        g=play();g.x=-21;g.z=15;g.y=ground(g.x,g.z);ui.draw(g,1280);
        c.down(g,ui,3,1158,565);c.move(g,3,1190,512);c.up(g,3);
        expect(g.bolts[0].target==null&&g.bolts[0].vx>0&&g.bolts[0].vy>0,"drag overrides assist");
        for(int i=0;i<8;i++)for(int j=-1;j<2;j++){
            g=play();g.yaw=i*Math3.PI/4;g.aim.start(0,0);g.aim.steer(0,j*340+10);
            g.aim.release();Bolt b=g.bolts[0];
            float speed=Math3.len(Math3.len(b.vx,b.vz),b.vy);
            expect(Math.abs(speed-18)<.001f&&b.target==null,"3D speed");
            if(j==0)expect(b.vx*Math3.sin(g.yaw)-b.vz*Math3.cos(g.yaw)>17.9f,"azimuth");
            else expect(b.vy*j< -17.99f,"vertical extremes");
        }
        g=play();ui.draw(g,1280);c.down(g,ui,1,1158,565);c.down(g,ui,2,154,480);
        c.move(g,1,1268,565);ticks(g,49);
        expect(g.aim.manual&&g.yaw>Math3.PI&&g.x>0&&g.spent==0,"turn behind while running");
        c.up(g,1);expect(g.bolts[0].vz>0&&g.stickY>0,"release while moving");
        c.up(g,2);
        for(Grimoire.Spell s:Grimoire.ALL){
            g=play();g.battle.assign(0,s.id);g.spent=2500;g.mana=200;
            g.aim.start(0,0);g.aim.steer(15,-18);ticks(g,125);int cost=g.aim.price();
            g.aim.release();
            expect(cost==2*s.cost&&g.spent==2500+cost&&g.mana==200-cost&&g.battle.practice[s.school]==1,"charged "+s.name);
        }
    }
    static void archery(){
        Game g=play();
        for(int i=0;i<Aim.TARGETS.length;i++){
            float[] p=Aim.TARGETS[i];float dx=p[0]-g.x,dz=p[2]-g.z;
            g.yaw=(float)Math.atan2(dx,-dz);g.aim.start(0,0);ticks(g,20);
            g.aim.elevation=(float)Math.atan2(g.aim.height(i)-g.y-Aim.HEIGHT,Math3.len(dx,dz));
            g.aim.trace();expect(g.aim.target==i,"reticle target "+i+" "+g.aim.x+" "+g.aim.y+" "+g.aim.z);
            g.aim.release();ticks(g,65);expect((g.aim.broken&(1<<i))!=0,"projectile target "+i);
        }
        expect(g.gems==1&&g.xp==30,"practice prize");
        Game h=Progress.decode(Progress.encode(g));h.show(PLAY);
        expect(h.aim.broken==7&&h.aim.reset>0,"range progress");
        ticks(h,3700);expect(h.aim.broken==0&&h.gems==1,"range reset");
    }
    static void radiance() throws java.io.IOException {
        for(int w:new int[]{1120,1280,1600}){
            Game g=play();Controls c=new Controls();Layout ui=new Layout();ui.draw(g,w);
            float gap=Math.min(108,(w-720)/4f);
            c.down(g,ui,5,w/2f-gap*1.5f,632);
            for(int i=1;i<=3;i++){
                c.move(g,5,w/2f+(i-1.5f)*gap,654);
                expect(g.battle.active==i,"drag spell slot");
            }
            c.up(g,5);expect(g.screen==PLAY&&g.mana==100,"slide selects without casting");
            c.down(g,ui,2,154,488);c.down(g,ui,7,w/2f+gap*1.5f,632);
            ticks(g,36);c.up(g,7);
            expect(g.screen==BOOK&&g.stickY==0&&g.battle.cursor==g.battle.slots[3],"hold opens selected page");
            c.release(g);g.show(PLAY);ui.draw(g,w);
            g.health=55;c.down(g,ui,2,302,621);c.up(g,2);
            expect(g.potions==2,"potion beside panel");
            c.down(g,ui,3,w-271,609);c.up(g,3);expect(g.ward>0,"ward beside panel");
        }
        Game g=play();g.action(CAST);expect(g.fx.marks[0].life>0,"spell flare");
        g.fx.tick(2);expect(g.fx.marks[0].age>=g.fx.marks[0].life,"flare ended");
        for(int i=0;i<80;i++)g.fx.emit(i%12,1,1,1,1,1);
        g.j.go(1);for(Pulse.Mark mark:g.fx.marks)expect(mark.life==0,"clear transient on travel");
        g.music=false;Map<String,Object> state=Progress.encode(g);
        expect(!Progress.decode(state).music,"music preference");
        state.remove("c.music");expect(Progress.decode(state).music,"old music default");
        java.nio.file.Path dir=java.nio.file.Paths.get("src/main/assets/characters");
        if(!java.nio.file.Files.exists(dir))dir=java.nio.file.Paths.get("app").resolve(dir);
        Mesh m=new Mesh();
        m.cast=new Figures(java.nio.file.Files.readAllBytes(dir.resolve("faces.bin")),
                           java.nio.file.Files.readAllBytes(dir.resolve("wild.bin")));
        g=play();m.game=g;
        for(Site p:g.world.sites)if(p.type==PERSON){
            m.clear();Actors.villager(m,p,1,false);int lod=m.count;
            m.clear();Actors.villager(m,p,1,true);
            expect(lod>2000&&m.count>lod+4000&&m.count<23000,"face detail "+p.id);
        }
        for(int i=0;i<3;i++){
            Game.Fox f=g.foxes[0];f.speed=i*i;m.clear();Actors.fox(m,f,.618f);
            expect(m.count>=1728&&m.count<2200,"beast clip");
        }
        m.clear();CrownScene.guard(m,0,0,0,0,1,1,0x293f4f,0x8899ac,.35f);
        expect(m.count>3000&&m.count<15000,"guard mesh");
    }
    static void gait() throws java.io.IOException {
        java.nio.file.Path p=java.nio.file.Paths.get("src/main/assets/characters/rudeus.glb");
        if(!java.nio.file.Files.exists(p))p=java.nio.file.Paths.get("app").resolve(p);
        Hero hero=new Hero(java.nio.file.Files.readAllBytes(p));Game g=play();
        expect(Hero.region(8)==2&&Hero.region(9)==13&&Hero.region(13)==4&&Hero.region(14)==14,"independent ankles");
        expect(Hero.region(10)==15&&Hero.region(15)==16,"independent toe joints");
        for(float speed:new float[]{.44f,1,1.35f}){
            g=play();g.stickY=Math.min(1,speed);g.sprint=speed>1;
            int samples=0;float maxBend=0,slip=0,lastX=0,lastZ=0;
            boolean planted=false;
            for(int frame=0;frame<138;frame++){
                ticks(g,1);hero.animate(g,false);
                float[] a=hero.palette;
                for(float value:a)if(!Float.isFinite(value))throw new AssertionError("invalid pose");
                int thigh=16,shin=32;
                float dot=a[thigh+4]*a[shin+4]+a[thigh+5]*a[shin+5]+a[thigh+6]*a[shin+6];
                maxBend=Math.max(maxBend,(float)Math.acos(Math3.clamp(dot,-1,1)));
                Motion.Foot f=g.motion.feet[0];
                float[] leg=java.util.Arrays.copyOfRange(a,13*16,14*16);
                float[] foot=Math3.mul(hero.model,Math3.mul(leg,Math3.at(.796f,1.142f,-.191f)));
                boolean flat=frame>24&&f.support&&Math.abs(f.pitch)<.012f;
                if(flat&&planted){
                    float shift=Math3.len(foot[12]-lastX,foot[14]-lastZ);
                    slip=Math.max(slip,shift);samples++;
                }
                lastX=foot[12];lastZ=foot[14];planted=flat;
            }
            expect(maxBend>(speed<1?.73f:1.04f),"swing flexion");
            expect(samples>=3&&slip<.009f,"world foot lock "+speed+" "+samples+" "+slip);
            g.stickY=0;ticks(g,48);
            expect(g.motion.feet[0].support&&g.motion.feet[1].support&&g.pace==0,"feet settle");
        }
        g=play();g.stickY=1;ticks(g,1);expect(g.motion.speed<1,"accelerate from rest");
        ticks(g,17);g.stickY=-1;ticks(g,1);expect(g.motion.vz<0,"brake before reversal");
        g.j.go(Journey.DUEL);ticks(g,1);expect(g.motion.speed==0,"no velocity through portal");
    }
    static void tempest(){
        for(int w:new int[]{1120,1280,1600}){
            Game g=play();Controls c=new Controls();Layout ui=new Layout();ui.draw(g,w);
            c.down(g,ui,0,154,490);c.down(g,ui,2,w/2f-140,645);
            c.move(g,2,w/2f-140,481);c.move(g,2,w/2f-119,467);ticks(g,87);
            expect(g.aim.held&&g.pace>.3f&&g.aim.precise(),"cast from belt in motion");
            c.up(g,2);expect(g.battle.precision>0&&g.bolts[0].life>0&&g.blade.focus==9,"perfect release");
            c.release(g);
            for(int i=0;i<12;i++){
                g.battle.assign(0,84+i);g.battle.switchSlot(0);g.battle.open();ui.draw(g,w);
                expect(g.battle.page==i,"book follows new row");
                c.down(g,ui,3,w/2f-55,562);
                expect(g.battle.cursor==84+i,"master spell by touch");
                ui.draw(g,w);c.down(g,ui,3,w/2f+293,586);
                expect(g.screen==PLAY&&g.battle.slots[1]==84+i,"equip master spell");
            }
        }
        Game g=play();Fox f=g.foxes[0];f.hp=700;
        g.blade.pressure(f,64);g.blade.pressure(f,40);
        expect(f.broken>0&&f.wind==0,"break stance");g.blade.hit(f,50,false);
        expect(f.hp<600&&f.broken<=0,"finisher consumes opening");
        g=play();g.battle.assign(0,93);g.action(CAST);expect(g.battle.spirits>0,"summon wisps");
        g.j.go(Journey.DUEL);expect(g.battle.spirits==0,"clear wisps on travel");
        g=play();f=g.foxes[0];f.x=g.x;f.z=g.z-3;f.species=1;ticks(g,2);
        expect(f.wind>0&&f.pattern==1&&g.musicTrack()==20,"lunge warning");
        g.stickX=1;ticks(g,44);expect(g.health==100,"sidestep lunge");
        g=play();g.battle.assign(0,92);g.action(CAST);g.battle.incoming(g.foxes[0]);
        expect(g.blade.focus==23&&g.health==100,"mirror shield");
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
    static void atlas(){
        Layout ui=new Layout();Controls c=new Controls();
        for(int w:new int[]{1120,1280,1600}){
            Game g=play();
            ui.draw(g,w);c.down(g,ui,0,w/2,50);expect(g.screen==ATLAS,"atlas on HUD");
            for(int i=0;i<8;i++){
                ui.draw(g,w);c.down(g,ui,0,w/2-444+i*127,144);
                expect(g.j.tab==i,"select tab");
                ui.draw(g,w);
                for(int n=0;n<ui.count;n++){
                    float x=ui.zones[4*n],y=ui.zones[4*n+1];
                    expect(x>0&&x<w&&y>0&&y<720&&ui.find(x,y)==ui.ids[n],"unobscured button");
                }
            }
            Atlas.open(g,0);ui.draw(g,w);c.down(g,ui,0,w/2-331,277);
            expect(g.j.area==Journey.SKY&&g.screen==PLAY,"sky card");
            g.j.trade(5);g.j.go(Journey.SAND);g.gold=999;g.spend(100);
            expect(g.mana==999&&g.spent==0,"sandbox free cast");
            Atlas.open(g,4);ui.draw(g,w);g=c.down(g,ui,0,w/2+326,401);
            expect(!g.j.sandbox&&g.gold==30&&g.j.area==Journey.SKY,"restore snapshot");
        }
    }
    static void adventure(){
        Mesh mesh=new Mesh();Game g=play();Journey j=g.j;
        g.foxes[0].hp=11;g.x=1;g.z=10;
        for(int i=1;i<=8;i++){
            j.go(i);ticks(g,5);mesh.clear();Actors.build(mesh,g,false);
            expect(mesh.count>100&&mesh.count<250000&&mesh.data.position()==mesh.count*Mesh.BYTES,"expedition budget "+i+" "+mesh.count);
            expect(!g.blocked(g.x,g.z,.32f),"safe arrival "+i);
            if(g.foxes.length>0)g.foxes[0].hp=33;
            Game h=Progress.decode(Progress.encode(g));
            expect(h.j.area==i&&g.x==h.x&&g.z==h.z&&h.screen==TITLE,"restore expedition");
            expect(h.foxes.length==0||h.foxes[0].hp==33,"restore enemy hp");
            h.j.go(0);expect(h.x==1&&h.z==10&&h.foxes[0].hp==11,"valley retained");
        }
        j.go(Journey.SKY);float height=j.altitude;g.action(JUMP);ticks(g,45);
        expect(g.y>height+1,"fly up");g.action(ROLL);expect(j.altitude==height,"descend");
        g.battle.damage(g.foxes[0],1000,0x123456);expect(j.dragon==1,"hatch");
        j.go(Journey.DEEP);ticks(g,120);float air=j.shield;j.use();
        expect(air<50&&j.shield==60,"air");
        for(float[] t:Journey.TOMES){g.x=t[0];g.z=t[1];j.use();}
        expect(j.books==7,"all tomes");j.ocean(1);expect(j.ice>0,"ice");
        j.go(Journey.SONG);j.tune(2);expect(j.melody==0,"wrong note");
        for(int n:Journey.MELODY)j.tune(n);
        expect(j.contract==1&&j.transport==2,"whale contract");
        g.x=-10;g.z=-11;int gems=g.gems;ticks(g,60);expect(g.gems==gems+3,"yearly gift");
        j.go(Journey.LAND);g.gold=900;
        for(int n=0;n<3;n++)j.council(0);j.council(1);
        j.crater(-8,3,4);expect(!j.standing(0)&&j.floor(-8,3)<0,"destruction");
        j.council(5);expect(j.standing(0),"repair");
        for(int n=0;n<6;n++)j.disaster(n);
        expect(j.history==63&&j.rift&&j.live()==4&&j.season==3,"six events");
        j.go(Journey.SAND);expect(j.floor(-12,11)==0,"craters stay local");
        j.go(Journey.LAND);expect(j.floor(-12,11)<-1,"crater persists");
        g.battle.ally=6;for(int n=0;n<3;n++)j.life(3);
        for(int n=0;n<24;n++)j.life(1);j.life(4);j.life(5);
        expect(g.screen==SUCCESSION&&j.family,"heir confirmation");
        int spent=g.spent;j.inherit();
        expect(j.age==16&&j.generation==2&&j.academy&&j.town==3&&g.spent==spent/2,"inherit world");
        Game h=Progress.decode(Progress.encode(g));
        expect(h.j.generation==2&&h.j.history==63&&h.j.books==7&&h.j.contract==1&&h.j.town==3,"world history");
    }
    static void maze(){
        Game g=play();Journey j=g.j;j.go(Journey.RUINS);
        int[] steps={-1,1,-33,33};
        for(int level=1;level<=3;level++){
            Set<Integer> seen=new HashSet<>();Queue<Integer> queue=new ArrayDeque<>();
            queue.add(16+29*33);
            while(!queue.isEmpty()){
                int v=queue.remove();
                if(g.blocked(v%33-16,v/33-16,.32f)||!seen.add(v))continue;
                for(int d:steps)queue.add(v+d);
            }
            for(Game.Fox f:g.foxes){
                expect(seen.contains((int)f.x+16+((int)f.z+16)*33),"path to guard "+level);
                g.battle.damage(f,9999,0xabcdef);
            }
            j.use();
        }
        expect(j.area==Journey.LAND&&j.staff==1,"dungeon reward");
    }
    static void runes(){
        for(int school=0;school<5;school++)for(int shape=0;shape<6;shape++){
            Game g=play();Forge f=g.j.forge;
            f.v[0]=school;f.v[1]=shape;f.v[3]=4;f.v[5]=4;f.build();f.slot=0;
            g.action(CAST);expect(g.mana<100&&g.battle.current()==f.spell,"rune cast");
            int count=0;for(Game.Bolt b:g.bolts)if(b.life>0){
                count++;expect(b.speed==46&&b.spin==4&&b.coat==0&&b.guided==(shape==4),"projectile attributes");
            }
            expect(count==(shape==1?5:shape==3?2:shape==5?0:1),"shape");
            Game h=Progress.decode(Progress.encode(g));
            expect(h.j.forge.slot==0&&Arrays.equals(f.v,h.j.forge.v),"rune round trip");
            ticks(g,75);
        }
    }
    static void steel(){
        for(int width:new int[]{1120,1280,1600})for(int kind=0;kind<4;kind++){
            Game g=play();Controls c=new Controls();Layout ui=new Layout();ui.draw(g,width);
            float x=width-246;int y=488;
            c.down(g,ui,0,154,480);
            c.down(g,ui,2,x,y);ticks(g,35);
            expect(g.blade.held&&g.pace>0,"guard while moving");
            c.move(g,2,x+(kind==2?93:0),y+(kind==1?-86:kind==3?87:0));c.up(g,2);
            expect(!g.blade.held&&g.blade.move==kind&&g.blade.burst>0,"gesture");
            expect(g.spent==12&&g.blade.imbue>0,"auto infusion");
            ticks(g,50);c.down(g,ui,7,x,y);c.release(g);c.up(g,7);
            expect(g.blade.burst<=0&&g.spent==12&&!g.blade.held,"pointer cancel");
        }
        Game g=play();g.j.go(Journey.DUEL);Fox f=g.foxes[0];f.z=g.z-2;
        g.blade.press(0,0);ticks(g,9);g.battle.incoming(f);
        expect(g.health==100&&g.blade.riposte>0&&g.blade.focus==38,"parry timing");
        g.blade.release();expect(f.hp<f.maxHp()-30&&g.blade.riposte==0,"riposte");
        ticks(g,70);g.blade.press(0,0);ticks(g,25);g.battle.incoming(f);
        expect(g.battle.stamina<91&&g.health==100,"guard stamina");
        g.blade.cancel();g.blade.focus=100;g.blade.special(Blade.SPIN,1);
        expect(g.blade.shock>0&&g.blade.focus<100,"ultimate");
        for(int i=0;i<12;i++){
            g=play();g.j.go(Journey.DUEL);f=g.foxes[0];f.z=g.z-2;
            g.blade.infuse(i,8);g.battle.strike();
            expect(f.hp<f.maxHp()-18&&g.blade.lastDamage>0,"element "+i);
        }
        g=play();g.battle.assign(0,7);g.action(CAST);
        expect(g.blade.imbue>=9&&g.blade.school==1,"cast transfers water");
        f=g.foxes[0];g.blade.hit(f,3,false);g.blade.infuse(4,8);g.blade.hit(f,3,false);
        expect(f.freeze>2,"water and ice");
    }
    static void duels(){
        Controls c=new Controls();Layout ui=new Layout();Game g=new Game();
        ui.draw(g,1280);c.down(g,ui,1,1050,668);
        expect(g.duel.here()&&g.screen==PLAY,"tournament shortcut");
        Mesh mesh=new Mesh();
        for(int i=0;i<4;i++){
            expect(g.duel.level==i&&g.foxes.length==1,"next opponent");
            Fox f=g.foxes[0];ticks(g,85);
            expect(g.duel.wind>0,"warning before attack");mesh.clear();Actors.build(mesh,g,false);
            expect(mesh.count<96000&&mesh.count>4500,"court budget "+mesh.count);
            ticks(g,69);expect(g.health<100&&g.blocked(15,0,.32f),"opening attack and fence");
            g.battle.damage(f,f.maxHp()*.56f,0);ticks(g,2);
            expect(g.duel.enraged,"phase two");
            g.battle.damage(f,9999,0);
            expect(g.blade.rank==i+1&&g.duel.wins==i+1,"temper steel");
            Game h=Progress.decode(Progress.encode(g));
            expect(h.duel.here()&&h.duel.wins==i+1&&h.blade.rank==i+1&&h.foxes[0].hp==0,"persist trophy");
            g.j.use();
        }
        expect(g.duel.level==0&&g.blade.rank==4,"replay");
        g.j.use();expect(g.j.area==0&&g.foxes.length==DENS.length,"exit tournament");
        Map<String,Object> m=Progress.encode(g);
        for(String k:new String[]{"focus","blade","trophies","tournament"})m.remove(k);
        Game old=Progress.decode(m);
        expect(old.gold==g.gold&&old.blade.rank==0&&old.duel.wins==0,"v1.3 optional fields");
        m.put("tournament",99);m.put("blade",999);m.put("focus",Float.NaN);
        old=Progress.decode(m);expect(old.duel.level==3&&old.blade.rank==4&&old.blade.focus==0,"corrupt sword save");
    }
    public static void main(String[] args) throws java.io.IOException {
        checks=0;gates();tempest();radiance();map();fight();economy();progress();touch();spells();swordAndParty();bookTouch();freeCast();archery();gait();geometry();atlas();adventure();maze();runes();steel();duels();CampaignChecks.run();
        System.out.println("Passed "+checks+" checks.");
    }
}
