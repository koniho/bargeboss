package com.bargeboss.game;

/** Arcade reward bursts: power-up pickups (EffectStyle.POWER) and goals (EffectStyle.GOAL), on every stage.
 * A water-plane shockwave, a hull-height ray burst and a spray of sparks or stars, all ArcadeFx materials,
 * so pickups, goals and collisions share one look and differ only by their source colours.
 * Visual-tick timing only: nothing here feeds the simulation. */
public final class EffectBursts {
    static final int CAPACITY=16,PICKUP=0,GOAL=1;
    static final int LIFE=54,BURST=20,SHOCK=34,SECOND=8,CHEVRON=36;
    final float[] x=new float[CAPACITY],y=new float[CAPACITY],scale=new float[CAPACITY];
    final int[] age=new int[CAPACITY],kind=new int[CAPACITY];
    private int cursor;
    int emitted;
    public EffectBursts(){java.util.Arrays.fill(age,LIFE);}
    /** A boost taken: bigger with each chained combo level. */
    public void pickup(float px,float py,int combo){add(px,py,PICKUP,1+.18f*Math.max(0,Math.min(4,combo)-1));}
    /** A delivery, rescue, tie-up or finish. */
    public void goal(float px,float py){add(px,py,GOAL,1.25f);}
    private void add(float px,float py,int type,float size){
        if(!Float.isFinite(px) || !Float.isFinite(py))return;
        int i=cursor;cursor=(cursor+1)%CAPACITY;x[i]=px;y[i]=py;kind[i]=type;scale[i]=size;age[i]=0;emitted++;
    }
    public void step(){for(int i=0;i<CAPACITY;i++)if(age[i]<LIFE)age[i]++;}
    static int source(int type){return type==GOAL?EffectStyle.GOAL:EffectStyle.POWER;}
    /** Water plane: one shockwave, and for goals a second, later ring in the accent colour. */
    public void water(Game g,Painter p){
        for(int i=0;i<CAPACITY;i++){
            if(age[i]>=SHOCK+SECOND)continue;
            int src=source(kind[i]);float r=(26+18*scale[i])*scale[i];
            if(age[i]<SHOCK)WavePatch.material(g,p,x[i],y[i],r*2,0,0,r*2,ArcadeFx.SHOCKWAVE,0,ArcadeFx.progress(age[i],SHOCK),EffectStyle.primary(src));
            if(kind[i]==GOAL && age[i]>=SECOND)
                WavePatch.material(g,p,x[i],y[i],r*1.6f,0,0,r*1.6f,ArcadeFx.SHOCKWAVE,0,ArcadeFx.progress(age[i]-SECOND,SHOCK),SoftCue.alpha(EffectStyle.accent(src),.8f));
        }
    }
    /** Over the vessels (world painter): the ray burst at hull height and its flying sparks or stars. */
    public void draw(Game g,Painter world){
        if(!(world instanceof RiverPainter))return;
        RiverPainter river=(RiverPainter)world;Painter canvas=river.canvas();RiverCamera c=river.camera;
        for(int i=0;i<CAPACITY;i++){
            if(age[i]>=LIFE)continue;
            int src=source(kind[i]);float s=c.scale*scale[i],ox=c.screenX(x[i],y[i]),oy=c.screenY(x[i],y[i])-10*c.scale;
            if(age[i]<BURST){float size=46*s;canvas.material(ox,oy,size,0,0,size*.85f,ArcadeFx.BURST,kind[i]==GOAL?12:7,ArcadeFx.progress(age[i],BURST),EffectStyle.primary(src));}
            if(kind[i]==PICKUP && age[i]<CHEVRON){
                // A gold double chevron pops up out of the hull: the boost's direction-of-travel mark.
                float u=age[i]/(float)CHEVRON,rise=(18+40*(1-(1-u)*(1-u)))*s,size=(22+8*u)*s;
                float alpha=Math.min(1,u*5)*(1-u*u);
                canvas.material(ox,oy-rise,0,-size,size*1.1f,0,ArcadeFx.CHEVRON,0,1,SoftCue.alpha(EffectStyle.primary(EffectStyle.DIRECTION),alpha));
            }
            float t=age[i]/(float)LIFE,ease=1-(1-t)*(1-t),fade=1-smoothFade(t);
            int pieces=kind[i]==GOAL?10:8;
            for(int k=0;k<pieces;k++){
                double a=k*StrictMath.PI*2/pieces+(kind[i]==GOAL?.2:0)+i*.7;
                float ca=(float)StrictMath.cos(a),sa=(float)StrictMath.sin(a);
                float reach=(kind[i]==GOAL?16+36*ease:12+26*ease)*s,lift=(kind[i]==GOAL?26*t-38*t*t:0)*s*2;
                float px=ox+ca*reach,py=oy+sa*reach*.7f-lift;
                if(kind[i]==GOAL){
                    // Flat shards tumbling outward and up, alternating source and accent colour.
                    float size=(11+5*(k%2))*s*(1-.35f*t),width=3.4f*s,spin=(float)a+t*3;
                    float sc=(float)StrictMath.cos(spin),sn=(float)StrictMath.sin(spin);
                    canvas.material(px-sc*size*.5f,py-sn*size*.5f,sc*size,sn*size,-sn*width,sc*width,ArcadeFx.SPARK,0,1,SoftCue.alpha(k%2==0?EffectStyle.accent(src):EffectStyle.primary(src),fade));
                }else{
                    float size=(9+7*(1-t))*s,width=2.6f*s;
                    int color=k%2==0?EffectStyle.primary(src):EffectStyle.accent(src);
                    canvas.material(px-ca*size*.4f,py-sa*size*.28f,ca*size,sa*size*.7f,-sa*width,ca*width*.7f,ArcadeFx.SPARK,0,1,SoftCue.alpha(color,fade));
                }
            }
        }
    }
    private static float smoothFade(float t){float u=Physics.clamp((t-.55f)/.45f,0,1);return u*u*(3-2*u);}
}
