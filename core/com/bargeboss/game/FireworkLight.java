package com.bargeboss.game;

/** Bounded simulation-owned burst lights. Particle recycling cannot erase a light early. */
final class FireworkLight {
    static final int CAPACITY=16,LIFE=36;
    static final float RADIUS=420;
    final float[] x=new float[CAPACITY],y=new float[CAPACITY],z=new float[CAPACITY];
    final int[] color=new int[CAPACITY],left=new int[CAPACITY];private int next;
    void reset(){java.util.Arrays.fill(left,0);next=0;}
    void step(){for(int i=0;i<CAPACITY;i++)if(left[i]>0)left[i]--;}
    void burst(float px,float py,float pz,int tint){int i=next++%CAPACITY;x[i]=px;y[i]=py;z[i]=pz;color[i]=tint;left[i]=LIFE;}
    float power(int i){float t=left[i]/(float)LIFE;return 2.2f*t*t;}
    void sample(float[] weights,float wx,float wy){for(int i=0;i<CAPACITY;i++)if(left[i]>0)SurfaceLighting.add(weights,wx,wy,x[i],y[i],z[i]*ArticulatedModel.Z_SCALE,RADIUS,power(i));}
    void lights(MooredBoatLight.Lights out,float wx,float wy,float heave){for(int i=0;i<CAPACITY;i++)if(left[i]>0)out.add(x[i]-wx,y[i]-wy,z[i]-heave,RADIUS,power(i),color[i]);}
    void tint(Painter p,int source,int frame,float sx,float sy,float size,float wx,float wy,float alpha){
        tint(p,source,frame,sx,sy,size,size,wx,wy,alpha);
    }
    void tint(Painter p,int source,int frame,float sx,float sy,float width,float height,float wx,float wy,float alpha){
        float red=0,green=0,blue=0;
        for(int i=0;i<CAPACITY;i++)if(left[i]>0){float dx=x[i]-wx,dy=y[i]-wy,e=power(i)*VesselShoreLight.falloff(dx*dx+dy*dy+z[i]*z[i],RADIUS);
            red+=e*(color[i]>>16&255)/255f;green+=e*(color[i]>>8&255)/255f;blue+=e*(color[i]&255)/255f;}
        float max=Math.max(red,Math.max(green,blue));if(max<.01f)return;
        int tint=0xff000000|Math.round(red/max*255)<<16|Math.round(green/max*255)<<8|Math.round(blue/max*255);
        p.spriteTint(source,frame,sx,sy,width,height,0,Math.min(.65f,max*.5f)*alpha,tint);
    }
}
