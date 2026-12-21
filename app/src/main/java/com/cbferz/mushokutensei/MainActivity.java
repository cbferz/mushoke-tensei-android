package com.cbferz.mushokutensei;

import android.app.Activity;
import android.content.Intent;
import org.json.JSONObject;
import java.nio.charset.StandardCharsets;
import android.content.SharedPreferences;
import android.graphics.*;
import android.opengl.GLSurfaceView;
import android.opengl.GLUtils;
import android.os.Bundle;
import android.os.SystemClock;
import android.view.*;
import android.widget.*;
import java.util.Map;
import java.io.*;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

public final class MainActivity extends Activity implements GLSurfaceView.Renderer,Render.Source,Choreographer.FrameCallback {
    private static final String SAVE="valley_v3";
    private final Object lock=new Object();
    private final Controls input=new Controls();
    private Game game;
    private GLSurfaceView surface;
    private Overlay hud;
    private Render renderer;
    private Soundscape audio;
    private volatile boolean ready;
    private long previous,requested,savedAt;
    private int width,height;
    private TextView status;
    private int keys;
    private boolean keyboardCast;

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        SharedPreferences store=getSharedPreferences(SAVE,MODE_PRIVATE);
        game=Progress.decode((store.contains("schema")?store:getSharedPreferences("aether_valley_save_v2",MODE_PRIVATE)).getAll());
        FrameLayout root=new FrameLayout(this);
        surface=new GLSurfaceView(this);
        surface.setEGLContextClientVersion(3);surface.setEGLConfigChooser(8,8,8,8,24,0);
        surface.setPreserveEGLContextOnPause(true);surface.setRenderer(this);
        surface.setRenderMode(GLSurfaceView.RENDERMODE_WHEN_DIRTY);
        root.addView(surface);hud=new Overlay();
        String[] cards={"sky.jpg","deep.jpg","song.jpg","elements.png","gates.webp"};
        for(int i=0;i<cards.length;i++)try(InputStream in=getAssets().open("atlas/"+cards[i])){
            hud.ui.covers[i]=BitmapFactory.decodeStream(in);
        }catch(IOException e){android.util.Log.w("Valley","Missing illustration",e);}
        root.addView(hud);
        status=new TextView(this);status.setBackgroundColor(Hud.INK);status.setGravity(Gravity.CENTER);
        status.setTextColor(Hud.GOLD);status.setTextSize(23);status.setText("Долина Эфира   ·   Загрузка мира…");
        root.addView(status);setContentView(root);immersive();
    }
    private void immersive(){
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY|
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_FULLSCREEN|View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN|
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION|View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }
    @Override public void onWindowFocusChanged(boolean focused){
        super.onWindowFocusChanged(focused);if(focused)immersive();
    }
    @Override protected void onResume(){
        super.onResume();surface.onResume();audio=new Soundscape(getAssets());audio.start();
        previous=0;requested=0;Choreographer.getInstance().postFrameCallback(this);
    }
    @Override protected void onPause(){
        Choreographer.getInstance().removeFrameCallback(this);
        synchronized(lock){keys=0;input.release(game);if(game.screen==Game.Screen.PLAY)game.show(Game.Screen.PAUSE);save();}
        surface.onPause();if(audio!=null){audio.stop();audio=null;}super.onPause();
    }
    @Override public void onBackPressed(){
        synchronized(lock){
            if(game.screen==Game.Screen.TITLE){finish();return;}
            input.release(game);game.back();hud.ui.count=0;hud.invalidate();
        }
    }
    @Override public boolean dispatchKeyEvent(KeyEvent event){
        int key=event.getKeyCode();
        if(!ready||event.getAction()==KeyEvent.ACTION_MULTIPLE)return super.dispatchKeyEvent(event);
        boolean down=event.getAction()==KeyEvent.ACTION_DOWN;
        synchronized(lock){
            if(key==KeyEvent.KEYCODE_ESCAPE){
                if(down&&event.getRepeatCount()==0)onBackPressed();
                return true;
            }
            if(game.screen!=Game.Screen.PLAY)return super.dispatchKeyEvent(event);
            int mask=0,action=0;
            switch(key){
                case KeyEvent.KEYCODE_W:case KeyEvent.KEYCODE_DPAD_UP:mask=1;break;
                case KeyEvent.KEYCODE_S:case KeyEvent.KEYCODE_DPAD_DOWN:mask=2;break;
                case KeyEvent.KEYCODE_A:case KeyEvent.KEYCODE_DPAD_LEFT:mask=4;break;
                case KeyEvent.KEYCODE_D:case KeyEvent.KEYCODE_DPAD_RIGHT:mask=8;break;
                case KeyEvent.KEYCODE_SHIFT_LEFT:case KeyEvent.KEYCODE_SHIFT_RIGHT:mask=16;break;
                case KeyEvent.KEYCODE_SPACE:action=Game.JUMP;break;
                case KeyEvent.KEYCODE_E:action=Game.TAKE;break;
                case KeyEvent.KEYCODE_F:
                    if(down&&event.getRepeatCount()==0&&!game.aim.held){game.aim.start(0,0);keyboardCast=true;}
                    if(!down&&keyboardCast){keyboardCast=false;game.aim.release();}
                    return true;
                case KeyEvent.KEYCODE_R:action=Game.ROLL;break;
                case KeyEvent.KEYCODE_X:
                        if(down&&event.getRepeatCount()==0)game.blade.press(0,0);
                        if(!down)game.blade.release();
                        return true;
                case KeyEvent.KEYCODE_B:
                    if(down){input.release(game);game.battle.open();hud.ui.count=0;}return true;
                case KeyEvent.KEYCODE_1:case KeyEvent.KEYCODE_2:case KeyEvent.KEYCODE_3:case KeyEvent.KEYCODE_4:
                    if(down)game.battle.switchSlot(key-KeyEvent.KEYCODE_1);return true;
                case KeyEvent.KEYCODE_Q:action=Game.WARD;break;
                default:return super.dispatchKeyEvent(event);
            }
            if(mask!=0){
                keys=down?keys|mask:keys&~mask;
                float x=((keys&8)>>3)-((keys&4)>>2),y=(keys&1)-((keys&2)>>1);
                float k=Math.max(1,Math3.len(x,y));game.stickX=x/k;game.stickY=y/k;game.sprint=(keys&16)!=0;
            }else if(down&&event.getRepeatCount()==0)game.action(action);
            return true;
        }
    }
    private void chooseFile(int code){
        Intent i=new Intent(code==3?Intent.ACTION_CREATE_DOCUMENT:Intent.ACTION_OPEN_DOCUMENT);
        i.addCategory(Intent.CATEGORY_OPENABLE);i.setType("application/json");
        if(code==3)i.putExtra(Intent.EXTRA_TITLE,"Aether-Valley.json");
        try{startActivityForResult(i,code);}
        catch(android.content.ActivityNotFoundException e){game.note("Нет системного выбора файлов");}
    }
    private Game loadDocument(android.net.Uri uri)throws Exception{
        ByteArrayOutputStream data=new ByteArrayOutputStream();
        try(InputStream in=getContentResolver().openInputStream(uri)){
            byte[] buf=new byte[4096];int n;
            while((n=in.read(buf))!=-1){
                if(data.size()+n>65536)throw new IOException("Save file too large");
                data.write(buf,0,n);
            }
        }
        JSONObject obj=new JSONObject(data.toString("UTF-8"));
        if(obj.getInt("schema")!=4||!obj.getBoolean("active"))throw new IOException("Invalid save");
        Map<String,Object> fields=Progress.encode(new Game());
        for(String k:fields.keySet()){
            if(!obj.has(k)&&(k.startsWith("gate.")||k.startsWith("c.")||k.equals("tournament")||k.equals("trophies")||k.equals("blade")||k.equals("focus")))continue;
            Object value=obj.get(k);
            if(fields.get(k) instanceof Boolean?!(value instanceof Boolean):!(value instanceof Number))
                throw new IOException("Bad field");
            fields.put(k,value);
        }
        fields.put("taken",obj.getLong("taken"));
        for(int i=0;i<8;i++)if(obj.has("expHp"+i))fields.put("expHp"+i,obj.getDouble("expHp"+i));
        return Progress.decode(fields);
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if((code!=3&&code!=4)||result!=RESULT_OK||data==null||data.getData()==null)return;
        final android.net.Uri uri=data.getData();
        final Map<String,Object> snapshot;
        final Game original;
        synchronized(lock){
            if(game.j.sandbox)return;
            original=game;snapshot=Progress.encode(game);
        }
        new Thread(()->{
            try{
                if(code==3){
                    try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
                        out.write(new JSONObject(snapshot).toString().getBytes(StandardCharsets.UTF_8));
                    }
                }
                Game restored=code==4?loadDocument(uri):null;
                runOnUiThread(()->{
                    synchronized(lock){
                        if(isFinishing()||isDestroyed()||original!=game)return;
                        if(restored!=null){
                            if(game.screen!=Game.Screen.ATLAS||game.j.sandbox){game.note("Загрузка отменена");return;}
                            input.release(game);hud.ui.count=0;game=restored;
                            game.show(Game.Screen.PLAY);save();
                        }
                        game.note(code==3?"Сохранение экспортировано":"Игра загружена");
                    }
                });
            }catch(Exception e){
                runOnUiThread(()->{synchronized(lock){game.note("Не удалось "+(code==3?"записать":"прочитать")+" сохранение");}});
            }
        },"Valley files").start();
    }
    private void save(){
        SharedPreferences.Editor e=getSharedPreferences(SAVE,MODE_PRIVATE).edit().clear();
        for(Map.Entry<String,Object> item:(game.j.sandbox?game.j.before:Progress.encode(game)).entrySet()){
            String k=item.getKey();Object v=item.getValue();
            if(v instanceof Boolean)e.putBoolean(k,(Boolean)v);
            if(v instanceof Integer)e.putInt(k,(Integer)v);
            if(v instanceof Float)e.putFloat(k,(Float)v);
            if(v instanceof Long)e.putLong(k,(Long)v);
        }
        e.apply();game.dirty=false;savedAt=SystemClock.uptimeMillis();
    }
    @Override public void doFrame(long now){
        Choreographer.getInstance().postFrameCallback(this);
        if(!ready)return;
        synchronized(lock){
            if(now-requested<(game.fast?15000000L:31500000L))return;
            requested=now;
            if(game.screen!=Game.Screen.PLAY){keys=0;keyboardCast=false;}
            if(game.dirty||game.started&&SystemClock.uptimeMillis()-savedAt>15000)save();
            if(audio!=null){audio.enabled=game.sound;audio.music=game.music;audio.area=game.musicTrack();if(game.sfx!=0){audio.effect=game.sfx;game.sfx=0;}}
            hud.invalidate();
        }
        surface.requestRender();
    }
    @Override public byte[] read(String file)throws IOException{
        try(InputStream in=getAssets().open(file);ByteArrayOutputStream out=new ByteArrayOutputStream()){
            if(file.endsWith(".land")){
                byte[] raw=new byte[in.available()];
                new java.io.DataInputStream(in).readFully(raw);return raw;
            }
            byte[] buf=new byte[16384];int n;while((n=in.read(buf))!=-1)out.write(buf,0,n);
            return out.toByteArray();
        }
    }
    @Override public void decode(byte[] raw,int side,java.nio.ByteBuffer pixels){
        BitmapFactory.Options opt=new BitmapFactory.Options();
        opt.inScaled=false;opt.inPreferredConfig=Bitmap.Config.ARGB_8888;
        Bitmap image=BitmapFactory.decodeByteArray(raw,0,raw.length,opt);
        if(image==null||image.getWidth()!=side||image.getHeight()!=side||image.getRowBytes()!=side*4)
            throw new IllegalArgumentException("Invalid material map");
        image.copyPixelsToBuffer(pixels);image.recycle();
    }
    @Override public void atlas(byte[] raw){
        BitmapFactory.Options options=new BitmapFactory.Options();
        options.inScaled=false;options.inPreferredConfig=Bitmap.Config.ARGB_8888;
        Bitmap image=BitmapFactory.decodeByteArray(raw,0,raw.length,options);
        if(image==null)throw new IllegalArgumentException("Invalid atlas");
        GLUtils.texImage2D(android.opengl.GLES30.GL_TEXTURE_2D,0,image,0);image.recycle();
    }
    @Override public void onSurfaceCreated(GL10 unused,EGLConfig config){
        ready=false;
        try{
            renderer=new Render(this,game.world);previous=0;ready=true;
            runOnUiThread(()->status.setVisibility(View.GONE));
        }catch(IOException|RuntimeException e){
            android.util.Log.e("Valley","Loading failed",e);
            runOnUiThread(()->{status.setText("Ошибка загрузки мира\n"+e.getMessage());status.setVisibility(View.VISIBLE);});
        }
    }
    @Override public void onSurfaceChanged(GL10 gl,int w,int h){width=w;height=h;}
    @Override public void onDrawFrame(GL10 gl){
        if(!ready||width<1||height<1)return;
        long now=System.nanoTime();
        synchronized(lock){
            game.advance(previous==0?0:Math.min(.15f,(now-previous)*1e-9f));previous=now;
            renderer.width=width;renderer.height=height;renderer.frame(game);
        }
    }
    final class Overlay extends View {
        final CanvasHud ui=new CanvasHud();float sx,sy,k=1;
        Overlay(){super(MainActivity.this);setClickable(true);}
        @Override protected void onSizeChanged(int w,int h,int ow,int oh){
            super.onSizeChanged(w,h,ow,oh);
            float ratio=Math.min(1,Math.min(1600f/Math.max(1,w),900f/Math.max(1,h)));
            surface.getHolder().setFixedSize(Math.max(1,Math.round(w*ratio)),Math.max(1,Math.round(h*ratio)));
        }
        @Override protected void onDraw(Canvas c){
            if(!ready)return;
            int left=0,right=0,top=0,bottom=0;
            if(android.os.Build.VERSION.SDK_INT>=28&&getRootWindowInsets()!=null){
                DisplayCutout cut=getRootWindowInsets().getDisplayCutout();
                if(cut!=null){left=cut.getSafeInsetLeft();right=cut.getSafeInsetRight();top=cut.getSafeInsetTop();bottom=cut.getSafeInsetBottom();}
            }
            int w=getWidth()-left-right,h=getHeight()-top-bottom;
            k=Math.min(h/720f,w/1120f);if(k<=0)return;
            sx=left;sy=top+(h-720*k)*.5f;
            c.save();c.translate(sx,sy);c.scale(k,k);ui.canvas=c;
            synchronized(lock){ui.logicalHeight=h/k;ui.draw(game,w/k);}
            ui.canvas=null;c.restore();
        }
        @Override public boolean onTouchEvent(MotionEvent e){
            if(!ready||k<=0)return true;
            int a=e.getActionMasked(),i=e.getActionIndex();
            synchronized(lock){
                if(a==MotionEvent.ACTION_CANCEL)input.release(game);
                else if(a==MotionEvent.ACTION_UP||a==MotionEvent.ACTION_POINTER_UP){
                    int id=e.getPointerId(i);
                    input.move(game,id,(e.getX(i)-sx)/k,(e.getY(i)-sy)/k);
                    input.up(game,id);
                }
                else if(a==MotionEvent.ACTION_DOWN||a==MotionEvent.ACTION_POINTER_DOWN)
                    game=input.down(game,ui,e.getPointerId(i),(e.getX(i)-sx)/k,(e.getY(i)-sy)/k);
                else if(a==MotionEvent.ACTION_MOVE)for(int j=0;j<e.getPointerCount();j++)
                    input.move(game,e.getPointerId(j),(e.getX(j)-sx)/k,(e.getY(j)-sy)/k);
                if(game.fileRequest!=0){int code=game.fileRequest;game.fileRequest=0;chooseFile(code);}
            }
            invalidate();return true;
        }
    }
}
