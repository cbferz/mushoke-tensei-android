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
    final float[] palette=new float[15*16];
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
        if(joint<12)return joint==7?1:joint==8?2:13;
        if(joint<17)return joint==12?3:joint==13?4:14;
        if(joint<60)return joint==38||joint==39?0:joint<37?5:6;
        if(joint<66||joint==90||joint==113)return 7;
        if(joint<90)return 8;
        if(joint<113)return joint==91||joint==111?9:10;
        return joint==114||joint==134?11:12;
    }
    void bone(int i,float[] m){System.arraycopy(m,0,palette,i*16,16);}
    float[] hand,otherHand;
    void animate(Game g,boolean title){
        Battle b=g.battle;
        float t=g.skyTime,pace=title?0:g.pace,walk=sin(g.stride)*pace;
        float air=title?0:sat((g.y-g.floor(g.x,g.z))*4);
        boolean aboard=!title&&g.j.aerial()&&g.j.transport==0;
        float swim=!title&&g.j.area==Journey.DEEP?sat(pace):0;
        float glide=!title&&g.j.aerial()&&!aboard?sat(pace):0;
        if(aboard){pace=walk=air=0;}
        float cast=title?0:sat(g.cast*4),reach=title?0:sat(g.reach*4),hit=title?0:sat(g.hit*3);
        float crouch=title?0:sin(PI*sat(g.landed/.23f));
        float roll=title?0:sat(b.roll/.48f),tuck=sin(roll*PI);
        float progress=title?0:1-sat(b.slash/.39f),swing=sin(progress*PI);
        float guard=title?0:g.blade.held?1:sat(b.parry*6);
        float drink=title?0:sin(PI*sat(b.drink/.72f));
        float charge=title||!g.aim.held?0:sat(g.aim.time*6);
        float elevation=g.aim.held?g.aim.elevation:b.castElevation;
        float aimWeight=Math.max(charge,cast);
        float sweep=(b.chain==1?-1:1)*sin(TAU*progress)*swing;
        float rest=g.screen==Game.Screen.DIALOG&&!title?1:0;
        boolean twoHands=g.art.left==1||g.j.forge.slot==b.active&&g.j.forge.v[1]==3||(g.aim.held?b.current():Grimoire.ALL[b.lastId]).cost>=30;
        float run=sat((pace-1)/.35f),moving=sat(pace)*(1-air)*(1-tuck);
        float step=cos(g.stride);
        float dip=moving*(.36f+(.54f+.43f*run)*step*step);
        if(!title&&g.j.crouch)crouch=1;
        float bounce=-dip*.104f-.125f*crouch-.219f*tuck;
        float[] base=at(title?1.69f:g.x,(title?0:g.y)+bounce,title?13:g.z);
        float[] scale=id();scale[0]=scale[5]=scale[10]=.104f*(title?1:g.j.age<18?.95f:1.04f);
        float[] flip=pivot(0,.827f,0,rx(-TAU*roll));
        float dive=(.91f*swim+.44f*glide)*(1-aimWeight);
        flip=mul(flip,pivot(0,.82f,0,rx(dive)));
        model=mul(base,mul(ry(title?-.55f:g.facing),mul(flip,scale)));
        bone(0,id());
        float lean=.082f*pace+.46f*reach-.17f*hit+.017f*sin(t*2)+.32f*crouch+.48f*tuck+.16f*swing;
        float twist=(g.blade.held?-.44f*g.blade.power():0)-.105f*walk-.24f*cast+.78f*sweep+.13f*rest*sin(t*2.7);
        float[] trunk=pivot(0,8.55f,0,mul(rx(lean),ry(twist)));
        bone(7,trunk);
        float nod=-dive*.68f-aimWeight*elevation*.42f+.09f*rest*sin(t*3)-.29f*drink+.19f*tuck+.094f*air*clamp(-g.dy,-1,1);
        bone(8,mul(trunk,pivot(0,13.68f,0,mul(ry(.075f*sin(t*.9)+.09f*walk),rx(nod)))));
        for(int side=0;side<2;side++){
            // Solve hip and knee against a planted ankle on the support half-cycle.
            // In bind space +Z is forward, and the shin inclines back by 0.052 radians.
            float s=side==0?1:-1,phase=s*step,transfer=Math.max(0,s*sin(g.stride));
            float stride=-phase*pace;
            float z=-.19f-(phase*(2.85f+.98f*run)+transfer*transfer*(.64f+1.13f*run))*moving;
            float rise=transfer*transfer*(1.12f+1.42f*run)*(1+.37f*phase)*moving;
            float down=7.29f-dip-rise;
            if(!title&&air<.1f&&tuck<.1f){
                float footX=g.x+.092f*s*cos(g.facing)+z*.104f*sin(g.facing);
                float footZ=g.z-.092f*s*sin(g.facing)+z*.104f*cos(g.facing);
                float slope=g.floor(footX,footZ)-g.y;
                down-=clamp(slope*9.6f,-.46f,1.43f)*(1-transfer);
            }
            float flex=(float)Math.acos(clamp((down*down+z*z-26.608f)/26.608f,-1,1));
            float knee=Math.max(0,flex-.052f)+air*.88f+1.23f*tuck+.94f*crouch;
            knee+=swim*(.25f+.21f*sin(6*t+s*PI/2));
            float hip=-(float)Math.atan2(z,down)-.5f*flex-air*(side==0?.45f:.01f)-.6f*tuck-.21f*swing*s;
            float[] thigh=pivot(.796f*s,8.43f,0,rx(hip));
            float[] shin=mul(thigh,pivot(.796f*s,4.78f,0,rx(knee)));
            float toe=moving*transfer*(.39f+.32f*run+.38f*phase)+air*.38f+.46f*tuck;
            bone(1+side*2,thigh);bone(2+side*2,shin);
            bone(13+side,mul(shin,pivot(.796f*s,1.14f,-.19f,rx(toe-hip-knee))));
            // Let the coat ride up over the moving knee and trail the leg.
            float[] cloth=rx(hip*.68f+.09f*moving*sin(g.stride*2+s)+.1f*run);
            cloth[5]*=1-.44f*moving;cloth[6]*=1-.44f*moving;
            bone(5+side,pivot(.796f*s,8.7f,0,cloth));
            float lift=side==1?cast*1.35f+reach:cast*(twoHands?1.39f:.17f)+drink*.95f;
            lift+=.91f*tuck+(.98f+(g.blade.held?.68f*g.blade.power():0))*guard;
            float direct=side==1||twoHands?1:.24f;
            lift=lift*(1-charge)+charge*direct*1.41f+direct*aimWeight*elevation*.86f;
            float spread=(.82f*swim+.29f*glide)*(1-aimWeight)+.51f*air+.04f*sin(t*2)+.36f*charge;
            lift+=swim*(.85f+.79f*sin(4*t+s*1.52f))*(1-aimWeight);
            if(side==1){
                lift+=swing*(b.chain==2?1.93f:1.35f);
                spread+=sweep*.93f;
            }else {spread+=swing*.52f;if(g.art.weapon==1)lift+=swing*1.3f;if(g.art.echo>0)lift+=1.34f*sat(g.art.echo*3);}
            float[] shoulder=pivot(1.46f*s,12.52f,-.163f,mul(rx(-stride*.52f*(1-aimWeight)-lift+.13f),rz(-s*(1.36f-spread))));
            float[] arm=mul(trunk,shoulder);
            bone(9+side*2,arm);
            float bend=.28f+.47f*pace+.17f*lift+.37f*tuck+.62f*guard+(side==0?1.56f*drink:0);
            float[] fore=mul(arm,pivot(3.61f*s,12.52f,-.163f,ry(-s*bend)));
            bone(10+side*2,fore);
            if(side==0)otherHand=mul(model,mul(fore,at(6.19f,12.52f,-.16f)));
            if(side==1)hand=mul(model,mul(fore,at(-6.19f,12.52f,-.16f)));
        }
    }
}
