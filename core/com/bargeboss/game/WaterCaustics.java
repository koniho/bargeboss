package com.bargeboss.game;

/** Opt-in UV-displacement surface POC. Shared projection/clock; no simulation state.
 * Uses the existing affine water kernel transport (legacy kind 10, refined kind 11) on all shader hosts.
 * Drawn at the base-water stage: opaque shore/walls, reflections and vessels follow. */
final class WaterCaustics {
    static final int KIND=10,REFINED=11,PERIOD=1440;
    static final float TILE=192,ALPHA=.075f;
    private WaterCaustics(){}
    static float phase(int tick){return Math.floorMod(tick,PERIOD)*(float)(StrictMath.PI*2/PERIOD);}
    static void draw(Game g,Painter p){
        RiverCamera c=g.layout.camera;float[] b=SurveyGround.visible(g);
        float step=TILE;
        // Bound even extreme overview layouts. Normal gameplay keeps fixed world scale.
        while((StrictMath.ceil((b[2]-b[0])/step)+2)*(StrictMath.ceil((b[3]-b[1])/step)+2)>256)step*=2;
        float ax=RiverCamera.Q*c.scale*step,ay=-ax*RiverCamera.DEPTH;
        int left=(int)StrictMath.floor(b[0]/step),right=(int)StrictMath.floor(b[2]/step);
        int top=(int)StrictMath.floor(b[1]/step),bottom=(int)StrictMath.floor(b[3]/step);
        float phase=phase(g.visualTicks);
        for(int row=top;row<=bottom;row++)for(int col=left;col<=right;col++){
            float x=c.screenX((col+.5f)*step,(row+.5f)*step),y=c.screenY((col+.5f)*step,(row+.5f)*step);
            if(x+ax<0 || x-ax>g.layout.width || y-ay<0 || y+ay>g.layout.height)continue;
            p.waterFoam(x,y,ax,ay,ax,-ay,phase,g.settings.waterCausticsLegacy?KIND:REFINED,g.settings.waterCausticsLegacy?ALPHA:.032f);
        }
    }
    /** Deliberately coarse software reference; no image generation/cache in active draws. */
    static void fallback(Painter p,float x,float y,float ax,float ay,float bx,float by,float phase,float alpha){
        final int n=8;
        for(int row=0;row<n;row++)for(int col=0;col<n;col++){
            float a=coverage((col+.5f)/n,(row+.5f)/n,phase)*alpha;
            if(a<1f/255)continue;
            float u=col/(float)n-.5f,v=row/(float)n-.5f,d=1f/n;
            p.poly(new float[]{x+ax*u+bx*v,y+ay*u+by*v,x+ax*(u+d)+bx*v,y+ay*(u+d)+by*v,
                x+ax*(u+d)+bx*(v+d),y+ay*(u+d)+by*(v+d),x+ax*u+bx*(v+d),y+ay*u+by*(v+d)},
                (Math.round(a*255)<<24)|0xe5fcf7);
        }
    }
    static void rippleFallback(Painter p,float x,float y,float ax,float ay,float bx,float by,float phase,float alpha){
        // Sparse curved glints replace the first POC's blocky software cells.
        for(int row=0;row<12;row++)for(int segment=0;segment<4;segment++){
            float u=segment/4f-.5f,v=row/12f-.5f;
            float fade=.5f+.5f*(float)StrictMath.sin(row*2.7f+segment*3.1f+phase);
            if(fade<.65f)continue;
            float bend=.018f*(float)StrictMath.sin(u*9+phase+row);
            p.line(x+ax*u+bx*(v+bend),y+ay*u+by*(v+bend),x+ax*(u+.12f)+bx*v,y+ay*(u+.12f)+by*v,
                Math.max(.5f,Physics.length(bx,by)*.003f),(Math.round(alpha*fade*255)<<24)|0xb4d2d1);
        }
    }
    static float coverage(float u,float v,float phase){
        double x=u*StrictMath.PI*2,y=v*StrictMath.PI*2;
        double wx=StrictMath.sin(y+phase)+.35*StrictMath.sin(2*y-x-phase);
        double wy=StrictMath.cos(x-phase)+.35*StrictMath.sin(2*x+y+phase);
        x+=wx*.65;y+=wy*.65;
        double field=StrictMath.sin(3*x+y+phase)+StrictMath.sin(3*y-x-phase)+.45*StrictMath.sin(5*x+2*y+phase);
        double t=Math.max(0,Math.min(1,(StrictMath.abs(field)-.07)/.27));
        return (float)(1-t*t*(3-2*t));
    }
}
