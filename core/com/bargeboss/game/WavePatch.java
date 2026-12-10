package com.bargeboss.game;

/** Local affine water surface on every stage: water decals and foam ride the stage's own wave height
 * (open sea in Montrose/Islands, gentle sheltered swell elsewhere, the title's moving frame included).
 * Hull artwork stays upright. */
final class WavePatch {
    private WavePatch(){}
    static void sprite(Game g,Painter p,int atlas,int frame,float x,float y,float ax,float ay,float bx,float by,float alpha){
        if(p instanceof RiverPainter){
            WaterSurface water=g.surface();
            float h=water.height(g,x,y,g.visualTicks,null);
            float ha=water.height(g,x+ax*.5f,y+ay*.5f,g.visualTicks,null)-water.height(g,x-ax*.5f,y-ay*.5f,g.visualTicks,null);
            float hb=water.height(g,x+bx*.5f,y+by*.5f,g.visualTicks,null)-water.height(g,x-bx*.5f,y-by*.5f,g.visualTicks,null);
            x+=RiverCamera.riseX(h);y+=RiverCamera.riseY(h);
            ax+=RiverCamera.riseX(ha);ay+=RiverCamera.riseY(ha);bx+=RiverCamera.riseX(hb);by+=RiverCamera.riseY(hb);
        }
        p.spriteAffine(atlas,frame,x,y,ax,ay,bx,by,alpha);
    }
    /** Water-plane arcade material riding the wave height, like foam. */
    static void material(Game g,Painter p,float x,float y,float ax,float ay,float bx,float by,int kind,float detail,float amount,int color){
        // Open-sea lift only, like foam: the full height sums every wake and its shore test, far too slow per segment.
        if(p instanceof RiverPainter){float h=g.surface().sea(g,x,y,g.visualTicks,0);x+=RiverCamera.riseX(h);y+=RiverCamera.riseY(h);}
        p.material(x,y,ax,ay,bx,by,kind,detail,amount,color);
    }
    static void foam(Game g,Painter p,float x,float y,float ax,float ay,float bx,float by,float phase,int kind,float alpha){
        if(p instanceof RiverPainter){
            WaterSurface water=g.surface();
            float h=water.sea(g,x,y,g.visualTicks,0);
            float ha=water.sea(g,x+ax*.5f,y+ay*.5f,g.visualTicks,0)-water.sea(g,x-ax*.5f,y-ay*.5f,g.visualTicks,0);
            float hb=water.sea(g,x+bx*.5f,y+by*.5f,g.visualTicks,0)-water.sea(g,x-bx*.5f,y-by*.5f,g.visualTicks,0);
            x+=RiverCamera.riseX(h);y+=RiverCamera.riseY(h);
            ax+=RiverCamera.riseX(ha);ay+=RiverCamera.riseY(ha);bx+=RiverCamera.riseX(hb);by+=RiverCamera.riseY(hb);
        }
        p.waterFoam(x,y,ax,ay,bx,by,phase,kind,alpha);
    }
}
