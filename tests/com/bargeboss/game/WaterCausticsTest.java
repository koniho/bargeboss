package com.bargeboss.game;

public final class WaterCausticsTest {
    private static void check(boolean b,String message){if(!b)throw new AssertionError(message);}
    private static final class Trace implements Painter {
        int patches;float firstX,firstY;
        public void waterFoam(float x,float y,float ax,float ay,float bx,float by,float phase,int kind,float alpha){
            check((kind==10 || kind==11) && Float.isFinite(x+y+ax+ay+bx+by+phase),"finite caustic patch");
            check(ax==bx && ay==-by && alpha>0 && alpha<.1f,"projected water basis and restrained intensity");
            if(patches++==0){firstX=x;firstY=y;}
        }
        public void rect(float x,float y,float w,float h,int c){}
        public void poly(float[] p,int c){}
        public void circle(float x,float y,float r,int c){}
        public void line(float x,float y,float xx,float yy,float w,int c){}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}
        public void spriteBlend(int a,int f,int b,float x,float y,float w,float h,float r,float blend,float alpha){}
        public void material(float x,float y,float ax,float ay,float bx,float by,int k,float d,float a,int c){}
    }
    public static void run(){
        for(int tick=0;tick<1440;tick+=17)for(int i=0;i<=20;i++){
            float t=WaterCaustics.phase(tick),v=i/20f;
            check(Math.abs(WaterCaustics.coverage(0,v,t)-WaterCaustics.coverage(1,v,t))<.00001,"horizontal tile seam");
            check(Math.abs(WaterCaustics.coverage(v,0,t)-WaterCaustics.coverage(v,1,t))<.00001,"vertical tile seam");
            float rp=WaterCaustics.ripplePhase(tick);
            float visibility=WaterCaustics.rippleVisibility(v,v,rp);
            check(visibility>=0 && visibility<=1,"bounded soft visibility");
            check(Math.abs(WaterCaustics.rippleVisibility(0,v,rp)-WaterCaustics.rippleVisibility(1,v,rp))<.0001,"visibility horizontal seam");
            check(Math.abs(WaterCaustics.rippleVisibility(v,0,rp)-WaterCaustics.rippleVisibility(v,1,rp))<.0001,"visibility vertical seam");
            check(Math.abs(WaterCaustics.rippleField(0,v,rp)-WaterCaustics.rippleField(1,v,rp))<.0001,"cell horizontal seam");
            check(Math.abs(WaterCaustics.rippleField(v,0,rp)-WaterCaustics.rippleField(v,1,rp))<.0001,"cell vertical seam");
            check(WaterCaustics.phase(tick)==WaterCaustics.phase(tick+1440),"clock wraps seamlessly");
        }
        check(Math.abs(WaterCaustics.ripplePhase(60)*4-WaterCaustics.phase(60))<.000001,
            "larger repeat domain preserves drift speed");
        check(WaterCaustics.ripplePhase(137)==WaterCaustics.ripplePhase(137+5760),"long ripple cycle repeats");
        check(WaterCaustics.ripplePhase(137)!=WaterCaustics.ripplePhase(137+1440),"no old short repeat");
        Game g=new Game();g.reset();Trace off=new Trace();WaterTexture.draw(g,off,0xff102030);
        check(off.patches==0,"experiment disabled by default");g.settings.waterCaustics=true;
        for(float zoom:new float[]{.02f,.25f,.65f,1,2,5}){
            g.layout=Layout.focused(1300,600,300,400,zoom,650,300);
            Trace on=new Trace();int tick=g.visualTicks;float x=g.tug.x,y=g.tug.y;
            WaterTexture.draw(g,on,0xff102030);
            check(on.patches>0 && on.patches<=256,"bounded visible tiles");
            Trace again=new Trace();WaterTexture.draw(g,again,0xff102030);
            check(again.patches==on.patches && again.firstX==on.firstX && again.firstY==on.firstY,"repeatable projection");
            check(g.visualTicks==tick && g.tug.x==x && g.tug.y==y,"render purity");
        }
        g.settings.waterDetail=0;Trace low=new Trace();WaterTexture.draw(g,low,0xff102030);
        check(low.patches==0,"respects water detail off");
        System.out.println("Water caustics: periodic edges/clock, bounded views, opt-in and render purity passed");
    }
}
