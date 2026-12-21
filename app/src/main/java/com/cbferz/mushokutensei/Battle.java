package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Grimoire.*;
import static com.cbferz.mushokutensei.Game.*;
import static com.cbferz.mushokutensei.Valley.*;

/** Effects share one clock, one set of targets and the player's existing mana pool. */
final class Battle {
    static final String[] STYLES={"Бог Меча","Бог Воды","Бог Севера"};
    static final String[] STYLE_INFO={"Три удара подряд. Третий сильнее вдвое.",
        "Парируй в момент атаки, чтобы ответить ударом.","Брось клинок вдаль и оглуши противника."};
    static final String[] FOES={"Лиса тумана","Ядовитая лиса","Дух инея","Страж пепла"};
    static final int[] FUR={0x49365d,0x36694d,0x417cb2,0xa53c29};
    static final class Zone {
        float x,z,angle,r,life,pulse,power;Spell spell;
        boolean round(){return spell.id==20||spell.id==33||spell.id==61;}
        boolean blocks(float a,float b){
            if(life<=0||spell.form!=Form.WALL)return false;
            float dx=a-x,dz=b-z;
            if(round())return Math.abs(len(dx,dz)-r)<.29f;
            return Math.abs(dx*cos(angle)-dz*sin(angle))<r&&Math.abs(dx*sin(angle)+dz*cos(angle))<.32f;
        }
    }
    static final class Ray {
        float x,y,z,u,v,w,life;int color;
    }
    private final Game g;
    final int[] practice=new int[SCHOOL.length], slots={0,13,14,35};
    final Zone[] zones=new Zone[8];
    final Ray[] rays=new Ray[20];
    float mirror,spirits,spiritBeat,spiritPower,echoDelay,echoX,echoZ,echoPower,precision;
    int spiritIndex;
    int active,page,cursor,style,chain,lastId,pet=-1,ally=-1;
    int lessonMask,previousSchool=-1,melds;
    float combineLeft,cooldownLength=1;
    // Indexed by the two elemental schools. The six pairs work in either order.
    static final int[][] PAIRS={{-1,71,73,72},{71,-1,70,74},{73,70,-1,19},{72,74,19,-1}};
    float drink,stamina=100,roll,rollCd,rollX,rollZ,slash,slashCd,combo,parry,thrown;
    float haste,armor,reflect,bless,regen,regenRate,surge,revive,immune,poison,scorch,chill,eye,stop;
    float summon,petCd,petX,petY,petZ,allyCd,anchorX,anchorZ,storm,stormCd,stormX,stormZ;
    float sealX,sealZ,sealR,sealTime,sealAngle,stormPower,castElevation;
    boolean marked,swords,mixes;
    private int rayHead,zoneHead;
    Battle(Game game){
        g=game;
        for(int i=0;i<zones.length;i++)zones[i]=new Zone();
        for(int i=0;i<rays.length;i++)rays[i]=new Ray();
    }
    Spell current(){return g.j.forge.slot==active?g.j.forge.spell:ALL[slots[active]];}
    int rank(int school){
        int r=0;
        while(r<6&&practice[school]>=THRESHOLD[r+1])r++;
        return r;
    }
    int cost(Spell s){return Math.max(1,s.cost-rank(s.school));}
    void open(){
        mixes=swords=false;cursor=current().id;page=current().school;g.show(Screen.BOOK);
    }
    void equip(int slot){
        assign(slot,cursor);switchSlot(slot);
        g.show(Screen.PLAY);g.note(current().name);
    }
    void assign(int slot,int id){
        if(g.j.forge.slot==slot)g.j.forge.slot=-1;
        int prev=slots[slot];
        for(int i=0;i<slots.length;i++)if(slots[i]==id)slots[i]=prev;
        slots[slot]=id;
    }
    void prepare(int first,int second){
        assign(0,first*7);assign(1,second*7);switchSlot(0);
        previousSchool=-1;combineLeft=0;
        g.show(Screen.PLAY);g.note("I  +  II    ·    "+ALL[PAIRS[first][second]].name);
    }
    void switchSlot(int slot){
        g.aim.cancel();active=slot;g.dirty=true;
    }
    void practice(int school,int points){
        int before=rank(school);practice[school]=Math.min(99999,practice[school]+points);
        if(rank(school)>before)g.note(SCHOOL[school]+"  ·  "+RANK[rank(school)]);
        g.dirty=true;
    }
    Fox nearest(float x,float z,float range,boolean front){
        Fox best=null;
        for(Fox f:g.foxes)if(f.hp>0){
            float dx=f.x-x,dz=f.z-z,d=len(dx,dz);
            if(d>=range||front&&d>3.1f&&dx*sin(g.yaw)-dz*cos(g.yaw)<d*.24f)continue;
            if(!clear(x,z,f.x,f.z))continue;
            range=d;best=f;
        }return best;
    }
    boolean clear(float x,float z,float u,float v){
        int n=(int)(len(x-u,z-v)*2.5f);
        for(int i=1;i<n;i++){
            float a=x+(u-x)*i/n,b=z+(v-z)*i/n;
            if(g.obscured(a,g.floor(a,b)+1.28f,b))return false;
        }
        return true;
    }
    void ray(float x,float y,float z,float u,float v,float w,int color){
        Ray r=rays[rayHead++%rays.length];r.x=x;r.y=y;r.z=z;r.u=u;r.v=v;r.w=w;r.color=color;r.life=.34f;
    }
    void teleport(float x,float z){
        g.burst(g.x,g.y+.3f,g.z,0xcb98ff);g.motion.reset();g.x=x;g.z=z;g.y=g.floor(x,z);g.dy=0;
        roll=0;g.ward=Math.max(g.ward,1);g.burst(x,g.y+.3f,z,0xcb98ff);g.updateFocus();
    }
    void combine(Spell s,float x,float z,float a){
        if(s.school>WIND)return;
        int id=combineLeft>0&&previousSchool>=0?PAIRS[previousSchool][s.school]:-1;
        if(id>=0){
            Spell comboSpell=ALL[id];
            if(id==70||id==73||id==19)zone(comboSpell,x,z,3.8f,5,comboSpell.strength*.64f,a);
            else area(comboSpell,x,z,3.7f,comboSpell.strength*.7f,false);
            ray(g.x,g.y+1,g.z,x,g.floor(x,z)+.1f,z,comboSpell.color);
            g.note("Слияние   ·   "+comboSpell.name);
            melds++;previousSchool=-1;combineLeft=0;
        }else{previousSchool=s.school;combineLeft=3.25f;}
    }
    void cast(float amp){
        Spell s=current();Aim aim=g.aim;
        float charge=aim.held?aim.charge():0;
        int price=aim.held?aim.price():cost(s);
        if(g.blade.held||g.castCd>0||roll>0||slash>.16f)return;
        if(g.mana<price){g.note("Нужно маны  ·  "+price);return;}
        boolean freeAim=aim.held&&aim.aimed()&&(aim.manual||aim.time>.16f);
        if(freeAim)aim.trace();
        Fox target=freeAim?null:nearest(g.x,g.z,19,true);
        float a=target==null?PI-g.yaw:(float)Math.atan2(target.x-g.x,target.z-g.z);
        float tx=target==null?g.x+sin(a)*6:target.x,tz=target==null?g.z+cos(a)*6:target.z;
        float pitch=freeAim?aim.elevation:0;
        if(freeAim){tx=aim.x;tz=aim.z;}
        if(aim.held&&aim.precise()){
            precision=.58f;amp*=1.24f;g.blade.focus=Math.min(100,g.blade.focus+9);
        }
        float duration=s.seconds*(1+.75f*charge);
        float p=(g.gates.relic==3?1.18f:1)*s.strength*(1+rank(s.school)*.08f)*amp*(g.art.circle?1.6f:1)*(g.art.drain>0?1.5f:1)*(g.realm.academy>=4?1.18f:1);
        if(s.form==Form.SHOT||s.form==Form.SPRAY||s.form==Form.BURST){
            int count=s.form==Form.SPRAY?(int)s.radius:1,free=0;
            for(Bolt b:g.bolts)if(b.life<=0)free++;
            if(free<count)return;
            for(int i=0;i<count;i++){
                float angle=a+(i-(count-1)*.5f)*.155f;
                shoot(s,count==2||i==count/2?target:null,angle,p,pitch,charge,count==2?(i==0?-.44f:.44f):0);
            }
        }
        g.spend(price);g.blade.infuse(s.school,9+4*charge);castElevation=pitch;g.cast=.51f;lastId=s.id;g.sfx=1;
        g.castCd=cooldownLength=.58f+Math.max(0,cost(s)-16)*.013f;g.facing=a;
        sealTime=.68f;sealR=1.5f;sealX=g.x;sealZ=g.z;sealAngle=a;
        practice(s.school,1);g.gates.cast(s.school);
        boolean shot=s.form==Form.SHOT||s.form==Form.SPRAY||s.form==Form.BURST;
        g.fx.emit(s.school+(s.id>=84||aim.precise()?12:0),g.x+.46f*sin(a),g.y+1.14f,g.z+.46f*cos(a),
                  (shot?.78f:1.55f)+charge*.59f,shot?.37f:.78f);
        if(s.form==Form.FIELD||s.form==Form.CHAIN||s.form==Form.WEATHER)
            g.fx.emit(s.school,tx,g.floor(tx,tz)+.78f,tz,2.4f+charge,.93f);
        if(g.j.area==0)for(float[] box:g.crates)if(len(box[0]-g.x,box[1]-g.z)<3&&s.school<=WIND){
            box[2]=6*(box[0]-g.x);box[3]=6*(box[1]-g.z);
        }
        switch(s.form){
            case SWEEP:case NOVA:case GRAVITY:
                if(s.id==47)cleanse(s,duration);
                area(s,g.x,g.z,s.radius,p,s.form==Form.SWEEP);
                sealR=s.radius;break;
            case FIELD:
                if(s.id==27){tx=g.x;tz=g.z;}
                zone(s,tx,tz,s.radius,duration,p,a);break;
            case WALL:
                if(s.id==20||s.id==33||s.id==61){
                    zone(s,g.x,g.z,s.radius,duration,p,a);
                    if(s.id==61)g.ward=Math.max(g.ward,duration);
                    if(p>0)area(s,g.x,g.z,s.radius,p,false);
                }else zone(s,freeAim?tx:g.x+sin(a)*2.35f,freeAim?tz:g.z+cos(a)*2.35f,s.radius,duration,p,a);
                break;
            case WEATHER:
                g.weather=s.school==WATER?2:1;g.weatherTimer=duration;
                if(s.id==13){stormPower=p;storm=4.95f;stormCd=0;stormX=tx;stormZ=tz;}
                else if(s.id==19)zone(s,tx,tz,s.radius,7,p,a);
                else area(s,tx,tz,s.radius,p,false);
                break;
            case CHAIN:
                int n=(int)s.radius;
                float px=g.x,py=g.y+Aim.HEIGHT,pz=g.z;
                for(Fox f:g.foxes)f.linked=false;
                for(int i=0;i<n;i++){
                    Fox best=null;float d=i==0?Aim.RANGE:10;
                    for(Fox f:g.foxes)if(f.hp>0&&!f.linked){
                        if(i==0&&freeAim&&aim.hit!=f)continue;
                        float range=len(f.x-px,f.z-pz);
                        if(range<d&&clear(px,pz,f.x,f.z)){best=f;d=range;}
                    }
                    if(best==null){
                        if(i==0)ray(px,py,pz,tx,freeAim?aim.y:g.floor(tx,tz),tz,s.color);
                        break;
                    }
                    float h=g.centre(best);
                    ray(px,py,pz,best.x,h,best.z,s.color);
                    ray(best.x,h+8,best.z,best.x,h,best.z,s.color);
                    best.linked=true;impact(best,s,p);
                    px=best.x;py=h;pz=best.z;
                }break;
            case HEAL:
                if(s.id==89){
                    stamina=Math.min(100,stamina+44*amp);
                    if(g.health+s.strength*amp>100)g.ward=Math.max(g.ward,duration);
                }
                heal(s.strength*amp);if(s.id==39)stamina=100;if(s.id==40)g.ward=Math.max(g.ward,4);break;
            case REGEN:
                if(s.school==CLEANSE)cleanse(s,duration);regen=duration;regenRate=s.strength*amp;break;
            case PURIFY:cleanse(s,duration);heal(s.strength*amp);break;
            case SHIELD:
                g.ward=Math.max(g.ward,duration);
                if(s.id==10)scorch=0;
                if(s.id==58||s.id==92)reflect=duration;
                if(s.id==92)mirror=duration;
                if(s.id==62){regen=duration;regenRate=4;}
                break;
            case BLESS:
                if(s.id==93){spirits=duration;spiritBeat=0;spiritPower=p;spiritIndex=0;}
                if(s.id==25)haste=duration;
                if(s.id==41)revive=duration;
                if(s.id==54)bless=duration;
                if(s.id==59)armor=duration;
                if(s.id==82)surge=duration;
                break;
            case FAMILIAR:pet=s.id-63;summon=duration;petCd=0;break;
            case BLINK:
                if(s.id==87){
                    g.blade.step(a,4.2f+1.6f*charge);g.blade.grace=.23f;g.motion.reset();
                    g.fx.emit(WIND,g.x,g.y+.8f,g.z,s.radius,.65f);
                    area(s,g.x,g.z,s.radius,p,false);break;
                }
                for(int i=0;i<(int)(30+charge*15);i++){
                    float u=g.x+sin(a)*.2f,v=g.z+cos(a)*.2f;
                    if(g.blocked(u,v,.32f))break;
                    g.x=u;g.z=v;
                }
                g.y=g.floor(g.x,g.z);g.dy=8+charge*3;break;
            case MARK:if(g.j.area!=0){g.ward=6;g.note("Полевой барьер");break;}anchorX=g.x;anchorZ=g.z;marked=true;g.ward=Math.max(g.ward,charge*4);g.note("Круг возвращения начертан");break;
            case RECALL:if(g.j.area!=0){g.j.go(0);return;}teleport(marked?anchorX:0,marked?anchorZ:13);g.ward=Math.max(g.ward,1+charge*4);break;
            case DISRUPT:
                for(Fox f:g.foxes)if(f.hp>0&&len(f.x-g.x,f.z-g.z)<s.radius){
                    interrupt(f,duration);ray(g.x,g.y+1,g.z,f.x,g.floor(f.x,f.z)+.6f,f.z,s.color);
                }
                if(s.id==90)cleanse(s,duration);
                if(s.id==77){poison=chill=scorch=0;}
                break;
            case EYE:if(s.id==83)stop=duration;else eye=duration;break;
            default:break;
        }
        combine(s,tx,tz,a);g.art.cast(s,charge,tx,tz);
        if(s.school>=CURE&&s.school!=HOLY)g.burst(g.x,g.y+.35f,g.z,s.color);
    }
    void heal(float amount){g.health=Math.min(100,g.health+amount);}
    void cleanse(Spell s){cleanse(s,s.seconds);}
    void cleanse(Spell s,float duration){
        if(s.id!=44)poison=0;
        if(s.id!=42&&s.id!=43)chill=scorch=0;
        immune=Math.max(immune,duration);
    }
    void shoot(Spell s,Fox target,float a,float power,float pitch,float charge,float offset){
        for(Bolt b:g.bolts)if(b.life<=0){
            b.x=g.x+cos(a)*offset;b.y=g.y+Aim.HEIGHT;b.charge=charge;b.z=g.z-sin(a)*offset;b.target=target;b.spell=s;b.power=power;
            b.speed=s.id==8?32:s.school==EARTH?25:18;
            b.size=0;b.coat=-1;b.spin=0;b.guided=false;
            if(s==g.j.forge.spell)g.j.forge.apply(b);
            b.vx=sin(a)*cos(pitch)*b.speed;b.vy=sin(pitch)*b.speed;
            b.vz=cos(a)*cos(pitch)*b.speed;b.life=Aim.RANGE/b.speed;return;
        }
    }
    void zone(Spell s,float x,float z,float radius,float life,float power,float a){
        Zone q=zones[zoneHead++%zones.length];q.spell=s;q.x=x;q.z=z;q.r=radius;q.life=life;q.pulse=0;q.power=power;q.angle=a;
    }
    boolean wall(float x,float z){for(Zone q:zones)if(q.blocks(x,z))return true;return false;}
    void interrupt(Fox f,float seconds){if(g.duel.here())g.duel.wind=0;f.wind=f.ritual=0;f.wait=Math.max(.7f,f.wait);f.freeze=Math.max(f.freeze,seconds);}
    void push(Fox f,float x,float z,float force){
        float d=Math.max(.1f,len(f.x-x,f.z-z));
        f.kx=(f.x-x)/d*force;f.kz=(f.z-z)/d*force;
    }
    void damage(Fox f,float amount,int color){
        if(f.hp<=0||g.j.area==Reign.SIEGE&&f==g.foxes[0]&&g.realm.gate>0)return;
        if(amount>4){
            g.blade.lastTime=.69f;g.blade.lastDamage=Math.round(amount);g.blade.lastColor=color;
        }
        f.hp-=amount;f.hurt=.21f;
        if(amount>4)g.burst(f.x,g.floor(f.x,f.z)+.65f,f.z,color);
        if(f.hp<=0){
            f.wait=90;f.wind=0;f.resetStatus();
            if(g.j.area==Reign.COLLEGE){g.realm.killed(f);return;}
            g.gold+=9;g.gems++;
            g.note(g.j.foe(f)+"  ·  +9 монет   +1 кристалл");g.reward(f.species==3?62:38);g.j.kill(f);
        }
    }
    void area(Spell s,float x,float z,float radius,float power,boolean cone){
        for(Fox f:g.foxes)if(f.hp>0){
            float dx=f.x-x,dz=f.z-z,d=len(dx,dz);
            if(d>radius||cone&&dx*sin(g.facing)+dz*cos(g.facing)<.2f*d)continue;
            if(cone&&Math.abs((g.centre(f)-g.y-Aim.HEIGHT)*cos(castElevation)-d*sin(castElevation))>.9f+.25f*d)continue;
            if(clear(x,z,f.x,f.z))impact(f,s,power);
        }
        g.burst(x,g.floor(x,z)+.3f,z,s.color);
    }
    void impact(Fox f,Spell s,float p){
        if(f.hp<=0)return;
        if(g.j.area==Reign.CRYPT&&g.realm.monster==2&&f==g.foxes[0]&&p<1.6f){f.hp=Math.min(f.maxHp(),f.hp+8);return;}
        boolean wet=f.wet>0||g.weather==2||g.realm.storm>0||g.realm.wet(f.x,f.z)&&g.realm.freeze<=0;
        if(s.school==FIRE||s.id==72||s.id==73||s.id==76){
            if(wet){p*=1.24f;f.wet=0;interrupt(f,.52f);}
            f.burn=Math.max(f.burn,Math.min(5,s.seconds));
        }
        if(s.school==WATER){f.burn=0;f.wet=6;}
        if(s.id==8||s.id==22)interrupt(f,s.seconds<1?s.seconds:.36f);
        if(s.id==9||s.school==WIND&&s.form!=Form.FIELD)push(f,g.x,g.z,s.id==23?18:12);
        if(s.id==18||s.id==52||s.id==71)interrupt(f,s.seconds);
        if(s.id==19||s.id==70)f.slow=1.3f;
        if(s.id==32||s.id==75||s.id==13){
            if(wet||s.id==75)p*=2;
            interrupt(f,.7f);f.wet=0;
        }else if(s.school==FROST||s.id==74){
            if(s.id==30&&f.freeze>0)p*=1.75f;
            interrupt(f,(s.id==31?.95f:s.seconds)*(wet?1.55f:1));f.burn=0;f.wet=0;
        }
        if(s.school==HOLY&&f.species==2)p*=2;
        if(s.id==81){push(f,g.x,g.z,-17);f.slow=2;}
        if(s.id==85)heal(5);
        if(p>0&&s.id!=86)g.blade.pressure(f,Math.min(26,p*9));
        if(s.id==86){f.slow=1.5f;g.blade.pressure(f,28);}
        if(s.id==91)f.mark=6;
        if(s.id==94){p+=.89f*((f.wet>0?1:0)+(f.burn>0?1:0)+(f.freeze>0?1:0));f.wet=f.burn=f.freeze=0;}
        damage(f,g.damage()*p,s.color);
    }
    // Opposed crafted elements disperse at contact, including during a slow shot.
    boolean clash(Bolt b){
        for(Bolt other:g.bolts)if(other!=b&&other.life>0&&other.spell.school!=b.spell.school){
            float d=len(len(b.x-other.x,b.z-other.z),b.y-other.y);
            if(d>b.size+Math.max(.16f,other.size))continue;
            other.life=0;g.burst(b.x,b.y,b.z,other.spell.color);
            area(b.spell,b.x,b.z,2.5f,.5f*(b.power+other.power),false);
            return true;
        }
        return false;
    }
    void projectiles(float dt){
        for(Bolt b:g.bolts)if(b.life>0){
            b.life-=dt;
            if(b.guided&&(b.target==null||b.target.hp<=0))b.target=nearest(b.x,b.z,10,false);
            Fox f=b.target;
            if(f!=null&&f.hp>0){
                float dx=f.x-b.x,dz=f.z-b.z,h=g.centre(f)-b.y;
                float d=Math.max(.01f,len(len(dx,dz),h));
                b.vx=b.speed*dx/d;b.vy=b.speed*h/d;b.vz=b.speed*dz/d;
            }
            float travel=Math.min(dt,Math.max(0,b.life+dt));
            int steps=Math.max(1,(int)Math.ceil(b.speed*travel/.2f));
            Fox contact=null;
            boolean blocked=false;
            for(int i=0;i<steps;i++){
                b.x+=b.vx*travel/steps;b.z+=b.vz*travel/steps;b.y+=b.vy*travel/steps;
                blocked=b.y<=g.floor(b.x,b.z)||g.obscured(b.x,b.y,b.z);
                if(blocked)break;
                int crystal=g.aim.targetAt(b.x,b.y,b.z);
                if(crystal>=0){g.aim.shatter(crystal);blocked=true;break;}
                if(b.size>0&&clash(b)){blocked=true;break;}
                for(Fox m:g.foxes)if(g.aim.contact(m,b.x,b.y,b.z)){contact=m;break;}
                if(contact!=null)break;
            }
            if(contact!=null||b.life<=0||blocked){
                b.life=0;
                g.fx.emit(b.spell.school+(b.spell.id>=84?12:0),b.x,Math.max(b.y,g.floor(b.x,b.z)+.49f),b.z,
                          (b.spell.form==Form.BURST?2.16f:1.29f)+b.charge*1.41f,.59f+b.charge*.26f);
                g.realm.terrain(b.spell.school,b.x,b.z,b.charge);
                if(contact!=null&&g.j.area==Reign.COLLEGE&&g.realm.exam==0&&b.charge>=.45f)g.realm.pass();
                if(b.spell.form==Form.BURST||b.spell.school==EARTH&&b.charge>.35f){
                    if(b.y<g.floor(b.x,b.z)+1.5f||blocked)g.j.crater(b.x,b.z,1.8f+3*b.charge+b.size*4);
                }
                if(contact!=null){
                    if(b.spin>0)push(contact,g.x,g.z,b.spin*2);
                    if(b.coat>=0)impact(contact,ALL[b.coat*7],.34f);
                }
                if(b.spell.form==Form.BURST){
                    if(b.spell.id==84&&b.y<g.floor(b.x,b.z)+2.5f)
                        zone(ALL[4],b.x,b.z,3,4,b.power*.21f,0);
                    if(b.spell.id==95){echoDelay=.66f;echoX=b.x;echoZ=b.z;echoPower=b.power*.72f;}
                    float r=b.spell.radius*(1+b.charge*.35f);
                    for(Fox m:g.foxes)if(m.hp>0&&len(len(m.x-b.x,m.z-b.z),g.centre(m)-b.y)<=r
                            &&clear(b.x,b.z,m.x,m.z))impact(m,b.spell,b.power);
                    g.burst(b.x,b.y,b.z,b.spell.color);
                }
                else if(contact!=null)impact(contact,b.spell,b.power);
                else g.burst(b.x,b.y,b.z,b.spell.color);
                if(contact!=null)g.sfx=4;
            }
        }
    }
    void dodge(){
        if(stamina<22||rollCd>0||g.y>g.floor(g.x,g.z)+.1f)return;
        float a=len(g.stickX,g.stickY)>.15f?(float)Math.atan2(g.stickX,g.stickY)+g.yaw:g.yaw;
        rollX=sin(a);rollZ=-cos(a);g.facing=PI-a;roll=.48f;rollCd=.86f;
        stamina-=22;slash=0;g.blade.cancel();g.aim.cancel();g.sfx=2;
    }
    void strike(){
        float cost=style==2?23:style==1?16:12;
        if(slashCd>0||stamina<cost||roll>0||g.cast>.26f)return;
        g.aim.cancel();stamina-=cost;chain=combo>0?(chain+1)%3:0;combo=1.1f;
        slash=.39f;slashCd=style==0?.36f:style==1?.66f:.73f;
        g.facing=PI-g.yaw;g.sfx=8;
        g.art.move(0);slashCd*=Arts.SPEED[g.art.weapon];
        Fox target=nearest(g.x,g.z,g.art.weapon==6?24:style==2?12:g.art.reach()+.36f,true);
        if(target!=null)g.facing=(float)Math.atan2(target.x-g.x,target.z-g.z);
        float atk=g.blade.attack();
        if(g.art.weapon==6){
            if(target!=null){ray(g.x,g.y+1,g.z,target.x,g.centre(target),target.z,0xffe6aa);g.blade.hit(target,atk,false);}
            else ray(g.x,g.y+1,g.z,g.x+sin(g.facing)*24,g.y+1,g.z+cos(g.facing)*24,0xffe6aa);
            return;
        }
        if(style==1)parry=.48f;
        if(style==2){
            thrown=.52f;
            if(target!=null){interrupt(target,1);g.blade.hit(target,atk*1.6f,false);}
            return;
        }
        for(Fox f:g.foxes)if(f.hp>0){
            float dx=f.x-g.x,dz=f.z-g.z;
            if(Math.abs(g.centre(f)-g.y-1)>2.6f||len(dx,dz)>g.art.reach()||dx*sin(g.facing)+dz*cos(g.facing)<0||!clear(g.x,g.z,f.x,f.z))continue;
            g.blade.hit(f,atk*(style==1?.7f:chain==2?2:1),false);
            if(style==0&&chain==2){push(f,g.x,g.z,8);interrupt(f,.46f);}
        }
    }
    boolean ranged(Fox f,float d,float dt){
        if(f.species<2)return false;
        if(f.ritual>0){
            f.ritual-=dt;
            if(f.ritual<=0){
                f.wait=3.4f;
                int color=f.species==2?0x77deff:0xff9254;
                ray(f.x,g.centre(f),f.z,f.aimX,f.aimY,f.aimZ,color);
                g.burst(f.aimX,f.aimY+.3f,f.aimZ,color);
                if(Math.abs(g.y-f.aimY)<1.86f&&len(g.x-f.aimX,g.z-f.aimZ)<1.86f&&g.hit<=0&&!wall(g.x,g.z))incoming(f);
            }
            return true;
        }
        if(f.wait<=0&&d>(g.j.boss(f)?0:3)&&d<(g.j.boss(f)?18:10)&&clear(f.x,f.z,g.x,g.z)){
            f.aimX=g.x;f.aimY=g.y;f.aimZ=g.z;f.ritual=1.36f;return true;
        }
        return false;
    }
    void incoming(Fox f){
        if(g.blade.defend(f))return;
        for(Zone q:zones)if(q.life>0&&q.spell.form==Form.WALL){
            for(int i=1;i<=21;i++)if(q.blocks(f.x+(g.x-f.x)*i/22,f.z+(g.z-f.z)*i/22))return;
        }
        if(parry>0||g.ward>0){
            g.fx.emit(GUARD,g.x,g.y+1,g.z,1.51f,.44f);
            if(mirror>0)g.blade.focus=Math.min(100,g.blade.focus+23);
            if(parry>0||reflect>0){damage(f,parry>0?48:32,0x91f5ff);push(f,g.x,g.z,12);}
            g.burst(g.x,g.y+.8f,g.z,0x78edff);g.sfx=2;return;
        }
        g.health-=(g.gates.here()&&g.gates.hard?1.25f:1)*(f.species==3?23:15)*(armor>0?.5f:1)*(1-g.art.gear*.07f);g.hit=.58f;g.sfx=4;g.dirty=true;
        if(immune<=0){
            if(f.species==1)poison=7;
            if(f.species==2)chill=4;
            if(f.species==3)scorch=5;
        }
    }
    void tick(float dt){
        combineLeft-=dt;mirror-=dt;precision-=dt;
        if(echoDelay>0&&(echoDelay-=dt)<=0){
            g.fx.emit(ARCANE,echoX,g.floor(echoX,echoZ)+1,echoZ,3.9f,.77f);
            area(ALL[81],echoX,echoZ,5,echoPower,false);
        }
        if(spirits>0){
            spirits-=dt;spiritBeat-=dt;
            if(spiritBeat<=0){
                spiritBeat=.79f;
                for(int n=0;n<g.foxes.length;n++){
                    Fox f=g.foxes[spiritIndex++%g.foxes.length];
                    if(f.hp<=0||len(f.x-g.x,f.z-g.z)>13||!clear(g.x,g.z,f.x,f.z))continue;
                    float a=3*g.time+TAU*(spiritIndex%3)/3;
                    ray(g.x+cos(a),g.y+1.52f,g.z+sin(a),f.x,g.centre(f),f.z,ALL[93].color);
                    damage(f,g.damage()*spiritPower,ALL[93].color);break;
                }
            }
        }
        for(Ray r:rays)r.life-=dt;
        drink-=dt;sealTime-=dt;parry-=dt;slash-=dt;slashCd-=dt;thrown-=dt;combo-=dt;rollCd-=dt;
        haste-=dt;reflect-=dt;armor-=dt;bless-=dt;surge-=dt;immune-=dt;revive-=dt;
        eye-=dt;stop-=dt;poison-=dt;chill-=dt;scorch-=dt;regen-=dt;
        if(regen>0)heal(dt*regenRate);
        if(poison>0)g.health-=dt*2;
        if(scorch>0)g.health-=dt*3;
        if(roll>0){
            roll-=dt;float d=dt*(6+5*sin(PI*sat(roll/.48f)));
            float x=g.x+rollX*d,z=g.z+rollZ*d;
            if(!g.blocked(x,z,.32f)){g.x=x;g.z=z;g.y=g.floor(x,z);}
        }
        if(roll<=0&&slash<=0&&!g.blade.held)stamina=Math.min(100,stamina+dt*18);
        if(storm>0){
            storm-=dt;stormCd-=dt;
            if(stormCd<=0){
                stormCd=1;
                Fox f=nearest(stormX,stormZ,10,false);
                float x=f==null?stormX+sin(storm*3)*3:f.x,z=f==null?stormZ+cos(storm*3)*3:f.z;
                ray(x,12,z,x,g.floor(x,z),z,0x95dfff);area(ALL[13],x,z,2.4f,stormPower,false);
            }
        }
        for(Zone q:zones)if(q.life>0){
            q.life-=dt;q.pulse-=dt;
            if(q.spell.form==Form.WALL||q.pulse>0)continue;
            q.pulse=.72f;
            if(q.spell.id==27){q.x=g.x;q.z=g.z;}
            area(q.spell,q.x,q.z,q.r,q.power,false);
            if(q.spell.school==WIND)for(Fox f:g.foxes)if(f.hp>0&&len(f.x-q.x,f.z-q.z)<q.r)push(f,q.x,q.z,-6);
            if(q.spell.id==76)ray(q.x+2,12,q.z+2,q.x,g.floor(q.x,q.z),q.z,0xff8938);
        }
        if(summon>0){
            summon-=dt;petCd-=dt;
            float t=g.time*1.96f;
            petX=g.x+cos(t)*1.44f;petY=g.y+1.56f+sin(t*2)*.21f;petZ=g.z+sin(t)*1.44f;
            if(petCd<=0){
                Spell s=ALL[63+pet];petCd=pet==3?.88f:pet==5?5:2;
                if(pet==1){heal(8);ray(petX,petY,petZ,g.x,g.y+1,g.z,0x7aff87);}
                else if(pet==5)g.ward=Math.max(g.ward,2.1f);
                else{
                    Fox f=nearest(g.x,g.z,s.radius,false);
                    if(f!=null){
                        ray(petX,petY,petZ,f.x,g.floor(f.x,f.z)+.6f,f.z,s.color);
                        if(pet==2||pet==4)interrupt(f,pet==4?1.6f:.95f);
                        if(pet==6)area(ALL[0],f.x,f.z,3,27f/g.damage(),false);
                        else damage(f,s.strength,s.color);
                    }
                }
            }
        }
        projectiles(dt);
    }
}
