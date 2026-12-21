package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Grimoire.*;

/** A pointer owns the cast from press to release. Manual aim never acquires a homing target. */
final class Aim {
    static final float FULL=2, HEIGHT=1.1f, RANGE=21;
    final Game g;
    boolean held,manual;
    float time,elevation,fromX,fromY,lastX,lastY,edgeX,edgeY,focus;
    float x,y,z,distance,reticleX,reticleY;
    Game.Fox hit;
    // Training crystals above the bridge. Only a direct projectile can break one.
    static final float[][] TARGETS={{-5.9f,3.35f,4.4f},{0,4.65f,-1},{4.4f,2.95f,2.5f}};
    int broken,target=-1;
    float reset;
    float height(int index){return TARGETS[index][1]+.17f*sin(g.time*1.6f+index*2);}
    int targetAt(float a,float b,float c){
        if(g.j.area!=0)return -1;
        if(b<2.1f||b>5.6f||Math.abs(a)>7||c>5.2f||c< -1.8f)return -1;
        for(int i=0;i<TARGETS.length;i++){
            float[] p=TARGETS[i];
            if((broken&(1<<i))==0&&len(len(p[0]-a,p[2]-c),height(i)-b)<.69f)return i;
        }
        return -1;
    }
    void shatter(int index){
        if((broken&(1<<index))!=0)return;
        broken|=1<<index;
        float[] p=TARGETS[index];
        g.burst(p[0],height(index),p[2],0x71ffff);g.sfx=4;g.dirty=true;
        if(broken==7){
            reset=60;g.gems++;g.reward(30);g.note("Меткий стрелок   ·   +30 опыта   +1 кристалл");
        }else g.note("Воздушные мишени   ·   "+Integer.bitCount(broken)+" / 3");
    }
    boolean projectile(){
        Form f=g.battle.current().form;
        return f==Form.SHOT||f==Form.SPRAY||f==Form.BURST;
    }
    Aim(Game game){g=game;}
    void start(float u,float v){
        if(held||g.blade.held||g.screen!=Game.Screen.PLAY||g.battle.roll>0)return;
        target=-1;held=true;time=0;manual=false;hit=null;
        fromX=lastX=u;fromY=lastY=v;edgeX=edgeY=0;
        elevation=clamp(.17f-g.pitch,-1.45f,1.45f)-.036f;
        reticleX=reticleY=0;g.art.down();
    }
    void cancel(){g.art.circle=false;held=manual=false;time=edgeX=edgeY=0;hit=null;}
    void release(){
        if(held&&g.art.circle){g.yaw=g.art.startYaw;elevation=g.art.startElevation;manual=false;time=0;}
        if(held&&g.screen==Game.Screen.PLAY)g.battle.cast(1+1.5f*charge());
        cancel();
    }
    static float edge(float x){return Math.copySign(sat((Math.abs(x)-55)/47),x);}
    void steer(float u,float v){
        if(!held||!manual&&len(u-fromX,v-fromY)<8)return;
        g.art.trace(u,v);manual=true;
        g.yaw=(g.yaw+(u-lastX)*.006f)%TAU;
        elevation=clamp(elevation+(lastY-v)*.005f,-PI/2,PI/2);
        // Keep turning at the edge even on a narrow phone. Return to the centre to stop.
        edgeX=edge(u-fromX);edgeY=edge(fromY-v);lastX=u;lastY=v;
        g.facing=PI-g.yaw;
    }
    float charge(){
        int base=g.battle.cost(g.battle.current());
        return Math.min(sat((time-.12f)/(FULL-.12f)),sat(((int)g.mana-base)/(float)base));
    }
    boolean precise(){return time>=1.35f&&time<=1.59f&&charge()>.64f;}
    int price(){int base=g.battle.cost(g.battle.current());return base+Math.round(base*charge());}
    boolean aimed(){
        switch(g.battle.current().form){
            case SHOT:case SPRAY:case BURST:case CHAIN:case WEATHER:case SWEEP:case BLINK:return true;
            case FIELD:return g.battle.current().id!=27;
            case WALL:int id=g.battle.current().id;return id!=20&&id!=33&&id!=61;
            default:return false;
        }
    }
    void tick(float dt){
        if(broken==7&&(reset-=dt)<=0){broken=0;reset=0;}
        if(held){
            time=Math.min(FULL,time+dt);
            if(manual){
                g.yaw=(g.yaw+edgeX*dt*3.65f)%TAU;
                elevation=clamp(elevation+edgeY*dt*2.15f,-PI/2,PI/2);
            }
            if(manual||time>.16f)g.facing=PI-g.yaw;
        }
        focus=clamp(focus+(held&&aimed()&&(manual||time>.16f)?1:-1)*dt*6,0,1);
    }
    void trace(){
        float dx=sin(g.yaw)*cos(elevation),dy=sin(elevation),dz=-cos(g.yaw)*cos(elevation);
        Spell s=g.battle.current();
        float max=s.form==Form.SWEEP?s.radius:s.form==Form.BLINK?6:RANGE;
        hit=null;target=-1;boolean canBreak=projectile();
        for(int i=1;i<=Math.ceil(max*5);i++){
            distance=Math.min(max,i*.2f);
            x=g.x+dx*distance;y=g.y+HEIGHT+dy*distance;z=g.z+dz*distance;
            if(y<=g.floor(x,z)||g.obscured(x,y,z))break;
            if(canBreak&&(target=targetAt(x,y,z))>=0)return;
            for(Game.Fox f:g.foxes)if(contact(f,x,y,z)){hit=f;return;}
        }
    }
    boolean contact(Game.Fox f,float x,float y,float z){
        return f.hp>0&&len(f.x-x,f.z-z)<(g.j.boss(f)?1.5f:.64f)&&Math.abs(g.centre(f)-y)<(g.j.boss(f)?1.34f:.79f);
    }
    void project(float[] vp){
        float w=vp[3]*x+vp[7]*y+vp[11]*z+vp[15];
        if(w<=.01f){reticleX=reticleY=0;g.art.down();return;}
        reticleX=clamp((vp[0]*x+vp[4]*y+vp[8]*z+vp[12])/w,-.89f,.89f);
        reticleY=clamp(-(vp[1]*x+vp[5]*y+vp[9]*z+vp[13])/w,-.83f,.83f);
    }
}
