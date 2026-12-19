package com.cbferz.mushokutensei;

/** Column-major transforms shared by articulated rigs and the two render passes. */
final class Math3 {
    static final float PI=(float)Math.PI, TAU=2*PI;
    static float sin(double x){return (float)Math.sin(x);}
    static float cos(double x){return (float)Math.cos(x);}
    static float len(float x,float y){return (float)Math.sqrt(x*x+y*y);}
    static float clamp(float x,float a,float b){return Math.max(a,Math.min(x,b));}
    static float sat(float x){return clamp(x,0,1);}
    static float ease(float x){x=sat(x);return x*x*(3-2*x);}
    static float turn(float a,float b,float t){return a+(float)Math.atan2(sin(b-a),cos(b-a))*sat(t);}
    static float[] id(){return new float[]{1,0,0,0,0,1,0,0,0,0,1,0,0,0,0,1};}
    static float[] at(float x,float y,float z){float[] a=id();a[12]=x;a[13]=y;a[14]=z;return a;}
    static float[] mul(float[] a,float[] b){
        float[] r=new float[16];
        for(int j=0;j<16;j+=4)for(int i=0;i<4;i++)
            r[j+i]=a[i]*b[j]+a[4+i]*b[j+1]+a[8+i]*b[j+2]+a[12+i]*b[j+3];
        return r;
    }
    static float[] rx(float t){float[] a=id();a[5]=a[10]=cos(t);a[6]=sin(t);a[9]=-a[6];return a;}
    static float[] ry(float t){float[] a=id();a[0]=a[10]=cos(t);a[8]=sin(t);a[2]=-a[8];return a;}
    static float[] rz(float t){float[] a=id();a[0]=a[5]=cos(t);a[1]=sin(t);a[4]=-a[1];return a;}
    static float[] pivot(float x,float y,float z,float[] rotation){
        return mul(at(x,y,z),mul(rotation,at(-x,-y,-z)));
    }
    static float[] view(float x,float y,float z,float yaw,float tilt){
        return mul(rx(tilt),mul(ry(yaw),at(-x,-y,-z)));
    }
    static float[] perspective(float fov,float aspect,float n,float f){
        float[] a=new float[16];a[5]=1/(float)Math.tan(fov*.5);a[0]=a[5]/aspect;
        a[10]=-(f+n)/(f-n);a[11]=-1;a[14]=-2*f*n/(f-n);return a;
    }
}
