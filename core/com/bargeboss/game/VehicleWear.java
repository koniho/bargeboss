package com.bargeboss.game;

/** Low-contrast fixed scuffs over neutral painted-metal grain; prepared geometry, never per-frame noise. */
final class VehicleWear {
    static void box(ArticulatedModel.Builder b,int node,float x,float y,float z,float w,float d,float h,int color,boolean detail){
        b.box(node,x,y,z,w,d,h,color,SurfaceMaterial.PAINTED_METAL);
        if(!detail || w<12 || d<10 || h<4)return;
        int grime=SceneLighting.scale(color,224,222,216),rub=SceneLighting.scale(color,239,237,228);
        // Broad rubbed paint, not tiny high-contrast scratches. Insets avoid silhouette changes.
        float l=x-w*.32f,r=x+w*.26f,low=z-h*.5f+.6f,high=low+Math.min(1.3f,h*.12f);
        for(int side:new int[]{-1,1}){float yy=y+side*(d*.5f+.012f);float[] q={l,yy,low,r,yy,low,r,yy,high,l,yy,high};if(side>0)q=new float[]{l,yy,high,r,yy,high,r,yy,low,l,yy,low};b.materialPolygon(node,grime,SurfaceMaterial.PAINTED_METAL,q);}
        b.materialPolygon(node,rub,SurfaceMaterial.PAINTED_METAL,x-w*.3f,y-d*.22f,z+h*.5f+.012f,x+w*.12f,y-d*.22f,z+h*.5f+.012f,x+w*.16f,y-d*.14f,z+h*.5f+.012f,x-w*.25f,y-d*.14f,z+h*.5f+.012f);
    }
    private VehicleWear(){}
}
