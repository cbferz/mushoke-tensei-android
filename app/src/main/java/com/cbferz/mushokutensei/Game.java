package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Valley.*;

/** Fixed-step simulation. Mutations from the activity and GL thread use the same lock. */
final class Game {
    enum Screen { TITLE, PLAY, PAUSE, BAG, MAP, DIALOG, SETTINGS, HELP, RESET }
    static final int CAST=1, WARD=2, JUMP=3, TAKE=4, DRINK=5, BREW=6, UPGRADE=7, BUY=8, SELL=9, REST=10;
    static final String[] WEATHER={"Ясно","Туман","Дождь","Облачно"};
    static final float STEP=1/60f;
    final Valley world=new Valley();
    Screen screen=Screen.TITLE, origin=Screen.TITLE;
    boolean started,sprint,autoRun,sound=true,detail=true,fast,dirty,waypoint;
    float x,z=13,y,dy,yaw,pitch=.17f,zoom=5.1f,facing=PI,stickX,stickY;
    float day=9.6f,time,skyTime,weatherTimer=95,health=100,mana=100,ward,wardCd,castCd,cast,hit,landed,reach,pace,stride;
    float hintTime,wx,wz,accum;
    int weather,gold=30,xp,herbs,gems,potions=3,power,heard,sfx;
    long taken;
    String hint="";
    Site focus,talking;
    static final class Fox {
        final float homeX,homeZ;
        float x,z,angle,hp=70,wait,wind,hurt,speed;
        Fox(float[] p){x=homeX=p[0];z=homeZ=p[1];}
    }
    static final class Bolt {float x,y,z,vx,vy,vz,life;Fox target;}
    static final class Spark {float x,y,z,vx,vy,vz,life;int color;}
    final Fox[] foxes=new Fox[DENS.length];
    final Bolt[] bolts=new Bolt[6];
    final Spark[] sparks=new Spark[100];
    final float[][] crates={{-3.5f,-10.7f,0,0},{-3.5f,-13.1f,0,0},{6,-18,0,0},{-6,9,0,0}};
    int particle;
    Game(){
        for(int i=0;i<foxes.length;i++)foxes[i]=new Fox(DENS[i]);
        for(int i=0;i<bolts.length;i++)bolts[i]=new Bolt();
        for(int i=0;i<sparks.length;i++)sparks[i]=new Spark();
        y=ground(x,z);updateFocus();
    }
    int level(){return 1+xp/100;}
    int damage(){return 26+power*7+level()*2;}
    void show(Screen s){
        if(s==Screen.HELP||s==Screen.SETTINGS)origin=screen;
        screen=s;stickX=stickY=0;sprint=autoRun=false;hintTime=0;
        if(s==Screen.PLAY){started=true;updateFocus();}
        else if(started)dirty=true;
    }
    void back(){
        switch(screen){
            case PLAY:show(Screen.PAUSE);break;
            case SETTINGS:case HELP:show(origin);break;
            case RESET:show(Screen.TITLE);break;
            case TITLE:break;
            default:show(Screen.PLAY);
        }
    }
    void note(String s){hint=s;hintTime=2.6f;}
    void reward(int n){int old=level();xp+=n;if(level()!=old){health=mana=100;note("Новый уровень  ·  "+level());sfx=3;}dirty=true;}
    boolean gone(Site p){return p.bit>=0&&(taken&(1L<<p.bit))!=0;}
    void updateFocus(){
        float best=2.45f;focus=null;
        for(int i=0;i<world.sites.size();i++){
            Site p=world.sites.get(i);if(gone(p))continue;
            float d=len(p.x-x,p.z-z);if(d<best){best=d;focus=p;}
        }
    }
    void interact(){
        Site p=focus;if(p==null)return;
        reach=.48f;facing=(float)Math.atan2(p.x-x,p.z-z);
        if(p.type==PERSON||p.type==CAMP){
            talking=p;p.heading=(float)Math.atan2(x-p.x,z-p.z);show(Screen.DIALOG);
            if(p.type==PERSON&&(heard&(1<<p.id))==0){heard|=1<<p.id;reward(10);}
            return;
        }
        taken|=1L<<p.bit;sfx=3;burst(p.x,ground(p.x,p.z)+.6f,p.z,0xffdb73);
        switch(p.type){
            case CRYSTAL:gems++;note("Кристалл эфира  +1");reward(16);break;
            case HERB:herbs++;note("Лунная мята  +1");reward(5);break;
            case CACHE:gold+=25;potions++;note("Золото  +25    ·    Зелье  +1");reward(30);break;
            case STONE:power++;note("Сила чар  +1");reward(50);break;
        }
        updateFocus();
    }
    void action(int a){
        if(screen==Screen.DIALOG && talking!=null){
            if(talking.type==CAMP&&a==REST){
                health=mana=100;day=7.5f;show(Screen.PLAY);note("Силы восстановлены");dirty=true;
            }else if(talking.type==PERSON&&talking.id==1){
                if(a==BUY){if(gold<12){note("Нужно 12 монет");return;}gold-=12;potions++;note("Куплено зелье");}
                if(a==SELL){if(gems==0){note("Нет кристаллов");return;}gems--;gold+=8;note("Золото  +8");}
                dirty=true;
            }
            return;
        }
        if(screen==Screen.BAG){
            if(a==BREW){if(herbs<2){note("Собери две веточки мяты");return;}herbs-=2;potions++;note("Зелье готово");dirty=true;sfx=3;}
            if(a==UPGRADE){if(gems<3){note("Нужно три кристалла");return;}gems-=3;power++;note("Сила чар  +1");dirty=true;sfx=3;}
        }
        if(a==DRINK&&(screen==Screen.BAG||screen==Screen.PLAY)){
            if(potions==0||health>=100){note(potions==0?"Зелья закончились":"Здоровье полное");return;}
            potions--;health=Math.min(100,health+45);sfx=3;note("Зелье исцеления");dirty=true;return;
        }
        if(screen!=Screen.PLAY)return;
        switch(a){
            case JUMP:if(y<=ground(x,z)+.02f&&dy<=0)dy=6.1f;break;
            case TAKE:interact();break;
            case WARD:if(wardCd<=0&&mana>=25){mana-=25;ward=4;wardCd=9;burst(x,y+1,z,0x68f7ff);sfx=2;}
                else if(mana<25)note("Нужно 25 маны");break;
            case CAST:
                if(castCd>0)return;
                if(mana<12){note("Нужно 12 маны");return;}
                for(Bolt b:bolts)if(b.life<=0){
                    b.target=null;float best=16;
                    for(Fox f:foxes)if(f.hp>0){
                        float d=len(f.x-x,f.z-z);
                        if(d<best&&((f.x-x)*sin(yaw)-(f.z-z)*cos(yaw)>.2f*d||d<4)){
                            best=d;b.target=f;
                        }
                    }
                    facing=b.target==null?PI-yaw:(float)Math.atan2(b.target.x-x,b.target.z-z);
                    b.x=x;b.y=y+1.1f;b.z=z;b.vx=sin(facing)*18;b.vz=cos(facing)*18;b.vy=0;b.life=1.05f;
                    mana-=12;cast=.45f;castCd=.58f;sfx=1;
                    for(float[] p:crates)if(len(p[0]-x,p[1]-z)<3){p[2]=6*(p[0]-x);p[3]=6*(p[1]-z);}
                    break;
                }
        }
    }
    void burst(float a,float b,float c,int color){
        for(int i=0;i<22;i++){
            Spark p=sparks[particle++%sparks.length];p.x=a;p.y=b;p.z=c;p.color=color;
            p.life=.38f+.03f*(i%9);p.vx=sin(i*2.4)*2;p.vz=cos(i*2.4)*2;p.vy=.6f+(i%7)*.5f;
        }
    }
    void advance(float dt){
        skyTime+=dt;hintTime-=dt;
        if(screen!=Screen.PLAY)return;
        accum+=Math.min(.15f,dt);
        while(accum>=STEP){tick();accum-=STEP;}
    }
    private void tick(){
        float dt=STEP;time+=dt;day=(day+dt/30)%24;weatherTimer-=dt;
        if(weatherTimer<=0){weather=(weather+1)%WEATHER.length;weatherTimer=weather==2?50:90;}
        ward-=dt;wardCd-=dt;castCd-=dt;hit-=dt;cast-=dt;reach-=dt;landed-=dt;
        mana=Math.min(100,mana+dt*5);
        boolean running=sprint||autoRun;
        float speed=(running?6:3.3f),vx=stickX*cos(yaw)+stickY*sin(yaw),vz=stickX*sin(yaw)-stickY*cos(yaw);
        float nx=x+vx*speed*dt,nz=z+vz*speed*dt;
        if(!world.blocked(nx,z,.32f))x=nx;
        if(!world.blocked(x,nz,.32f))z=nz;
        stepCrates(dt);
        float movement=len(vx,vz);
        if(movement>.02f&&cast<=0)facing=turn(facing,(float)Math.atan2(vx,vz),dt*14);
        pace+=(movement*(running?1.35f:1)-pace)*.17f;stride+=movement*speed*dt*(running?2.45f:3.25f);
        dy-=dt*16;y+=dy*dt;float floor=ground(x,z);
        if(y<=floor){if(dy<-3)landed=.23f;y=floor;dy=0;}
        if(waypoint&&len(wx-x,wz-z)<2){waypoint=false;note("Отметка достигнута");}
        for(int i=0;i<world.sites.size();i++){
            Site p=world.sites.get(i);
            if(p.type!=PERSON)continue;
            float phase=time*.34f+p.id;
            if(len(x-p.x,z-p.z)<2.6f){p.heading=turn(p.heading,(float)Math.atan2(x-p.x,z-p.z),.075f);p.walk=0;}
            else if(p.id!=1&&day>6&&day<22){
                float a=p.homeX+1.35f*sin(phase),b=p.homeZ+.82f*cos(phase);
                float dist=len(a-p.x,b-p.z);
                p.walk=Math.min(1,dist*50);
                if(dist>.002f&&!world.blocked(a,b,.24f)){
                    p.heading=turn(p.heading,(float)Math.atan2(a-p.x,b-p.z),.09f);
                    p.x+=(a-p.x)*Math.min(1,.018f/dist);p.z+=(b-p.z)*Math.min(1,.018f/dist);
                }
            }else p.walk=0;
        }
        updateFocus();fight(dt);
        for(Spark p:sparks)if(p.life>0){
            p.life-=dt;p.x+=p.vx*dt;p.z+=p.vz*dt;p.y+=p.vy*dt;p.vy-=dt*6;
        }
    }
    private void stepCrates(float dt){
        for(float[] c:crates){
            float dx=c[0]-x,dz=c[1]-z,d=len(dx,dz);
            if(d<.86f&&d>.001f&&y<ground(x,z)+.85f){
                c[2]+=dx/d*(.86f-d)*5;c[3]+=dz/d*(.86f-d)*5;
                float px=c[0]-dx/d*.86f,pz=c[1]-dz/d*.86f;
                if(!world.blocked(px,pz,.32f)){x=px;z=pz;}
            }
            float a=c[0]+c[2]*dt,b=c[1]+c[3]*dt;
            if(!world.blocked(a,b,.52f)){c[0]=a;c[1]=b;}else{c[2]*=-.24f;c[3]*=-.24f;}
            c[2]*=.91f;c[3]*=.91f;
        }
    }
    private void fight(float dt){
        for(Bolt b:bolts)if(b.life>0){
            b.life-=dt;Fox f=b.target;
            if(f!=null&&f.hp>0){
                float dx=f.x-b.x,dz=f.z-b.z,h=ground(f.x,f.z)+.68f-b.y;
                float d=Math.max(.01f,len(len(dx,dz),h));
                if(d<.63f){
                    f.hp-=damage();f.hurt=.23f;b.life=0;burst(b.x,b.y,b.z,0xffaa47);sfx=4;
                    if(f.hp<=0){f.wait=90;gold+=9;gems++;note("Лиса тумана  ·  +9 монет   +1 кристалл");reward(38);}
                    continue;
                }
                b.vx=18*dx/d;b.vy=18*h/d;b.vz=18*dz/d;
            }
            b.x+=b.vx*dt;b.z+=b.vz*dt;b.y+=b.vy*dt;
            if(b.y<land(b.x,b.z)||obscured(b.x,b.y,b.z)){b.life=0;burst(b.x,b.y,b.z,0xffbc53);}
        }
        for(Fox f:foxes){
            f.wait-=dt;f.hurt-=dt;
            if(f.hp<=0){
                if(f.wait<=0){f.hp=70;f.x=f.homeX;f.z=f.homeZ;f.wind=0;}
                continue;
            }
            float d=len(f.x-x,f.z-z);if(d>28)continue;
            boolean angry=d<10||f.hp<70;
            float tx=angry?x:f.homeX+sin(time*.43+f.homeZ)*2,tz=angry?z:f.homeZ+cos(time*.43+f.homeZ)*2;
            f.angle=(float)Math.atan2(tx-f.x,tz-f.z);f.speed=0;
            if(f.wind>0){
                f.wind-=dt;
                if(f.wind<=0){
                    f.wait=1.25f;
                    if(d<2.35f&&y-ground(x,z)<.85f&&hit<=0){
                        if(ward>0){burst(x,y+.8f,z,0x78edff);sfx=2;}
                        else {health-=15;hit=.58f;sfx=4;dirty=true;}
                    }
                }
            }else if(d<1.6f&&f.wait<=0)f.wind=.75f;
            else if(d>1.3f&&len(tx-f.x,tz-f.z)>.1f){
                f.speed=angry?2.35f:.89f;
                float a=f.x+sin(f.angle)*f.speed*dt,b=f.z+cos(f.angle)*f.speed*dt;
                if(!world.blocked(a,f.z,.32f))f.x=a;
                if(!world.blocked(f.x,b,.32f))f.z=b;
            }
        }
        if(health<=0){x=0;z=13;y=ground(x,z);dy=0;health=mana=100;ward=5;gold=Math.max(0,gold-5);note("Возвращение к мосту  ·  потеряно до 5 монет");updateFocus();}
    }
    boolean obscured(float x,float y,float z){
        for(int i=0;i<world.blocks.size();i++){
            Block b=world.blocks.get(i);
            if(b.has(x,z,.13f)&&y<ground(b.x,b.z)+b.h)return true;
        }
        return false;
    }
}
