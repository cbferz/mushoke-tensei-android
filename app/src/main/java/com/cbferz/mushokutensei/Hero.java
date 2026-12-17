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
    final float[] palette=new float[14*16];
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
        if(joint<7)return 0;
        if(joint<12)return joint==7?1:2;
        if(joint<17)return joint==12?3:4;
        if(joint<60)return joint==38||joint==39?0:joint<37?5:6;
        if(joint<66||joint==90||joint==113)return 7;
        if(joint<90)return 8;
        if(joint<113)return joint==91||joint==111?9:10;
        return joint==114||joint==134?11:12;
    }
    void bone(int i,float[] m){System.arraycopy(m,0,palette,i*16,16);}
    void animate(Game g,boolean title){
        float pace=title?0:g.pace,t=g.skyTime,walk=sin(g.stride)*pace,air=title?0:sat((g.y-Valley.ground(g.x,g.z))*4);
        float cast=title?0:sat(g.cast*4),reach=title?0:sat(g.reach*4),hit=title?0:sat(g.hit*3);
        float bounce=.026f*pace*(1-cos(2*g.stride))-.083f*sat(g.landed*5);
        float[] base=at(title?1.69f:g.x,(title?0:g.y)+bounce,title?13:g.z);
        float[] scale=id();scale[0]=scale[5]=scale[10]=.104f;
        model=mul(base,mul(ry(title?-.55f:g.facing),scale));
        bone(0,id());
        float[] trunk=pivot(0,8.55f,0,mul(rx(.082f*pace+.32f*reach-.17f*hit+.017f*sin(t*2)),ry(-.105f*walk-.24f*cast)));
        bone(7,trunk);bone(8,mul(trunk,pivot(0,13.68f,0,ry(.075f*sin(t*.9)+.09f*walk))));
        for(int side=0;side<2;side++){
            float s=side==0?1:-1,swing=walk*s,knee=Math.max(0,cos(g.stride)*s)*pace*.79f+air*.88f;
            float hip=.62f*swing-knee*.44f-air*(side==0?.45f:.01f);
            float[] thigh=pivot(.796f*s,8.43f,0,rx(hip));
            bone(1+side*2,thigh);bone(2+side*2,mul(thigh,pivot(.796f*s,4.78f,0,rx(knee))));
            bone(5+side,pivot(.796f*s,8.7f,0,rx(hip*.72f)));
            float lift=side==1?cast*1.35f+reach:.17f*cast;
            float[] shoulder=pivot(1.46f*s,12.52f,-.163f,mul(rx(-swing*.52f-lift+.13f),
                    rz(-s*(1.36f-.51f*air-.04f*sin(t*2)))));
            float[] arm=mul(trunk,shoulder);
            bone(9+side*2,arm);
            bone(10+side*2,mul(arm,pivot(3.61f*s,12.52f,-.163f,ry(-s*(.28f+.47f*pace+.19f*lift)))));
        }
    }
}
