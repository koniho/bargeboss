package com.bargeboss.game;

/** Bounded software reference for facade bays. GPU hosts evaluate surface.inc directly.
 * At most 256 bays per face; alpha is applied once to a partition, never layered twice. */
public final class FacadeSurface {
    private FacadeSurface(){}
    private static int tint(int c,float r,float g,float b){return c&0xff000000|Math.min(255,Math.round((c>>16&255)*r))<<16|Math.min(255,Math.round((c>>8&255)*g))<<8|Math.min(255,Math.round((c&255)*b));}
    private static float mix(float a,float b,float t){return a+(b-a)*t;}
    static void draw(Painter p,float[] xy,float[] uv,int material,int color,float detail){
        if(xy.length<6 || xy.length!=uv.length || (color>>>24)==0)return;
        int kind=SurfaceMaterial.base(material);boolean glass=kind==SurfaceMaterial.GLASS_FACADE,stone=kind==SurfaceMaterial.STONE_FACADE;
        float[] box=PolygonWater.bounds(uv);float count=(float)((StrictMath.ceil(box[2])-StrictMath.floor(box[0]))*(StrictMath.ceil(box[3])-StrictMath.floor(box[1])));
        // No floor/window loops for distant faces or huge fallback faces.
        if(detail<.02f || count>256){p.poly(xy,tint(color,glass?.60f:stone?.76f:.77f,glass?.71f:stone?.79f:.73f,glass?.76f:stone?.79f:.70f));return;}
        int j=4;float det=0;for(;j<uv.length;j+=2){det=(uv[2]-uv[0])*(uv[j+1]-uv[1])-(uv[3]-uv[1])*(uv[j]-uv[0]);if(Math.abs(det)>.001f)break;}if(j==uv.length)return;
        float hx=glass?.455f:stone?.26f:.27f,hy=glass?.405f:stone?.34f:.33f;
        for(int row=(int)StrictMath.floor(box[1]);row<box[3];row++)for(int col=(int)StrictMath.floor(box[0]);col<box[2];col++){
            float[] xs={col,col+.5f-hx,col+.5f+hx,col+1},ys={row,row+.5f-hy,row+.5f+hy,row+1};
            float variation=EarthSurface.noise(col*7.1f,row*3.7f);
            for(int a=0;a<3;a++)for(int b=0;b<3;b++){
                boolean pane=a==1 && b==1;
                float rr=glass?(pane?.64f*(.9f+.12f*variation):.39f):pane?.22f:stone?.96f:.97f;
                float gg=glass?(pane?.78f*(.9f+.12f*variation):.47f):pane?.32f:stone?.95f:.88f;
                float bb=glass?(pane?.84f*(.9f+.12f*variation):.50f):pane?.38f:stone?.91f:.82f;
                float[] q=PolygonWater.clip(new float[]{xs[a],ys[b],xs[a+1],ys[b],xs[a+1],ys[b+1],xs[a],ys[b+1]},uv);if(q.length<6)continue;
                for(int k=0;k<q.length;k+=2){float du=q[k]-uv[0],dv=q[k+1]-uv[1],x=(du*(uv[j+1]-uv[1])-dv*(uv[j]-uv[0]))/det,y=((uv[2]-uv[0])*dv-(uv[3]-uv[1])*du)/det;
                    q[k]=xy[0]+x*(xy[2]-xy[0])+y*(xy[j]-xy[0]);q[k+1]=xy[1]+x*(xy[3]-xy[1])+y*(xy[j+1]-xy[1]);}
                p.poly(q,tint(color,mix(glass?.60f:stone?.76f:.77f,rr,detail),mix(glass?.71f:stone?.79f:.73f,gg,detail),mix(glass?.76f:stone?.79f:.70f,bb,detail)));
            }
        }
    }
}
