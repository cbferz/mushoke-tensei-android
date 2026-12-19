package com.cbferz.mushokutensei;

import java.nio.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Mesh.*;
import static com.cbferz.mushokutensei.Actors.*;

/** Two face LODs, fitted costumes and interpolated vertex clips. No per-frame asset decoding. */
final class Figures {
    static final int GOLD=0xd9a85d,BOOT=0x49332c,LINEN=0xe6dbbc;
    static final int[] SKINS={0xebb293,0xc88966,0xe3aa80,0x985e45,0xf5c4a0,0xb47c5f,0xdd9669};
    static final class Face {
        final float[] v;
        final short[] idx;
        Face(ByteBuffer src){
            v=new float[src.getInt()*6];idx=new short[src.getInt()];
            for(int i=0;i<v.length;i++)v[i]=src.getFloat();
            for(int i=0;i<idx.length;i++)idx[i]=src.getShort();
        }
    }
    static final class Clip {
        final int n;
        final float seconds;
        final short[] xyz;
        Clip(ByteBuffer b,int size){
            n=b.getInt();seconds=b.getFloat();xyz=new short[n*size];
            for(int i=0;i<xyz.length;i++)xyz[i]=b.getShort();
        }
    }
    final Face near,far;
    final short[] index;
    final int[] fur;
    final Clip[] clips=new Clip[3];
    final float[] pos;
    Figures(byte[] faces,byte[] wild){
        ByteBuffer b=ByteBuffer.wrap(faces).order(ByteOrder.LITTLE_ENDIAN);
        near=new Face(b);far=new Face(b);
        b=ByteBuffer.wrap(wild).order(ByteOrder.LITTLE_ENDIAN);
        pos=new float[b.getInt()*3];index=new short[b.getInt()];fur=new int[index.length/3];
        for(int i=0;i<index.length;i++)index[i]=b.getShort();
        for(int i=0;i<fur.length;i++)fur[i]=(b.get()&255)<<16|(b.get()&255)<<8|(b.get()&255);
        for(int i=0;i<3;i++)clips[i]=new Clip(b,pos.length);
    }
    void beast(Mesh m,Game.Fox f,float t){
        if(f.freeze>0)t=0;
        float leap=f.wind>0?sat((.24f-f.wind)*5):0;
        Clip clip=clips[leap>0||f.speed>2?2:f.speed>.1f?1:0];
        float phase=(t%clip.seconds)*clip.n/clip.seconds;
        int a=(int)phase%clip.n,b=(a+1)%clip.n;
        float k=phase-(int)phase;
        for(int i=0;i<pos.length;i++)
            pos[i]=(clip.xyz[a*pos.length+i]*(1-k)+clip.xyz[b*pos.length+i]*k)/12000f;
        m.frame(f.x+.46f*leap*sin(f.angle),m.floor(f.x,f.z)+.1f*leap,f.z+.46f*leap*cos(f.angle),f.angle,1.27f+.08f*f.species);
        int color=f.hurt>0?0xff6538:f.freeze>0?0x77c8ea:f.species==0?0xce6331:Battle.FUR[f.species];
        m.mat=PLAIN;
        for(int i=0;i<index.length;i+=3){
            int p=index[i]*3,q=index[i+1]*3,r=index[i+2]*3,base=fur[i/3]>>16;
            int c=base==255?0xffe6c6:base==106?0x1d1521:base==153?tint(color,.46f):color;
            m.tri(pos[p],pos[p+1],pos[p+2],pos[q],pos[q+1],pos[q+2],pos[r],pos[r+1],pos[r+2],c);
        }
        m.mat=GLOW;
        for(int i=0;i<f.species;i++){
            float z=-.21f+i*.138f;
            m.beam(0,.41f,z,0,.74f+.037f*sin(t*5+i),z-.13f,.069f,.003f,5,f.species==1?0x94ff64:f.species==2?0x88eaff:0xff7139);
        }
        m.reset();
    }
    // A fitted elliptical section between two garment pattern rings.
    static void cut(Mesh m,float y,float a,float b,float h,float c,float d,int n,int rgb){
        m.ensure(n*6);
        for(int i=0;i<n;i++){
            float u=TAU*i/n,v=TAU*(i+1)/n,x=cos(u),z=sin(u),p=cos(v),q=sin(v);
            float slope=((a-c)*x*x+(b-d)*z*z)/h;
            m.vertex(a*x,y,b*z,x,slope,z,rgb);m.vertex(c*x,y+h,d*z,x,slope,z,rgb);m.vertex(a*p,y,b*q,p,slope,q,rgb);
            m.vertex(a*p,y,b*q,p,slope,q,rgb);m.vertex(c*x,y+h,d*z,x,slope,z,rgb);m.vertex(c*p,y+h,d*q,p,slope,q,rgb);
        }
    }
    void head(Mesh m,int i,float y,float t,boolean close,boolean broad,int color,int hair,int cloth,boolean helmet){
        Face mesh=close?near:far;
        float w=broad?.131f:.112f+.003f*(i%4);
        float[] v=mesh.v;
        m.mat=SKIN_TONE;m.ensure(mesh.idx.length);
        for(short point:mesh.idx){
            int j=point*6;
            float x=v[j],h=v[j+1]-7.28f,z=v[j+2]-.58f;
            int tone=z>.77f&&Math.abs(h+.69f)<.053f&&Math.abs(x)<.205f?0xc07865:
                    h<-.44f&&broad?tint(color,.78f):color;
            m.vertex(x*w*(1+(broad?.12f:-.06f)*sat(-h*1.9f)),y+h*.117f,z*.117f,v[j+3],v[j+4],v[j+5],tone);
        }
        boolean blink=(t+i*.738f)%4.7f<.12f;
        boolean longHair=i==0||i==4||i==7||i==9||i==16;
        for(int s:SIDES){
            float e=.308f*w*s;
            m.oval(e,y,.078f,.017f,.016f,.017f,8,blink?color:0xf5e3d1);
            if(!blink){
                m.oval(e,y,.094f,.007f,.008f,.003f,6,INK);
                if(close)m.oval(e-.002f,y+.003f,.097f,.002f,.002f,.001f,4,0xfffcdd);
            }
            m.beam(.016f*s,y+.018f,.107f,.046f*s,y+.024f,.101f,.004f,.004f,5,tint(hair,.58f));
            m.beam(.046f*s,y+.024f,.101f,.065f*s,y+.018f,.087f,.004f,.001f,5,tint(hair,.58f));
            m.oval(.087f*s,y-.005f,-.015f,.024f,.043f,.022f,6,color);
            if(!helmet){
                for(int l=0;l<(close?6:2);l++){
                    float a=l*.52f;
                    m.beam(s*w*.65f*cos(a),y+.113f,.078f*sin(a)-.009f,
                        s*w*.86f*cos(a+.19f),y-.058f+.109f*sin(a),.111f*sin(a+.19f),
                        .037f,.002f,6,tint(hair,.79f+l*.069f));
                }
                if(longHair){
                    float sway=.019f*sin(t*3+s);
                    m.beam(s*.084f,y+.06f,-.045f,s*.122f+sway,y-.308f,-.071f,.058f,.024f,7,hair);
                    m.beam(s*.122f+sway,y-.29f,-.073f,s*.146f+sway,y-.37f,-.093f,.028f,.003f,6,hair);
                }
            }
        }
        m.mat=helmet?STEEL:VELVET;
        m.oval(0,y+.066f,-.014f,w*1.057f,.112f,.137f,14,hair);
        if(close&&!helmet)for(int j=-4;j<=4;j++){
            float u=j*.021f;
            m.beam(u-.014f,y+.138f,.054f,u+.027f,y+.048f-.003f*j,.129f-u*u*4,.028f,.001f,6,tint(hair,1.04f+.16f*sin(j*6.93f)));
        }
        m.oval(0,y+.018f,-.068f,w*.91f,.115f,.081f,10,hair);
        if(helmet){
            cut(m,y+.037f,.143f,.15f,.022f,.14f,.15f,12,GOLD);
            for(int s:SIDES)m.beam(.105f*s,y+.041f,.062f,.092f*s,y-.112f,.073f,.038f,.021f,6,hair);
            m.beam(0,y+.148f,0,0,y+.236f,-.226f,.053f,.009f,7,cloth);
        }else if(i==4||i==10||i==12||i==15){
            m.pillar(0,y+.089f,0,.301f,.289f,.021f,14,INK);
            m.beam(0,y+.097f,0,-.119f,y+.428f,-.126f,.173f,.017f,11,cloth);
            m.pillar(0,y+.111f,0,.177f,.166f,.03f,12,GOLD);
        }else if(i==1||i==3)m.beam(0,y-.078f,.073f,0,y-.213f,.103f,.078f,.006f,9,hair);
        else if(i==0)m.oval(0,y+.041f,-.152f,.079f,.084f,.082f,9,hair);
        m.mat=PLAIN;
    }

