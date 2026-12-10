package com.bargeboss.game;

/** Shared weather-driven UV mesh. Hosts only interpolate its vertices and shade. */
final class WaterRippleMesh {
    static final int MAX_PATCHES=1024;
    static final float DOMAIN=WaterCaustics.TILE*4;
    private WaterRippleMesh(){}
    static final class Flow {
        final Game g;final float tick,gust,wx,wy;final SeaWaves.Surface swell;final float[] displacement=new float[2];
        Flow(Game g){
            this.g=g;tick=g.visualTicks;gust=g.weather.gust(g,g.visualTicks);
            float angle=g.weather.windAngle(g.visualTicks);
            wx=(float)StrictMath.cos(angle);wy=(float)StrictMath.sin(angle);
            swell=SeaWaves.openSea(g)?new SeaWaves.Surface(g,tick):null;
        }
        void uv(float x,float y,float[] out,int index){
            float dx,dy;
            if(swell!=null){swell.displacement(x,y,displacement);dx=displacement[0];dy=displacement[1];}
            else {WaterSurface water=g.surface();dx=water.sea(g,x,y,tick,3);dy=water.sea(g,x,y,tick,4);}
            float exposure=SeaWaves.openSea(g)?SeaWaves.exposure(g,x,y):WaveZones.at(g,x,y);
            // Bounded oscillatory wind chop, not elapsed time multiplied by a changing speed.
            float chop=gust*exposure*3*(float)StrictMath.sin((x*wx+y*wy)*.075-tick*.045);
            dx=dx*3+wx*chop;dy=dy*3+wy*chop;
            float bound=1+Physics.length(dx,dy)/16;
            out[index]=(x-dx/bound)/DOMAIN;out[index+1]=(y-dy/bound)/DOMAIN;
        }
    }
    static void draw(Game g,Painter p){
        float[] bounds=SurveyGround.visible(g);float step=48;
        while((StrictMath.ceil((bounds[2]-bounds[0])/step)+2)*(StrictMath.ceil((bounds[3]-bounds[1])/step)+2)>MAX_PATCHES)step*=2;
        int left=(int)StrictMath.floor(bounds[0]/step),right=(int)StrictMath.floor(bounds[2]/step);
        int top=(int)StrictMath.floor(bounds[1]/step),bottom=(int)StrictMath.floor(bounds[3]/step);
        RiverCamera c=g.layout.camera;Flow flow=new Flow(g);
        float[] xy=new float[8],uv=new float[8];float phase=WaterCaustics.ripplePhase(g.visualTicks);
        for(int row=top;row<=bottom;row++)for(int col=left;col<=right;col++){
            for(int i=0;i<4;i++){
                float x=(col+(i==1||i==2?1:0))*step,y=(row+(i>=2?1:0))*step;
                xy[i*2]=c.screenX(x,y);xy[i*2+1]=c.screenY(x,y);flow.uv(x,y,uv,i*2);
            }
            // World UVs shared at every edge; only sample density changes at far overview.
            p.shoreline(xy,uv,phase,0,5,0x0ae5fcf7);
        }
    }
    static float coordinate(float[] q,float u,float v,int axis){
        return (q[axis]*(1-u)+q[2+axis]*u)*(1-v)+(q[6+axis]*(1-u)+q[4+axis]*u)*v;
    }
    static void fallback(Painter p,float[] xy,float[] uv,float phase,int color){
        // Bounded coarse reference, bilinear UV interpolation on the same mesh.
        for(int row=0;row<4;row++)for(int col=0;col<4;col++){
            float u=col/4f,v=row/4f,d=.25f;
            float a=coordinate(uv,u+d*.5f,v+d*.5f,0),b=coordinate(uv,u+d*.5f,v+d*.5f,1);
            float f=Math.abs(WaterCaustics.rippleField(a,b,phase))/.85f;
            f=Physics.clamp(f,0,1);float coverage=(1-f*f*(3-2*f))*WaterCaustics.rippleVisibility(a,b,phase);
            if(coverage*(color>>>24)<1)continue;
            p.poly(new float[]{coordinate(xy,u,v,0),coordinate(xy,u,v,1),coordinate(xy,u+d,v,0),coordinate(xy,u+d,v,1),
                coordinate(xy,u+d,v+d,0),coordinate(xy,u+d,v+d,1),coordinate(xy,u,v+d,0),coordinate(xy,u,v+d,1)},SoftCue.alpha(color,coverage));
        }
    }
}
