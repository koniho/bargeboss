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
 public static float opacity(int light,float angle,boolean river){
  return visible(light,SpriteAtlas.pose(SpriteAtlas.TUG,angle,river))?1:0;
 }
 public static float offset(int light,float angle,boolean river,boolean vertical){
  return ModelVesselArt.offset(modelId(light),angle,river,vertical);
 }
}
