package com.bargeboss.game;

/** Bounded reference texture for software painters and cached ground preparation. */
public final class NaturalSurface {
    private NaturalSurface(){}
    private static int seed(int row,int col){int h=row*374761393+col*668265263;h=(h^(h>>>13))*1274126177;return (h^(h>>>16))&0x7fffffff;}
    private static int tint(int color,int scale){return color&0xff000000|Math.min(255,((color>>16&255)*scale+127)/255)<<16
        |Math.min(255,((color>>8&255)*scale+127)/255)<<8|Math.min(255,((color&255)*scale+127)/255);}
    public static void draw(Painter p,float[] xy,float[] uv,int material,int color){
        p.poly(xy,color);int kind=SurfaceMaterial.base(material);TerrainPreset preset=TerrainPreset.forMaterial(kind);
        if((color>>>24)!=255 || kind<SurfaceMaterial.GRASS || kind>SurfaceMaterial.SAND || xy.length<6)return;
        if(Math.abs(PolygonWater.area(xy))<160)return;
        int j=4;float det=0;
        for(;j<uv.length;j+=2){det=(uv[2]-uv[0])*(uv[j+1]-uv[1])-(uv[3]-uv[1])*(uv[j]-uv[0]);if(Math.abs(det)>.001f)break;}
        if(j==uv.length)return;
        if(preset!=null)EarthSurface.draw(p,xy,uv,color,j,det,preset);
        float l=uv[0],t=uv[1],r=l,b=t;
        for(int k=2;k<uv.length;k+=2){l=Math.min(l,uv[k]);r=Math.max(r,uv[k]);t=Math.min(t,uv[k+1]);b=Math.max(b,uv[k+1]);}
        int colorBase=color;
        float step=Math.max(6,4*(float)StrictMath.ceil(Math.max(r-l,b-t)/40));
        int firstX=(int)StrictMath.floor(l/step),firstY=(int)StrictMath.floor(t/step);
        for(int row=firstY;row*step<b;row++)for(int col=firstX;col*step<r;col++){
            int seed=seed(row,col);if(seed%3==0)continue;
            float u=(col+.18f+(seed%31)/60f)*step,v=(row+.15f+((seed/31)%29)/60f)*step;
            float w=step*(preset!=null?preset.grain.fleckWidth:.2f),h=step*(preset!=null?preset.grain.fleckHeight:.13f);
            float[] q=PolygonWater.clip(new float[]{u-w,v,u,v-h,u+w,v+h*.2f,u+w*.2f,v+h},uv);
            if(q.length<6)continue;
            for(int k=0;k<q.length;k+=2){float du=q[k]-uv[0],dv=q[k+1]-uv[1],a=(du*(uv[j+1]-uv[1])-dv*(uv[j]-uv[0]))/det,c=((uv[2]-uv[0])*dv-(uv[3]-uv[1])*du)/det;
                q[k]=xy[0]+a*(xy[2]-xy[0])+c*(xy[j]-xy[0]);q[k+1]=xy[1]+a*(xy[3]-xy[1])+c*(xy[j+1]-xy[1]);}
            int textureColor=preset==null?colorBase:EarthSurface.color(u,v,colorBase,preset);
            int tone=preset!=null?(seed%2==0?preset.grain.light:preset.grain.dark):kind==SurfaceMaterial.PAINTED_METAL?(seed%2==0?259:246):(seed%2==0?276:232);p.poly(q,tint(textureColor,tone));
        }
    }
}
