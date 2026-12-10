package com.bargeboss.game;

/** Solid quay bollard for mooring tie points: a dark cast-iron post on a bolted base, flaring into a mushroom
 * head with a safety-yellow cap so the line's target reads from any heading. Model units are world units with
 * +Z up; the origin is the base centre on the quay deck. */
final class BollardModel {
    private BollardModel(){}
    static final int IRON=0xff2e3439,IRON_LIT=0xff4a535a,BOLT=0xff7b8584,CAP=0xffe2ab35;
    private static ArticulatedModel.Rigid near,far;
    static synchronized ArticulatedModel.Rigid model(boolean detailed){
        if(near==null){near=build(true).rigid();far=build(false).rigid();}
        return detailed?near:far;
    }
    private static ArticulatedModel build(boolean detailed){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();int n=b.node("bollard",-1,0,0,0,0,0);int sides=detailed?12:8;
        b.cylinder(n,0,.9f,5.6f,5.3f,sides,IRON_LIT);           // bolted base plate
        b.cylinder(n,.9f,4.5f,3.4f,2.9f,sides,IRON);           // waisted post
        b.cylinder(n,5.4f,1.2f,2.9f,4.7f,sides,IRON);          // flared neck
        b.cylinder(n,6.6f,1f,4.7f,4.3f,sides,CAP);             // mushroom head, safety yellow
        if(detailed)for(int i=0;i<4;i++){double a=StrictMath.PI*(i+.5)/2;
            float x=4.3f*(float)StrictMath.cos(a),y=4.3f*(float)StrictMath.sin(a);b.box(n,x,y,1.2f,1f,1f,.5f,BOLT);}
        return b.build();
    }
    /** Draws the bollard with its base at the given quay point; (x,y) already include the quay rise. */
    static void draw(Game g,Painter canvas,float x,float y){
        model(g.layout.camera.scale>1.2f).drawSolid(g,canvas,x,y,0,0,0,0);
    }
}
