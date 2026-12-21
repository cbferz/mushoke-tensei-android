package com.cbferz.mushokutensei;

import java.util.Random;
import static com.cbferz.mushokutensei.Math3.*;

/** A spanning tree, plus occasional loops. Physics, map and masonry use the same edges. */
final class Vault {
    static final int N=5, COUNT=N*N;
    final int[] open=new int[COUNT],dist=new int[COUNT];
    final float[][] walls=new float[60][4];
    int count,goal;
    static float x(int i){return (i%N-2)*7;}
    static float z(int i){return (i/N-2)*7;}
    static int cell(float x,float z){return (int)clamp(Math.round(x/7)+2,0,4)+5*(int)clamp(Math.round(z/7)+2,0,4);}
    static int next(int i,int d){
        if(d==0)return i>=N?i-N:-1;
        if(d==1)return i%N==4?-1:i+1;
        if(d==2)return i<20?i+N:-1;
        return i%N==0?-1:i-1;
    }
    void link(int i,int d){
        open[i]|=1<<d;open[next(i,d)]|=1<<(d^2);
    }
    void wall(float x,float z,boolean horizontal){
        float[] p=walls[count++];p[0]=x;p[1]=z;p[2]=horizontal?3.75f:.25f;p[3]=horizontal?.25f:3.75f;
    }
    void build(int seed){
        Random r=new Random(823579L*seed);
        count=0;java.util.Arrays.fill(open,0);
        int[] q=new int[COUNT];q[0]=22;
        int n=1;
        while(n>0){
            int i=q[n-1],start=r.nextInt(4);
            n--;
            for(int k=0;k<4;k++){
                int d=(k+start)%4,j=next(i,d);
                if(j>=0&&open[j]==0){link(i,d);q[++n]=j;n++;break;}
            }
        }
        for(int i=0;i<COUNT;i++)for(int d=0;d<2;d++)
            if(next(i,d)>=0&&r.nextInt(7)==0)link(i,d);
        java.util.Arrays.fill(dist,-1);dist[22]=0;n=1;goal=22;
        for(int a=0;a<n;a++){
            int i=q[a];goal=i;
            for(int d=0;d<4;d++)if((open[i]&(1<<d))!=0){
                int j=next(i,d);
                if(dist[j]<0){q[n++]=j;dist[j]=dist[i]+1;}
            }
        }
        for(int i=0;i<COUNT;i++){
            if((open[i]&1)==0)wall(x(i),z(i)-3.5f,true);
            if((open[i]&2)==0)wall(x(i)+3.5f,z(i),false);
            if(i%N==0)wall(x(i)-3.5f,z(i),false);
            if(i>=20)wall(x(i),z(i)+3.5f,true);
        }
    }
    boolean solid(float x,float z,float r){
        for(int i=0;i<count;i++){
            float[] b=walls[i];
            if(Math.abs(x-b[0])<b[2]+r&&Math.abs(z-b[1])<b[3]+r)return true;
        }
        return false;
    }
}
