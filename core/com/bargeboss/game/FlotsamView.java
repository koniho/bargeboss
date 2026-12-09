package com.bargeboss.game;

/** Three reusable rigid debris meshes; no image atlases or draw-time geometry preparation. */
final class FlotsamView {
    private static final ArticulatedModel.Rigid[] MODELS={model(0),model(1),model(2)};
    static void prepare(){}
    private static ArticulatedModel.Rigid model(int kind){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();int root=b.node("debris",-1,0,0,0,0,0);
        if(kind==0){b.box(root,0,0,3,12,12,6,0xffa88a54,SurfaceMaterial.WOOD);b.beam(root,-5,-5,6,5,5,6,1.8f,0xff594b37);b.beam(root,-5,5,6,5,-5,6,1.8f,0xff594b37);}
        else if(kind==1){b.box(root,0,0,2,24,5,4,0xff816e4c,SurfaceMaterial.WOOD);b.box(root,-4,1,4,17,3,2,0xffb79a65,SurfaceMaterial.WOOD);}
        else{b.cylinder(root,0,10,7,7,8,0xffd8a640);b.cylinder(root,2,1.5f,7.5f,7.5f,8,0xff4b5557);b.cylinder(root,7,1.5f,7.5f,7.5f,8,0xff4b5557);}
        return b.build().rigid();
    }
    static void draw(Game g,Painter p,FlotsamSweep s){
        RiverCamera c=g.layout.camera;
        float[] clip=ShoreOcclusion.view(g,c,30,p.supportsUnionClips());if(clip.length>0)p.pushClipOutside(clip);
        try{for(int i=0;i<FlotsamSweep.PIECES;i++)if(s.state[i]!=FlotsamSweep.BANKED){
            float sx=c.screenX(s.x[i],s.y[i]),sy=c.screenY(s.x[i],s.y[i]);if(sx<-60 || sy<-60 || sx>g.layout.width+60 || sy>g.layout.height+60)continue;
            FloatingPose pose=s.poses[i];float x=s.x[i],y=s.y[i],rise=pose.heave;
            if(s.state[i]==FlotsamSweep.HELD){
                pose=s.boom.body.floatingPose;float along=s.boom.along(x,y),across=s.boom.across(x,y);
                x=s.boom.x(pose.localX(along,across,0),pose.localY(along,across,0));
                y=s.boom.y(pose.localX(along,across,0),pose.localY(along,across,0));
                rise=1+pose.rise(along,across,0);
            }
            MODELS[s.kind[i]].drawSolid(g,p,x,y,rise,s.angle[i],pose.pitch,pose.roll);
        }
        }finally{if(clip.length>0)p.popClip();}
        MontroseJob.ring(g,p,FlotsamSweep.DEPOT_X,FlotsamSweep.DEPOT_Y,95,SoftCue.YELLOW,1);
        if(s.unload>0)SoftCue.ring(p,c.screenX(FlotsamSweep.DEPOT_X,FlotsamSweep.DEPOT_Y),c.screenY(FlotsamSweep.DEPOT_X,FlotsamSweep.DEPOT_Y),25,s.unload/90f,SoftCue.YELLOW,2);
    }
}
