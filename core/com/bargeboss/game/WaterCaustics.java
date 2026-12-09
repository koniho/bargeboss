package com.bargeboss.game;

/** Opt-in UV-displacement surface POC. Shared projection/clock; no simulation state.
 * Uses the existing affine water kernel transport (legacy kind 10, refined kind 11) on all shader hosts.
 * Drawn at the base-water stage: opaque shore/walls, reflections and vessels follow. */
final class WaterCaustics {
    static final int KIND=10,REFINED=11,PERIOD=1440;
    static final float TILE=192,ALPHA=.075f;
    private WaterCaustics(){}
    static float phase(int tick){return Math.floorMod(tick,PERIOD)*(float)(StrictMath.PI*2/PERIOD);}
    static float ripplePhase(int tick){return Math.floorMod(tick,PERIOD*4)*(float)(StrictMath.PI*2/(PERIOD*4));}
    static void draw(Game g,Painter p){
        if(!g.settings.waterCausticsLegacy && !g.settings.waterCausticsUncoupled){WaterRippleMesh.draw(g,p);return;}
        RiverCamera c=g.layout.camera;float[] b=SurveyGround.visible(g);
        float step=g.settings.waterCausticsLegacy?TILE:TILE*4;
        // Bound even extreme overview layouts. Normal gameplay keeps fixed world scale.
        while((StrictMath.ceil((b[2]-b[0])/step)+2)*(StrictMath.ceil((b[3]-b[1])/step)+2)>256)step*=2;
        float ax=RiverCamera.Q*c.scale*step,ay=-ax*RiverCamera.DEPTH;
        int left=(int)StrictMath.floor(b[0]/step),right=(int)StrictMath.floor(b[2]/step);
        int top=(int)StrictMath.floor(b[1]/step),bottom=(int)StrictMath.floor(b[3]/step);
        // A four-times larger repeat area retains the same 8-unit/second drift.
        float phase=g.settings.waterCausticsLegacy?phase(g.visualTicks):
            ripplePhase(g.visualTicks);
        for(int row=top;row<=bottom;row++)for(int col=left;col<=right;col++){
            float x=c.screenX((col+.5f)*step,(row+.5f)*step),y=c.screenY((col+.5f)*step,(row+.5f)*step);
            if(x+ax<0 || x-ax>g.layout.width || y-ay<0 || y+ay>g.layout.height)continue;
            p.waterFoam(x,y,ax,ay,ax,-ay,phase,g.settings.waterCausticsLegacy?KIND:REFINED,g.settings.waterCausticsLegacy?ALPHA:.04f);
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
        // March the zero contour of the same shared cell field for software hosts.
        // Fixed grid: no runtime textures or unbounded refinement with zoom.
        final int n=48;
        float[] previous=new float[n+1],next=new float[n+1];
        for(int col=0;col<=n;col++)previous[col]=rippleField(col/(float)n,0,phase);
        for(int row=0;row<n;row++){
            float v=row/(float)n,vv=(row+1)/(float)n;
            for(int col=0;col<=n;col++)next[col]=rippleField(col/(float)n,vv,phase);
            for(int col=0;col<n;col++){
                float u=col/(float)n,uu=(col+1)/(float)n;
                float firstU=0,firstV=0;int hits=0;
                for(int edge=0;edge<4;edge++){
                    float ua=edge<2?u:uu,va=edge==0||edge==3?v:vv;
                    float ub=edge==0||edge==3?u:uu,vb=edge<2?vv:v;
                    // Clockwise: left, bottom, right, top.
                    float fa=edge==0?previous[col]:edge==1?next[col]:edge==2?next[col+1]:previous[col+1];
                    float fb=edge==0?next[col]:edge==1?next[col+1]:edge==2?previous[col+1]:previous[col];
                    if((fa<0)==(fb<0))continue;
                    float t=fa/(fa-fb),hu=ua+(ub-ua)*t,hv=va+(vb-va)*t;
                    if((hits++&1)==0){firstU=hu;firstV=hv;continue;}
                    float visibility=rippleVisibility((firstU+hu)*.5f,(firstV+hv)*.5f,phase);
                    if(alpha*visibility<1f/255)continue;
                    p.line(x+ax*(firstU-.5f)+bx*(firstV-.5f),y+ay*(firstU-.5f)+by*(firstV-.5f),
                        x+ax*(hu-.5f)+bx*(hv-.5f),y+ay*(hu-.5f)+by*(hv-.5f),
                        Math.max(.6f,Physics.length(bx,by)*.004f),(Math.round(alpha*visibility*255)<<24)|0xb4d2d1);
                }
            }
            float[] swap=previous;previous=next;next=swap;
        }
    }
    static float rippleVisibility(float u,float v,float phase){
        double x=u*StrictMath.PI*2-phase,y=v*StrictMath.PI*2;
        double visibility=.65*StrictMath.sin(5*x-7*y+phase*3)+.35*StrictMath.cos(9*x+4*y-phase*2);
        double t=Math.max(0,Math.min(1,(visibility-.05)/.6));
        return (float)(t*t*(3-2*t)*(.6+.4*StrictMath.sin(x-2*y+phase)));
    }
    static float rippleField(float u,float v,float phase){
        double x=u*StrictMath.PI*2-phase,y=v*StrictMath.PI*2;
        double px=x*4+.8*(StrictMath.sin(y+2*x)+.4*StrictMath.sin(3*y-x));
        double py=y*4+.8*(StrictMath.cos(x-2*y)+.4*StrictMath.sin(2*x+3*y));
        return (float)(StrictMath.sin(3*px+py)+StrictMath.sin(3*py-px)+.45*StrictMath.sin(5*px+2*py+phase));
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
