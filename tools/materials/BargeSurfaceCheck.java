package com.bargeboss.game;
import java.io.File;
/** Smooth normals must track the authored torus continuously, not triangle boundaries. */
public final class BargeSurfaceCheck {
    public static void main(String[] args)throws Exception{
        BargeModelStudy s=new BargeModelStudy(new File("docs/art-studies/barge-model-v1/painted-steel.png"),new File("docs/art-studies/barge-model-v4/weathered-steel.png"));
        int count=0;
        for(int side=0;side<2;side++)for(int i=0;i<80;i++)for(int j=0;j<32;j++){
            double a=i*Math.PI/40+.013,b=j*Math.PI/16+.017,r=3.64+1.61*Math.cos(b),along=r*Math.cos(a),z=5.5+r*Math.sin(a);
            double x=side==0?-27+along:-39-1.61*Math.sin(b),y=side==0?18+1.61*Math.sin(b):9+along;
            double[] n={0,0,0};s.normal(0x171f25,x,y,z,n);double len=Math.sqrt(n[0]*n[0]+n[1]*n[1]+n[2]*n[2]);
            double[] expected=side==0?new double[]{Math.cos(b)*Math.cos(a),Math.sin(b),Math.cos(b)*Math.sin(a)}:new double[]{-Math.sin(b),Math.cos(b)*Math.cos(a),Math.cos(b)*Math.sin(a)};
            for(int k=0;k<3;k++)if(Math.abs(n[k]/len-expected[k])>1e-8)throw new AssertionError("Torus normal discontinuity");count++;
        }
        System.out.println(count+" side/stern torus normals match analytic surface between mesh vertices");
        WatercraftOcclusion.main(args);
    }
}
