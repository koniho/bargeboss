package com.bargeboss.game;

/** A floating lifting tray, with the same registered whole load as a crane.
 * It rides low in the water. The orange floats are equipment, not an extra hull. */
final class SalvageSledVehicleModel {
    private static final ArticulatedModel.Rigid FRAME=frame();
    final Body body;
    SalvageSledVehicleModel(int id,int load,float x,float y,float angle){
        body=VehicleCatalog.barge(id,load,x,y,angle);
        body.sled=this;
    }
    private static ArticulatedModel.Rigid frame(){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();int root=b.node("salvage-frame",-1,0,0,0,0,0);
        for(int side=-1;side<=1;side+=2){
            b.box(root,0,side*14,2,58,5,4,0xffa34a29,SurfaceMaterial.PAINTED_METAL);
            b.box(root,side*31,0,2,4,29,4,0xff515d69,SurfaceMaterial.STEEL);
            for(int j=-1;j<=1;j++)b.box(root,j*21,side*14,2.5f,3,6,4.6f,0xffddac52,SurfaceMaterial.SAFETY);
        }
        return b.build().rigid();
    }
    void draw(Game g,RiverPainter p){
        if(body.unloadingTicks>=CargoTransfer.PICK)return;
        float bob=WaterSurface.lift(g,body);
        VesselRipples.draw(g,p,body.id,body.x,body.y,body.angle,66,32,body.speed(),false);
        WaterFoam.bow(g,p,body);
        FRAME.drawSolid(g,p.canvas(),body.x,body.y,bob,body.angle,0,0);
        CargoView.lifted(g,p.canvas(),body,body.x,body.y,bob/ArticulatedModel.Z_SCALE,body.angle);
        RopeAttachment.fittings(g,p,body);
    }
    static int faces(){return FRAME.fragmentCount();}
}
