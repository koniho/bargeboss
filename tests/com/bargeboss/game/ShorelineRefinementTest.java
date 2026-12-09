package com.bargeboss.game;

public final class ShorelineRefinementTest {
    private static void check(boolean b,String why){if(!b)throw new AssertionError(why);}
    private static final class Trace implements Painter{
        int wash,shade,crest;long hash;
        public void shoreline(float[] xy,float[] uv,float phase,float energy,int kind,int color){
            check(xy.length==8 && uv.length==8,"fixed quad transport");
            check(kind>=2 && kind<=4,"refined mode");
            check(uv[1]==0 && uv[5]==1,"distance from shore normalized independently of camera");
            if(kind==2)wash++;if(kind==3)shade++;if(kind==4)crest++;
            for(float x:xy){check(Float.isFinite(x),"finite corner");hash=hash*31+Float.floatToIntBits(x);}
            hash=hash*31+Float.floatToIntBits(phase);
        }
        public void rect(float x,float y,float w,float h,int c){}public void poly(float[] q,int c){}
        public void line(float x,float y,float xx,float yy,float w,int c){}public void circle(float x,float y,float r,int c){}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}
        public void spriteBlend(int a,int f,int b,float x,float y,float w,float h,float r,float blend,float alpha){}
    }
    public static void main(String[] args){run();}
    public static void run(){
        Game root=new Game();root.startTutorial();Game g=root.activeGame();
        ShorelineView.Segment[] segments=ShorelineView.segments(g);ShorelineView.Segment s=segments[segments.length/2];
        g.layout=Layout.focused(960,600,s.ax,s.ay,2,480,300);
        check(g.settings.waterCaustics,"shore refinement enabled with default ripples");g.settings.waterCaustics=false;
        Trace off=new Trace();ShorelineView.refinedWater(g,off);check(off.wash==0,"diagnostic disable");
        g.settings.waterCaustics=true;int tick=g.visualTicks,emitted=g.water.emitted;
        Trace on=new Trace();ShorelineView.refinedWater(g,on);check(on.wash>0 && on.wash==on.shade && on.wash==on.crest,"complete shore layers");
        Trace again=new Trace();ShorelineView.refinedWater(g,again);check(on.hash==again.hash,"repeatable projection");
        check(g.visualTicks==tick && g.water.emitted==emitted,"no state mutation");
        g.settings.waterCausticsLegacy=true;Trace legacy=new Trace();ShorelineView.refinedWater(g,legacy);check(legacy.wash==0,"legacy A/B switch");
        for(ShorelineView.Segment edge:segments){
            check(edge.width>0 && edge.width<=42,"bounded band width");
            check(edge.shallowUV[0]==edge.u0 && edge.shallowUV[2]==edge.u1,"alongshore phase retained");
            for(int i=4;i<8;i+=2){float x=edge.shallow[i]-(i==4?edge.bx:edge.ax),y=edge.shallow[i+1]-(i==4?edge.by:edge.ay);
                check(x*edge.nx+y*edge.ny>0,"outer edge stays waterward");}
        }
        java.util.ArrayList<ShorelineView.Segment> corner=new java.util.ArrayList<ShorelineView.Segment>();
        corner.add(new ShorelineView.Segment(0,0,100,0,0,1,0,100,18));
        corner.add(new ShorelineView.Segment(100,0,100,100,-1,0,100,200,18));
        ShorelineView.Segment[] joined=ShorelineView.finish(corner);
        check(joined[0].shallow[4]==joined[1].shallow[6] && joined[0].shallow[5]==joined[1].shallow[7],"corner shares one outer vertex without overlap");
        check(joined[0].shallow[4]==78 && joined[0].shallow[5]==22,"right-angle shore miter stays 22 units from both walls");
        for(int mode=2;mode<=4;mode++)for(int i=0;i<100;i++){
            float a=ShorelineMaterial.refinedCoverage(i*3,1,1,.7f,mode);
            check(a==0,"outer band fades completely to deep water");
            for(int j=0;j<=20;j++){a=ShorelineMaterial.refinedCoverage(i*3,j/20f,1,.7f,mode);check(a>=0 && a<=1,"bounded coverage");}
        }
        System.out.println("Shoreline refinement: default on, stable shore UVs, waterward bounds, fade and purity passed");
    }
}
