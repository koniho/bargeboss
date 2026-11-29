package com.bargeboss.game;

/** Low face-count evergreen crowns with real normals and shared world-space lighting. */
final class IslandTrees {
    private IslandTrees(){}
    static ArticulatedModel build(int variant,float x,float y,float size){return build(variant,x,y,size,false);}
    static ArticulatedModel build(int variant,float x,float y,float size,boolean distant){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();
        int n=b.node("island-evergreen",-1,x,y,IslandArt.TOP/ArticulatedModel.Z_SCALE,0,0);
        float height=size*.72f,spread=size*.19f;
        if(variant==4){height=size*.27f;spread=size*.25f;}
        b.box(n,0,0,height*.27f,2.2f,2.2f,height*.54f,0xff756354,SurfaceMaterial.WOOD);
        int[] colors=variant%2==0?new int[]{0xff536f60,0xff456457,0xff658070}:new int[]{0xff596f59,0xff49614e,0xff71816a};
        int tiers=distant?1:variant==4?2:3;
        for(int tier=0;tier<tiers;tier++){
            float base=height*(.2f+tier*.22f),top=height*(.65f+tier*.175f),radius=spread*(1-tier*.22f);
            if(distant){base=height*.2f;top=height;radius=spread;}
            float ox=(variant%3-1)*tier*.7f,oy=(variant%2==0?1:-1)*tier*.9f;
            for(int k=0;k<7;k++){
                double a=(k+variant*.17)*StrictMath.PI*2/7,aa=(k+1+variant*.17)*StrictMath.PI*2/7;
                float ax=ox+(float)StrictMath.cos(a)*radius,ay=oy+(float)StrictMath.sin(a)*radius;
                float bx=ox+(float)StrictMath.cos(aa)*radius,by=oy+(float)StrictMath.sin(aa)*radius;
                b.polygon(n,colors[tier%3],ax,ay,base,bx,by,base,ox,oy,top);
            }
        }
        ArticulatedModel m=b.build();m.prepare(m.pose(0));return m;
    }
}
