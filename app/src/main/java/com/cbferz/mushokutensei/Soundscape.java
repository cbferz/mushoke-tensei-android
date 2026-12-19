package com.cbferz.mushokutensei;

import android.media.*;
import android.content.res.AssetManager;
import android.content.res.AssetFileDescriptor;
import java.io.IOException;
import java.util.Random;
import static com.cbferz.mushokutensei.Math3.*;

/** Short procedural chimes and wind. No files to decode on the render thread. */
final class Soundscape implements Runnable {
    private volatile boolean live=true;
    volatile boolean enabled,music;
    volatile int area=19;
    private final AssetManager assets;
    private MediaPlayer score;
    private int current=-1;
    private float gain;
    private boolean missing;
    Soundscape(AssetManager assets){this.assets=assets;}
    private void updateScore(){
        if(missing)return;
        int target=music?area:-1;
        if(current!=target&&score!=null){
            gain=Math.max(0,gain-.025f);score.setVolume(gain,gain);
            if(gain>0)return;
            score.release();score=null;current=-1;
        }
        if(target<0)return;
        if(score==null){
            try(AssetFileDescriptor fd=assets.openFd("score/"+target+".wav")){
                score=new MediaPlayer();
                score.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build());
                score.setDataSource(fd.getFileDescriptor(),fd.getStartOffset(),fd.getLength());
                score.setLooping(true);score.setVolume(0,0);score.prepare();score.start();
                current=target;gain=0;
            }catch(IOException|RuntimeException ex){
                if(score!=null)score.release();
                score=null;missing=true;return;
            }
        }
        gain=Math.min(.48f,gain+.012f);score.setVolume(gain,gain);
    }
    volatile int effect;
    private final Thread worker=new Thread(this,"Valley audio");
    void start(){worker.start();}
    void stop(){live=false;worker.interrupt();}
    public void run(){
        final int hz=22050;
        int n=AudioTrack.getMinBufferSize(hz,AudioFormat.CHANNEL_OUT_MONO,AudioFormat.ENCODING_PCM_16BIT);
        if(n<=0)return;
        AudioTrack track=null;
        try{
            track=new AudioTrack.Builder().setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).build())
                    .setAudioFormat(new AudioFormat.Builder().setSampleRate(hz).setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()).setBufferSizeInBytes(Math.max(n,4096)).build();
            track.play();
            Random random=new Random(836);short[] pcm=new short[512];
            float wind=0;int tick=0,age=hz,kind=0;
            int[] notes={330,494,660,587,494,440,392,330,294,392,494,440};
            while(live){
                updateScore();
                if(effect!=0){kind=effect;age=0;effect=0;}
                for(int i=0;i<pcm.length;i++,tick=(tick+1)%(hz*36),age=Math.min(age+1,hz)){
                    float t=tick/(float)hz,l=t%3,a=age/(float)hz;
                    wind=.981f*wind+.019f*(random.nextFloat()*2-1);
                    float v=wind*(.19f+.057f*sin(t*1.77))+(missing&&music?.043f:0)*sin(TAU*notes[tick/(hz*3)]*l)*sat(l*8)*(float)Math.exp(-l*2.35);
                    if(kind>=8&&a<.6f){
                        float metal=sin(TAU*1320*a)+.46f*sin(TAU*2750*a)+.27f*sin(TAU*4720*a);
                        float low=sin(TAU*a*(105-68*a));
                        float noise=random.nextFloat()*2-1;
                        v+=kind==9?(.21f*metal+.19f*noise*sat(1-41*a))*(float)Math.exp(-9*a):
                            (kind==10?.43f*low:.14f*metal)*sat(1-a*5)+.58f*wind*sat(1-3*a);
                    }else if(a<.6f){
                        float f=kind==5?523:kind==6?659:kind==7?784:kind==1?390-a*317:kind==2?270+a*316:kind==3?(a<.128f?660:988):136-a*136;
                        v+=.17f*sat(a*120)*sin(TAU*f*a)*(float)Math.exp(-a*7);
                    }
                    pcm[i]=enabled?(short)(v*28000):0;
                }
                if(track.write(pcm,0,pcm.length)<0)break;
            }
        }catch(IllegalArgumentException|IllegalStateException e){android.util.Log.w("Valley","Audio unavailable",e);}
        finally{if(score!=null)score.release();if(track!=null)track.release();}
    }
}
