package com.cbferz.mushokutensei;

import java.util.ArrayList;
import java.util.Random;
import static com.cbferz.mushokutensei.Math3.*;

/** Metres, +Y up, north is -Z. Rendering, walking surfaces and map share these coordinates. */
final class Valley {
    static final int CRYSTAL=0, HERB=1, CACHE=2, STONE=3, PERSON=4, CAMP=5;
    static final String[] LABEL={"Кристалл","Лунная мята","Сундук","Камень ветра","Житель","Костёр"};
    static final String[] NAMES={"Мира","Эльмар","Тая","Вельт","Лин","Орин"};
    static final String[] LINES={
        "У моста я собираю мяту. Два пучка в сумке можно растереть в целебное зелье.",
        "Привёз из порта медовые настои. Меняю их на монеты и покупаю кристаллы.",
        "К западу от моста живут лисы тумана. Когда кольцо станет красным, подними щит.",
        "Клинки я кую на рассвете. А твои чары усилятся, если собрать три осколка эфира.",
        "За мельницей есть древние врата. Коснись камня под аркой, и он поделится силой.",
        "В сумерках за рекой загораются огни. У костра можно отдохнуть до утра."
    };
    static final float[][] HOUSES={{-8,-10,1,0},{9,-14,0,1},{-13,-20,2,2},{-4,-28,1,3},
        {6,-31,2,0},{16,-26,1,1},{-24,-13,0,3},{23,14,2,2},{-20,28,1,1},{-11,34,2,0}};
    static final float[][] PLACES={{0,-17},{19,-6},{-32,14},{32,-31},{-14,32},{0,8}};
    static final String[] PLACE_NAMES={"Янтарный посад","Мельница","Тихая роща","Врата ветра","Пастбища","Старый мост"};
    static final float[][] STONES={{32,-32},{-35,12},{-14,40}};
    static final float[][] CAMPS={{-4,9},{12,-21},{-31,20}};
    static final float[][] DENS={{-21,10},{-31,12},{-37,18},{26,-27},{34,-33},{-9,43},{31,26},{-29,-32}};
    static final class Site {
        final int type,id,bit;
        final float homeX,homeZ;
        float x,z,heading,walk,gesture,phase;boolean greeted;
        Site(int t,int i,int b,float a,float c){type=t;id=i;bit=b;x=homeX=a;z=homeZ=c;}
        String name(){return type==PERSON?(id<6?NAMES[id]:Guild.NAMES[id-6]):LABEL[type];}
    }
    static final class Block {
        final float x,z,w,d,h;
        Block(float x,float z,float w,float d,float h){this.x=x;this.z=z;this.w=w;this.d=d;this.h=h;}
        boolean has(float a,float b,float r){return Math.abs(a-x)<w+r&&Math.abs(b-z)<d+r;}
    }
    final ArrayList<Site> sites=new ArrayList<>();
    final ArrayList<Block> blocks=new ArrayList<>();
    final ArrayList<float[]> trees=new ArrayList<>();
    static float river(float x){return 1+sin(x*.13)*2*ease(Math.abs(x)/12);}
    static float bank(float x,float z){return Math.abs(z-river(x));}
    static float land(float x,float z){
        float edge=ease((len(x,z)-36)/25);
        float hills=(sin(.13*x+z*.035)*.85f+cos(.12*z-.04*x)*.6f+sin(x*.3)*sin(z*.2)*.24f);
        return (hills*ease((Math.abs(x)-3)/17)+edge*edge*(5+2*sin(x*.32)+cos(z*.32)))
                *ease((bank(x,z)-3)/8)-1.6f*(1-ease((bank(x,z)-2)/2.6f));
    }
    static float ground(float x,float z){
        return Math.abs(x)<2.45f&&Math.abs(z-1)<5 ? .08f+.32f*(1-(z-1)*(z-1)/25):land(x,z);
    }
    static float path(float x,float z){
        float road=Math.abs(x-1.6f*sin(z*.16)*ease((Math.abs(z)-5)/10));
        if(z<-8&&z>-28)road=Math.min(road,Math.abs(z+18+.09f*x));
        if(z>7&&z<32)road=Math.min(road,Math.abs(z-13-.18f*x));
        return Math.min(road,len(x,z+17)*.37f);
    }
    void add(int type,float x,float z){sites.add(new Site(type,0,sites.size(),x,z));}
    void block(float x,float z,float w,float d,float h){blocks.add(new Block(x,z,w,d,h));}
    Valley(){
        for(float[] h:HOUSES){
            boolean side=h[1]<=5&&h[1]>=-22;
            block(h[0],h[1],side?2.54f:2.6f,side?2.6f:2.54f,6.6f);
        }
        block(-7.35f,14,4.46f,.1f,1.15f);block(7.35f,14,4.46f,.1f,1.15f);
        block(3,-11.35f,.1f,4.46f,1.15f);
        block(-3,12,.13f,.13f,3);block(-3,-12,.13f,.13f,3);
        block(-3,-22,.13f,.13f,3);block(4,-23,.13f,.13f,3);
        block(19,-6,2.35f,2.35f,10);
        block(0,-17,1.52f,1.52f,2);
        for(int s:new int[]{-1,1}){
            block(2.28f*s,1,.14f,4.95f,1.08f);
            for(float[] p:STONES)block(p[0]+s*2.35f,p[1],.54f,.6f,5.1f);
        }
        add(CRYSTAL,1.9f,8);add(HERB,-2.3f,11);
        add(CACHE,5,-10);add(CACHE,-16,32);add(CACHE,-38,14);add(CACHE,34,-35);
        for(float[] p:STONES)add(STONE,p[0],p[1]);
        for(float[] p:CAMPS)add(CAMP,p[0],p[1]);
        float[][] people={{-1.7f,6.8f},{3.6f,-14},{-6,-6},{-5,-16},{15,-8},{-14,29}};
        for(int i=0;i<people.length;i++)sites.add(new Site(PERSON,i,-1,people[i][0],people[i][1]));
        Random r=new Random(129);
        for(int i=0;i<42;i++){
            float x=r.nextFloat()*86-43,z=r.nextFloat()*84-42;
            if(blocked(x,z,1)||bank(x,z)<5||len(x,z)>47||len(x,z-13)<5||path(x,z)<1.4f){i--;continue;}
            add(i%3==0?CRYSTAL:HERB,x,z);
        }
        tree(-6,13,1.12f,0);tree(6.7f,11,1,1);tree(-10,6,.86f,0);tree(5,-6,.76f,0);
        tree(-15,-6,.96f,1);tree(22,6.6f,.93f,0);
        for(int i=0;i<485;i++){
            float x=r.nextFloat()*113-56,z=r.nextFloat()*113-56;
            if(bank(x,z)<4.5||path(x,z)<3||blocked(x,z,1.45f)||Math.abs(x)<16&&z<26&&z>-32||len(x-19,z+6)<7)continue;
            boolean ok=true;
            for(Site p:sites)if(len(p.x-x,p.z-z)<2){ok=false;break;}
            for(float[] den:DENS)if(len(den[0]-x,den[1]-z)<1.9f){ok=false;break;}
            if(ok)tree(x,z,.58f+r.nextFloat()*.7f,x<-20||z<-34?2:r.nextInt(3));
        }
        Guild.populate(this);
    }
    void tree(float x,float z,float size,int type){
        trees.add(new float[]{x,z,size,type});block(x,z,.32f*size,.32f*size,4*size);
    }
    boolean blocked(float x,float z,float r){
        if(len(x,z)>50-r || (bank(x,z)<3.9f+r && Math.abs(x)>2.38f-r))return true;
        for(int i=0;i<blocks.size();i++)if(blocks.get(i).has(x,z,r))return true;
        return false;
    }
    int place(float x,float z){
        int near=0;float best=Float.MAX_VALUE;
        for(int i=0;i<PLACES.length;i++){float d=len(PLACES[i][0]-x,PLACES[i][1]-z);if(d<best){best=d;near=i;}}
        return near;
    }
}
