package com.cbferz.mushokutensei;

import static com.cbferz.mushokutensei.Grimoire.*;

/** A crafted rune overlays a slot. In-flight projectiles keep their own parameters. */
final class Forge {
    static final String[] SHAPES={"Сфера","Веер","Взрыв","Две руки","Самонаведение","Вихрь"};
    static final String[] LABELS={"Стихия","Форма","Размер","Скорость","Плотность","Вращение","Оболочка","Мощность"};
    static final int[] LIMIT={5,6,5,5,5,5,6,5};
    final int[] v={2,2,1,1,1,0,1,1};
    final Game g;
    Spell spell;
    int slot=-1;
    Forge(Game game){g=game;build();}
    void build(){
        int cost=6+v[1]*2+v[2]*2+v[3]+v[4]*2+v[5]+(v[6]>0?4:0)+v[7]*3;
        float power=(.77f+.12f*v[4]+.08f*v[2]+.07f*v[3]+.28f*v[7])*(v[1]==1?.5f:v[1]==3?.73f:v[1]==5?.4f:1);
        Form form=v[1]==1||v[1]==3?Form.SPRAY:v[1]==2?Form.BURST:v[1]==5?Form.FIELD:Form.SHOT;
        spell=new Spell(v[0]*7,"*"+SHAPES[v[1]]+" · "+SCHOOL[v[0]],"Руна мастера",cost,form,power,
                form==Form.SPRAY?v[1]==1?5:2:2+v[2],form==Form.FIELD?5:2);
    }
    float radius(){return .12f+v[2]*.078f;}
    int speed(){return 14+v[3]*8;}
    String value(int i){
        switch(i){
            case 0:return SCHOOL[v[i]];
            case 1:return SHAPES[v[i]];
            case 3:return speed()+" м/с";
            case 5:return v[i]*300+" об/мин";
            case 6:return v[i]==0?"Нет":SCHOOL[v[i]-1];
            default:return (v[i]+1)+" / 5";
        }
    }
    void apply(Game.Bolt b){
        b.speed=speed();b.size=radius();b.spin=v[5];b.coat=v[6]-1;
        b.guided=v[1]==4;
    }
}
