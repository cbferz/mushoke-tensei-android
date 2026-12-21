package com.cbferz.mushokutensei;

/** Shared survey used by both the terrain baker and the game. Z decreases northwards. */
final class Trail {
    static final int[][] ROUTES={
        {0,-6,9,3,-7},{0,8,-11,-19,4},{0,-14,-8,14,9},{0,4,0,-6,0},
        {0,13,16,-7,4},{0,-10,6,17,-4},{0,-3,-18,5,14},{0,8,2,10,0},
        {0,5,-12,6,19},{0,-17,-5,18,8},{0,14,-4,12,-2},{0,-4,8,-4,0},
        {0,12,5,-16,10},{0,-8,-21,-4,14},{0,9,-10,8,-15},{0,-9,0,9,0}};
    static int z(int i){return 40-i*19;}
    static float road(int id,float z){
        float p=Math.min(4,Math.max(0,(40-z)/19));
        int i=Math.min(3,(int)p);
        float k=p-i;
        int[] a=ROUTES[id];
        return a[i]+(a[i+1]-a[i])*k*k*(3-2*k);
    }
    static float height(int id,float x,float z){
        float d=x-road(id,z);
        float outer=Math.min(1,Math.max(0,(Math.abs(d)-3)*.06f));
        float a=(float)Math.sin(.12*z+id*1.9);
        float b=(float)Math.cos(.102*x+.081*z+id*.53);
        float c=(float)Math.sin(x*.29-z*.16+id);
        float amp=id/4==2?1.64f:id/4==1?1.32f:.93f;
        return (.48f*a+.4f*b+.12f*c+(b+.45f*c+.52f)*outer)*amp;
    }
}
