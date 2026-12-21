package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;

/** Fixed-step locomotion. Foot contacts belong to the simulation, never to the render pass. */
final class Motion {
    static final class Foot {
        float x,z,y,yaw,pitch,bank,plantX,plantZ,plantY,plantYaw,fromX,fromZ,fromYaw,fromY,fromPitch;
        boolean support;
        float swing;
        void plant(Game g,float a,float b,float heading,boolean print){
            x=plantX=a;z=plantZ=b;y=plantY=g.floor(x,z);pitch=bank=0;
            yaw=plantYaw=heading;support=true;swing=0;
            if(print&&g.detail){
                float[] p=g.art.steps[g.art.foot++%g.art.steps.length];
                p[0]=x+.046f*sin(yaw);p[1]=z+.046f*cos(yaw);p[2]=yaw;p[3]=7;p[4]=0;
            }
        }
        void lift(Game g){
            fromX=x-g.x;fromZ=z-g.z;fromY=y-g.y;fromYaw=yaw;fromPitch=pitch;support=false;
        }
    }
    final Foot[] feet={new Foot(),new Foot()};
    float vx,vz,speed,yaw,phase,weight,jog,sprint,along,across,lean,bank,turnRate,air,crouch,impact;
    float lastX,lastZ,guard,casting,strike;
    boolean ready,free;
    static float scale(Game g){return .104f*(g.j.age<18?.95f:1.04f);}
    static float angle(float a,float b){return (float)Math.atan2(sin(b-a),cos(b-a));}
    void reset(){ready=false;vx=vz=0;}
    void settle(Game g){
        yaw=g.facing;lastX=g.x;lastZ=g.z;
        for(int i=0;i<2;i++){
            float side=(i==0?1:-1)*scale(g);
            feet[i].plant(g,g.x+side*cos(yaw)-.019f*sin(yaw),g.z-side*sin(yaw)-.019f*cos(yaw),yaw,false);
        }
        phase=.075f;turnRate=bank=lean=impact=air=guard=casting=strike=0;
        along=across=weight=jog=sprint=speed=0;crouch=g.j.crouch?1:0;ready=true;free=false;
    }
    void move(Game g,float x,float z,float limit,float dt){
        if(!ready||len(g.x-lastX,g.z-lastZ)>.46f){reset();settle(g);}
        float priorX=g.x,priorZ=g.z;
        float wantX=x*limit,wantZ=z*limit;
        float dx=wantX-vx,dz=wantZ-vz;
        float accel=dx*vx+dz*vz<0?34:23;
        if(g.dy!=0&&!g.j.free())accel*=.48f;
        float k=g.battle.roll>0||g.j.free()?1:Math.min(1,dt*accel/Math.max(.0001f,len(dx,dz)));
        vx+=dx*k;vz+=dz*k;
        if(!g.blocked(g.x+vx*dt,g.z,.32f))g.x+=vx*dt;else vx=0;
        if(!g.blocked(g.x,g.z+vz*dt,.32f))g.z+=vz*dt;else vz=0;
        if(g.j.aerial()&&g.j.transport==0&&!g.aim.held)g.facing=PI-g.yaw;
        else if(!g.aim.held&&!g.blade.held&&g.cast<=0&&g.battle.roll<=0&&g.battle.slash<=0&&len(x,z)>.02f){
            float target=(float)Math.atan2(x,z);
            g.facing+=clamp(angle(g.facing,target),-dt*12,dt*12);
        }
        float next=len(g.x-priorX,g.z-priorZ)/dt;
        float rate=clamp(angle(yaw,g.facing)*17,-12,12);
        turnRate+=(rate-turnRate)*.24f;
        yaw+=rate*dt;
        float u=vx*sin(yaw)+vz*cos(yaw),v=vx*cos(yaw)-vz*sin(yaw);
        lean+=(clamp((next-speed)*.23f,-.11f,.091f)+u*.032f-lean)*.19f;
        bank+=(clamp(v*.037f+turnRate*next*.011f,-.161f,.161f)-bank)*.17f;
        speed=next;
        along+=(u/Math.max(.15f,next)-along)*.32f;
        across+=(v/Math.max(.15f,next)-across)*.32f;
        jog+=(ease((next-1.6f)/1.28f)-jog)*.18f;
        sprint+=(ease((next-3.5f)/2.3f)-sprint)*.19f;
        crouch+=((g.j.crouch?1:0)-crouch)*.21f;
        weight+=(sat(next/.73f)-weight)*.23f;
        g.pace+=(Math.min(1.35f,next<=3.3f?next/3.3f:1+(next-3.3f)*.13f)-g.pace)*.21f;
        if(next<.01f&&weight<.002f)weight=g.pace=0;
        guard+=((g.blade.held||g.battle.parry>0?1:0)-guard)*.33f;
        casting+=((g.aim.held||g.cast>.27f?1:0)-casting)*.28f;
    }
    void tick(Game g,float dt){
        lastX=g.x;lastZ=g.z;
        boolean flying=g.j.free()||g.y>g.floor(g.x,g.z)+.018f||g.battle.roll>0;
        air+=((flying?1:0)-air)*.33f;
        impact+=(sin(PI*sat(g.landed/.23f))-impact)*.39f;
        if(flying){free=true;return;}
        float rate=clamp(.65f+.318f*speed, .69f,1.52f)+.065f*sprint;
        float duty=clamp(.60f-.27f*jog-.135f*sprint,.18f,.61f);
        if(speed>1.3f)duty=Math.min(duty,.68f*rate/speed);
        float stepSize=Math.min(.348f,speed*duty/(2*rate));
        boolean turning=Math.abs(turnRate)>.45f;
        boolean active=speed>.055f||turning;
        if(free){phase=0;free=false;for(Foot f:feet)f.support=false;}
        float prev=phase;
        if(active)phase=(phase+rate*dt)%1;
        g.stride=phase*TAU;
        float inv=1/Math.max(.01f,speed);
        float heading=angle(yaw,g.facing);
        for(int i=0;i<2;i++){
            Foot f=feet[i];int s=i==0?1:-1;
            float p=(phase+i*.5f)%1,old=(prev+i*.5f)%1;
            float outward=s*scale(g)*(.97f-.29f*weight+.21f*crouch+.33f*Math.abs(across));
            float a=yaw+clamp(heading,-.24f,.24f);
            float nx=outward*cos(a)-.019f*sin(a),nz=-outward*sin(a)-.019f*cos(a);
            float dir=a+s*(.088f-.05f*weight);
            float goalX=nx+vx*inv*stepSize,goalZ=nz+vz*inv*stepSize;
            if(!active){
                float miss=len(f.x-g.x-nx,f.z-g.z-nz);
                if(f.support&&miss<.069f&&Math.abs(angle(f.yaw,dir))<.26f){
                    f.pitch*=.67f;f.y+=(f.plantY-f.y)*.37f;continue;
                }
                if(f.support&&!feet[1-i].support)continue;
                if(f.support){f.lift(g);f.swing=0;}
                f.swing=sat(f.swing+dt*6.4f);
                float settle=ease(f.swing);
                f.x=g.x+f.fromX*(1-settle)+nx*settle;f.z=g.z+f.fromZ*(1-settle)+nz*settle;
                f.y=g.y+f.fromY*(1-settle)+.048f*sin(PI*f.swing);
                f.pitch=f.fromPitch*(1-settle);f.yaw=turn(f.fromYaw,dir,settle);
                if(f.swing>=1)f.plant(g,g.x+nx,g.z+nz,dir,false);
                continue;
            }
            if(p<old||!f.support&&p<duty){
                f.plant(g,g.x+goalX,g.z+goalZ,dir,speed>.4f);
            }
            if(f.support&&p<duty&&len(g.x-f.plantX,g.z-f.plantZ)<.45f){
                float q=p/duty;
                float grade=(g.floor(f.x+.09f*sin(dir),f.z+.09f*cos(dir))-g.floor(f.x-.06f*sin(dir),f.z-.06f*cos(dir)))/.15f;
                f.pitch=-clamp(grade,-.27f,.27f);
                float toe=ease((q-.71f)/.29f)*(.41f+.16f*jog)*weight*Math.max(0,along);
                float heel=(1-ease(q/.16f))*.16f*weight*Math.max(0,along);
                f.pitch+=toe-heel;
                float ahead=.108f*sin(toe)+.107f*(1-cos(toe));
                f.x=f.plantX+ahead*sin(f.yaw);f.z=f.plantZ+ahead*cos(f.yaw);
                f.y=f.plantY+.121f*sin(toe)+.047f*sin(heel)-.108f*(1-cos(toe));
                continue;
            }
            if(f.support)f.lift(g);
            float u=sat((p-duty)/(1-duty)),arc=sin(PI*u);
            f.swing=u;
            float mix=ease(u);
            float trail=arc*arc*(.069f+.174f*jog+.077f*sprint)*Math.max(0,along)*weight*(1.64f-1.32f*u);
            f.x=g.x+(1-mix)*f.fromX+mix*goalX-trail*sin(a)+s*.031f*arc*cos(a);
            f.z=g.z+(1-mix)*f.fromZ+mix*goalZ-trail*cos(a)-s*.031f*arc*sin(a);
            float rise=arc*(.062f+.035f*weight+.153f*jog+.065f*sprint)*(1.26f-.59f*u);
            f.y=Math.max(g.floor(f.x,f.z),g.y+f.fromY*(1-mix))+rise;
            f.yaw=turn(f.fromYaw,dir,mix);
            f.pitch=f.fromPitch*(1-mix)+(.34f+.38f*jog)*arc*cos(u*PI)*weight-.12f*mix;
        }
    }
}
