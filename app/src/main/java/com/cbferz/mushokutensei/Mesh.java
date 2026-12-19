package com.cbferz.mushokutensei;

import java.nio.*;
import static com.cbferz.mushokutensei.Math3.*;

/** Batched triangle writer. RGB is authored in display space, alpha selects a shader material. */
final class Mesh {
    static final int PLAIN=0, GROUND=1, LEAF=2, WATER=3, GLOW=4, WOOD=5, STONE=6, GRASS=7, LAMP=8, TILE=9, BARK=11, CLIFF=12, STEEL=13, FLOOR=14, PLASTER=15, EMBER=16, SKIN_TONE=17, VELVET=18;
    static final int BYTES=28;
    Game game;
    Figures cast;
    float floor(float x,float z){return game==null?Valley.ground(x,z):game.floor(x,z);}
    ByteBuffer data;
    int count,mat;
    float ox,oy,oz,c=1,s,scale=1;
    private static final float[] CS=new float[64],SN=new float[64];
    static{for(int i=0;i<64;i++){CS[i]=cos(TAU*i/64);SN[i]=sin(TAU*i/64);}}
    Mesh(){this(128);}
    Mesh(int size){data=ByteBuffer.allocate(size*BYTES).order(ByteOrder.nativeOrder());}
    void frame(float x,float y,float z,float a,float k){ox=x;oy=y;oz=z;c=cos(a);s=sin(a);scale=k;}
    void reset(){frame(0,0,0,0,1);mat=PLAIN;}
    void clear(){count=0;data.clear();reset();}
    static int tint(int rgb,float k){
        return (Math.min(255,(int)((rgb>>16&255)*k))<<16)|(Math.min(255,(int)((rgb>>8&255)*k))<<8)|Math.min(255,(int)((rgb&255)*k));
    }
    void ensure(int n){
        if(data.remaining()>=n*BYTES)return;
        ByteBuffer more=ByteBuffer.allocate(data.capacity()*2+n*BYTES).order(ByteOrder.nativeOrder());
        data.flip();more.put(data);data=more;
    }
    void vertex(float x,float y,float z,float nx,float ny,float nz,int rgb){
        data.putFloat(ox+scale*(c*x+s*z)).putFloat(oy+scale*y).putFloat(oz+scale*(c*z-s*x));
        data.putFloat(c*nx+s*nz).putFloat(ny).putFloat(c*nz-s*nx);
        data.put((byte)(rgb>>>16)).put((byte)(rgb>>>8)).put((byte)rgb).put((byte)mat);count++;
    }
    void tri(float x,float y,float z,float a,float b,float d,float e,float f,float g,int rgb){
        float nx=(b-y)*(g-z)-(d-z)*(f-y),ny=(d-z)*(e-x)-(a-x)*(g-z),nz=(a-x)*(f-y)-(b-y)*(e-x);
        float l=1/Math.max(.0000001f,len(len(nx,ny),nz));nx*=l;ny*=l;nz*=l;
        ensure(3);vertex(x,y,z,nx,ny,nz,rgb);vertex(a,b,d,nx,ny,nz,rgb);vertex(e,f,g,nx,ny,nz,rgb);
    }
    void quad(float x,float y,float z,float a,float b,float d,float e,float f,float g,float h,float i,float j,int color){
        tri(x,y,z,a,b,d,e,f,g,color);tri(e,f,g,h,i,j,x,y,z,color);
    }
    void box(float x,float y,float z,float w,float h,float d,int rgb){
        float a=x-w*.5f,b=y-h*.5f,k=z-d*.5f,u=a+w,v=b+h,l=k+d;
        quad(a,b,l,u,b,l,u,v,l,a,v,l,rgb);quad(u,b,k,a,b,k,a,v,k,u,v,k,rgb);
        quad(a,b,k,a,b,l,a,v,l,a,v,k,rgb);quad(u,b,l,u,b,k,u,v,k,u,v,l,rgb);
        quad(a,v,l,u,v,l,u,v,k,a,v,k,rgb);quad(a,b,k,u,b,k,u,b,l,a,b,l,rgb);
    }
    // A tapered beam with arbitrary axis, including its end caps.
    void beam(float x,float y,float z,float a,float b,float d,float r,float end,int sides,int rgb){
        float dx=a-x,dy=b-y,dz=d-z,l=len(len(dx,dy),dz);if(l<.00001f)return;
        dx/=l;dy/=l;dz/=l;
        float len=len(dx,dz),ux=len<.001f?1:dz/len,uz=len<.001f?0:-dx/len;
        float vx=dy*uz,vy=dz*ux-dx*uz,vz=-dy*ux;
        float p=ux,q=0,t=uz;
        for(int i=1;i<=sides;i++){
            int j=Math.round(64f*i/sides)&63;
            float m=ux*CS[j]+vx*SN[j],n=vy*SN[j],o=uz*CS[j]+vz*SN[j];
            if(r>0){
                tri(x+r*p,y+r*q,z+r*t,x+r*m,y+r*n,z+r*o,a+end*p,b+end*q,d+end*t,rgb);
                tri(x,y,z,x+r*m,y+r*n,z+r*o,x+r*p,y+r*q,z+r*t,rgb);
            }
            if(end>0){
                tri(a+end*p,b+end*q,d+end*t,x+r*m,y+r*n,z+r*o,a+end*m,b+end*n,d+end*o,rgb);
                tri(a,b,d,a+end*p,b+end*q,d+end*t,a+end*m,b+end*n,d+end*o,rgb);
            }
            p=m;q=n;t=o;
        }
    }
    void pillar(float x,float y,float z,float r,float top,float h,int n,int rgb){beam(x,y,z,x,y+h,z,r,top,n,rgb);}
    void oval(float x,float y,float z,float w,float h,float d,int n,int rgb){
        int rings=n/2;
        for(int j=0;j<rings;j++){
            float v=PI*(j/(float)rings-.5f),u=v+PI/rings;
            float lo=sin(v)*h,hi=sin(u)*h,rl=cos(v),rh=cos(u);
            for(int i=0;i<n;i++){
                int k=i*64/n,m=((i+1)*64/n)&63;
                float px=CS[k]*w,pz=SN[k]*d,qx=CS[m]*w,qz=SN[m]*d;
                if(j>0)tri(x+px*rl,y+lo,z+pz*rl,x+px*rh,y+hi,z+pz*rh,x+qx*rl,y+lo,z+qz*rl,rgb);
                if(j<rings-1)tri(x+qx*rl,y+lo,z+qz*rl,x+px*rh,y+hi,z+pz*rh,x+qx*rh,y+hi,z+qz*rh,rgb);
            }
        }
    }
    void ring(float x,float y,float z,float r,float width,int n,int rgb){
        for(int i=0;i<n;i++){
            float a=TAU*i/n,b=TAU*(i+1)/n,t=r+width;
            quad(x+r*cos(a),y,z+r*sin(a),x+r*cos(b),y,z+r*sin(b),x+t*cos(b),y,z+t*sin(b),x+t*cos(a),y,z+t*sin(a),rgb);
        }
    }
}
