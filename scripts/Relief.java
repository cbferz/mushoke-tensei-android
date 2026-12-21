package com.cbferz.mushokutensei;

import java.io.IOException;
import java.nio.file.*;
import java.util.concurrent.*;
import static java.lang.Math.*;

/** Per-route surface maps. RG stores signed tangent slopes, B diffuse occlusion,
 * A blends the trampled stone trail and the local ground covering. One strip per upload. */
public final class Relief {
    final int seed,n,id,region;
    final float scale;
    final float[][] heights,shade,trail;
    final float[] fast=new float[16384];
    Relief(int id,int size){
        this.id=id;region=id/4;seed=137491*id+4531;n=size;scale=112f/n;
        heights=new float[3][n+2];shade=new float[3][n+2];trail=new float[3][n+2];
        for(int i=0;i<fast.length;i++)fast[i]=(float)StrictMath.sin(2*PI*i/fast.length);
    }
    float wave(float r){return fast[(int)(r*2607.5946f)&16383];}
    float hash(int x,int y){
        int v=(x*0x4af3721d+y*0x533918fb)^seed;v=(v^(v>>>15))*0x632be5ab;
        return ((v^(v>>>17))>>>8)*(1f/16777216);
    }
    static float ramp(float x){x=min(1,max(0,x));return x*x*(3-2*x);}
    float noise(float x,float y){
        int i=(int)floor(x),j=(int)floor(y);
        float a=ramp(x-i),b=ramp(y-j);
        return (hash(i,j)*(1-a)+hash(i+1,j)*a)*(1-b)+(hash(i,j+1)*(1-a)+hash(i+1,j+1)*a)*b;
    }
    static byte encode(float f){return (byte)min(255,max(0,(int)(255*f+.5f)));}
    void line(int row){
        int s=row%3;
        float z=(row-.5f)*scale-56;
        float road=Trail.road(id,z);
        int point=max(0,min(4,round((40-z)/19)));
        float cx=Trail.ROUTES[id][point],dz=z-Trail.z(point);
        float dl=Trail.road(id,z+.5f)-Trail.road(id,z-.5f);
        float roadScale=1/(float)sqrt(1+dl*dl);
        for(int p=0;p<n+2;p++){
            float x=(p-.5f)*scale-56;
            float patches=noise(x*.14f,z*.14f),turf=noise(x*.79f+9,z*.79f);
            float gravel=noise(x*4.63f,z*4.63f),fine=noise(x*14,z*14);
            float d=abs(x-road)*roadScale;
            float radius=(float)sqrt((x-cx)*(x-cx)+dz*dz);
            float track=ramp((2.32f-d+(turf-.5f)*1.12f+(gravel-.5f)*.38f)*1.36f);
            float court=ramp((4.8f-radius)*1.24f);
            track=max(track,court);
            // Jittered stone cells with a shallow bevel and occlusion at the mortar.
            float size=region==1?1.04f:region==3?1.45f:2.43f;
            float u=x*size+turf*.53f+gravel*.092f,v=z*size+patches*.8f+gravel*.11f;
            int a=(int)floor(u),b=(int)floor(v);
            float first=10,second=10,hue=0;
            for(int j=b-1;j<=b+1;j++)for(int i=a-1;i<=a+1;i++){
                float jitter=hash(i,j);
                float dx=u-i-.13f-.74f*jitter,dy=v-j-.13f-.74f*hash(j+71,i-14);
                float dist=dx*dx+dy*dy;
                if(dist<first){second=first;first=dist;hue=jitter;}else if(dist<second)second=dist;
            }
            float edge=ramp((second-first)*5.35f),bevel=.68f*edge+.32f*(1-first);
            float relief,light;
            float dust=gravel*.62f+fine*.38f;
            if(region==0){
                float roots=1-ramp(abs(wave(x*4+z*.91f+patches*14+turf*2))*6);
                relief=turf*.056f+dust*.054f+roots*.023f+edge*.015f;
                light=.23f+turf*.22f+dust*.43f+patches*.21f+roots*.1f;
            }else if(region==1){
                float crust=ramp((turf+patches-.8f)*2);
                relief=turf*.084f+dust*.016f+.036f*edge*(1-crust);
                light=.52f+edge*.19f+dust*.18f+crust*.11f;
            }else if(region==2){
                float dune=wave(21*x+6*z+turf*4+patches*15);
                relief=dune*.013f+turf*.038f+dust*.016f;
                light=.64f+.12f*dune+.1f*patches+.14f*dust;
            }else{
                relief=bevel*.086f+hue*.055f+dust*.055f;
                light=.1f+bevel*.38f+hue*.24f+dust*.32f;
            }
            float stone=.055f*bevel+.022f*hue+.018f*dust;
            float ao=.21f+edge*.37f+dust*.19f+hue*.22f;
            if(court>.01f){
                float rings=min(abs(radius-3.8f),abs(radius-3.53f));
                float line=1-ramp(rings*12);
                stone+=.023f*line;ao+=line*.37f;
            }
            heights[s][p]=relief+(stone-relief)*track;
            shade[s][p]=light+(ao-light)*track;
            trail[s][p]=track;
        }
    }
    void bake(Path dir)throws IOException{
        int band=n/32;
        byte[] strip=new byte[4*n*band];
        line(0);line(1);
        for(int y=0;y<n;y++){
            line(y+2);
            int k=(y+1)%3,off=(y%band)*4*n;
            for(int i=1;i<=n;i++){
                strip[off++]=encode(.5f+(heights[k][i-1]-heights[k][i+1])*.225f/scale);
                strip[off++]=encode(.5f+(heights[y%3][i]-heights[(y+2)%3][i])*.225f/scale);
                strip[off++]=encode(shade[k][i]);
                strip[off++]=encode(trail[k][i]);
            }
            if((y+1)%band==0)Files.write(dir.resolve(id+"_"+y/band+".land"),strip);
        }
        System.out.println("Terrain "+id+" at "+n);
    }
    public static void main(String[] args)throws Exception{
        Path dir=Files.createDirectories(Paths.get(args[0],"routes"));
        int n=Integer.parseInt(args[1]);
        ExecutorService pool=Executors.newFixedThreadPool(3);
        try{
            Future<?>[] work=new Future[Trail.ROUTES.length];
            for(int i=0;i<work.length;i++){
                final int id=i;
                work[i]=pool.submit(()->{new Relief(id,n).bake(dir);return null;});
            }
            for(Future<?> f:work)f.get();
        }finally{pool.shutdownNow();}
    }
}
