package com.bargeboss.game;

/** Six alongside berths fitted to the surveyed northwest seawall, with no floating enclosure. */
final class PoliceQuay {
    static final int COUNT=6;
    static final float OFFSET=34;
    static final float[] X=new float[COUNT],Y=new float[COUNT],ANGLE=new float[COUNT],WALL_X=new float[COUNT],WALL_Y=new float[COUNT],NX=new float[COUNT],NY=new float[COUNT],LENGTH=new float[COUNT];
    private static final ArticulatedModel[] MODELS=new ArticulatedModel[COUNT];
    private static final ArticulatedModel.Pose[] POSES=new ArticulatedModel.Pose[COUNT];
    static {
        float[] coast=MontroseHarbor.COAST;
        for(int i=0;i<COUNT;i++){
            int k=(10+i)*2;float dx=coast[k+2]-coast[k],dy=coast[k+3]-coast[k+1],length=Physics.length(dx,dy);
            WALL_X[i]=(coast[k]+coast[k+2])*.5f;WALL_Y[i]=(coast[k+1]+coast[k+3])*.5f;
            NX[i]=-dy/length;NY[i]=dx/length;ANGLE[i]=(float)StrictMath.atan2(dy,dx);LENGTH[i]=length;
            X[i]=WALL_X[i]+NX[i]*OFFSET;Y[i]=WALL_Y[i]+NY[i]*OFFSET;
            MODELS[i]=model(i);POSES[i]=MODELS[i].pose(0);
        }
    }
    static float cleatX(int i,int end){return WALL_X[i]+NY[i]*end*34-NX[i]*7;}
    static float cleatY(int i,int end){return WALL_Y[i]-NX[i]*end*34-NY[i]*7;}
    static boolean reserved(float x,float y){
        for(int i=0;i<COUNT;i++){float dx=x-X[i],dy=y-Y[i];if(Math.abs(dx*NY[i]-dy*NX[i])<65 && Math.abs(dx*NX[i]+dy*NY[i])<62)return true;}return false;
    }
    private static ArticulatedModel model(int i){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();float deck=MontroseHarbor.LAND_RISE/ArticulatedModel.Z_SCALE;
        int root=b.node("police-quay-"+i,-1,WALL_X[i],WALL_Y[i],0,ANGLE[i],0);
        // Cap sits over existing solid land. The water-side face is the surveyed seawall.
        b.box(root,0,-5,deck-.4f,LENGTH[i]-2,10,1.8f,0xff95968a,SurfaceMaterial.CONCRETE);
        b.box(root,0,.3f,deck-2,LENGTH[i]-2,1.3f,3,0xff5b625f,SurfaceMaterial.STEEL);
        for(int end=-1;end<=1;end+=2){float x=end*34;
            b.box(root,x,-7,deck+1,9,7,1.3f,0xff424c50,SurfaceMaterial.STEEL);
            b.box(root,x,-7,deck+4,3,3,6,0xff56616a,SurfaceMaterial.STEEL);
            b.box(root,x,-7,deck+7,11,3.7f,2.5f,0xff778184,SurfaceMaterial.STEEL);
            b.box(root,x,-13,deck+.7f,12,2,1,0xffb5a570,SurfaceMaterial.SAFETY);
        }
        for(int k=-1;k<=1;k++){
            float x=k*23;b.box(root,x,2,8,8,5,15,0xff252d31);
            b.box(root,x,4.7f,8,4.8f,.8f,12,0xff353e41);
            b.beam(root,x-2,1,15,x-2,-4,deck,.65f,0xff667170,SurfaceMaterial.STEEL);
            b.beam(root,x+2,1,15,x+2,-4,deck,.65f,0xff667170,SurfaceMaterial.STEEL);
        }
        if(i%2==0){float x=LENGTH[i]*.5f-10;
            for(int side=-1;side<=1;side+=2)b.beam(root,x+side*3,2,-2,x+side*3,2,deck+5,.8f,0xff8b9692,SurfaceMaterial.STEEL);
            for(int z=1;z<deck;z+=4)b.beam(root,x-3,2,z,x+3,2,z,.7f,0xff8b9692,SurfaceMaterial.STEEL);
        }
        // A low shoreside guardrail delineates the working berth, leaving the mooring edge open.
        for(int end=-1;end<=1;end+=2)b.beam(root,end*(LENGTH[i]*.5f-5),-24,deck,end*(LENGTH[i]*.5f-5),-24,deck+13,1,0xff5a686c,SurfaceMaterial.STEEL);
        b.beam(root,-LENGTH[i]*.5f+5,-24,deck+12,LENGTH[i]*.5f-5,-24,deck+12,.9f,0xff7c8989,SurfaceMaterial.STEEL);
        return b.build();
    }
    static int berth(int sorted){return COUNT-1-sorted;}
    static float depth(Game g,int sorted){int i=berth(sorted);return g.layout.camera.screenY(WALL_X[i],WALL_Y[i]);}
    static void draw(Game g,Painter p,WakePatrolJob job,int sorted){
        int i=berth(sorted);RiverCamera c=g.layout.camera;float sx=c.screenX(WALL_X[i],WALL_Y[i]),sy=c.screenY(WALL_X[i],WALL_Y[i]);
        if(sx<-150*c.scale || sx>g.layout.width+150*c.scale || sy<-100*c.scale || sy>g.layout.height+100*c.scale)return;
        MODELS[i].draw(g,p,POSES[i]);
        for(int j=0;j<WakePatrolJob.SPEEDERS;j++)if(job.impounded[j] && job.slot[j]==i){Body boat=job.speeders[j];
            for(int end=-1;end<=1;end+=2){
                float along=end*boat.half*.65f,wx=boat.x+NY[i]*along-NX[i]*boat.radius*.7f,wy=boat.y-NX[i]*along-NY[i]*boat.radius*.7f;
                float ax=c.screenX(wx,wy),ay=c.screenY(wx,wy)-(5+WaterSurface.lift(g,boat))*c.scale;
                float bx=c.screenX(cleatX(i,end),cleatY(i,end)),by=c.screenY(cleatX(i,end),cleatY(i,end))-(MontroseHarbor.LAND_RISE+5)*c.scale;
                p.ropeSegment(ax,ay,bx,by,Math.max(1,1.1f*c.scale),0,Physics.length(bx-ax,by-ay),0xffb5a784);
            }
        }
    }
}
