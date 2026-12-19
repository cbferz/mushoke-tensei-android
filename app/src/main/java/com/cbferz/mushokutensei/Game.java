package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Valley.*;

/** Fixed-step simulation. Mutations from the activity and GL thread use the same lock. */
final class Game {
    enum Screen { TITLE, PLAY, PAUSE, BAG, MAP, DIALOG, SETTINGS, HELP, RESET, BOOK, ATLAS, SUCCESSION, LOAD, CROWNS }
    static final int CAST=1, WARD=2, JUMP=3, TAKE=4, DRINK=5, BREW=6, UPGRADE=7, BUY=8, SELL=9, REST=10, ROLL=11, MELEE=12;
    static final String[] WEATHER={"Ясно","Туман","Дождь","Облачно"};
    static final float STEP=1/60f;
    final Valley world=new Valley();
    final Blade blade=new Blade(this);
    final Duel duel=new Duel(this);
    final Journey j=new Journey(this);
    final Reign realm=new Reign(this);
    final Arts art=new Arts(this);
    final Aim aim=new Aim(this);
    final Battle battle=new Battle(this);
    Screen screen=Screen.TITLE, origin=Screen.TITLE;
    boolean ultra,music=true;
    boolean started,sprint,autoRun,sound=true,detail=true,fast,dirty,waypoint;
    float x,z=13,y,dy,yaw,pitch=.17f,zoom=5.1f,facing=PI,stickX,stickY;
    float day=9.6f,time,skyTime,weatherTimer=95,health=100,mana=100,ward,wardCd,castCd,cast,hit,landed,reach,pace,stride;
    static final int MANA_STEP=25,MAX_MANA=999;
    int spent;
    int capacity(){return j.sandbox?999:Math.min(MAX_MANA,100+spent/MANA_STEP);}
    void spend(int amount){
        if(j.sandbox){mana=capacity();return;}
        int old=capacity();
        mana-=amount;
        spent=Math.min((MAX_MANA-100)*MANA_STEP,spent+amount);
        dirty=true;
        if(capacity()>old)note("Запас маны  +"+(capacity()-old)+"   ·   "+capacity());
    }
    float hintTime,wx,wz,accum;
    int weather,gold=30,xp,herbs,gems,potions=3,power,heard,sfx;
    long taken;
    String hint="";
    Site focus,talking;
    static final class Fox {
        final float homeX,homeZ;
        float x,z,angle,hp=70,wait,wind,hurt,speed,wet,freeze,slow,burn,kx,kz;
        int species,extra;float lift,plate;boolean linked;float ritual,aimX,aimY,aimZ;
        void resetStatus(){ritual=wet=freeze=slow=burn=kx=kz=0;}
        float maxHp(){return 70+species*24+extra;}
        Fox(float[] p){x=homeX=p[0];z=homeZ=p[1];}
    }
    final Pulse fx=new Pulse();
    static final class Bolt {float x,y,z,vx,vy,vz,life,power,speed,charge,size;int spin,coat=-1;boolean guided;Fox target;Grimoire.Spell spell;}
    static final class Spark {float x,y,z,vx,vy,vz,life;int color;}
    Fox[] foxes=new Fox[DENS.length];
    final Bolt[] bolts=new Bolt[16];
    final Spark[] sparks=new Spark[100];
    final float[][] crates={{-3.5f,-10.7f,0,0},{-3.5f,-13.1f,0,0},{6,-18,0,0},{-6,9,0,0}};
    int particle;
    Game(){
        for(int i=0;i<foxes.length;i++){
            Fox f=foxes[i]=new Fox(DENS[i]);f.species=i%4;f.hp=f.maxHp();
        }
        for(int i=0;i<bolts.length;i++)bolts[i]=new Bolt();
        for(int i=0;i<sparks.length;i++)sparks[i]=new Spark();
        y=floor(x,z);updateFocus();
    }
    float floor(float a,float b){return j.floor(a,b);}
    boolean blocked(float a,float b,float r){return j.solid(a,b,r);}
    float centre(Fox f){return floor(f.x,f.z)+.68f+f.lift;}
    int fileRequest;
    int level(){return 1+xp/100;}
    int damage(){return 26+power*7+level()*2+j.staff*4;}
    void show(Screen s){
        if(s==Screen.HELP||s==Screen.SETTINGS)origin=screen;
        blade.cancel();aim.cancel();aim.focus=0;screen=s;stickX=stickY=0;sprint=autoRun=false;hintTime=0;
        if(s==Screen.PLAY){started=true;updateFocus();}
        else if(started)dirty=true;
    }
    void back(){
        switch(screen){
            case PLAY:show(Screen.PAUSE);break;
            case SETTINGS:case HELP:show(origin);break;
            case SUCCESSION:case LOAD:show(Screen.ATLAS);break;
            case RESET:show(Screen.TITLE);break;
            case TITLE:break;
            default:show(Screen.PLAY);
        }
    }
    void note(String s){hint=s;hintTime=2.6f;}
    void reward(int n){int old=level();xp+=n;if(level()!=old){health=100;mana=capacity();note("Новый уровень  ·  "+level());sfx=3;}dirty=true;}
    boolean gone(Site p){return p.bit>=0&&(taken&(1L<<p.bit))!=0;}
    void updateFocus(){
        if(j.area!=0){focus=null;return;}
        float best=2.45f;focus=null;Site partner=null;
        for(int i=0;i<world.sites.size();i++){
            Site p=world.sites.get(i);if(gone(p))continue;
            float d=len(p.x-x,p.z-z);
            if(p.type==PERSON&&p.id==battle.ally){if(d<=2.45f)partner=p;continue;}
            if(d<best){best=d;focus=p;}
        }
        if(focus==null)focus=partner;
    }
    void interact(){
        Site p=focus;if(p==null)return;
        reach=.48f;facing=(float)Math.atan2(p.x-x,p.z-z);
        if(p.type==PERSON||p.type==CAMP){
            talking=p;p.heading=(float)Math.atan2(x-p.x,z-p.z);show(Screen.DIALOG);
            if(p.type==PERSON&&(heard&(1<<p.id))==0){heard|=1<<p.id;reward(10);}
            return;
        }
        taken|=1L<<p.bit;sfx=3;burst(p.x,floor(p.x,p.z)+.6f,p.z,0xffdb73);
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
                health=battle.stamina=100;mana=capacity();battle.scorch=battle.chill=battle.poison=0;day=7.5f;show(Screen.PLAY);note("Силы восстановлены");dirty=true;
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
            potions--;battle.drink=.72f;health=Math.min(100,health+45);sfx=3;note("Зелье исцеления");dirty=true;return;
        }
        if(screen!=Screen.PLAY)return;
        switch(a){
            case JUMP:if(j.free()){j.altitude=Math.min(j.area==Journey.DEEP?9:15,j.altitude+1.5f);break;}if(y<=floor(x,z)+.02f&&dy<=0&&battle.roll<=0)dy=battle.haste>0?8.2f:6.1f;break;
            case TAKE:interact();break;
            case WARD:if(wardCd<=0&&mana>=25){spend(25);ward=4;wardCd=9;burst(x,y+1,z,0x68f7ff);sfx=2;}
                else if(mana<25)note("Нужно 25 маны");break;
            case CAST:battle.cast(1);break;
            case ROLL:if(j.free()){j.altitude=Math.max(0,j.altitude-1.5f);break;}battle.dodge();break;
            case MELEE:battle.strike();break;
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
        float dt=STEP;time+=dt;fx.tick(dt);day=(day+dt/30)%24;weatherTimer-=dt;
        if(weatherTimer<=0){weather=(weather+1)%WEATHER.length;weatherTimer=weather==2?50:90;}
        ward-=dt;wardCd-=dt;castCd-=dt;hit-=dt;cast-=dt;reach-=dt;landed-=dt;
        blade.tick(dt);duel.follow(dt);duel.impact-=dt;duel.fall-=dt;j.tick(dt);aim.tick(dt);battle.tick(dt);realm.tick(dt);art.tick(dt);
        mana=Math.min(capacity(),mana+dt*(battle.surge>0?13:5)*(1+(capacity()-100)*.005f));
        boolean running=sprint||autoRun;
        float speed=j.speed()*(running?6:3.3f)*(battle.haste>0?1.52f:1)*(battle.chill>0?.48f:1);
        if(battle.roll>0)speed=0;else if(blade.held)speed*=.54f;
        if(realm.wet(x,z)&&realm.freeze<=0&&y<.1f)speed*=.55f;
        float vx=stickX*cos(yaw)+stickY*sin(yaw),vz=stickX*sin(yaw)-stickY*cos(yaw);
        float xStart=x,zStart=z;float nx=x+vx*speed*dt,nz=z+vz*speed*dt;
        if(!blocked(nx,z,.32f))x=nx;
        if(!blocked(x,nz,.32f))z=nz;
        if(j.area==0)stepCrates(dt);
        if(j.aerial()&&j.transport==0&&!aim.held)facing=PI-yaw;
        float movement=len(vx,vz);
        if(!(j.aerial()&&j.transport==0)&&!aim.held&&!blade.held&&movement>.02f&&cast<=0&&battle.roll<=0&&battle.slash<=0)facing=turn(facing,(float)Math.atan2(vx,vz),dt*14);
        float travel=len(x-xStart,z-zStart);
        float moving=Math.min(movement,travel/Math.max(.001f,speed*dt));
        pace+=((battle.roll>0?0:moving)*(running?1.35f:1)-pace)*.17f;
        if(battle.roll<=0)stride=(stride+travel*(running?2.92f:3.53f))%TAU;
        if(!j.free()){dy-=dt*16;y+=dy*dt;}float floor=floor(x,z);
        if(y<=floor){if(dy<-3)landed=.23f;y=floor;dy=0;}
        if(waypoint&&len(wx-x,wz-z)<2){waypoint=false;note("Отметка достигнута");}
        if(j.area==0)Guild.update(this,dt);
        updateFocus();fight(dt);
        for(Spark p:sparks)if(p.life>0){
            p.life-=dt;p.x+=p.vx*dt;p.z+=p.vz*dt;p.y+=p.vy*dt;p.vy-=dt*6;
        }
    }
    private void stepCrates(float dt){
        for(float[] c:crates){
            float dx=c[0]-x,dz=c[1]-z,d=len(dx,dz);
            if(d<.86f&&d>.001f&&y<floor(x,z)+.85f){
                c[2]+=dx/d*(.86f-d)*5;c[3]+=dz/d*(.86f-d)*5;
                float px=c[0]-dx/d*.86f,pz=c[1]-dz/d*.86f;
                if(!blocked(px,pz,.32f)){x=px;z=pz;}
            }
            float a=c[0]+c[2]*dt,b=c[1]+c[3]*dt;
            if(!blocked(a,b,.52f)){c[0]=a;c[1]=b;}else{c[2]*=-.24f;c[3]*=-.24f;}
            c[2]*=.91f;c[3]*=.91f;
        }
    }
    private void fight(float dt){
        float enemyDt=battle.stop>0?0:battle.eye>0||j.slow>0?dt*.34f:dt;
        for(Fox f:foxes){
            f.wait-=enemyDt;f.hurt-=dt;
            if(f.hp<=0){
                if(j.area==0&&f.wait<=0){f.hp=f.maxHp();f.x=f.homeX;f.z=f.homeZ;f.wind=0;}
                continue;
            }
            f.wet-=dt;f.slow-=dt;f.freeze-=dt;
            if(f.burn>0){f.burn-=dt;battle.damage(f,dt*4,0xff6826);if(f.hp<=0)continue;}
            if(Math.abs(f.kx)+Math.abs(f.kz)>.02f){
                float ax=f.x+dt*f.kx,az=f.z+dt*f.kz;f.kx*=.91f;f.kz*=.91f;
                if(!blocked(ax,az,.32f)&&!battle.wall(ax,az)){f.x=ax;f.z=az;}
            }
            float d=len(f.x-x,f.z-z);
            if(d>28||enemyDt==0||f.freeze>0){f.speed=0;continue;}
            if(j.area==Reign.COLLEGE&&(realm.exam!=3||realm.passed))continue;
            if(j.area==Reign.SIEGE&&realm.wonSiege)continue;
            if(duel.here()){duel.update(f,d,enemyDt);continue;}
            boolean angry=d<10||f.hp<f.maxHp();
            float tx=angry?x:f.homeX+sin(time*.43+f.homeZ)*2,tz=angry?z:f.homeZ+cos(time*.43+f.homeZ)*2;
            f.angle=(float)Math.atan2(tx-f.x,tz-f.z);f.speed=0;
            if(j.boss(f)){
                if(j.area==Journey.SKY)f.lift=2.2f+1.2f*sin(time*1.6f);
                if(f.hp<f.maxHp()*.48f){f.wait-=enemyDt*.9f;f.speed=3;}
            }
            if(battle.ranged(f,d,enemyDt))continue;
            if(f.wind>0){
                f.wind-=enemyDt;
                if(f.wind<=0){
                    f.wait=1.25f;
                    if(d<2.35f&&battle.clear(f.x,f.z,x,z)&&y-floor(x,z)<.85f&&hit<=0){
                        battle.incoming(f);
                    }
                }
            }else if(d<1.6f&&f.wait<=0)f.wind=.75f;
            else if(d>1.3f&&len(tx-f.x,tz-f.z)>.1f){
                f.speed=(angry?(j.boss(f)&&f.hp<f.maxHp()*.48f?3.7f:2.35f):.89f)*(f.slow>0?.23f:1);
                float a=f.x+sin(f.angle)*f.speed*enemyDt,b=f.z+cos(f.angle)*f.speed*enemyDt;
                if(!blocked(a,f.z,.32f)&&!battle.wall(a,f.z))f.x=a;
                if(!blocked(f.x,b,.32f)&&!battle.wall(f.x,b))f.z=b;
            }
        }
        if(health<=0){
            aim.cancel();blade.travel();battle.poison=battle.scorch=battle.chill=0;battle.roll=0;
            if(battle.revive>0){battle.revive=0;health=80;ward=4;note("Второе сердце");return;}
            if(j.area==Reign.GAOL)realm.escape=true;
            if(j.area!=0)j.go(0);
            x=0;z=13;y=floor(x,z);dy=0;health=100;mana=capacity();ward=5;gold=Math.max(0,gold-5);note("Возвращение к мосту  ·  потеряно до 5 монет");updateFocus();}
    }
    boolean obscured(float x,float y,float z){
        if(j.area!=0)return y<6&&j.solid(x,z,.1f);
        for(int i=0;i<world.blocks.size();i++){
            Block b=world.blocks.get(i);
            if(b.has(x,z,.13f)&&y<floor(b.x,b.z)+b.h)return true;
        }
        return false;
    }
}
