package com.bargeboss.game;

/** Catalog-owned boat carrier geometry, placement and continuous hoist state; no level rules. */
public final class BoatLiftModel {
    public final float X,Y,rise,SCALE,heading;
    private static final int BLUE=0xff407985,DARK=0xff263d43,CREAM=0xffc9c6a6;
    private final ArticulatedModel FAR,NEAR,TOP;
    private final ArticulatedModel.Pose FAR_POSE,NEAR_POSE,TOP_POSE;
    final ArticulatedModel STRAPS;
    private final ArticulatedModel[] SLINGS;
    final int STRAP_ROOT;
    BoatLiftModel(float x,float y,float rise,float scale,float heading){
        if(!Float.isFinite(x+y+rise+scale+heading) || scale<=0)throw new IllegalArgumentException("Invalid boat lift placement");
        X=x;Y=y;this.rise=rise;SCALE=scale;this.heading=heading;
        FAR=side(1);NEAR=side(-1);TOP=top();FAR_POSE=FAR.pose(1);NEAR_POSE=NEAR.pose(1);TOP_POSE=TOP.pose(0);
        STRAPS=straps(0);SLINGS=new ArticulatedModel[]{straps(-1),straps(1)};STRAP_ROOT=STRAPS.nodeId("travelift-webbing");prepare();
    }
    Rig create(){return new Rig();}
    public void prepare(){FAR.prepare(FAR_POSE);NEAR.prepare(NEAR_POSE);TOP.prepare(TOP_POSE);}
    public final class Rig {
        final ArticulatedModel.Motion motion=STRAPS.motion(STRAP_ROOT,0,1,0);
        final ArticulatedModel.Translation straps=STRAPS.translation(motion.pose(0));
        ArticulatedModel.Pose pose=straps.pose(0,0,0);
        final ArticulatedModel.Motion[] slingMotion={SLINGS[0].motion(SLINGS[0].nodeId("travelift-webbing"),0,1,0),SLINGS[1].motion(SLINGS[1].nodeId("travelift-webbing"),0,1,0)};
        final ArticulatedModel.Translation[] slingShift={SLINGS[0].translation(slingMotion[0].pose(0)),SLINGS[1].translation(slingMotion[1].pose(0))};
        final ArticulatedModel.Pose[] slingPose={slingShift[0].pose(0,0,0),slingShift[1].pose(0,0,0)};
        final ArticulatedModel.Translation far=FAR.translation(FAR_POSE),near=NEAR.translation(NEAR_POSE),top=TOP.translation(TOP_POSE);
        ArticulatedModel.Pose farPose=far.pose(0,0,0),nearPose=near.pose(0,0,0),topPose=top.pose(0,0,0);
        public float offsetX,offsetY,amount;
        public final BoatLiftModel model=BoatLiftModel.this;
        public void update(float value){amount=value;motion.pose(value);pose=straps.pose(offsetX,offsetY,0);for(int i=0;i<2;i++){slingMotion[i].pose(value);slingPose[i]=slingShift[i].pose(offsetX,offsetY,0);}}
        public void travel(float y){move(0,y);}
        public void move(float x,float y){if(x==offsetX && y==offsetY)return;offsetX=x;offsetY=y;farPose=far.pose(x,y,0);nearPose=near.pose(x,y,0);topPose=top.pose(x,y,0);update(amount);}
        public float[] exhaust(){return nearPose.point(NEAR.nodeId("travelift-exhaust"),0,0,0);}
        public float[] frameAnchor(float x,float y,float z){return topPose.point(0,x*SCALE,y*SCALE,z*SCALE);}
        public float[] anchor(float x,float y,float z){return pose.point(STRAP_ROOT,x*SCALE,y*SCALE,z*SCALE);}
    }
    private ArticulatedModel side(int side){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();float x=side*45;
        int root=b.node("travelift-side-"+side,-1,X,Y,rise/ArticulatedModel.Z_SCALE,heading,0);
        VehicleWear.box(b,root,x,0,16,9,78,9,BLUE,true);
        for(int end=-1;end<=1;end+=2){float y=end*30;
            b.box(root,x,y,40,7,8,46,BLUE,SurfaceMaterial.PAINTED_METAL);
            b.beam(root,x,y,23,x,y-end*18,59,3,DARK,SurfaceMaterial.PAINTED_METAL);
            int wheel=b.node("travelift-wheel-"+side+"-"+end,root,x+4,y,8,0,(float)Math.PI/2);
            b.cylinder(wheel,0,8,8,8,12,0xff20292b);b.cylinder(wheel,8,1,3,3,10,0xffa9a99c);
        }
        if(side<0){
            VehicleWear.box(b,root,-49,4,24,13,22,15,DARK,true);
            b.box(root,-56,4,31,2,15,5,CREAM,SurfaceMaterial.PAINTED_METAL);
            b.box(root,-51,20,8,14,10,3,0xff8a8a78,SurfaceMaterial.PAINTED_METAL);
            b.beam(root,-51,-2,31,-51,-2,44,2.3f,0xff444d4c,SurfaceMaterial.PAINTED_METAL);
            b.node("travelift-exhaust",root,-51,-2,44,0,0);
        }
        return b.buildScaled(SCALE,X,Y,rise/ArticulatedModel.Z_SCALE);
    }
    private ArticulatedModel top(){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();int root=b.node("travelift-overhead",-1,X,Y,rise/ArticulatedModel.Z_SCALE,heading,0);
        for(int side=-1;side<=1;side+=2){b.box(root,side*45,0,68,7,76,9,BLUE,SurfaceMaterial.PAINTED_METAL);
            for(int end=-1;end<=1;end+=2)b.box(root,side*26,end*24,73,9,12,5,CREAM,SurfaceMaterial.PAINTED_METAL);}
        for(int end=-1;end<=1;end+=2)VehicleWear.box(b,root,0,end*30,69,88,8,10,BLUE,true);
        return b.buildScaled(SCALE,X,Y,rise/ArticulatedModel.Z_SCALE);
    }
    private ArticulatedModel straps(int selectedEnd){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();
        int root=b.movingNode("travelift-webbing",-1,X,Y,rise/ArticulatedModel.Z_SCALE+52-18/ArticulatedModel.Z_SCALE,heading,0,0,0,-64);
        for(int end=-1;end<=1;end+=2){if(selectedEnd!=0 && end!=selectedEnd)continue;float y=end*24;
            // Eight-unit-wide webbing, less than one unit thick; U rests beneath the keel.
            b.beam(root,-26,y,0,-14,y,-12,8,.65f,0xff626950,SurfaceMaterial.PAINTED_METAL);
            b.beam(root,-14,y,-12,14,y,-12,8,.65f,0xff626950,SurfaceMaterial.PAINTED_METAL);
            b.beam(root,14,y,-12,26,y,0,8,.65f,0xff626950,SurfaceMaterial.PAINTED_METAL);
            for(int side=-1;side<=1;side+=2){b.box(root,side*26,y,2,4,9,5,CREAM,SurfaceMaterial.PAINTED_METAL);
                b.box(root,side*26,y,4,2,6,1,0xff485252,SurfaceMaterial.PAINTED_METAL);}
        }
        return b.buildScaled(SCALE,X,Y,rise/ArticulatedModel.Z_SCALE);
    }
    /** Frame-local masks and exact cord anchors, prepared once outside the depth walk. */
    public static final class Clips {
        final float[][] slings={ShoreOcclusion.EMPTY,ShoreOcclusion.EMPTY};
        final float[][] cords=new float[4][],anchors=new float[4][];
        Clips(){for(int i=0;i<4;i++)cords[i]=ShoreOcclusion.EMPTY;}
    }
    public Clips shore(Game g,Rig rig){
        Clips clips=new Clips();if(rig==null)return clips;
        RiverCamera c=g.layout.camera;float x=X+rig.offsetX,y=Y+rig.offsetY,sx=c.screenX(x,y),sy=c.screenY(x,y),pad=240*SCALE*c.scale;
        if(sx+pad<0 || sx-pad>g.layout.width || sy+pad<0 || sy-pad>g.layout.height)return clips;
        int i=0;for(int end=-1;end<=1;end+=2)for(int side=-1;side<=1;side+=2){
            float[] a=rig.anchor(side*26,end*24,4);clips.anchors[i]=a;
            // A quay BEHIND this upright cable cannot cover its elevated pixels.
            // Foreground quay tops/walls still hide the lower part of the cable.
            clips.cords[i]=ShoreOcclusion.region(g,c,x-Math.max(80,100*SCALE),y-Math.max(80,100*SCALE),x+Math.max(80,100*SCALE),y+Math.max(80,100*SCALE),c.screenY(a[0],a[1]));i++;
        }
        // Each U-shaped sling lies wholly inside the well. Its far attachment
        // supplies a conservative foreground cutoff; the opposite quay stays
        // in front of its submerged span, without erasing the far-side blocks.
        for(int end=0;end<2;end++){int a=end*2,b=a+1;float[] aa=clips.anchors[a],bb=clips.anchors[b];clips.slings[end]=clips.cords[aa[1]-aa[0]<bb[1]-bb[0]?a:b];}
        return clips;
    }
    public void drawRange(Game g,Painter p,Rig rig,float min,float max,Clips shore){
        if(rig==null)return;
        boolean suspension=rig.pose.overlapsDepth(min,max);
        if(!suspension && !rig.farPose.overlapsDepth(min,max) && !rig.nearPose.overlapsDepth(min,max) && !rig.topPose.overlapsDepth(min,max))return;
        // Disjoint X slabs: far chassis x>=36, rig |x|<=28, near chassis x<=-36.
        // Header undersides sit above every moving block and are drawn last.
        boolean positiveFar=-(float)StrictMath.cos(heading)+(float)StrictMath.sin(heading)<0;
        (positiveFar?FAR:NEAR).drawRange(g,p,positiveFar?rig.farPose:rig.nearPose,min,max);
        // Vertical cords share the webbing's XY/depth bounds. Do not install a
        // potentially large shore mask for unrelated particle/vessel slices.
        if(suspension){
            for(int order=0;order<2;order++){int i=(float)StrictMath.sin(heading)+(float)StrictMath.cos(heading)>=0?order:1-order;if(rig.slingPose[i].overlapsDepth(min,max)){
                float[] mask=shore.slings[i];if(mask.length>0)p.pushClipOutside(mask);
                try{SLINGS[i].drawRange(g,p,rig.slingPose[i],min,max);}
                finally{if(mask.length>0)p.popClip();}
            }}
            for(int i=0;i<4;i++){
                float[] a=shore.anchors[i];if(a==null)continue;
                float depth=a[1]-a[0];if(depth<=min || depth>max)continue;
                RiverCamera c=g.layout.camera;float sx=c.screenX(a[0],a[1]),sy=c.screenY(a[0],a[1]);
                float[] mask=shore.cords[i];if(mask.length>0)p.pushClipOutside(mask);
                try{p.line(sx,sy-(rise+71*SCALE*ArticulatedModel.Z_SCALE)*c.scale,sx,sy-a[2]*ArticulatedModel.Z_SCALE*c.scale,Math.max(.6f,.8f*c.scale),0xff6b746f);}
                finally{if(mask.length>0)p.popClip();}
            }
        }
        (positiveFar?NEAR:FAR).drawRange(g,p,positiveFar?rig.nearPose:rig.farPose,min,max);TOP.drawRange(g,p,rig.topPose,min,max);
    }
}
