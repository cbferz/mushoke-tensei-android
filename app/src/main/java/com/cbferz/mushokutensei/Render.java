package com.cbferz.mushokutensei;

import java.io.IOException;
import java.nio.*;
import java.util.ArrayList;
import java.util.HashMap;
import static java.nio.charset.StandardCharsets.UTF_8;
import static android.opengl.GLES30.*;
import static com.cbferz.mushokutensei.Math3.*;
import static com.cbferz.mushokutensei.Scenery.*;

/** ES 3.0 renderer. All GPU objects belong to one context, rebuilt after context loss. */
final class Render {
    interface Source {byte[] read(String file) throws IOException;void atlas(byte[] encoded);void decode(byte[] encoded,int side,ByteBuffer pixels);}
    static final int SHADOW_SIZE=1024;
    private static final class Program {
        final int id;
        final HashMap<String,Integer> locations=new HashMap<>();
        Program(String vert,String frag){
            id=glCreateProgram();int v=compile(GL_VERTEX_SHADER,vert),f=compile(GL_FRAGMENT_SHADER,frag);
            glAttachShader(id,v);glAttachShader(id,f);glLinkProgram(id);
            glDeleteShader(v);glDeleteShader(f);
            int[] ok={0};glGetProgramiv(id,GL_LINK_STATUS,ok,0);
            if(ok[0]==0)throw new IllegalStateException(glGetProgramInfoLog(id));
        }
        static int compile(int type,String source){
            int shader=glCreateShader(type);glShaderSource(shader,source);glCompileShader(shader);
            int[] ok={0};glGetShaderiv(shader,GL_COMPILE_STATUS,ok,0);
            if(ok[0]==0)throw new IllegalStateException(glGetShaderInfoLog(shader));
            return shader;
        }
        int loc(String key){
            Integer i=locations.get(key);
            if(i==null){i=glGetUniformLocation(id,key);locations.put(key,i);}
            return i;
        }
        void value(String key,float f){glUniform1f(loc(key),f);}
        void vec(String key,float x,float y,float z){glUniform3f(loc(key),x,y,z);}
        void matrix(String key,float[] m){glUniformMatrix4fv(loc(key),1,false,m,0);}
    }
    static final class Tile {
        int buffer,count,layer;float x,z;
    }
    final ArrayList<Tile> tiles=new ArrayList<>();
    final Mesh dynamic=new Mesh(96000);
    final int[] names=new int[5];
    final Program sky,world,avatar,depth,heroDepth,finish,pulse;
    final int[] photos=new int[3],target=new int[3];
    int screenWidth,screenHeight;
    boolean usable;
    static final String[] MATERIALS={"meadow","cobble","lichen_rock","castle_wall","old_tiles","planks","slates","bark"};
    void materials(Source src)throws IOException{
        glGenTextures(3,photos,0);
        ByteBuffer pixels=Hero.direct(512*512*4);
        for(int bank=0;bank<2;bank++){
            int side=512>>bank,first=bank==0?0:5,count=bank==0?5:3;
            glActiveTexture(GL_TEXTURE0+2+bank);
            glBindTexture(GL_TEXTURE_2D_ARRAY,photos[bank]);
            glTexStorage3D(GL_TEXTURE_2D_ARRAY,10-bank,GL_RGBA8,side,side,count*2);
            for(int i=0;i<count*2;i++){
                String name=MATERIALS[first+i/2]+(i%2==0?"_color":"_normal")+".webp";
                pixels.clear();src.decode(src.read("surfaces/"+name),side,pixels);
                pixels.rewind();
                glTexSubImage3D(GL_TEXTURE_2D_ARRAY,0,0,0,i,side,side,1,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
            }
            glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
            glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        }
        glActiveTexture(GL_TEXTURE0+4);glBindTexture(GL_TEXTURE_2D,photos[2]);
        src.atlas(src.read("surfaces/sky.jpg"));glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
    }
    void masks(Source src)throws IOException{
        int[] id=new int[1];
        glGenTextures(1,id,0);glActiveTexture(GL_TEXTURE0+7);
        glBindTexture(GL_TEXTURE_2D_ARRAY,id[0]);
        ByteBuffer pixels=null;int side=0;
        for(int bank=0;bank<6;bank++)for(int band=0;band<8;band++){
            byte[] data=src.read("flares/"+bank+"_"+band+".flare");
            if(pixels==null){
                side=(int)Math.sqrt(data.length/32);
                pixels=Hero.direct(data.length);
                glTexStorage3D(GL_TEXTURE_2D_ARRAY,1,GL_RGBA8,side*8,side*8,6);
            }
            if(data.length!=side*side*32)throw new IOException("Invalid elemental mask");
            pixels.clear();pixels.put(data);pixels.flip();
            glTexSubImage3D(GL_TEXTURE_2D_ARRAY,0,0,side*band,bank,8*side,side,1,GL_RGBA,GL_UNSIGNED_BYTE,pixels);
        }
        glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glActiveTexture(GL_TEXTURE0);
    }
    void flare(int school,float x,float y,float z,float radius,float t,float gain){
        float dist=len(len(x-eyeX,z-eyeZ),y-eyeY);
        if(dist<.42f||dist>64)return;
        int color=Grimoire.COLOR[school%12];
        pulse.vec("tint",(color>>16&255)/255f,(color>>8&255)/255f,(color&255)/255f);
        pulse.value("school",school);pulse.value("gain",gain*sat((dist-.42f)*1.12f));
        pulse.vec("center",x,y,z);
        pulse.vec("sizeFrame",radius/aspect,radius,sat(t));
        glDrawArrays(GL_TRIANGLES,0,6);
    }
    void lights(Game game){
        glUseProgram(pulse.id);
        glUniform1i(pulse.loc("masks"),7);pulse.matrix("vp",vp);
        glDepthMask(false);glEnable(GL_BLEND);glBlendFunc(GL_ONE,GL_ONE);
        for(Pulse.Mark p:game.fx.marks)if(p.age<p.life)
            flare(p.school,p.x,p.y,p.z,p.radius,p.age/p.life,.91f);
        for(Game.Bolt b:game.bolts)if(b.life>0)
            flare(b.spell.school+(b.spell.id>=84?12:0),b.x,b.y,b.z,.64f+b.charge*.7f,.21f+.12f*sin(game.time*13),.79f);
        if(game.aim.held){
            float q=game.aim.charge();
            flare(game.battle.current().school+(game.battle.current().id>=84||game.aim.precise()?12:0),hero.hand[12],hero.hand[13],hero.hand[14],
                  .43f+.59f*q,.32f+.17f*sin(game.time*6),.48f+q*.4f);
        }
        glDisable(GL_BLEND);glDepthMask(true);
    }
    void resize(){
        if(screenWidth==width&&screenHeight==height)return;
        screenWidth=width;screenHeight=height;
        glBindFramebuffer(GL_FRAMEBUFFER,target[2]);
        for(int i=0;i<2;i++){
            int filter=i==0?GL_LINEAR:GL_NEAREST;
            glActiveTexture(GL_TEXTURE0+5+i);glBindTexture(GL_TEXTURE_2D,target[i]);
            glTexImage2D(GL_TEXTURE_2D,0,i==0?GL_RGBA8:GL_DEPTH_COMPONENT24,width,height,0,
                i==0?GL_RGBA:GL_DEPTH_COMPONENT,i==0?GL_UNSIGNED_BYTE:GL_UNSIGNED_INT,null);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,filter);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,filter);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
            glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
            glFramebufferTexture2D(GL_FRAMEBUFFER,i==0?GL_COLOR_ATTACHMENT0:GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,target[i],0);
        }
        usable=glCheckFramebufferStatus(GL_FRAMEBUFFER)==GL_FRAMEBUFFER_COMPLETE;
        glBindFramebuffer(GL_FRAMEBUFFER,0);
    }
    void present(Game game){
        glBindFramebuffer(GL_FRAMEBUFFER,0);glDisable(GL_DEPTH_TEST);
        glUseProgram(finish.id);
        glUniform1i(finish.loc("scene"),5);glUniform1i(finish.loc("depth"),6);
        finish.vec("pixel",1f/width,1f/height,aspect);
        finish.value("impact",title?0:sat(game.hit*3));
        finish.value("day",day);
        // Project a direction with w=0 so translation never affects the sun.
        float x=vp[0]*sunX+vp[4]*sunY+vp[8]*sunZ;
        float y=vp[1]*sunX+vp[5]*sunY+vp[9]*sunZ;
        float w=vp[3]*sunX+vp[7]*sunY+vp[11]*sunZ;
        float strength=game.ultra&&w>.18f&&game.j.area!=Reign.CRYPT&&game.j.area!=Journey.HALL?day*(1-cloud):0;
        finish.vec("disc",.5f+.5f*x/Math.max(w,.18f),.5f+.5f*y/Math.max(w,.18f),strength);
        finish.value("ultra",game.ultra?1:0);
        glDrawArrays(GL_TRIANGLES,0,3);glEnable(GL_DEPTH_TEST);
    }
    final Hero hero;
    ByteBuffer staging;
    float[] vp,shadow,skyRotation;
    float eyeX,eyeY,eyeZ,dirX,dirZ,sunX,sunY,sunZ,day,cloud,r,g,b,mist,aspect;
    int width=1,height=1;
    boolean title;
    Render(Source src,Valley valley)throws IOException{
        files=src;
        glGenTextures(1,land,0);glGenBuffers(1,land,1);
        String vertex=shader(src,"world.vert"),frag=shader(src,"world.frag"),z=shader(src,"depth.frag");
        String rig=vertex.replace("#version 300 es","#version 300 es\n#define HERO");
        world=new Program(vertex,frag);avatar=new Program(rig,frag);sky=new Program(shader(src,"sky.vert"),shader(src,"sky.frag"));
        depth=new Program(vertex,z);heroDepth=new Program(rig,z);
        pulse=new Program(shader(src,"pulse.vert"),shader(src,"pulse.frag"));
        masks(src);
        finish=new Program(shader(src,"sky.vert"),shader(src,"finish.frag"));
        materials(src);
        glGenTextures(2,target,0);glGenFramebuffers(1,target,2);
        dynamic.cast=new Figures(src.read("characters/faces.bin"),src.read("characters/wild.bin"));
        hero=new Hero(src.read("characters/rudeus.glb"));
        glGenTextures(2,names,0);glGenFramebuffers(1,names,2);glGenBuffers(2,names,3);
        glActiveTexture(GL_TEXTURE0);glBindTexture(GL_TEXTURE_2D,names[0]);
        src.atlas(hero.png);glGenerateMipmap(GL_TEXTURE_2D);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
        glActiveTexture(GL_TEXTURE1);glBindTexture(GL_TEXTURE_2D,names[1]);
        glTexImage2D(GL_TEXTURE_2D,0,GL_DEPTH_COMPONENT24,SHADOW_SIZE,SHADOW_SIZE,0,GL_DEPTH_COMPONENT,GL_UNSIGNED_INT,null);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MIN_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_MODE,GL_COMPARE_REF_TO_TEXTURE);
        glTexParameteri(GL_TEXTURE_2D,GL_TEXTURE_COMPARE_FUNC,GL_LEQUAL);
        glBindFramebuffer(GL_FRAMEBUFFER,names[2]);
        glFramebufferTexture2D(GL_FRAMEBUFFER,GL_DEPTH_ATTACHMENT,GL_TEXTURE_2D,names[1],0);
        glDrawBuffers(1,new int[]{GL_NONE},0);glReadBuffer(GL_NONE);
        if(glCheckFramebufferStatus(GL_FRAMEBUFFER)!=GL_FRAMEBUFFER_COMPLETE)throw new IllegalStateException("Shadow map unavailable");
        glBindFramebuffer(GL_FRAMEBUFFER,0);
        glBindBuffer(GL_ARRAY_BUFFER,names[3]);glBufferData(GL_ARRAY_BUFFER,hero.vertices.remaining(),hero.vertices,GL_STATIC_DRAW);
        glBindBuffer(GL_ELEMENT_ARRAY_BUFFER,names[4]);glBufferData(GL_ELEMENT_ARRAY_BUFFER,hero.indices.remaining(),hero.indices,GL_STATIC_DRAW);
        new Scenery().bake(valley,this::upload);
        int[] tmp=new int[1];glGenBuffers(1,tmp,0);stream=tmp[0];
        glEnableVertexAttribArray(0);glEnableVertexAttribArray(1);glEnableVertexAttribArray(2);
        glEnable(GL_DEPTH_TEST);glDepthFunc(GL_LEQUAL);
    }
    final int stream;
    final Source files;
    final int[] land=new int[2];
    int loaded=-1,strip,side,fieldCount;
    ByteBuffer line;
    // Keep only one survey resident. Read two strips per frame so entering a map
    // doesn't force the GL thread to copy 64 MiB in a single frame.
    void landscape(Game game){
        int next=game.gates.id;
        if(loaded!=next){
            Mesh mesh=new Mesh(248000);
            GateScene.bake(mesh,game);fieldCount=mesh.count;
            buffer(mesh,land[1],GL_STATIC_DRAW);
            loaded=next;strip=0;
        }
        if(strip>=32||strip<0)return;
        glActiveTexture(GL_TEXTURE0+8);
        glBindTexture(GL_TEXTURE_2D_ARRAY,land[0]);
        try{
            for(int i=0;i<2;i++){
                byte[] src=files.read("routes/"+next+"_"+strip+".land");
                int source=(int)Math.sqrt(src.length*8);
                if(side==0){
                    int[] size=new int[1];glGetIntegerv(GL_MAX_TEXTURE_SIZE,size,0);
                    side=Math.min(source,size[0]>=4096?4096:2048);
                    line=Hero.direct(side*side/8);
                    glTexStorage3D(GL_TEXTURE_2D_ARRAY,1+Integer.numberOfTrailingZeros(side),GL_RGBA8,side,side,1);
                    glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MAG_FILTER,GL_LINEAR);
                    glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_MIN_FILTER,GL_LINEAR_MIPMAP_LINEAR);
                    glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_WRAP_S,GL_CLAMP_TO_EDGE);
                    glTexParameteri(GL_TEXTURE_2D_ARRAY,GL_TEXTURE_WRAP_T,GL_CLAMP_TO_EDGE);
                }
                line.clear();
                if(side==source)line.put(src);
                else for(int row=0;row<source/32;row+=2)
                    for(int j=0;j<source;j+=2)line.put(src,4*(row*source+j),4);
                line.flip();
                glTexSubImage3D(GL_TEXTURE_2D_ARRAY,0,0,strip*side/32,0,side,side/32,1,GL_RGBA,GL_UNSIGNED_BYTE,line);
                if(++strip==32)glGenerateMipmap(GL_TEXTURE_2D_ARRAY);
            }
        }catch(IOException e){strip=-1;}
        glActiveTexture(GL_TEXTURE0);
    }
    String shader(Source src,String path)throws IOException{
        return new String(src.read("shaders/"+path),UTF_8).replace("#include_noise",new String(src.read("shaders/noise.glsl"),UTF_8));
    }
    void buffer(Mesh m,int id,int usage){
        int n=m.count*Mesh.BYTES;
        if(staging==null||staging.capacity()<n)staging=Hero.direct(n+n/2);
        staging.clear();staging.put(m.data.array(),0,n);staging.flip();
        glBindBuffer(GL_ARRAY_BUFFER,id);glBufferData(GL_ARRAY_BUFFER,n,staging,usage);
    }
    void upload(Mesh m,float x,float z,int layer){
        Tile tile=new Tile();tile.x=x;tile.z=z;tile.layer=layer;tile.count=m.count;
        int[] tmp=new int[1];glGenBuffers(1,tmp,0);tile.buffer=tmp[0];
        buffer(m,tile.buffer,GL_STATIC_DRAW);tiles.add(tile);
    }
    void camera(Game game){
        title=game.screen==Game.Screen.TITLE||game.screen==Game.Screen.RESET
          ||(game.screen==Game.Screen.HELP||game.screen==Game.Screen.SETTINGS)&&game.origin==Game.Screen.TITLE;
        float yaw=title?.045f*sin(game.skyTime*.17):game.yaw,tilt=title?.02f:game.pitch;
        float range=title?3.16f:game.zoom,tx=title?.52f:game.x,ty=title?1.09f:game.y+1.06f-.26f*sat((3.44f-game.zoom)/1.15f),tz=title?13:game.z;
        Aim aim=game.aim;
        if(!title&&game.j.area==Reign.SIEGE&&!game.j.first){
            ty+=.38f;tilt+=.066f;range+=.68f;
        }
        if(!title&&!game.j.first&&!aim.held&&game.art.cinema>0){
            float blend=sin(PI*sat(game.art.cinema/.53f));
            yaw=turn(yaw,game.art.finalYaw+.43f,blend);range*=1-.32f*blend;tilt-=.14f*blend;
        }
        if(!title&&(game.duel.here()||game.gates.here())&&!game.j.first){
            float offset=(game.gates.here()?1.12f:.73f)*(1-ease(aim.focus));
            tx+=cos(yaw)*offset;tz+=sin(yaw)*offset;ty+=.26f;
        }
        if(!title&&aim.focus>0){
            float blend=ease(aim.focus);
            tilt+=(-aim.elevation-tilt)*blend;
            range+=(Math.min(game.zoom,3.8f)-range)*blend;
            float shoulder=1.38f*blend;
            if(!game.obscured(tx+cos(yaw)*shoulder,ty,tz+sin(yaw)*shoulder)){
                tx+=cos(yaw)*shoulder;tz+=sin(yaw)*shoulder;
            }
            ty+=(game.y+1.39f-ty)*blend;
        }
        // Frame both speakers from an open side of their conversation axis.
        if(game.screen==Game.Screen.DIALOG&&game.talking!=null&&game.talking.type==Valley.PERSON){
            Valley.Site p=game.talking;
            tx=game.x*.31f+p.x*.69f;tz=game.z*.31f+p.z*.69f;
            ty=game.floor(p.x,p.z)+1.18f;
            tilt=.075f;range=2.13f;
            float best=-1;
            for(int side:Actors.SIDES){
                float candidate=-p.heading+side*1.12f,clear=.4f;
                for(;clear<range;clear+=.16f)if(game.obscured(tx-sin(candidate)*clear,ty+.1f*clear,tz+cos(candidate)*clear))break;
                if(clear>best){best=clear;yaw=candidate;}
            }
        }
        if(!title&&game.j.first&&game.screen!=Game.Screen.DIALOG){
            tx=game.x;ty=game.y+(game.j.crouch?1.13f:1.55f);tz=game.z;range=.04f;
        }
        if(!title&&!aim.held&&game.blade.shake>0){
            float k=game.blade.shake*.115f;
            yaw+=k*sin(game.time*127);tilt+=k*cos(game.time*91);
        }
        dirX=sin(yaw);dirZ=-cos(yaw);
        float dx=-dirX*cos(tilt),dz=-dirZ*cos(tilt),dy=sin(tilt);
        for(float t=.54f;t<range;t+=.16f){
            float a=tx+dx*t,b=ty+dy*t,c=tz+dz*t;
            if(!title&&(game.obscured(a,b,c)||b<game.floor(a,c)+.27f)){range=Math.max(.56f,t-.16f);break;}
        }
        eyeX=tx+dx*range;eyeY=ty+dy*range;eyeZ=tz+dz*range;
        aspect=width/(float)height;
        float fov=title?.94f:1.03f;
        float[] proj=perspective(fov,aspect,.065f,195);
        // Toe the shoulder camera in slightly. The reticle is still the projected ray hit.
        if(!title&&!game.j.first)yaw-=.126f*ease(aim.focus)*cos(tilt);
        vp=mul(proj,view(eyeX,eyeY,eyeZ,yaw,tilt));
        if(aim.held&&aim.aimed()){aim.trace();aim.project(vp);}
        float[] rot=mul(ry(-yaw),rx(-tilt));
        skyRotation=new float[]{rot[0]/proj[0],rot[1]/proj[0],rot[2]/proj[0],rot[4]/proj[5],rot[5]/proj[5],rot[6]/proj[5],rot[8],rot[9],rot[10]};
        float hour=title?9.6f:game.day,phase=(hour-6)*TAU/24;
        day=ease((sin(phase)+.17f)*3.2f);
        float elevation=.24f+Math.abs(sin(phase))*.78f,azimuth=2.76f-.62f*cos(phase);
        sunX=-sin(azimuth)*cos(elevation);sunY=sin(elevation);sunZ=cos(azimuth)*cos(elevation);
        float[] ortho=id();ortho[0]=ortho[5]=1/25f;ortho[10]=-.015f;
        shadow=mul(ortho,view(tx,ty,tz,azimuth,elevation));
        cloud=title||game.weather==0?0:game.weather==2?1:.64f;
        float dusk=(1-sat(Math.abs(sin(phase))*3))*day;
        r=.095f+day*.73f+dusk*.23f-cloud*.12f*day;
        g=.15f+day*.746f-dusk*.19f-cloud*.16f*day;
        b=.29f+day*.61f-dusk*.36f-cloud*.15f*day;
        mist=(!title&&game.weather==1)?.0015f:.000095f+cloud*.00013f;
        if(!title)switch(game.j.area){
            case Gates.AREA:
                switch(game.gates.zone()){
                    case 0:r=.38f;g=.62f;b=.59f;mist=.00042f;break;
                    case 1:r=.47f;g=.61f;b=.86f;mist=.00036f;day=.72f;break;
                    case 2:r=1;g=.73f;b=.46f;mist=.00035f;break;
                    case 3:r=.75f;g=.24f;b=.21f;mist=.0004f;day=.59f;break;
                }break;
            case Reign.CRYPT:r=.12f;g=.16f;b=.26f;mist=.0031f;day=.56f;break;
            case Reign.CITY+1:r=.89f;g=.68f;b=.81f;mist=.00031f;break;
            case Reign.CITY+2:r=.98f;g=.76f;b=.52f;mist=.00051f;break;
            case Reign.CITY+3:r=.61f;g=.22f;b=.19f;mist=.00056f;day=.57f;break;
            case Reign.SIEGE:r=.92f;g=.47f;b=.24f;mist=.00031f;day=.81f;break;
            case Journey.DUEL:r=.48f;g=.34f;b=.34f;day=.56f;mist=.00033f;break;
            case Journey.DEEP:r=.035f;g=.34f;b=.47f;mist=.00175f;day=.8f;break;
            case Journey.SONG:r=.21f;g=.22f;b=.45f;day=.41f;mist=.00024f;break;
            case Journey.RUINS:r=.12f;g=.1f;b=.23f;day=.49f;mist=.0016f;break;
            case Journey.HALL:day=.96f;break;
        }
    }
    void prepare(Program p,Game game,boolean z){
        glUseProgram(p.id);p.value("time",game.skyTime);p.matrix("vp",z?shadow:vp);
        if(z)return;
        p.value("realm",title?0:game.gates.here()?19+game.gates.zone():game.j.area);
        glUniform1i(p.loc("survey"),8);p.value("mapped",strip==32?1:0);p.value("season",title?0:game.j.season);
        p.matrix("lightVP",shadow);
        Game.Bolt active=null;
        for(Game.Bolt bolt:game.bolts)if(bolt.life>0){active=bolt;break;}
        boolean edge=game.blade.held||game.blade.burst>0||game.battle.slash>0&&game.blade.imbue>0;
        int col=edge?Mesh.tint(game.blade.tint(),.28f):game.aim.held?Mesh.tint(game.battle.current().color,.26f+.21f*game.aim.charge()):active==null?0xffffff:active.spell.color;
        p.vec("radiance",(col>>16&255)/255f,(col>>8&255)/255f,(col&255)/255f);
        if((game.aim.held||edge)&&!title)p.vec("spell",hero.hand[12],hero.hand[13],hero.hand[14]);
        else if(active!=null&&!title)p.vec("spell",active.x,active.y,active.z);
        else p.vec("spell",0,-100,0);
        p.vec("sun",sunX,sunY,sunZ);p.vec("eye",eyeX,eyeY,eyeZ);p.vec("air",r,g,b);
        p.vec("actor",title?1.69f:game.x,title?0:game.y,title?13:game.z);
        p.value("day",day);p.value("cloud",cloud);p.value("mist",mist);
        p.value("flash",title?0:sat(game.hit*3));p.value("shadows",game.detail?1:0);
        p.value("rain",!title&&game.weather==2?1:0);
        glUniform1i(p.loc("terrain"),2);glUniform1i(p.loc("timber"),3);glUniform1i(p.loc("dome"),4);
        glUniform1i(p.loc("depthMap"),1);glUniform1i(p.loc("atlas"),0);
    }
    void draw(int id,int count){
        glBindBuffer(GL_ARRAY_BUFFER,id);
        glVertexAttribPointer(0,3,GL_FLOAT,false,Mesh.BYTES,0);
        glVertexAttribPointer(1,3,GL_FLOAT,false,Mesh.BYTES,12);
        glVertexAttribPointer(2,4,GL_UNSIGNED_BYTE,true,Mesh.BYTES,24);
        glDrawArrays(GL_TRIANGLES,0,count);
    }
    void scene(Game game,boolean z){
        prepare(z?depth:world,game,z);
        if(title||game.j.area==0)for(int i=0;i<tiles.size();i++){
            Tile t=tiles.get(i);
            float x=t.x-eyeX,d=t.z-eyeZ,dist=len(x,d);
            if(t.layer==SKYLINE){if(z)continue;}
            else {
                if(z&&dist>44)continue;
                if(!z&&(x*dirX+d*dirZ < -20||dist>(game.detail?98:73)))continue;
                if(t.layer==DETAIL&&(z||dist>(game.detail?25:14)))continue;
                float lod=game.detail?39:25;
                if(t.layer==CANOPY&&dist>lod||t.layer==SILHOUETTE&&dist<=lod)continue;
            }
            draw(t.buffer,t.count);
        }
        if(!title&&game.gates.here())draw(land[1],fieldCount);
        draw(stream,dynamic.count);
        if(!title&&!z&&game.j.first&&game.screen!=Game.Screen.DIALOG)return;
        Program p=z?heroDepth:avatar;prepare(p,game,z);
        p.matrix("model",hero.model);glUniformMatrix4fv(p.loc("bones[0]"),Hero.BONES,false,hero.palette,0);
        glBindBuffer(GL_ARRAY_BUFFER,names[3]);
        glEnableVertexAttribArray(3);glEnableVertexAttribArray(4);
        glVertexAttribPointer(0,3,GL_FLOAT,false,Hero.STRIDE,0);
        glVertexAttribPointer(1,3,GL_FLOAT,false,Hero.STRIDE,12);
        glVertexAttribPointer(2,2,GL_FLOAT,false,Hero.STRIDE,24);
        glVertexAttribPointer(3,4,GL_UNSIGNED_BYTE,false,Hero.STRIDE,32);
        glVertexAttribPointer(4,4,GL_FLOAT,false,Hero.STRIDE,36);
        glDrawElements(GL_TRIANGLES,Hero.INDICES,GL_UNSIGNED_SHORT,0);
        glDisableVertexAttribArray(3);glDisableVertexAttribArray(4);
    }
    void frame(Game game){
        camera(game);if(!title&&game.gates.here())landscape(game);
        hero.animate(game,title);dynamic.clear();
        Actors.build(dynamic,game,title);Effects.regalia(dynamic,game,title,hero);if(!title){Effects.sword(dynamic,game,hero);Effects.charge(dynamic,game,hero);}buffer(dynamic,stream,GL_STREAM_DRAW);
        if(game.detail){
            glViewport(0,0,SHADOW_SIZE,SHADOW_SIZE);glBindFramebuffer(GL_FRAMEBUFFER,names[2]);
            glClear(GL_DEPTH_BUFFER_BIT);glEnable(GL_POLYGON_OFFSET_FILL);glPolygonOffset(1.5f,2);
            scene(game,true);glDisable(GL_POLYGON_OFFSET_FILL);glBindFramebuffer(GL_FRAMEBUFFER,0);
        }
        if(game.detail){resize();if(usable)glBindFramebuffer(GL_FRAMEBUFFER,target[2]);}
        glViewport(0,0,width,height);glClear(GL_COLOR_BUFFER_BIT|GL_DEPTH_BUFFER_BIT);
        prepare(sky,game,false);glUniformMatrix3fv(sky.loc("orientation"),1,false,skyRotation,0);
        glDrawArrays(GL_TRIANGLES,0,3);
        scene(game,false);
        if(!title)lights(game);
        if(game.detail&&usable)present(game);
    }
}
