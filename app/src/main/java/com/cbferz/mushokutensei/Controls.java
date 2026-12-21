package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Game.Screen.*;
import static com.cbferz.mushokutensei.Hud.*;
import static com.cbferz.mushokutensei.Math3.*;

/** Each contact owns a role until release. A button can never steal a camera drag. */
final class Controls {
    private int stick=-1,run=-1,look=-1,pinch=-1,magic=-1,sword=-1,strip=-1;
    private float stripStart,stripMid,stripSpace;
    private float oldX,oldY,span;
    void release(Game g){stick=run=look=pinch=magic=sword=strip=-1;g.blade.cancel();g.aim.cancel();g.sprint=g.autoRun=false;g.stickX=g.stickY=0;}
    void up(Game g,int id){
        if(id==strip){
            strip=-1;
            if(g.screen==PLAY&&g.time-stripStart>.5f&&!g.aim.held&&!g.blade.held){release(g);g.battle.open();}
        }
        if(id==sword){sword=-1;g.blade.release();}
        if(id==magic){magic=-1;g.aim.release();}
        if(id==run){run=-1;g.sprint=false;}
        if(id==stick){stick=-1;g.autoRun=false;g.stickX=g.stickY=0;}
        if(id==look){look=pinch=-1;}
        if(id==pinch)pinch=-1;
    }
    void axis(Game g,float x,float y){
        float a=x-154,b=552-y,d=len(a,b);
        float v=sat((d-8)/61)/Math.max(d,1);
        g.autoRun=d>=95;g.stickX=a*v;g.stickY=b*v;
    }
    void move(Game g,int id,float x,float y){
        if(id==strip&&g.screen==PLAY&&y<525&&magic<0&&!g.blade.held){
            strip=-1;magic=id;g.aim.start(x,y);return;
        }
        if(id==strip&&g.screen==PLAY&&y>544){
            int slot=(int)clamp((float)Math.floor((x-stripMid)/stripSpace+2),0,3);
            if(slot!=g.battle.active){g.battle.switchSlot(slot);stripStart=g.time;}
        }
        if(id==sword)g.blade.steer(x,y);
        if(id==magic)g.aim.steer(x,y);
        if(id==stick)axis(g,x,y);
        if(id==look){
            if(pinch<0){
                if(g.duel.here())g.duel.manual=1.5f;
                g.yaw=(g.yaw+(x-oldX)*.005f)%TAU;
                g.pitch=clamp(g.pitch+(y-oldY)*.004f,g.j.free()||g.j.first?-1.35f:-.15f,1.15f);
            }
            oldX=x;oldY=y;
        }
        if(id==pinch){
            float next=len(x-oldX,y-oldY);
            g.zoom=clamp(g.zoom+(span-next)*.015f,2.25f,8.5f);span=next;
        }
    }
    Game down(Game g,Hud ui,int id,float x,float y){
        int action=ui.find(x,y);
        if(action==0){
            if(g.screen!=PLAY)return g;
            if(x<275&&y>430&&stick<0){stick=id;axis(g,x,y);}
            else if(look<0){look=id;oldX=x;oldY=y;}
            else if(pinch<0){pinch=id;span=len(x-oldX,y-oldY);}
            return g;
        }
        Game.Screen prev=g.screen;
        Battle b=g.battle;
        if(g.j.sandbox&&(action==HOME||g.screen==ATLAS&&action==Atlas.ACT+5&&g.j.tab==4)){
            g=Progress.decode(g.j.before);g.show(action==HOME?TITLE:PLAY);g.dirty=true;
            release(g);ui.count=0;return g;
        }
        if(g.screen==GATES||action==GateMenu.OPEN||action==GateMenu.TRACK){
            GateMenu.action(g,action);ui.count=0;release(g);return g;
        }
        if(g.screen==CROWNS){Crowns.action(g,action);ui.count=0;release(g);return g;}
        if(action==Crowns.OPEN){
            if(!g.started){g.j.go(Reign.CITY);g.started=true;}
            g.realm.menu(0);ui.count=0;release(g);return g;
        }
        if(action==Crowns.LEFT_HAND){g.art.offhand();return g;}
        if(g.screen==ATLAS){
            Atlas.action(g,action);ui.count=0;release(g);return g;
        }
        if(action==Atlas.CAST){
            if(g.screen==SUCCESSION)g.j.inherit();
            else if(g.screen==LOAD){g.show(ATLAS);g.fileRequest=4;}
            ui.count=0;return g;
        }
        if(g.screen==BOOK){
            if(action>=Book.PAIR_ID){int pair=action-Book.PAIR_ID;b.prepare(pair/4,pair%4);}
            else if(action>=Book.STYLE_ID){b.style=action-Book.STYLE_ID;g.dirty=true;g.show(PLAY);g.note(Battle.STYLES[b.style]);}
            else if(action>=Book.SLOT_ID)b.equip(action-Book.SLOT_ID);
            else if(action>=Book.SPELL_ID)b.cursor=action==Book.SPELL_ID+7?84+b.page:b.page*7+action-Book.SPELL_ID;
            else if(action>=Book.SCHOOL_ID){b.page=action-Book.SCHOOL_ID;b.cursor=b.page*7;}
            else if(action==Book.GUIDE)Guild.locate(g,b.page);
            else if(action==Book.NEXT){b.page=b.page<6?6:0;b.cursor=b.page*7;}
            else if(action==Book.STYLE_TAB||action==Book.MAGIC_TAB||action==Book.MIX_TAB){
                b.swords=action==Book.STYLE_TAB;b.mixes=action==Book.MIX_TAB;
            }
            else if(action==BACK)g.back();
            ui.count=0;return g;
        }
        if(action>=Book.QUICK&&action<Book.QUICK+4){if(strip<0){
                strip=id;stripStart=g.time;stripMid=ui.mid;stripSpace=clamp((ui.w-720)/4,88,108);
                b.switchSlot(action-Book.QUICK);
            }
            return g;}
        switch(action){
            case Book.CANCEL:g.aim.cancel();magic=-1;break;
            case Book.OPEN:b.open();break;
            case Book.TRAIN:Guild.talk(g,false);break;
            case Book.TEAM:Guild.talk(g,true);break;
            case Game.MELEE:
                if(sword<0&&!g.aim.held){sword=id;g.blade.press(x,y);}break;
            case Atlas.ARENA:g.j.go(Journey.DUEL);break;
            case Game.CAST:
                if(!g.aim.held&&!g.blade.held){magic=id;g.aim.start(x,y);}break;
            case START:g.show(PLAY);g.dirty=true;break;
            case PAUSE_GAME:g.show(PAUSE);break;
            case BACK:g.back();break;
            case Atlas.OPEN:if(g.j.area==Reign.GAOL)g.note("Ключ у западной стены");else Atlas.open(g,0);break;
            case Atlas.USE:g.j.use();break;
            case OPEN_MAP:if(g.gates.here())g.gates.menu();else if(g.j.area==Reign.GAOL)g.note("Ключ у западной стены");else if(g.realm.here())g.realm.menu(g.j.area==Reign.CRYPT?4:0);else if(g.j.area!=0)Atlas.open(g,0);else g.show(MAP);break;
            case OPEN_BAG:g.show(BAG);break;
            case SETTINGS_BTN:g.show(SETTINGS);break;
            case HELP_BTN:g.show(HELP);break;
            case HOME:g.show(TITLE);break;
            case NEW:g.show(RESET);break;
            case CONFIRM:
                Game fresh=new Game();fresh.detail=g.detail;fresh.ultra=g.ultra;fresh.music=g.music;fresh.fast=g.fast;fresh.sound=g.sound;
                g=fresh;g.show(PLAY);g.dirty=true;break;
            case MUSIC:g.music=!g.music;g.dirty=true;break;
            case AUDIO:g.sound=!g.sound;g.dirty=true;break;
            case QUALITY:if(!g.detail)g.detail=true;else if(!g.ultra)g.ultra=true;else g.detail=g.ultra=false;g.dirty=true;break;
            case FPS:g.fast=!g.fast;g.dirty=true;break;
            case MAP_MARK:
                float a=(x-ui.mapX)/ui.mapK,mz=(y-ui.mapY)/ui.mapK;
                if(g.world.blocked(a,mz,.32f)){g.note("Выбери доступное место");break;}
                g.wx=a;g.wz=mz;g.waypoint=true;g.dirty=true;g.show(PLAY);break;
            case UNMARK:g.waypoint=false;g.dirty=true;break;
            case SPRINT:run=id;g.sprint=true;break;
            default:g.action(action);
        }
        if(g.screen!=prev){release(g);ui.count=0;}
        return g;
    }
}
