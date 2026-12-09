package com.bargeboss.game;

/** Neutral material preservation, interpolation continuity and unchanged simulation. */
public final class WorldGradeTest {
    private static void need(boolean b,String why){if(!b)throw new AssertionError(why);}
    public static void run(){
        int[] colors={0xffa2aba6,0xffb4b1a0,0xffc3c0ad,0xffe5ad28,0xffef3030,0xff30ef50};
        for(int gray=0;gray<256;gray++){
            int c=0xff000000|gray<<16|gray<<8|gray,d=WorldGrade.apply(c,0);
            need(Math.abs((d>>16&255)-(d&255))<=10,"Dawn neutral ramp becomes brown");
            int previous=-1;for(int t=0;t<=400;t++){int v=WorldGrade.apply(c,t/100f);if(previous!=-1)for(int s=0;s<=16;s+=8)need(Math.abs((v>>s&255)-(previous>>s&255))<=3,"Grade transition steps");previous=v;}
        }
        for(int c:colors)for(int a=0;a<256;a+=17){int input=c&0xffffff|a<<24;
            need(WorldGrade.apply(input,.5f)>>>24==a,"Alpha changed");
            int day=WorldGrade.apply(input,1);for(int s=0;s<=16;s+=8)need(Math.abs((day>>s&255)-(c>>s&255))<=1,"Daylight not neutral");
            int dawn=WorldGrade.apply(input,0),half=WorldGrade.apply(input,.5f);for(int s=0;s<=16;s+=8)need(Math.abs((half>>s&255)-((dawn>>s&255)+(day>>s&255))*.5f)<=1,"Not output-space LUT interpolation");
        }
        Game g=new Game();g.reset();Body tug=g.tug;float x=tug.x,y=tug.y;int ticks=g.ticks;
        g.settings.worldGrade=true;LightingProfile base=g.lighting();for(int i=0;i<4;i++){g.changeLighting(i);need(g.lighting().neutral,"Missing neutral lighting base");need(g.lighting()==base,"Scrubbing retires textures or jumps directional lighting");need(g.lighting().sunColor==0xffffffff,"Double warm tint");}
        need(g.tug==tug && tug.x==x && tug.y==y && g.ticks==ticks,"Grading changed simulation");
        need(WorldGrade.apply(0xffaabbcc,4)==WorldGrade.apply(0xffaabbcc,0),"Cycle wrap discontinuity");
        int[] copy=WorldGrade.pixels();copy[0]=0xffffffff;need(WorldGrade.apply(0xff000000,0)==0xff000000,"Mutable global LUT");
        System.out.println("LUT neutral ramp, material identity, alpha, fractional continuity and simulation isolation passed");
    }
}