    void person(Mesh m,Valley.Site p,float t,boolean close){
        int i=p.id;
        m.frame(p.x,m.floor(p.x,p.z),p.z,p.heading,HEIGHT[i]);
        dress(m,i,t,close,COAT[i],0,p.phase,p.walk,sat(p.gesture*3),0);
    }
    void soldier(Mesh m,float x,float y,float z,float a,float k,float t,int cloth,int armor,float swing){
        m.frame(x,y,z,a,k*1.07f);
        dress(m,2,t,false,cloth,armor,6*t,1,0,swing);
    }
    void dress(Mesh m,int i,float t,boolean close,int cloth,int armor,float phase,float walk,float greet,float swing){
        boolean armed=armor!=0,broad=armed||i==1||i==3||i==8||i==13;
        boolean robe=i==0||i==4||i==7||i==11||i==15||i==16;
        int n=close?12:8,skin=SKINS[i%7],trim=armed?GOLD:i%2==0?LINEN:GOLD;
        float step=sin(phase)*walk,bob=.009f*sin(2*t+i)+.022f*step*step-.026f*greet;
        float chest=broad?.244f:.201f,waist=broad?.17f:.139f;
        for(int s:SIDES){
            float x=s*(armed?.132f:.101f),z=s*step*.266f,lift=Math.max(0,s*cos(phase))*.143f*walk;
            float reach=len(.79f-lift,z),bend=(float)Math.sqrt(Math.max(.002f,.415f*.415f-.25f*reach*reach));
            float ky=.495f+lift*.5f+bend*z/reach,kz=z*.5f+bend*(.79f-lift)/reach;
            m.beam(x,.91f,0,x,ky,kz,.105f,.068f,8,INK);
            m.beam(x,ky,kz,x,.104f+lift,z,.081f,.051f,8,BOOT);
            m.oval(x,.073f+lift,z+.049f,.073f,.074f,.14f,8,BOOT);
            m.box(x,.029f+lift,z+.028f,.128f,.045f,.249f,INK);
            m.mat=armed?STEEL:VELVET;
            m.oval(x,ky,kz,.085f,.09f,.084f,6,armed?armor:INK);
            m.pillar(x,ky-.074f,kz,.084f,.09f,.041f,8,trim);
            m.mat=PLAIN;
        }
        float hem=robe?.185f:.659f,r=robe?.339f:chest+.028f;
        cut(m,hem,r,.81f*r,.95f-hem,waist,.137f,n,cloth);
        cut(m,hem,r+.008f,.81f*r+.009f,.026f,r,.81f*r,n,trim);
        m.mat=armed?STEEL:VELVET;
        int bodice=armed?armor:cloth;
        cut(m,.92f,waist,.137f,.17f,waist+.015f,.13f,n,bodice);
        cut(m,1.09f,waist+.015f,.13f,.181f+bob,chest,.168f,n,bodice);
        cut(m,1.271f+bob,chest,.168f,.1f,chest+.012f,.134f,n,bodice);
        cut(m,1.371f+bob,chest+.012f,.134f,.053f,.079f,.088f,n,trim);
        cut(m,.923f,waist+.017f,.149f,.077f,waist+.014f,.147f,n,BOOT);
        m.box(0,.962f,.153f,.093f,.066f,.024f,GOLD);
        m.box(0,.962f,.166f,.057f,.04f,.012f,BOOT);
        m.mat=PLAIN;m.pillar(0,1.402f+bob,0,.084f,.059f,.153f,9,skin);
        if(armed||i>=6){
            float flutter=.058f*sin(t*4+i);
            for(int s:SIDES)m.quad(s*chest,1.386f+bob,-.091f,0,1.4f+bob,-.14f,0,.339f,-.38f+flutter,s*.39f,.294f,-.321f+flutter,tint(cloth,.77f));
        }
        for(int s:SIDES){
            m.beam(s*chest*.66f,1.39f+bob,.11f,s*chest*.34f,1.314f+bob,.157f,.018f,.016f,6,trim);
            m.beam(s*chest*.34f,1.314f+bob,.157f,0,1.207f+bob,.165f,.016f,.011f,6,trim);
            if(close)for(int j=0;j<4;j++)m.oval(s*.046f,1.046f+j*.042f,.135f+Math.max(0,j-1)*.008f,.009f,.009f,.008f,6,GOLD);
            float wave=s<0?greet:0,job=i==3&&s==1?sat(sin(t*4)):0;
            float dx=s*(chest+.073f+wave*.139f),dy=1.061f+bob+.262f*wave+job*.151f,dz=-.038f-s*step*.113f;
            float x=dx+s*wave*(.091f+.071f*sin(t*11)),y=.823f+wave*.712f+job*.51f,z=.101f-s*step*.229f+wave*.121f+job*.202f;
            if(armed){dz=.1f;y=1.025f+(s<0?swing*.319f:0);z=.39f;dy+=.16f*swing;}
            if((i==4&&s==1)||(i==2&&s==-1&&!armed)){y=1.061f;z=.294f;}
            m.beam(s*chest,1.331f+bob,0,dx,dy,dz,.085f,.067f,8,cloth);
            m.mat=armed?STEEL:VELVET;
            m.oval(s*chest,1.332f+bob,0,armed?.137f:.094f,.109f,armed?.141f:.098f,8,armed?armor:cloth);
            m.beam(dx,dy,dz,x,y,z,.073f,.044f,8,armed?armor:i==3?skin:LINEN);
            m.beam(x,y,z,x*.76f+dx*.24f,y*.76f+dy*.24f,z*.76f+dz*.24f,.052f,.061f,7,armed?GOLD:BOOT);
            m.mat=PLAIN;
            int hand=armed?BOOT:skin;
            m.oval(x,y,z,.043f,.068f,.047f,6,hand);
            if(close)for(int j=0;j<4;j++)m.beam(x,y-.033f,z-.024f+.017f*j,x-s*.014f,y-.098f+.007f*Math.abs(j-1),z-.024f+.017f*j,.011f,.008f,5,hand);
            if(armed&&s<0){
                m.mat=STEEL;
                m.beam(x-.175f,y+.023f,z+.115f,x+.175f,y+.023f,z+.115f,.025f,.025f,6,GOLD);
                m.beam(x,y-.042f,z-.14f,x,y+.042f,z+.151f,.024f,.024f,7,BOOT);
                m.beam(x,y+.033f,z+.11f,x-.11f,y+.212f+swing*.55f,1.21f,.057f,.046f,5,0xd4e1f4);
                m.beam(x-.11f,y+.212f+swing*.55f,1.21f,x-.144f,y+.259f+swing*.68f,1.428f,.046f,0,5,0xd4e1f4);
            }else if(armed){
                m.mat=STEEL;
                m.oval(x,y,z+.068f,.301f,.438f,.081f,10,GOLD);
                m.oval(x,y,z+.083f,.28f,.41f,.08f,10,cloth);
                m.box(x,y,z+.151f,.048f,.671f,.044f,GOLD);
                m.box(x,y+.121f,z+.154f,.386f,.05f,.042f,GOLD);
            }else if(i==3&&s==1){
                m.beam(x,y-.06f,z-.11f,x,y+.12f+job*.35f,z+.27f,.027f,.027f,6,BOOT);
                m.box(x,y+.12f+job*.35f,z+.27f,.28f,.135f,.14f,0x616377);
            }else if((i==4&&s==1)||(i==2&&s==-1)){
                m.pillar(x,0,z,.023f,.031f,1.73f,6,BOOT);m.mat=i==4?GLOW:STEEL;
                m.pillar(x,1.73f,z,.074f,0,.22f,7,i==4?TEAL:0xd9ecff);
            }
            m.mat=PLAIN;
        }
        if(i==0||i==3)m.box(0,.788f,.19f,.276f,.428f,.034f,i==0?LINEN:BOOT);
        if(m.game!=null&&m.game.realm.city()&&!armed)for(int side:SIDES){
            int region=m.game.realm.country;
            if(region==1)m.beam(.091f*side,1.604f+bob,0,.202f*side,1.68f+bob,-.072f,.031f,0,6,skin);
            if(region==2)m.beam(.063f*side,1.688f+bob,0,.113f*side,1.865f+bob,-.044f,.058f,0,7,HAIR[i]);
            if(region==3)m.beam(.084f*side,1.709f+bob,0,.165f*side,1.912f+bob,.083f,.043f,0,7,GOLD);
        }
        head(m,i,1.61f+bob+.014f*greet*sin(6*t),t,close,broad,skin,armed?armor:i==2?0x8699a6:HAIR[i],cloth,armed||i==2);
        if(i>=6){
            int rune=Grimoire.COLOR[i-6];m.mat=GLOW;
            m.oval(0,1.214f+bob,.17f,.033f,.05f,.024f,6,rune);
            m.oval(.405f*cos(t+i),1.958f+.048f*sin(t*2+i),.405f*sin(t+i),.036f,.07f,.036f,6,rune);
        }
        m.reset();
    }
}
