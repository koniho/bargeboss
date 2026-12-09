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
        public void shoreline(float[] xy,float[] uv,float phase,float energy,int kind,int color){
            if(kind!=5)return;
            check(xy.length==8 && uv.length==8,"surface quad");
            for(float v:uv)check(Float.isFinite(v),"finite continuous UV");
            if(patches++==0){firstX=xy[0];firstY=xy[1];}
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
        Game g=new Game();g.reset();
        check(g.settings.waterCaustics && !g.settings.waterCausticsLegacy && !g.settings.waterCausticsUncoupled,"refined coupled water enabled by default");
        g.settings.waterCaustics=false;Trace off=new Trace();WaterTexture.draw(g,off,0xff102030);
        check(off.patches==0,"diagnostic switch disables surface");g.settings.waterCaustics=true;
        for(float zoom:new float[]{.02f,.25f,.65f,1,2,5}){
            g.layout=Layout.focused(1300,600,300,400,zoom,650,300);
            Trace on=new Trace();int tick=g.visualTicks;float x=g.tug.x,y=g.tug.y;
            WaterTexture.draw(g,on,0xff102030);
            check(on.patches>0 && on.patches<=WaterRippleMesh.MAX_PATCHES,"bounded visible tiles");
            Trace again=new Trace();WaterTexture.draw(g,again,0xff102030);
            check(again.patches==on.patches && again.firstX==on.firstX && again.firstY==on.firstY,"repeatable projection");
            check(g.visualTicks==tick && g.tug.x==x && g.tug.y==y,"render purity");
        }
        float[] calm=new float[8],rough=new float[8],againUV=new float[8];
        g.settings.adjustWaves(-12);g.visualTicks=73;
        new WaterRippleMesh.Flow(g).uv(400,500,calm,4);
        check(calm[0]==0 && calm[1]==0,"sampling does not overwrite other vertices");
        g.settings.adjustWaves(12);
        new WaterRippleMesh.Flow(g).uv(400,500,rough,4);
        check(Math.abs(calm[4]-rough[4])+Math.abs(calm[5]-rough[5])>.00001,"swell deforms surface");
        new WaterRippleMesh.Flow(g).uv(400,500,againUV,4);
        check(rough[4]==againUV[4] && rough[5]==againUV[5],"shared vertex samples match exactly");
        Game sea=new Game();sea.selectChallenge(Challenges.MONTROSE);sea.reset();
        sea.settings.adjustWaves(-12);sea.visualTicks=73;
        float sx=MontroseHarbor.mapX(500),sy=MontroseHarbor.mapY(700);
        float ox=MontroseHarbor.mapX(2500),oy=MontroseHarbor.mapY(1500);
        new WaterRippleMesh.Flow(sea).uv(ox,oy,calm,4);
        sea.weather.blizzard=.7f;
        new WaterRippleMesh.Flow(sea).uv(ox,oy,rough,4);
        check(Math.abs(calm[4]-rough[4])+Math.abs(calm[5]-rough[5])>.000001,"wind distorts exposed water");
        new WaterRippleMesh.Flow(sea).uv(sx,sy,rough,4);
        check(rough[4]==sx/WaterRippleMesh.DOMAIN && rough[5]==sy/WaterRippleMesh.DOMAIN,"marina shelter suppresses wind");
        sea.settings.adjustWaves(12);sea.settings.turnWaves(6);
        new WaterRippleMesh.Flow(sea).uv(sx,sy,againUV,4);
        check(rough[4]==againUV[4] && rough[5]==againUV[5],"marina shelter suppresses swell");
        for(int tick=0;tick<600;tick++){
            sea.visualTicks=tick;new WaterRippleMesh.Flow(sea).uv(ox,oy,rough,4);
            float displacement=Physics.length(rough[4]*WaterRippleMesh.DOMAIN-ox,rough[5]*WaterRippleMesh.DOMAIN-oy);
            check(displacement<=16.001f,"bounded storm deformation");
            if(tick>0)check(Physics.length((rough[4]-againUV[4])*WaterRippleMesh.DOMAIN,
                (rough[5]-againUV[5])*WaterRippleMesh.DOMAIN)<2,"continuous gust/swell ticks");
            againUV[4]=rough[4];againUV[5]=rough[5];
        }
        g.settings.waterDetail=0;Trace low=new Trace();WaterTexture.draw(g,low,0xff102030);
        check(low.patches==0,"respects water detail off");
        System.out.println("Water caustics: periodic edges/clock, bounded views, opt-in and render purity passed");
    }
}
