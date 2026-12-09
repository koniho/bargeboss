package com.bargeboss.game;

/** Static two-scale earth color field. World/model UVs keep patches continuous across tiles. */
public final class EarthSurface {
    private EarthSurface(){}
    private static float fract(float v){return v-(float)StrictMath.floor(v);}
    private static float hash(float x,float y){
        x-=1021*(float)StrictMath.floor(x/1021);y-=1021*(float)StrictMath.floor(y/1021);
        float h=x*37+y*97;h-=1021*(float)StrictMath.floor(h/1021);
        return fract(h*(h+23)/1021);
    }
    private static float mix(float a,float b,float t){return a+(b-a)*t;}
    static float noise(float x,float y){
        float ix=(float)StrictMath.floor(x),iy=(float)StrictMath.floor(y),u=x-ix,v=y-iy;
        u=u*u*(3-2*u);v=v*v*(3-2*v);
        return mix(mix(hash(ix,iy),hash(ix+1,iy),u),mix(hash(ix,iy+1),hash(ix+1,iy+1),u),v);
    }
    private static float mask(float n,TerrainPreset p){float t=Math.max(0,Math.min(1,(n-p.threshold)/p.transition));return t*t*(3-2*t);}
    /** Matches the broad shader colors; fine blades are a separate, restrained overlay. */
    public static int color(float u,float v,int base){
        return color(u,v,base,TerrainPreset.GRASS);
    }
    public static int color(float u,float v,int base,TerrainPreset p){
        float cool=mask(noise(u*p.broad.scale+p.broad.u,v*p.broad.scale+p.broad.v),p);
        float dry=mask(noise(u*p.patch.scale+p.patch.u,v*p.patch.scale+p.patch.v),p)*p.patchStrength;
        float r=mix(mix(p.base.r,p.low.r,cool),p.high.r,dry);
        float g=mix(mix(p.base.g,p.low.g,cool),p.high.g,dry);
        float b=mix(mix(p.base.b,p.low.b,cool),p.high.b,dry);
        return base&0xff000000|channel(base>>16,r)<<16|channel(base>>8,g)<<8|channel(base,b);
    }
    private static int channel(int c,float scale){return Math.min(255,Math.round((c&255)*scale));}
    /** Bounded reference approximation, baked by existing ground-layer preparation. No new cache. */
    static void draw(Painter p,float[] xy,float[] uv,int color,int j,float det,TerrainPreset preset){
        float[] box=PolygonWater.bounds(uv);float step=32;
        while((StrictMath.ceil((box[2]-box[0])/step)+1)*(StrictMath.ceil((box[3]-box[1])/step)+1)>256)step*=2;
        int firstX=(int)StrictMath.floor(box[0]/step),firstY=(int)StrictMath.floor(box[1]/step);
        for(int row=firstY;row*step<box[3];row++)for(int col=firstX;col*step<box[2];col++){
            float u=col*step,v=row*step;
            float[] q=PolygonWater.clip(new float[]{u,v,u+step,v,u+step,v+step,u,v+step},uv);
            if(q.length<6)continue;
            int[] colors=new int[q.length/2];
            for(int k=0;k<q.length;k+=2){colors[k/2]=color(q[k],q[k+1],color,preset);
                float du=q[k]-uv[0],dv=q[k+1]-uv[1],a=(du*(uv[j+1]-uv[1])-dv*(uv[j]-uv[0]))/det,c=((uv[2]-uv[0])*dv-(uv[3]-uv[1])*du)/det;
                q[k]=xy[0]+a*(xy[2]-xy[0])+c*(xy[j]-xy[0]);q[k+1]=xy[1]+a*(xy[3]-xy[1])+c*(xy[j+1]-xy[1]);}
            for(int k=2;k<q.length-2;k+=2)p.shadedTriangle(q[0],q[1],colors[0],q[k],q[k+1],colors[k/2],q[k+2],q[k+3],colors[k/2+1]);
        }
    }
}
