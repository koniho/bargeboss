package com.bargeboss.game;
import java.awt.image.BufferedImage;
/** Glazing must reveal interior color and retain coverage across registered maps. */
public final class WatercraftGlassCheck {
    public static void main(String[] args){
        WatercraftMesh mesh=new WatercraftMesh();
        double[][] pane={{-20,-20,2},{20,-20,2},{20,20,2},{-20,20,2}};
        mesh.face(pane,0x0000ff); // Deliberately before the opaque backing.
        mesh.face(new double[][]{{-20,-20,0},{20,-20,0},{20,20,0},{-20,20,0}},0xff0000);
        BakeWatercraftMaterials.Surface surface=new BakeWatercraftMaterials.Surface(){
            public double roughness(int c){return .5;}
            public double opacity(int c){return c==0xff?.25:1;}
            public int color(int c,double x,double y,double z,double nx,double ny,double nz){return c;}
        };
        BufferedImage[] maps=BakeWatercraftMaterials.bake(mesh,0,128,surface,600);
        int c=maps[0].getRGB(128,180);
        if((c>>>24)!=255||Math.abs(((c>>16)&255)-191)>1||Math.abs((c&255)-64)>1)throw new AssertionError("Glass hides interior: "+Integer.toHexString(c));
        WatercraftMesh glass=new WatercraftMesh();glass.face(pane,0xff);
        maps=BakeWatercraftMaterials.bake(glass,0,128,surface,600);
        for(BufferedImage m:maps)if(Math.abs((m.getRGB(128,180)>>>24)-64)>1)throw new AssertionError("Glazing alpha/registration lost");
        System.out.println("Glass reveals opaque interior and preserves transparent coverage on all four maps");
    }
}
