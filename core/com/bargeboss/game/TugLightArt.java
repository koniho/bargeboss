package com.bargeboss.game;
/** Model-owned emitter positions and camera-ray visibility, shared by all hosts. */
public final class TugLightArt {
 public static final int COUNT=3;
 private static final float STEP=(float)(StrictMath.PI/32);
 private TugLightArt(){}
 private static String modelId(int light){return light==0?"light.mast":light==1?"light.bow.port":"light.bow.starboard";}
 public static String id(int light){return modelId(light);}
 public static float u(int light,int frame){return ModelVesselAnchors.values(modelId(light),false)[frame];}
 public static float v(int light,int frame){return ModelVesselAnchors.values(modelId(light),true)[frame];}
 public static boolean visible(int light,int frame){return ModelLightVisibility.V[light][frame];}
 private static int frame(float angle,boolean river){int a=(int)StrictMath.floor(angle/STEP)+(river?RiverCamera.DIRECTION_OFFSET*2:0);return (a%64+64)%64;}
 public static float opacity(int light,float angle,boolean river){
  int a=frame(angle,river),b=(a+1)%64;float heading=angle/STEP,t=Physics.clamp((heading-(float)StrictMath.floor(heading)-.4f)*5,0,1);t=t*t*(3-2*t);
  return (visible(light,a)?1-t:0)+(visible(light,b)?t:0);
 }
 public static float offset(int light,float angle,boolean river,boolean vertical){
  int a=frame(angle,river),b=(a+1)%64;float t=SpriteAtlas.attachmentBlend(angle);
  float wa=visible(light,a)?1-t:0,wb=visible(light,b)?t:0,total=wa+wb;
  if(total==0)return ModelVesselArt.offset(modelId(light),angle,river,vertical);
  float[] values=ModelVesselAnchors.values(modelId(light),vertical);
  return (values[a]*wa+values[b]*wb)/total-(vertical?.72f:.5f);
 }
}
