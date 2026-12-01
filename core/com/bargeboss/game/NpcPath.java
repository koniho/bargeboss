package com.bargeboss.game;

/** Immutable cubic route with bounded arc-length lookup; position and heading stay continuous. */
public final class NpcPath {
    private static final int SAMPLES=32;
    private final float[][] curves;
    private final float[] distances;
    public final float length;
    public NpcPath(float[]... curves){
        if(curves.length==0)throw new IllegalArgumentException("Empty NPC route");
        this.curves=new float[curves.length][];distances=new float[curves.length*SAMPLES+1];
        if(curves[0]==null || curves[0].length!=8)throw new IllegalArgumentException("Cubic route needs four points");
        float total=0,px=curves[0][0],py=curves[0][1];
        for(int c=0;c<curves.length;c++){
            if(curves[c].length!=8)throw new IllegalArgumentException("Cubic route needs four points");
            this.curves[c]=curves[c].clone();
            for(float v:curves[c])if(!Float.isFinite(v))throw new IllegalArgumentException("Nonfinite NPC route");
            if(c>0 && Physics.length(curves[c][0]-px,curves[c][1]-py)>.01f)throw new IllegalArgumentException("Disconnected NPC route");
            for(int i=1;i<=SAMPLES;i++){float t=i/(float)SAMPLES,x=value(curves[c],0,t),y=value(curves[c],1,t);total+=Physics.length(x-px,y-py);distances[c*SAMPLES+i]=total;px=x;py=y;}
        }
        if(total<.01f)throw new IllegalArgumentException("Zero length NPC route");length=total;
    }
    public NpcPath reversed(){float[][] reverse=new float[curves.length][8];for(int i=0;i<curves.length;i++)for(int j=0;j<4;j++){reverse[i][j*2]=curves[curves.length-1-i][6-j*2];reverse[i][j*2+1]=curves[curves.length-1-i][7-j*2];}return new NpcPath(reverse);}
    private static float value(float[] q,int axis,float t){float u=1-t;return u*u*u*q[axis]+3*u*u*t*q[axis+2]+3*u*t*t*q[axis+4]+t*t*t*q[axis+6];}
    public void sample(float distance,float[] out){
        float d=Physics.clamp(distance,0,length);int lo=0,hi=distances.length-1;
        while(lo+1<hi){int mid=(lo+hi)/2;if(distances[mid]<=d)lo=mid;else hi=mid;}
        int segment=Math.min(curves.length-1,lo/SAMPLES),index=lo-segment*SAMPLES;
        float t=(index+(d-distances[lo])/Math.max(.000001f,distances[hi]-distances[lo]))/SAMPLES;t=Physics.clamp(t,0,1);
        float[] q=curves[segment];float u=1-t;
        out[0]=value(q,0,t);out[1]=value(q,1,t);
        float dx=3*u*u*(q[2]-q[0])+6*u*t*(q[4]-q[2])+3*t*t*(q[6]-q[4]);
        float dy=3*u*u*(q[3]-q[1])+6*u*t*(q[5]-q[3])+3*t*t*(q[7]-q[5]);
        out[2]=(float)StrictMath.atan2(dy,dx);
    }
    public static float[] line(float x,float y,float xx,float yy){return new float[]{x,y,x+(xx-x)/3,y+(yy-y)/3,x+(xx-x)*2/3,y+(yy-y)*2/3,xx,yy};}
}
