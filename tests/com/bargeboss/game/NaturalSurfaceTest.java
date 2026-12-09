package com.bargeboss.game;

/** Natural grain stays clipped, deterministic, alpha-safe and bounded on reference painters. */
public final class NaturalSurfaceTest {
    private static final class Capture implements Painter {
        int calls,shades,alpha=255;long hash=17;float[] bounds;
        public void poly(float[] q,int color){calls++;if((color>>>24)!=alpha)throw new AssertionError("Texture preserves face alpha");
            hash=hash*31+color;float orientation=Math.signum(PolygonWater.area(bounds));
            for(int k=0;k<q.length;k+=2){if(!Float.isFinite(q[k]) || !Float.isFinite(q[k+1]))throw new AssertionError("Finite grain");
                for(int i=0;i<bounds.length;i+=2){int j=(i+2)%bounds.length;float cross=(bounds[j]-bounds[i])*(q[k+1]-bounds[i+1])-(bounds[j+1]-bounds[i+1])*(q[k]-bounds[i]);
                    if(cross*orientation<-.03f)throw new AssertionError("Texture escaped face");}
                hash=hash*31+Float.floatToIntBits(q[k]);hash=hash*31+Float.floatToIntBits(q[k+1]);}
        }
        public void shadedTriangle(float ax,float ay,int ac,float bx,float by,int bc,float cx,float cy,int cc){
            shades++;poly(new float[]{ax,ay,bx,by,cx,cy},ac);hash=hash*31+bc;hash=hash*31+cc;
        }
        public void circle(float x,float y,float r,int c){}public void line(float x,float y,float xx,float yy,float w,int c){}public void rect(float x,float y,float w,float h,int c){}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){}
    }
    public static void main(String[] args){
        int cases=0;
        for(int m=SurfaceMaterial.GRASS;m<=SurfaceMaterial.PAINTED_METAL;m++)for(float scale:new float[]{.05f,.5f,1,4})for(boolean reverse:new boolean[]{false,true}){
            float[] uv=reverse?new float[]{12,96,104,78,84,4,4,16}:new float[]{4,16,84,4,104,78,12,96},xy=uv.clone();
            for(int k=0;k<xy.length;k+=2){xy[k]*=scale;xy[k+1]*=scale;}
            Capture a=new Capture();a.bounds=xy;NaturalSurface.draw(a,xy,uv,m|SurfaceMaterial.LIT,0xffffffff);
            Capture b=new Capture();b.bounds=xy;NaturalSurface.draw(b,xy,uv,m|SurfaceMaterial.LIT,0xffffffff);
            if(a.hash!=b.hash || a.calls>(m==SurfaceMaterial.GRASS?250:122))throw new AssertionError("Bounded deterministic texture");
            if(scale<.1f && a.calls!=1)throw new AssertionError("Distant face omits grain");cases++;
        }
        for(float extent:new float[]{257,4096,1000000}){
            Capture huge=new Capture();huge.bounds=new float[]{0,0,100,0,100,100,0,100};
            float[] uv={-extent*.37f,-extent*.61f,extent*.63f,-extent*.61f,extent*.63f,extent*.39f,-extent*.37f,extent*.39f};
            NaturalSurface.draw(huge,huge.bounds,uv,SurfaceMaterial.GRASS,0xff52634a);
            if(huge.shades==0 || huge.shades>512 || huge.calls>1800)throw new AssertionError("Bounded large ground face "+huge.shades+"/"+huge.calls);
        }
        Capture translucent=new Capture();translucent.alpha=128;translucent.bounds=new float[]{0,0,100,0,100,100,0,100};
        NaturalSurface.draw(translucent,translucent.bounds,translucent.bounds,SurfaceMaterial.GRASS,0x80ffffff);
        if(translucent.calls!=1)throw new AssertionError("Transparent faces must not accumulate grain opacity");
        for(int m=0;m<=SurfaceMaterial.PAINTED_METAL;m++){int code=SurfaceMaterial.shaderKind(m|SurfaceMaterial.LIT);if(m<6?code!=14+m:code!=38+m)throw new AssertionError("Distinct material shader transport");}
        System.out.println(cases+" reference texture clipping, alpha, LOD and deterministic cases passed");
    }
}
