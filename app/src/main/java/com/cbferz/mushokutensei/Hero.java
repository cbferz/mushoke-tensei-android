package com.cbferz.mushokutensei;

import java.nio.*;
import static com.cbferz.mushokutensei.Math3.*;

/**
 * Mobile vertex stream for the GLB in assets/characters. The build pins the source digest.
 * Bind-space pivot positions come from the inverse bind matrices. Preserve all four weights,
 * folding fingers, hair and other rigid attachments into their animated parent.
 */
final class Hero {
    static final int VERTICES=22624, INDICES=84120, STRIDE=52;
    final ByteBuffer vertices=direct(VERTICES*STRIDE),indices=direct(INDICES*2);
    static final int BONES=22;
    final float[] palette=new float[BONES*16];
    final byte[] png;
    float[] model;
    static ByteBuffer direct(int n){return ByteBuffer.allocateDirect(n).order(ByteOrder.nativeOrder());}
    Hero(byte[] file){
        ByteBuffer b=ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        if(b.getInt(0)!=0x46546c67||b.getInt(8)!=1934616)throw new IllegalArgumentException("Unexpected GLB");
        int start=28+b.getInt(12);
        for(int i=0;i<VERTICES;i++){
            vertices.put(file,start+698464+i*12,12);
            vertices.put(file,start+969952+i*12,12);
            vertices.put(file,start+517472+i*8,8);
            for(int j=0;j<4;j++)vertices.put((byte)region(b.getShort(start+i*8+2*j)));
            vertices.put(file,start+1241440+i*16,16);
        }
        for(int i=0;i<INDICES;i++)indices.putShort((short)b.getInt(start+180992+i*4));
        vertices.flip();indices.flip();
        png=new byte[288216];System.arraycopy(file,start+1612128,png,0,png.length);
    }
    static int region(int joint){
        if(joint<7)return joint==1?8:0;
        if(joint==10||joint==15)return joint==10?15:16;
        if(joint<12)return joint==7?1:joint==8?2:13;
        if(joint<17)return joint==12?3:joint==13?4:14;
        if(joint<60){
            if(joint>=32&&joint<=36)return 18;
            if(joint>=55)return 19;
            return joint>=38&&joint<=40?0:joint<37?5:6;
        }
        if(joint==60||joint==61)return 17;
        if(joint==93||joint>=94&&joint<=109)return 20;
        if(joint==116||joint>=117&&joint<=132)return 21;
        if(joint<66||joint==90||joint==113)return 7;
        if(joint<90)return 8;
        if(joint<113)return joint==91||joint==111?9:10;
        return joint==114||joint==134?11:12;
    }
    void bone(int i,float[] m){System.arraycopy(m,0,palette,i*16,16);}
    float[] hand,otherHand;
    final float[] ankleX=new float[2],ankleY=new float[2],ankleZ=new float[2],angle=new float[2],pitch=new float[2];
    float[] chest;
    static float blend(float a,float b,float w){return a+(b-a)*w;}
    static float[] rotate(float x,float y,float z){return mul(ry(y),mul(rz(z),rx(x)));}
    static float[] bind(float x,float y,float z,float[] orientation,float px,float py,float pz){
        float[] a=orientation;
        a[12]=x-a[0]*px-a[4]*py-a[8]*pz;
        a[13]=y-a[1]*px-a[5]*py-a[9]*pz;
        a[14]=z-a[2]*px-a[6]*py-a[10]*pz;
        return a;
    }
    void animate(Game g,boolean title){
        Motion m=g.motion;Battle b=g.battle;
        boolean inView=!title&&m.ready&&len(m.lastX-g.x,m.lastZ-g.z)<.47f;
        boolean travel=!title&&g.j.free();
        float t=g.skyTime,scale=title?.104f:Motion.scale(g);
        float heading=title?-.55f:inView?m.yaw:g.facing;
        float air=inView&&!travel?m.air:0;
        float gait=inView&&!travel?m.weight*(1-air):0;
        float run=inView?m.jog:0,race=inView?m.sprint:0;
        float swim=travel&&g.j.area==Journey.DEEP?sat(g.pace):0;
        float glide=travel&&g.j.aerial()&&g.j.transport!=0?sat(g.pace):0;
        float roll=title?0:sat(b.roll/.48f),tuck=sin(PI*roll);
        float sit=inView?m.crouch:0,land=inView?m.impact:0;
        float progress=title?0:1-sat(b.slash/.39f),swing=sin(PI*progress);
        float guard=title?0:m.guard,hit=title?0:sat(g.hit*3);
        float cast=title?0:Math.max(m.casting,ease(g.cast*4));
        float aim=title||!g.aim.held?0:ease(g.aim.time*5);
        float reach=title?0:sat(g.reach*4),drink=title?0:sin(PI*sat(b.drink/.72f));
        float elev=g.aim.held?g.aim.elevation:b.castElevation;
        float dive=(swim*.96f+glide*.54f)*(1-cast);
        float cycle=m.phase*TAU,contact=cos(cycle)*gait,transfer=sin(cycle)*gait;
        float direction=m.along,breath=sin(t*1.83f)*.012f;
        float hipTurn=-.108f*direction*contact,hipRoll=.047f*transfer;
        float sway=transfer*(.033f-.018f*run)+.005f*sin(t*1.34f)*(1-gait);
        float down=.012f+.119f*sit+.109f*land+.22f*tuck;
        down+=gait*(.022f+.035f*run+.018f*cos(2*cycle-1.6f));
        float[] pelvis=rotate(0,hipTurn,hipRoll);
        float floorX=title?1.69f:g.x,floorY=title?0:g.y,floorZ=title?13:g.z;
        float baseX=floorX+sway*cos(heading),baseZ=floorZ-sway*sin(heading);
        for(int i=0;i<2;i++){
            int s=i==0?1:-1;Motion.Foot f=m.feet[i];
            float dx=f.x-baseX,dz=f.z-baseZ;
            boolean standing=inView&&!travel;
            ankleX[i]=standing?(dx*cos(heading)-dz*sin(heading))/scale:.91f*s;
            ankleZ[i]=standing?(dx*sin(heading)+dz*cos(heading))/scale:-.19f;
            ankleY[i]=standing?f.y-floorY:0;
            pitch[i]=standing?f.pitch:0;angle[i]=standing?Motion.angle(heading,f.yaw):.09f*s;
            // Keep the chain just inside full extension. Stance height follows the lower foot.
            float rx=ankleX[i]-.796f*s*pelvis[0],rz=ankleZ[i]-.796f*s*pelvis[2];
            float reachY=(float)Math.sqrt(Math.max(0,7.286f*7.286f-rx*rx-rz*rz));
            float required=(7.289f+.796f*s*pelvis[1]-reachY)*scale-ankleY[i];
            if(standing)down=Math.max(down,Math.min(.133f,required)*(1-air));
        }
        float[] turn=mul(ry(heading),pivot(0,.82f,0,rx(-TAU*ease(roll)+dive)));
        float[] units=id();units[0]=units[5]=units[10]=scale;
        model=mul(at(baseX,floorY-down,baseZ),mul(turn,units));
        bone(0,pivot(0,8.431f,0,pelvis));
        float swingDir=b.chain==1?-1:1;
        float sweep=swingDir*sin(TAU*progress)*swing;
        float lean=(inView?m.lean:0)+breath+.31f*reach-.17f*hit+.33f*sit+.39f*land+.79f*tuck+.17f*swing;
        float twist=.145f*contact*direction-.28f*cast-.26f*guard+.65f*sweep;
        float bank=(inView?-m.bank:0)-transfer*.036f;
        float[] waist=pivot(0,8.545f,0,rotate(lean*.53f,twist*.42f,bank*.52f));
        bone(17,waist);
        chest=mul(waist,pivot(0,10.202f,0,rotate(lean*.47f,twist*.58f,bank*.48f)));
        bone(7,chest);
        float gaze=title?.078f*sin(t*.71f):clamp(Motion.angle(heading,g.facing),-.57f,.57f);
        float nod=-lean*.63f-dive*.64f-elev*cast*.51f-.31f*drink+.037f*sin(t*1.6f)+.47f*tuck;
        bone(8,mul(chest,pivot(0,13.676f,-.066f,rotate(nod,gaze-.78f*twist,-.74f*bank))));
        boolean both=g.art.left==1||g.j.forge.slot==b.active&&g.j.forge.v[1]==3||(g.aim.held?b.current():Grimoire.ALL[b.lastId]).cost>=30;
        for(int i=0;i<2;i++){
            int s=i==0?1:-1;
            float hx=.796f*s*pelvis[0],hy=8.431f+.796f*s*pelvis[1],hz=.796f*s*pelvis[2];
            float ax=ankleX[i],ay=1.142f+(ankleY[i]+down)/scale,az=ankleZ[i];
            float side=(float)Math.atan2(ax-hx,hy-ay);
            float vertical=len(ax-hx,hy-ay),distance=len(vertical,az-hz);
            float flex=(float)Math.acos(clamp((distance*distance-26.605f)/26.605f,-1,1));
            float hip=-(float)Math.atan2(az-hz,vertical)-flex*.5f;
            float knee=flex-.0524f;
            float lift=sat(.5f+g.dy*.083f);
            float fly=Math.max(air,Math.max(swim,glide));
            hip=blend(hip,swim>0?.2f*s*sin(5*t):i==0?-.44f-.57f*lift:.12f-.24f*lift,fly);
            knee=blend(knee,swim>0?.32f+.23f*s*sin(5*t):.74f+.22f*lift,fly);
            hip=blend(hip,-1.94f,tuck);knee=blend(knee,2.13f,tuck);
            side=blend(side,s*.066f,fly);
            float[] thigh=bind(hx,hy,hz,mul(rz(side),rx(hip)),s*.796f,8.431f,0);
            float[] shin=mul(thigh,pivot(.796f*s,4.784f,0,rx(knee)));
            bone(1+2*i,thigh);bone(2+2*i,shin);
            float toe=blend(pitch[i],.41f+.39f*lift,fly);
            float[] foot=mul(shin,pivot(.796f*s,1.142f,-.191f,mul(rx(-hip-knee),mul(rz(-side),
                rotate(toe,clamp(angle[i],-.59f,.59f)*(1-fly),0)))));
            bone(13+i,foot);
            float bendToe=m.feet[i].support&&!title?-Math.max(0,toe)*.88f:0;
            bone(15+i,mul(foot,pivot(.796f*s,.191f,.607f,rx(bendToe))));
            float cloth=.064f*gait*sin(cycle*s-.46f)+.11f*run*gait;
            float[] front=rotate(Math.min(.15f,hip*.69f)+cloth*.21f,hipTurn,side*.47f);
            // Fold the lower panels onto the leading thigh, leaving the back hem loose.
            float fold=1-.19f*sat(-hip*1.63f)-.09f*run*gait;
            front[4]*=fold;front[5]*=fold;front[6]*=fold;
            bone(5+i,pivot(.796f*s,8.79f,0,front));
            bone(18+i,pivot(.796f*s,8.79f,0,rotate(Math.max(0,hip*.75f)+cloth+.14f*gait,hipTurn,side*.24f)));
            // Arms oppose the stepping leg. The forearm swings from its own hinge, then the wrist follows.
            float drive=s*(.87f*contact-.45f*transfer)*direction;
            float arm=.105f+(.29f+.31f*run+.055f*race)*drive+.44f*run*gait;
            float elbow=.23f+.82f*run*gait+.24f*race*gait-.14f*drive+.05f*gait;
            float spread=.14f+.037f*run+breath+s*.065f*m.across*gait;
            arm=blend(arm,-.46f+.32f*s,air);
            elbow=blend(elbow,.64f,air);spread+=.32f*air;
            arm+=swim*(.93f*sin(4*t+s*PI/2)-1.12f);
            spread+=glide*.67f+swim*.63f;
            float use=cast*(i==1||both?1:.21f);
            arm=blend(arm,-1.36f-elev*.87f+.29f*aim,use);
            elbow=blend(elbow,.19f+.47f*aim,use);
            spread+=use*(.14f+aim*.145f);
            arm=blend(arm,-.63f-.38f*g.blade.power(),guard);
            elbow=blend(elbow,1.13f,guard);
            if(i==1||g.art.weapon==1){
                arm=blend(arm,-1.17f-.53f*(b.chain==2?1:0),swing);
                spread+=sweep*.89f;elbow=blend(elbow,.49f,swing);
            }else spread+=swing*.31f;
            if(i==0){arm-=.54f*drink;elbow+=1.91f*drink;arm-=1.1f*sat(g.art.echo*3);}
            else arm-=reach*.77f;
            arm=blend(arm,-1.15f,tuck);elbow=blend(elbow,1.37f,tuck);
            float[] upper=mul(chest,pivot(s*1.459f,12.521f,-.163f,mul(rx(arm),rz(-s*(PI*.5f-spread)))));
            bone(9+i*2,upper);
            float[] lower=mul(upper,pivot(3.609f*s,12.521f,-.163f,ry(-s*elbow)));
            bone(10+i*2,lower);
            float[] wrist=mul(lower,pivot(5.76f*s,12.521f,-.163f,ry(s*(.19f*elbow-.02f))));
            bone(20+i,wrist);
            float[] grip=mul(model,mul(wrist,at(s*6.19f,12.521f,-.163f)));
            if(i==0)otherHand=grip;else hand=grip;
        }
    }
}
