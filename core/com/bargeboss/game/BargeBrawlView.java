package com.bargeboss.game;

/** Barge Brawl markers: home rings on the water, power-barge halos, rival name tags and the scoreboard. */
final class BargeBrawlView {
    private BargeBrawlView(){}
    static int color(int home){return home==0?SoftCue.YELLOW:BargeBrawl.COLORS[home-1];}
    /** Water pass: every home ring (yours breathes brighter) and halos round free power barges. */
    static void water(Game g,Painter p,BargeBrawl brawl){
        RiverCamera c=g.layout.camera;
        for(int h=0;h<BargeBrawl.HOME_X.length;h++){
            float x=BargeBrawl.HOME_X[h],y=BargeBrawl.HOME_Y[h];
            MontroseJob.ring(g,p,x,y,BargeBrawl.HOME_R,color(h),h==0?1:.7f);
            float sx=c.screenX(x,y),sy=c.screenY(x,y);
            if(sx<-80 || sx>g.layout.width+80 || sy<-40 || sy>g.layout.height+40)continue;
            String label=h==0?"YOUR RING":BargeBrawl.NAMES[h-1];
            Lettering.center(p,label,sx+1,sy+1,10,0xcc0a1016);Lettering.center(p,label,sx,sy,10,color(h));
        }
        for(Body b:g.cargo){
            if(!brawl.barge(b) || b.ability==BargeAbilities.NONE || brawl.owner(g,b)!=-2)continue;
            MontroseJob.ring(g,p,b.x,b.y,40,SoftCue.CYAN,.6f+.4f*(float)StrictMath.sin(g.visualTicks*.15f));
        }
    }
    /** Rival name and banked count above each rival tug, in its home colour. */
    static void tags(Game g,Painter p,BargeBrawl brawl){
        RiverCamera c=g.layout.camera;
        for(int i=0;i<BargeBrawl.RIVALS;i++){
            Body r=brawl.a.npcs[i];if(!r.active)continue;
            // Clear of the mast lamp, on a small navy plate in the rival's colour.
            float sx=c.screenX(r.x,r.y),sy=c.screenY(r.x,r.y)-(52*ArticulatedModel.Z_SCALE+WaterSurface.lift(g,r))*c.scale-12;
            if(sx<-60 || sx>g.layout.width+60 || sy<70 || sy>g.layout.height+20)continue;
            String tag=BargeBrawl.NAMES[i]+" "+brawl.banked[i+1];float w=Lettering.width(tag,11)+12;
            p.rect(sx-w/2,sy-9,w,18,0xd0101c28);p.rect(sx-w/2,sy+7,w,2,BargeBrawl.COLORS[i]);
            Lettering.center(p,tag,sx,sy-6,11,BargeBrawl.COLORS[i]);
        }
    }
    /** Scoreboard in the clock's corner: barges banked toward the goal. */
    static void hud(Game g,Painter p,BargeBrawl brawl){
        float x=g.layout.width-84,y=58;
        Lettering.center(p,"BANK "+BargeBrawl.GOAL,x+1,y+1,10,0xcc0a1016);Lettering.center(p,"BANK "+BargeBrawl.GOAL,x,y,10,PilotGlass.MUTED);
        for(int h=0;h<=BargeBrawl.RIVALS;h++){
            String row=(h==0?"YOU":BargeBrawl.NAMES[h-1])+" "+brawl.banked[h];
            float ry=y+18+h*18,size=h==0?15:12;
            Lettering.center(p,row,x+1.5f,ry+1.5f,size,0xcc0a1016);Lettering.center(p,row,x,ry,size,color(h));
        }
    }
}
