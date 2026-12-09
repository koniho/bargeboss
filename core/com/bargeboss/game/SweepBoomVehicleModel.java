package com.bargeboss.game;

/** Catalog-owned rigid floating boom. Local +X is the open mouth; the pocket trails behind it. */
final class SweepBoomVehicleModel {
    static final float[] X={0,-65,-90,-65,0},Y={-48,-38,0,38,48};
    private static final ArticulatedModel.Rigid MODEL=build();
    final Body body;
    SweepBoomVehicleModel(int id,float x,float y,float angle){
        body=new Body(id,-1,x,y,angle,false,true,false);
        body.floatingPose=new FloatingPose(45,48);
    }
    private static ArticulatedModel.Rigid build(){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();int root=b.node("sweep-boom",-1,0,0,0,0,0);
        for(int i=0;i<4;i++){
            b.beam(root,X[i],Y[i],1,X[i+1],Y[i+1],1,3,0xff263e42,SurfaceMaterial.PAINTED_METAL);
            for(int k=0;k<4;k++){
                float t=(k+.5f)/4,x=X[i]+(X[i+1]-X[i])*t,y=Y[i]+(Y[i+1]-Y[i])*t;
                b.box(root,x,y,3,9,7,6,k%2==0?0xffd78029:0xffd1bd83,SurfaceMaterial.PAINTED_METAL);
            }
        }
        b.beam(root,0,-48,2,16,0,2,1.3f,0xffc8b784);
        b.beam(root,16,0,2,0,48,2,1.3f,0xffc8b784);
        return b.build().rigid();
    }
    float x(float along,float across){return body.x+(float)StrictMath.cos(body.angle)*along-(float)StrictMath.sin(body.angle)*across;}
    float y(float along,float across){return body.y+(float)StrictMath.sin(body.angle)*along+(float)StrictMath.cos(body.angle)*across;}
    float along(float x,float y){return (x-body.x)*(float)StrictMath.cos(body.angle)+(y-body.y)*(float)StrictMath.sin(body.angle);}
    float across(float x,float y){return -(x-body.x)*(float)StrictMath.sin(body.angle)+(y-body.y)*(float)StrictMath.cos(body.angle);}
    void draw(Game g,Painter p){
        float[] clip=ShoreOcclusion.region(g,g.layout.camera,body.x-120,body.y-120,body.x+120,body.y+120,Float.NEGATIVE_INFINITY,p.supportsUnionClips());
        if(clip.length>0)p.pushClipOutside(clip);
        try{MODEL.drawSolid(g,p,body.x,body.y,1+body.floatingPose.heave,body.angle,body.floatingPose.pitch,body.floatingPose.roll);}finally{if(clip.length>0)p.popClip();}
    }
    static int faces(){return MODEL.fragmentCount();}
}
