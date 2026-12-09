package com.bargeboss.game;

/** Regression for translucent/clipped facade partitions and actual landmark coverage. */
public final class FacadeTest {
    private static final class Capture implements Painter {
        int calls,alpha=255;double area;long hash=17;float[] bounds;
        public void poly(float[] xy,int color){calls++;if((color>>>24)!=alpha)throw new AssertionError("Facade alpha");
            area+=Math.abs(PolygonWater.area(xy));hash=hash*31+color;
            for(int k=0;k<xy.length;k+=2){if(!Float.isFinite(xy[k]) || !Float.isFinite(xy[k+1]))throw new AssertionError("Finite facade");
                hash=hash*31+Float.floatToIntBits(xy[k]);hash=hash*31+Float.floatToIntBits(xy[k+1]);
                if(bounds!=null)for(int j=0;j<bounds.length;j+=2){int next=(j+2)%bounds.length;
                    if(PolygonWater.cross(bounds[j],bounds[j+1],bounds[next],bounds[next+1],xy[k],xy[k+1])*Math.signum(PolygonWater.area(bounds))<-.05)throw new AssertionError("Facade outside face");}
            }
        }
        public void circle(float x,float y,float r,int c){}public void line(float x,float y,float xx,float yy,float w,int c){}public void rect(float x,float y,float w,float h,int c){}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){}
    }
    public static void main(String[] args){int checks=0;
        for(FacadePreset preset:new FacadePreset[]{FacadePreset.GLASS,FacadePreset.STONE,FacadePreset.BRICK})for(float detail:new float[]{0,.4f,1})for(int alpha:new int[]{128,255})for(boolean reverse:new boolean[]{false,true}){
            float[] uv=reverse?new float[]{-.2f,4.1f,3.1f,3.6f,2.5f,-.3f,0,0}:new float[]{0,0,2.5f,-.3f,3.1f,3.6f,-.2f,4.1f};
            float[] xy=uv.clone();for(int k=0;k<xy.length;k++)xy[k]*=30;
            Capture a=new Capture();a.alpha=alpha;a.bounds=xy;FacadeSurface.draw(a,xy,uv,preset.material,alpha<<24|0xaabbcc,detail);
            Capture b=new Capture();b.alpha=alpha;b.bounds=xy;FacadeSurface.draw(b,xy,uv,preset.material,alpha<<24|0xaabbcc,detail);
            if(a.hash!=b.hash || a.calls>256*9)throw new AssertionError("Bounded stable facade");
            if(Math.abs(a.area-Math.abs(PolygonWater.area(xy)))>.2)throw new AssertionError("Facade partitions must cover exactly once (including alpha)");
            if(detail==0 && a.calls!=1)throw new AssertionError("Overview skips bays");checks++;
        }
        Capture huge=new Capture();float[] xy={0,0,100,0,100,100,0,100},uv={0,0,100000,0,100000,100000,0,100000};
        FacadeSurface.draw(huge,xy,uv,SurfaceMaterial.BRICK_FACADE,0xffaaaaaa,1);if(huge.calls!=1)throw new AssertionError("Bounded huge face");
        Game g=new Game();g.challengeId=Challenges.CHICAGO;g.reset();int towers=0;
        for(int i=0;i<ChicagoCity.COUNT;i++)if(MarinaCity.matches(ChicagoCity.name(i))){towers++;float[] b=ChicagoCity.bounds(i);float x=(b[0]+b[2])*.5f,y=(b[1]+b[3])*.5f;
            if(ChicagoCity.height(i)<170*ChicagoSurvey.UNITS_PER_METRE)throw new AssertionError("Survey fallback must not truncate landmark");
            int nearCalls=0;for(float zoom:new float[]{.7f,.14f}){g.layout=Layout.focused(1333,700,x,y,zoom,650,650);float[] screen=new float[4];ChicagoCity.screenBox(g,i,screen);
            float sx=g.layout.camera.screenX(x,y),sy=g.layout.camera.screenY(x,y)-200*g.layout.camera.scale;
            if(!ChicagoCity.covers(g,i,sx,sy) || !ChicagoCity.visible(g,i))throw new AssertionError("Tower fade must include new upper storeys");
            Capture p=new Capture();p.alpha=128;p.bounds=new float[]{screen[0],screen[1],screen[2],screen[1],screen[2],screen[3],screen[0],screen[3]};MarinaCity.draw(g,p,i,.5f);
            if(p.calls==0 || p.calls>20000)throw new AssertionError("Bounded visible geometry");checks++;if(zoom>.5f)nearCalls=p.calls;else if(p.calls>=nearCalls*.5f)throw new AssertionError("Distant tower must reduce geometry by at least half");}
        }
        if(towers!=2)throw new AssertionError("Exactly two Marina City towers");
        if(ChicagoCity.facade("ARKES FAMILY PAVILION")!=null)throw new AssertionError("POC names must not misclassify other pavilions");
        System.out.println(checks+" facade alpha/partition/LOD and Marina City coverage checks passed");
    }
}
