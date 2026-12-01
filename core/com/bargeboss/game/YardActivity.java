package com.bargeboss.game;

/** Shared yard box primitive and the training fleet lighting adapter. */
public final class YardActivity {
    private YardActivity(){}
    private static float[] face(RiverCamera c,float[] xyz) {
        float[] xy=new float[xyz.length/3*2];
        for(int i=0,j=0;i<xyz.length;i+=3,j+=2){xy[j]=c.screenX(xyz[i],xyz[i+1]);xy[j+1]=c.screenY(xyz[i],xyz[i+1])-(GroundArt.LAND_RISE+xyz[i+2])*c.scale;}
        return xy;
    }
    static void box(Game g,Painter p,RiverCamera c,float x,float y,float w,float d,float z,float h,int top,int side) {
        float l=x-w/2,r=x+w/2,t=y-d/2,b=y+d/2;
        p.poly(face(c,new float[]{l,t,z,l,b,z,l,b,z+h,l,t,z+h}),SceneryLighting.face(g,0xff26313a,-1,l,y,(GroundArt.LAND_RISE+z+h/2)/ArticulatedModel.Z_SCALE,-1,0,0));
        p.poly(face(c,new float[]{l,b,z,r,b,z,r,b,z+h,l,b,z+h}),SceneryLighting.face(g,side,-1,x,b,(GroundArt.LAND_RISE+z+h/2)/ArticulatedModel.Z_SCALE,0,1,0));
        p.poly(face(c,new float[]{l,t,z+h,r,t,z+h,r,b,z+h,l,b,z+h}),SceneryLighting.face(g,top,-1,x,y,(GroundArt.LAND_RISE+z+h)/ArticulatedModel.Z_SCALE,0,0,1));
    }
    static void lights(Game g,SceneryLighting out){if(g.constructionYard!=null)g.constructionYard.lights(g,out);}
    public static void draw(Game g,Painter canvas){if(g.constructionYard!=null)g.constructionYard.drawRange(g,canvas,Float.NEGATIVE_INFINITY,Float.POSITIVE_INFINITY);}
}
