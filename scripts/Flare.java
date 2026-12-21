import java.io.*;

/** Three banks of 8x8 animated masks. RGBA are independent, one school per channel.
 * Each strip can be uploaded directly, with no full texture bitmap on the Java heap. */
public class Flare {
    static final double PI=Math.PI,TAU=2*PI;
    static double sat(double v){return Math.max(0,Math.min(1,v));}
    static double beam(double d,double width){double q=d/width;return 1/(1+q*q);}
    static double hash(int x,int y){
        int h=x*374761393+y*668265263;h=(h^(h>>>13))*1274126177;
        return (h>>>8)*0x1.0p-24;
    }
    static double noise(double x,double y){
        int i=(int)Math.floor(x),j=(int)Math.floor(y);
        double a=x-i,b=y-j;a=a*a*(3-2*a);b=b*b*(3-2*b);
        return (hash(i,j)*(1-a)+hash(i+1,j)*a)*(1-b)+(hash(i,j+1)*(1-a)+hash(i+1,j+1)*a)*b;
    }
    static void bake(byte[][] rows,int i,double x,double y,double t){
        double r=Math.sqrt(x*x+y*y);if(r>=1)return;
        double a=Math.atan2(y,x),u=1-(1-t)*(1-t),ring=.13+.63*u;
        double b=noise(x*4+t*3,y*4-t*5)-.5;
        double n=.5*b+.31*(noise(11*x+b,11*y-t*5)-.5)+.19*(noise(29*x,29*y-8*t)-.5);
        double fall=sat((1-r)*9)*sat((1-t)*3);
        double sun=beam(r,.15+.17*t),edge=r-ring;
        double ray=noise(64*Math.cos(a)+r*.81,64*Math.sin(a)+t*.78);
        double core=.92*sun+beam(r,.055);
        double plume=beam(edge+n*.38,.026+.073*t),spark=beam(edge-n*.52,.012);
        double star=beam(Math.sin(a*4)*r,.014)*beam(r,.37);
        double crescent=beam(Math.sin(a*2+r*6-t*5),.115);
        double ripples=.7*beam(edge+.14+.033*n,.014)+.3*beam(edge-.12-.046*n,.006);
        double web=beam(Math.sin(a*3+9*n+r*.94),.077);
        double crystal=beam(Math.sin(6*a)*r,.027);
        double petal=beam(edge+.31*Math.pow(Math.sin(a*3+t),2),.016);
        double rune=beam(Math.max(Math.abs(x),Math.abs(y))+.44*Math.min(Math.abs(x),Math.abs(y))-ring,.017);
        double fire=core+.65*plume+Math.max(0,.64-r+n*.9)*(.93+ray)+spark*ray;
        double wave=core*.56+.84*beam(edge+.094*n,.025)+ripples+.38*plume+.6*crescent*sun;
        double rock=core*.7+plume*ray+.86*web*sat((ring-r)*4)+spark*ray;
        double wind=core*.42+crescent*(.94+.49*n)+.59*beam(Math.sin(a*2+8*r-t*5+.6),.21);
        double ice=.64*core+crystal*(.66+.6*ray)+.36*rune+spark*.53+.36*web;
        double heal=.74*core+1.25*beam(x*y,.003)*sat((.68-r)*3)+.84*petal;
        double clean=core*.52+petal+beam(edge-.12*Math.cos(8*a),.019)+.52*star;
        double light=core+1.06*star+beam(r-.52*ring,.012)+.89*ray*ray*ray*beam(r,.52);
        double shield=.35*core+rune+.39*beam(edge-.02,.13)+.68*beam(edge+.08,.009)+.19*web;
        double call=core*.56+web*beam(edge,.21)+plume*.77+beam(Math.sin(5*a+r*3+t*4),.072)*.62;
        double fusion=.45*core+crescent*plume+petal*.32+beam(Math.sin(2*a+r*6+5*t),.145)*.8+spark*.61;
        double voidStar=core+star*.87+beam(edge+.29,.016)+.66*beam(Math.sin(a*3-r*8+t*4),.072);
        put(rows[0],i,fall,fire,wave,rock,wind);
        put(rows[1],i,fall,ice,heal,clean,light);
        put(rows[2],i,fall,shield,call,fusion,voidStar);
        // Master sigils. Rotating feathers, foam, fractured stone and a closing iris.
        double orbit=beam(r-.59-.22*Math.sin(3*a+5*t),.021);
        double flame=beam(Math.sin(a*7+n*6-t*3+r*5),.18)*beam(edge,.29);
        double rays=beam(Math.cos(9*a-t*3)*r,.014)*beam(r-.51,.33);
        double shard=beam(Math.abs(x)+Math.abs(y)-ring,.028)*(.55+ray);
        double knot=beam(Math.sin(a*4-12*r+t*6),.151)*beam(r-.53,.28);
        double pulse=.67*beam(r-1+u,.035)+beam(r-.32,.026);
        put(rows[3],i,fall,flame+.6*core+orbit,orbit+ripples+.56*knot,shard+web*.43+spark,knot+orbit+.33*star);
        put(rows[4],i,fall,rays+web*.41+spark,petal+orbit+.51*star,pulse+star+.42*rune,star+rays+shard);
        put(rows[5],i,fall,rune+shard+beam(edge-.15,.012),orbit+knot+.38*core,knot+flame+.39*plume,pulse+web*.44+.73*rays);
    }
    static void put(byte[] row,int i,double k,double a,double b,double c,double d){
        row[i]=(byte)(255*sat(a*k));row[i+1]=(byte)(255*sat(b*k));
        row[i+2]=(byte)(255*sat(c*k));row[i+3]=(byte)(255*sat(d*k));
    }
    public static void main(String[] args)throws Exception{
        int side=Integer.parseInt(args[1]);
        File dir=new File(args[0],"flares");dir.mkdirs();
        for(int band=0;band<8;band++){
            byte[][] buf=new byte[6][8*side*side*4];
            for(int j=0;j<8;j++)for(int y=0;y<side;y++)for(int x=0;x<side;x++){
                int i=(y*8*side+j*side+x)*4;
                bake(buf,i,(x+.5)*2/side-1,(y+.5)*2/side-1,(band*8+j)/63.);
            }
            for(int k=0;k<6;k++)try(FileOutputStream out=new FileOutputStream(new File(dir,k+"_"+band+".flare"))){out.write(buf[k]);}
        }
    }
}
