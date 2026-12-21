import java.io.*;
import java.util.*;

/** Offline score renderer. Every cue has its own metre, motif, mode, orchestration
 * and arrangement. Android streams the finished stereo mixes with a bounded buffer. */
public final class Score {
    static final int RATE=48000, FRAMES=RATE*123;
    static final double TAU=2*Math.PI;
    static final float[] SINE=new float[65536];
    static {for(int i=0;i<SINE.length;i++)SINE[i]=(float)Math.sin(i*TAU/SINE.length);}
    static float wave(double cycles){return SINE[(int)(cycles*65536)&65535];}
    static final int HARP=0, VIOL=1, BELL=2, PIPE=3, CELL=4, DRUM=5, SHAKER=6, HORN=7;
    static final int[][] MODES={
        {0,2,4,5,7,9,11},{0,2,3,5,7,9,10},{0,2,3,5,7,8,10},
        {0,2,4,6,7,9,11},{0,1,3,5,7,8,10},{0,1,4,5,7,8,10}};
    // Tonic, scale, bars, beats, lead, intensity, eight chord roots, eight melodic degrees.
    static final int[][] SCORE={
        {50,0,40,4,PIPE,1, 0,4,5,3,0,2,3,4, 2,4,7,6,4,2,1,0}, // valley
        {53,3,52,3,HARP,2, 0,1,4,0,5,1,2,4, 7,6,4,3,4,6,8,7},
        {45,1,32,4,BELL,0, 0,0,5,3,0,2,6,3, 0,7,5,6,1,3,2,4},
        {48,3,44,3,PIPE,0, 0,4,1,1,2,5,4,0, 4,6,8,7,11,8,7,4},
        {55,0,46,4,HARP,1, 0,3,5,4,1,3,0,4, 0,2,4,5,7,5,2,1},
        {47,4,35,4,BELL,1, 0,1,0,5,2,1,4,1, 4,0,1,2,5,4,1,0},
        {53,0,40,3,HARP,0, 0,2,3,1,5,3,4,0, 4,7,8,4,5,2,0,2},
        {50,5,50,4,PIPE,2, 0,1,3,0,1,5,3,1, 4,5,4,2,3,1,2,0},
        {49,1,34,4,BELL,0, 0,6,3,3,2,0,4,6, 9,7,4,5,7,3,4,2},
        {45,2,66,4,HORN,3, 0,5,3,4,0,2,5,6, 0,0,4,5,3,4,1,2},
        {50,0,46,4,HORN,2, 0,4,3,0,5,3,1,4, 0,2,4,7,6,5,4,3},
        {52,3,50,3,PIPE,1, 0,1,2,5,0,4,1,0, 4,3,4,7,8,9,11,7},
        {47,5,54,4,HARP,2, 0,1,0,3,5,1,3,0, 0,1,2,4,5,4,2,1},
        {44,4,52,4,HORN,3, 0,1,5,0,4,1,5,6, 0,4,1,0,4,5,2,1},
        {55,3,42,4,BELL,1, 0,4,1,2,3,0,5,4, 7,6,7,4,3,4,2,0},
        {46,2,38,4,CELL,1, 0,3,5,0,6,3,1,4, 2,0,1,6,5,3,4,0},
        {43,2,72,4,HORN,3, 0,3,0,6,5,3,6,4, 0,4,4,7,6,5,3,4},
        {49,4,30,4,CELL,0, 0,0,1,5,0,3,1,0, 1,4,2,0,4,0,1,0},
        {50,1,60,3,PIPE,2, 0,6,3,4,0,2,3,6, 0,4,5,7,6,4,3,1},
        {48,1,42,4,HORN,1, 0,6,3,0,5,4,6,0, 4,7,6,4,3,5,2,0} // menu
    };
    final float[] l=new float[FRAMES],r=new float[FRAMES];
    int[] song;Random dice;int bits;
    float noise(){bits^=bits<<13;bits^=bits>>>17;bits^=bits<<5;return bits*4.656613e-10f;}
    void note(int voice,int degree,double start,double seconds,double volume,double pan){
        int midi=song[0]+12*Math.floorDiv(degree,7)+MODES[song[1]][Math.floorMod(degree,7)];
        double step=440*Math.pow(2,(midi-69)/12.)/RATE;
        int offset=(int)(start*RATE),n=Math.min((int)(RATE*seconds),FRAMES-offset);
        double p=0;float low=0;
        float left=(float)(volume*Math.sqrt((1-pan)*.5)),right=(float)(volume*Math.sqrt((1+pan)*.5));
        double detune=1.003+dice.nextDouble()*.002;
        for(int i=0;i<n;i++,p+=step){
            float t=(float)i/RATE,u=(float)i/n,v,tail=1-u;
            float env=Math.min(1,t*120)*Math.min(1,tail*4);
            switch(voice){
                case HARP:
                    v=wave(p)+.42f*tail*wave(2.002*p)+.19f*tail*wave(3.008*p)+.08f*wave(p*4.016);
                    env*=tail*tail/(1+3*t);break;
                case BELL:
                    v=.76f*wave(p)+.28f*wave(2.002*p)+.22f*wave(3.98*p)+.12f*wave(6.76*p)*tail;
                    env*=tail*tail/(1+t);break;
                case DRUM:
                    v=wave(49*t+1.9*Math.min(1,25*t))+.22f*wave(83*t)+.18f*noise()*Math.max(0,1-t*30);
                    env*=tail*tail;break;
                case SHAKER:
                    float raw=noise();v=raw-low;low+=.67f*v;env*=tail*tail*tail;break;
                case PIPE:
                    double phase=p+.034*wave(t*5.1)*Math.min(1,t*2);
                    v=wave(phase)+.17f*wave(phase*2)+.066f*wave(phase*3)+.043f*noise();
                    env*=Math.min(1,t*7)*(.79f+.09f*wave(t*4.6));break;
                case HORN:
                    double h=p+.041*wave(t*4.1);
                    v=.68f*wave(h)+.28f*wave(h*2)+.14f*wave(3*h)+.07f*wave(4*h)+.24f*wave(p*detune);
                    env*=Math.min(1,t*5);break;
                default:
                    double s=p+.024*wave(t*5.37);
                    v=.49f*wave(s)+.31f*wave(p*detune)+.21f*wave(p*.997)+.12f*wave(s*2)+.078f*wave(s*3)+.041f*wave(s*5);
                    env*=Math.min(1,t*(voice==VIOL?2:5))*(.91f+.08f*wave(t*2.7));
            }
            l[offset+i]+=v*env*left;r[offset+i]+=v*env*right;
        }
    }
    // Battle variations retain each region's melodic intervals but change the meter,
    // instrumentation, counterpoint and bass line. The final three are special scenes.
    void encounter(int id){
        int area=id-20;
        song=SCORE[area%19].clone();
        if(id==41){
            song=SCORE[19].clone();
            for(int i=0;i<32;i++){
                double t=i*3.75;
                int root=song[6+(i%8)]-7;
                note(CELL,root,t,5,.11,-.31);
                for(int j=0;j<6;j++)note(HARP,root+7+(j%3)*2,t+j*.625,2.1,.19,.37*wave(j/6.));
                if(i%2==0)note(PIPE,7+song[14+(i/2)%8],t+.63,3.8,.12,.19);
                if(i%4==3)note(BELL,14,t+1.875,3,.064,.48);
            }
            return;
        }
        int bars=id==39?80:id==40?72:52+area%6*4,beats=area%4==1?3:4;
        double bar=120./bars,beat=bar/beats;
        song[1]=area%2==0?1:3;song[0]-=3;
        for(int i=0;i<bars;i++){
            int root=song[6+(i+area)%8],motif=song[14+(i*3+area)%8];
            if(root>3)root-=7;
            double t=i*bar;
            boolean rest=i>=bars/2&&i<bars/2+4;
            int phrase=i%8;
            note(CELL,root-7,t,bar*1.17,.23,-.25);
            note(VIOL,root+4,t,bar*1.23,.135,.58);
            if(phrase%2==0)note(HORN,root,t,bar*1.9,.18,-.34);
            if(!rest){
                for(int j=0;j<beats*2;j++){
                    double onset=t+j*beat*.5;
                    if(j==0||j==beats+1||j==beats*2-1&&phrase==7)
                        note(DRUM,0,onset,.33,j==0?.45:.31,.01);
                    if(j%2==1)note(SHAKER,0,onset,.14,.061,j%3==0?.46:-.46);
                    int n=root+(j%4==1?4:j%4==3?7:0);
                    note(j%2==0?HARP:CELL,n,onset,beat*.69,.185,.34*wave(j/4.));
                }
            }
            int lead=rest?PIPE:area%3==1?HORN:area%3==2?VIOL:PIPE;
            if(phrase<6){
                note(lead,motif+7,t,beat*1.61,.15,-.08);
                note(lead,motif+7+(phrase%2==0?2:-1),t+1.5*beat,beat*1.7,.135,.04);
            }else{
                note(BELL,root+14,t,bar*1.61,.083,.46);
                note(HORN,root+7,t+beat,bar,.154,-.4);
            }
        }
    }
    void render(int id,File dir)throws IOException{
        Arrays.fill(l,0);Arrays.fill(r,0);dice=new Random(731+id);bits=12347+id;
        if(id>=20)encounter(id);else {
        song=SCORE[id];
        int bars=song[2],beats=song[3],lead=song[4],drive=song[5];
        double bar=120./bars,beat=bar/beats;
        for(int k=0;k<bars;k++){
            double t=k*bar;
            int section=k*6/bars,root=song[6+(k%8)];
            boolean bridge=section==3,finale=section==5;
            if(k>=bars-2)root=0;
            if(root>=4)root-=7;
            note(CELL,root-7,t,bar*1.35,.17,-.08);
            note(VIOL,root+4,t+.02,bar*1.58,.119,.45);
            note(VIOL,root+2,t,bar*1.38,.127,-.51);
            if(section>0&&section<5)note(VIOL,root+7,t+.13,bar*1.17,.071,.23);
            if(k%4==0)note(BELL,root+14,t,bar*1.5,.054,.75);
            int steps=beats*(drive>=2?2:1);
            for(int i=0;i<steps;i++){
                double b=t+i*bar/steps;
                if(!bridge&&(i==0||dice.nextDouble()>.16)){
                    int d=switch((i+id)%6){case 0,4 ->0;case 1,3->4;case 2->7;default->2;};
                    note(HARP,root+d+(k%2==0?7:0),b+.012*dice.nextDouble(),beat*2.5,
                        (i%2==0?.14:.093)*(finale?.65:1),.6*wave((k+i)/7.));
                }
                if(drive>=2&&!finale&&k>=2&&(!bridge||drive==3)){
                    if(i==0||i==4||drive==3&&i==steps-1)note(DRUM,0,b,.37,i==0?.32:.173,.04);
                    if(i%2!=0||drive==3)note(SHAKER,0,b,.127,.044,i%3==0?-.44:.54);
                }
            }
            if(k%4!=3&&!finale||k==bars-2){
                int first=song[14+((k*2)%8)],second=song[14+((k*2+1)%8)];
                int shift=lead==CELL?0:7;
                if(bridge)shift-=7;
                if(k==bars-2){first=0;second=0;}
                note(lead,shift+first,t,bar*.63,.168,-.16);
                if(k!=bars-2)note(lead,shift+second,t+bar*.5,bar*.65,.148,.1);
                if(section==2||section==4)note(lead==HARP?BELL:HARP,root+11,t+beat*1.45,beat*2,.09,.55);
            }else if(!finale)note(BELL,root+11,t,bar*1.3,.07,-.63);
        }
        }
        // Stereo feedback paths plus filtered environmental noise.
        float a=0,b=0,c=0,d=0,wind=.006f+(id==18||id==8||id==1?.012f:0);
        float peak=0;
        for(int i=0;i<FRAMES;i++){
            a+=.035f*(noise()-a);b+=.04f*(noise()-b);
            c+=.0017f*(a-c);d+=.0014f*(b-d);
            float air=wind*(.78f+.45f*wave(i/(RATE*8.7)));
            float x=l[i]+(a+8*c)*air,y=r[i]+(b+8*d)*air;
            if(i>=11731){x+=.18f*r[i-11731]+.17f*l[i-4447]+.1f*r[i-2617];y+=.19f*l[i-10211]+.18f*r[i-6599]+.09f*l[i-3187];}
            float fade=Math.min(1,i/(RATE*.12f))*Math.min(1,(FRAMES-1-i)/(RATE*3f));
            l[i]=x*fade;r[i]=y*fade;peak=Math.max(peak,Math.max(Math.abs(l[i]),Math.abs(r[i])));
        }
        if(!(peak>.08f&&Float.isFinite(peak)))throw new IOException("Empty cue");
        float gain=26300/peak;
        try(DataOutputStream out=new DataOutputStream(new BufferedOutputStream(new FileOutputStream(new File(dir,id+".wav")),262144))){
            out.writeBytes("RIFF");word(out,36+4*FRAMES);out.writeBytes("WAVEfmt ");word(out,16);
            word(out,0x20001);word(out,RATE);word(out,RATE*4);word(out,0x100004);
            out.writeBytes("data");word(out,4*FRAMES);
            byte[] buf=new byte[16384];
            for(int n=0;n<FRAMES;){
                int count=Math.min(4096,FRAMES-n);
                for(int i=0;i<count;i++,n++){
                    int x=Math.round(l[n]*gain),y=Math.round(r[n]*gain);
                    buf[4*i]=(byte)x;buf[4*i+1]=(byte)(x>>8);buf[4*i+2]=(byte)y;buf[4*i+3]=(byte)(y>>8);
                }
                out.write(buf,0,count*4);
            }
        }
        System.out.println("Mixed cue "+id);
    }
    static void word(DataOutputStream out,int v)throws IOException{out.writeInt(Integer.reverseBytes(v));}
    public static void main(String[] args)throws Exception{
        File dir=new File(args[0],"score");dir.mkdirs();
        boolean encode=args.length>1&&args[1].equals("--ogg");
        Score score=new Score();
        for(int i=0;i<42;i++){
            score.render(i,dir);
            if(!encode)continue;
            File wav=new File(dir,i+".wav"),ogg=new File(dir,i+".ogg");
            Process p=new ProcessBuilder("ffmpeg","-v","error","-nostdin","-y","-i",wav.getAbsolutePath(),
                "-ar","32000","-ac","2","-c:a","libvorbis","-q:a","1.5",ogg.getAbsolutePath()).inheritIO().start();
            if(p.waitFor()!=0||ogg.length()<16384||!wav.delete())throw new IOException("Unable to encode cue "+i);
        }
    }
}
