package com.bargeboss.game;
import java.awt.image.BufferedImage;
/** Deferred occlusion must match direct per-triangle shading after depth resolution. */
public final class WatercraftBakeCheck {
    public static void main(String[] args){
        WatercraftMesh mesh=new WatercraftMesh();
        mesh.face(new double[][]{{-20,-15,0},{20,-15,0},{20,15,0},{-20,15,0}},0x804020);
        mesh.face(new double[][]{{-12,-8,8},{12,-8,8},{12,8,8},{-12,8,8}},0x208060);
        final int[] calls={0};
        BakeWatercraftMaterials.Surface surface=new BakeWatercraftMaterials.Surface(){
            public int color(int c,double x,double y,double z,double nx,double ny,double nz){return c;}
            public double roughness(int c){return .6;}
            public double occlusion(int c,double x,double y,double z,double[] n){calls[0]++;return .5+.1*Math.sin(x*.1)+.1*Math.cos(y*.1)+z*.01;}
        };
        for(int h:new int[]{0,7,19,31}){
            BakeWatercraftMaterials.Frame reference=new BakeWatercraftMaterials.Frame();
            for(WatercraftMesh.Face f:mesh.faces)for(int i=1;i<f.xyz.length-1;i++)BakeWatercraftMaterials.triangle(reference,new double[][]{f.xyz[0],f.xyz[i],f.xyz[i+1]},f.color,h,100,surface);
            calls[0]=0;BufferedImage[] actual=BakeWatercraftMaterials.bake(mesh,h,100,surface);
            int visible=0;for(int p:reference.pixels[0])if(p!=0)visible++;
            if(calls[0]!=visible)throw new AssertionError("Occlusion queried for hidden samples");
            for(int m=0;m<4;m++)for(int y=0;y<256;y++)for(int x=0;x<256;x++){
                int count=0,r=0,g=0,b=0;
                for(int dy=0;dy<2;dy++)for(int dx=0;dx<2;dx++){int p=reference.pixels[m][(y*2+dy)*512+x*2+dx];if((p>>>24)==0)continue;count++;r+=(p>>16)&255;g+=(p>>8)&255;b+=p&255;}
                int expected=count==0?0:(BakeWatercraftMaterials.clamp(count*255.0/4)<<24)|(r/count)<<16|(g/count)<<8|b/count;
                if(actual[m].getRGB(x,y)!=expected)throw new AssertionError("Deferred shading changed map "+m+" heading "+h);
            }
        }
        System.out.println("Deferred AO matches direct depth-resolved maps at four headings; one query per visible sample");
    }
}
