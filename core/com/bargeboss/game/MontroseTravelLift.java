package com.bargeboss.game;

/** Rigid frame partitions surround two broad webbing slings and exact hoist anchors. */
public final class MontroseTravelLift {
    public static final float SCALE=.75f;
    public static final float X=MontroseHaulout.X,Y=MontroseHaulout.Y;
    private static final BoatLiftModel MODEL=VehicleCatalog.boatLiftModel(X,Y,MontroseHarbor.LAND_RISE,SCALE,0);
    static final ArticulatedModel STRAPS=MODEL.STRAPS;
    static final int STRAP_ROOT=MODEL.STRAP_ROOT;
    static BoatLiftModel.Rig createRig(){return VehicleCatalog.boatLift(X,Y,MontroseHarbor.LAND_RISE,SCALE,0);}
    private static final float[][] APRON={quad(1015,90,1105,205),quad(1015,205,1040,275),quad(1080,205,1105,275)};
    private MontroseTravelLift(){}
    static float planX(float x){return 1060+(x-1060)*SCALE;}
    static float planY(float y){return 240+(y-240)*SCALE;}
    static float worldX(float x){return MontroseHarbor.mapX(planX(x));}
    static float worldY(float y){return MontroseHarbor.mapY(planY(y));}
    private static float[] quad(float l,float t,float r,float b){return new float[]{worldX(l),worldY(t),worldX(r),worldY(t),worldX(r),worldY(b),worldX(l),worldY(b)};}
    public static void prepare(){MODEL.prepare();}
    static float[] exhaust(){return createRig().exhaust();}
    static void exhaust(Game g){if(g.haulout.rig==null)return;float[] a=g.haulout.rig.exhaust();g.smoke.shore(a[0],a[1],a[2]*ArticulatedModel.Z_SCALE,.65f);}
    public static void apron(Game g,Painter p){
        for(float[] q:APRON)MontroseShoreArt.surface(p,g.layout.camera,q,MontroseHarbor.LAND_RISE,SurfaceMaterial.CONCRETE,0xff73796f,.08f);

    }
    static BoatLiftModel.Clips shore(Game g){return MODEL.shore(g,g.montroseStage()?g.haulout.rig:null);}
    static void drawRange(Game g,Painter p,float min,float max,BoatLiftModel.Clips clips){MODEL.drawRange(g,p,g.haulout.rig,min,max,clips);}
}
