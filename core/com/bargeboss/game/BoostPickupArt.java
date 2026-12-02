package com.bargeboss.game;

/** Water-colored route chevrons. Cyan emission belongs only to the pickup event. */
final class BoostPickupArt {
    private BoostPickupArt(){}
    /** Gentle outward breathing, driven by the shared pause-aware visual clock. */
    static float idleOffset(int ticks){return 1.75f*(1-(float)StrictMath.cos((ticks%120)*StrictMath.PI/60));}
    /** Caller owns the shore cutout; every chevron is on the water underneath vessels. */
    static void water(Game g,Painter p,int i){
        boolean ready=g.transit.spent[i]==0;
        boolean triggered=g.transit.flashBuoy==i && g.transit.flash>0;
        if(!ready && !triggered)return;
        float x=MontroseTransit.BUOYS[i*2],y=MontroseTransit.BUOYS[i*2+1];
        float axisX=MontroseTransit.axisX(i),axisY=MontroseTransit.axisY(i);
        float age=triggered?1-g.transit.flash/40f:0;
        float fade=(1-age)*(1-age);
        float white=Math.max(0,1-age*5);
        float idle=idleOffset(g.visualTicks);
        Painter water=new RiverPainter(p,g.layout.camera);
        // Opposed pairs share the same route axis as the trigger: << >>.
        for(int direction=-1;direction<=1;direction+=2)for(int k=0;k<2;k++){
            float dx=axisX*direction,dy=axisY*direction;
            boolean forward=direction==g.transit.flashDirection;
            float offset=triggered?g.transit.flashStartOffset+(forward?34*(1-(1-age)*(1-age)):0):idle;
            float alpha=triggered?fade*(forward?1:Math.max(0,1-age*5)):1;
            if(alpha<=0)continue;
            float scale=triggered && forward?1+.9f*(1-(1-age)*(1-age)):1;
            float cx=x+dx*(8+k*13*scale+offset),cy=y+dy*(8+k*13*scale+offset);
            dx*=scale;dy*=scale;
            if(triggered){
                // The glow traces the same chevron, never a surrounding ring or filled disc.
                stroke(water,cx,cy,dx,dy,7*scale,SoftCue.alpha(TriangleShade.mix(0xff19dfff,0xffffffff,white),.12f*alpha));
                stroke(water,cx,cy,dx,dy,4.5f*scale,SoftCue.alpha(TriangleShade.mix(0xff22e7ff,0xffffffff,white),.26f*alpha));
            }
            int color=triggered?SoftCue.alpha(TriangleShade.mix(0xff5aeeff,0xffffffff,white),alpha):0xa057858b;
            float[] local={-5,-7,-1,-7,6,0,-1,7,-5,7,2,0},q=new float[local.length];
            for(int n=0;n<local.length;n+=2){q[n]=cx+dx*local[n]-dy*local[n+1];q[n+1]=cy+dy*local[n]+dx*local[n+1];}
            water.poly(q,color);
            if(triggered)stroke(water,cx,cy,dx,dy,.8f*scale,SoftCue.alpha(TriangleShade.mix(0xffc7fbff,0xffffffff,white),.85f*alpha));
        }
    }
    private static void stroke(Painter p,float x,float y,float dx,float dy,float width,int color){
        p.line(x-dx*3+dy*7,y-dy*3-dx*7,x+dx*4,y+dy*4,width,color);
        p.line(x+dx*4,y+dy*4,x-dx*3-dy*7,y-dy*3+dx*7,width,color);
    }
}
