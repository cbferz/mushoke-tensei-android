package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Checks.*;
import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Reign.*;

import java.util.Map;
import java.util.Arrays;

final class CampaignChecks {
    static Game restore(Game g){
        Game h=Progress.decode(Progress.encode(g));h.show(Screen.PLAY);return h;
    }
    static void generation(){
        Vault v=new Vault();
        for(int seed=1;seed<=200;seed++){
            v.build(seed);
            int hash=Arrays.hashCode(v.open);boolean ok=v.dist[v.goal]>=5;
            // Compare actual swept collision with every edge in both directions.
            for(int i=0;i<25;i++){
                ok&=v.dist[i]>=0;
                for(int d=0;d<4;d++){
                    int j=Vault.next(i,d);
                    if(j<0)continue;
                    boolean open=(v.open[i]&(1<<d))!=0;
                    ok&=open==((v.open[j]&(1<<(d^2)))!=0);
                    ok&=open!=v.solid((Vault.x(i)+Vault.x(j))/2,(Vault.z(i)+Vault.z(j))/2,.34f);
                }
            }
            expect(ok,"connected vault "+seed);v.build(seed);expect(hash==Arrays.hashCode(v.open),"stable floor");
        }
        Game g=play();Mesh m=new Mesh();g.j.army=13;
        for(int i=CITY;i<=SEA;i++){
            g.j.go(i);ticks(g,7);m.clear();Actors.build(m,g,false);
            expect(m.count>256&&m.count<220000&&m.count*Mesh.BYTES==m.data.position(),"mesh "+i+"  "+m.count);
            expect(!g.blocked(g.x,g.z,.32f),"free spawn "+i);
            for(Fox f:g.foxes)expect(!g.blocked(f.x,f.z,.32f),"free enemy "+i);
            Game h=restore(g);
            expect(i==h.j.area&&h.x==g.x&&h.z==g.z,"roundtrip "+i);
            if(i==GAOL)g.realm.escape=true;
        }
        for(int i=0;i<10;i++){
            g.realm.monster=i;g.realm.descend();
            int goal=g.realm.vault.goal;
            g.x=Vault.x(goal);g.z=Vault.z(goal);g.realm.bossCd=0;
            g.realm.boss(STEP);expect(g.realm.bossCd>0,"boss special "+i);
            g=restore(g);expect(g.realm.vault.goal==goal&&g.realm.monster==i,"persist boss");
            g.battle.damage(g.foxes[0],9999,0);
            g.realm.use();expect(g.realm.city()&&g.art.owned(),"loot "+i);
        }
        expect(g.realm.records==1023,"all seals");
    }
    static void lessons(){
        Game g=play();Reign r=g.realm;r.startExam();
        g.aim.start(0,0);ticks(g,90);g.aim.release();ticks(g,52);
        expect(r.passed&&r.academy==1,"projectile exam");
        r.use();g.z=1.5f;
        for(int i=0;i<8&&!r.passed;i++){g.action(MELEE);ticks(g,29);}
        expect(r.passed&&r.academy==2,"blade exam");
        r.use();g.action(CAST);ticks(g,45);g.battle.switchSlot(1);g.action(CAST);
        expect(r.passed&&r.academy==3,"fusion exam");
        r.use();r.examTime=.02f;ticks(g,3);expect(!r.passed&&g.j.live()==0,"exam times out");
        r.use();g.power=12;g.battle.assign(0,0);g.battle.switchSlot(0);
        for(int i=0;i<5&&!r.passed;i++){g.action(CAST);ticks(g,48);}
        expect(r.academy==4&&r.passed&&restore(g).realm.academy==4,"graduation");
        g=play();g.j.go(CITY);g.aim.start(100,100);
        for(int i=1;i<=30;i++)g.aim.steer(50+50*cos(i*TAU/30),100+50*sin(i*TAU/30));
        expect(g.art.circle,"closed loop");g.aim.release();
        expect(g.art.sigil>0&&g.bolts[0].power>Grimoire.ALL[0].strength,"circle strength");
        g.realm.terrain(4,4,12,1);expect(g.floor(4,12)==0,"frozen canal");
        g.realm.terrain(0,4,12,1);expect(g.floor(4,12)<0,"melt canal");
        g.realm.terrain(0,5,3,0);ticks(g,80);expect(g.realm.fire[1]>0,"grove catches");
        g.weather=2;ticks(g,1);expect(g.realm.fire[1]==0,"rain");
        for(int i=0;i<8;i++){
            g=play();g.j.go(COLLEGE);g.z=2;g.art.chosen=i;g.art.smith(3);
            float hp=g.foxes[0].hp;g.action(MELEE);
            expect(g.foxes[0].hp<hp,"weapon "+i);
        }
        g=play();g.j.go(COLLEGE);g.art.left=2;g.mana=15;g.art.offhand();
        expect(g.mana==37,"steal");g.art.cooldown=0;g.art.left=4;g.art.offhand();
        float z=g.z;g.z=1;ticks(g,70);g.art.offhand();expect(g.z==z&&!g.art.portal,"portal");
        g.art.souls=3;g.art.left=3;g.art.cooldown=0;g.art.offhand();expect(g.art.undead==3&&g.art.souls==0,"undead");
    }
    static void kingdom(){
        Game g=play();g.j.go(CITY);Reign r=g.realm;
        r.market(2);int treasury=g.gold;g.j.go(CITY+1);r.market(2);
        expect(g.gold>treasury&&r.cargo<0,"trade route");
        r.friend=2;r.talk(0);g.battle.damage(g.foxes[0],1234,0);g.battle.damage(g.foxes[1],1234,0);r.talk(0);r.talk(2);
        expect(r.companion==2&&r.trust[2]==2&&r.memory[2]==1,"remember task");
        r.talk(1);r.talk(1);r.talk(3);expect(r.romance<0,"age check");
        g.j.age=18;r.talk(3);expect(r.romance==2,"adult courtship");
        r.talk(4);r.talk(4);r.talk(4);ticks(g,1);expect(g.j.area==GAOL&&g.blocked(0,0,.32f),"arrest");
        g.x=-4;r.use();expect(!g.blocked(0,0,.32f),"open lock");g.z=-1;r.use();
        expect(r.city(),"escape");
        g.gold=100;g.gems=5;g.art.chosen=7;g.art.alloy=2;g.art.etched=3;g.art.smith(3);
        expect(g.art.weapon==7&&g.art.metal==2&&g.art.seal==3&&g.art.owned(),"forge");
        r.camp(2);r.camp(3);r.camp(4);
        g=restore(g);r=g.realm;
        expect(g.j.area==Journey.HALL&&r.lot==2&&r.furniture==1&&g.art.owned()&&r.romance==2&&r.companion==2,"home and relationships");
        g.j.use();expect(r.city(),"leave interior");
        r.select=1;r.favor[1]=0;r.council(3);g.j.army=15;r.siege();expect(r.companion<0&&g.j.area==SIEGE,"betrayal");
        expect(g.blocked(0,-2,.32f),"sealed gate");
        g.z=-.9f;g.foxes[1].x=0;g.foxes[1].z=.5f;g.art.hit(g.foxes[1],200,true);
        expect(g.art.cinema==0,"camera stays outside gate");
        float hp=g.foxes[0].hp;g.battle.damage(g.foxes[0],1000,0);expect(g.foxes[0].hp==hp,"no backdoor");
        g.z=.8f;r.use();g=restore(g);r=g.realm;expect(r.gate==r.wall()-35,"gate save");
        for(int i=0;i<4;i++)r.use();expect(r.gate==0&&!g.blocked(0,-2,.32f),"ram");
        g=restore(g);r=g.realm;g.battle.damage(g.foxes[0],2000,0);
        expect(r.owner[1]==4&&r.wonSiege,"capture");r.use();
        treasury=g.gold;g.j.season();expect(g.gold>treasury&&g.j.area==CITY+1,"tax");
        Map<String,Object> fields=Progress.encode(g);
        fields.keySet().removeIf(k->k.startsWith("c."));fields.put("area",4);
        Game old=Progress.decode(fields);expect(old.gold==g.gold&&old.art.weapon==0&&old.realm.lands()==0,"legacy 1.4 defaults");
        fields.put("area",999);fields.put("c.monster",9999);fields.put("c.seal",Float.NaN);
        old=Progress.decode(fields);expect(old.j.area==SEA&&old.realm.monster==9&&old.art.seal==0,"bad fields");
    }
    static void touchCampaign(){
        Layout h=new Layout();Controls c=new Controls();
        for(int width:new int[]{1080,1120,1280,1600}){
            Game g=new Game();h.draw(g,width);c.down(g,h,1,width-230,584);
            expect(g.started&&g.screen==Screen.CROWNS&&g.realm.city(),"title campaign");
            for(int i=0;i<10;i++){
                h.draw(g,width);c.down(g,h,0,width/2-408,154+i*54);
                expect(g.realm.page==i,"sidebar "+i);
                h.draw(g,width);
                for(int n=0;n<h.count;n++){
                    float x=h.zones[4*n],y=h.zones[4*n+1];
                    expect(x>0&&x<width&&y>0&&y<720&&h.find(x,y)==h.ids[n],"button "+h.ids[n]);
                }
            }
            g.realm.menu(6);h.draw(g,width);c.down(g,h,1,width/2-153,266);
            expect(g.art.chosen==1,"select paired swords");h.draw(g,width);c.down(g,h,1,width/2-153,395);
            expect(g.screen==Screen.PLAY&&g.art.weapon==1,"equip paired swords");
        }
    }
    static void campaignEnd(){
        Game g=play();g.ultra=true;g.j.army=27;
        for(int i=0;i<4;i++){
            g.realm.select=i;g.realm.siege();
            expect(g.j.area==SIEGE,"siege "+i);ticks(g,212);
            float front=g.realm.soldiers[0];g=restore(g);
            expect(g.realm.soldiers[0]==front&&g.ultra,"troop formation saved");
            g.realm.ram(300);g=restore(g);
            expect(!g.blocked(0,-2,.34f)&&g.realm.gate==0,"open gate restored");
            g.battle.damage(g.foxes[0],999,0);
            g.realm.use();expect(g.realm.lands()==i+1,"captured land "+i);
        }
        expect(restore(g).realm.king(),"four crowns");
        g.realm.menu(8);Crowns.action(g,Crowns.ACT+8);
        expect(g.realm.ruin[3]==0,"no single tap disaster");
        g.mana=g.health=100;Crowns.action(g,Crowns.ACT+8);
        expect(g.health==75&&g.mana==32&&g.realm.ruin[3]!=0,"meteor consequences");
        g=play();g.j.go(CITY);g.x=21.9f;g.z=0;g.stickX=1;ticks(g,5);
        expect(g.j.area==CITY+1&&!g.blocked(g.x,g.z,.32f),"crossing");
        g=play();g.realm.startExam();g.realm.exam=2;
        g.action(CAST);ticks(g,48);g.battle.assign(1,14);g.battle.switchSlot(1);g.action(CAST);
        expect(!g.realm.passed,"reject wrong elements");
    }
    static void run(){generation();lessons();kingdom();touchCampaign();campaignEnd();}
}
