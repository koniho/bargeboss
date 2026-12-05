package com.bargeboss.game;

/** Object-space samples must project back to the exact raster sample under perspective. */
public final class WatercraftPerspectiveCheck {
    public static void main(String[] args) {
        final int[] samples={0};
        BakeWatercraftMaterials.Frame frame=new BakeWatercraftMaterials.Frame();
        if(frame.cameraDistance!=600)throw new AssertionError("Default watercraft camera lost perspective");
        BakeWatercraftMaterials.Surface surface=new BakeWatercraftMaterials.Surface(){
            public double roughness(int c){return .7;}
            public int color(int c,double x,double y,double z,double nx,double ny,double nz){
                double d=y*BakeWatercraftMaterials.H+z*BakeWatercraftMaterials.D;
                double scale=512.0/128*600/(600-d);
                double sx=256+x*scale,sy=512*.72+(y*BakeWatercraftMaterials.D-z*BakeWatercraftMaterials.H)*scale;
                if(Math.abs(sx-.5-Math.rint(sx-.5))>1e-7||Math.abs(sy-.5-Math.rint(sy-.5))>1e-7)
                    throw new AssertionError("Perspective texture/height sample drift");
                samples[0]++;return c;
            }
        };
        BakeWatercraftMaterials.triangle(frame,new double[][]{{-20,0,0},{20,0,0},{0,20,20}},0xabcdef,0,128,surface);
        if(samples[0]<100)throw new AssertionError("Missing test coverage");
        System.out.println(samples[0]+" perspective surface samples reproject to their raster centers");
    }
}
