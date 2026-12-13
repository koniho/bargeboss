package com.bargeboss.game;

/** Thousand Islands water, scenery, rivals and mission HUD. */
final class IslandArenaView {
    private IslandArenaView(){}
    static void draw(Game g,Painter canvas){
        RiverCamera c=g.layout.camera;IslandArena a=g.arena;
        canvas.rect(0,0,g.layout.width,g.layout.height,g.lighting().water);
        if((g.renderExclusions&RenderExclusions.AMBIENT_WATER)==0){WaterTexture.draw(g,canvas,g.lighting().water);WaveView.surface(g,canvas);}
        ArcadeView.surface(g,new RiverPainter(canvas,c));
        float[] view=SurveyGround.visible(g);
        if(a.islands!=null && a.islands.boosts!=null)IslandBoostView.water(g,canvas,a.islands.boosts);
        IslandArt.draw(g,canvas,c,a.course,view);
        IslandMissionView.water(g,canvas);
        if(a.islands!=null && a.islands.boosts!=null){
            IslandBoosts b=a.islands.boosts;TransitEffects.bow(g,canvas,b.ticks[0]);
            for(int r=0;r<a.npcs.length && r+1<IslandBoosts.BOATS;r++)if(a.npcs[r].active && b.ticks[r+1]>0)TransitEffects.bow(g,canvas,a.npcs[r],b.ticks[r+1]);
        }
        WeatherView.scenery(g,canvas);
        // Boats, nearest last.
        FlotsamSweep sweep=a.islands==null?null:a.islands.sweep;
        // Tug, boom, rivals (moored ones leave the cargo slots), then any other floating cargo (brawl barges).
        Body[] order=new Body[a.npcs.length+g.cargo.length+2];int n=0;order[n++]=g.tug;if(sweep!=null)order[n++]=sweep.boom.body;for(Body b:a.npcs)if(b.active)order[n++]=b;
        for(Body b:g.cargo)if(b!=null && b.active && !a.rival(b) && (sweep==null || b!=sweep.boom.body))order[n++]=b;
        for(int i=1;i<n;i++){Body b=order[i];int j=i-1;while(j>=0 && c.screenY(order[j].x,order[j].y)>c.screenY(b.x,b.y)){order[j+1]=order[j];j--;}order[j+1]=b;}
        RiverPainter river=new RiverPainter(canvas,c);
        float sceneryDepth=Float.NEGATIVE_INFINITY;
        for(int i=0;i<n;i++){float depth=c.screenY(order[i].x,order[i].y);IslandArt.props(g,canvas,sceneryDepth,depth);sceneryDepth=depth;if(sweep!=null && order[i]==sweep.boom.body)sweep.boom.draw(g,canvas);else if(order[i]==g.tug)VesselView.draw(g,river,g.tug,true);else VesselView.draw(g,river,order[i],order[i].rivalTug);}
        IslandArt.props(g,canvas,sceneryDepth,Float.POSITIVE_INFINITY);
        // Lasso flight and tow lines.
        TowView.Segments rope=new TowView.Segments(g);for(int i=0;i<rope.count;i++)rope.draw(river,i);
        markers(g,canvas,c,a);
        if(a.islands!=null && a.islands.brawl!=null)BargeBrawlView.tags(g,canvas,a.islands.brawl);
    }
    private static float sx(RiverCamera c,float x,float y){return c.screenX(x,y);}
    private static float sy(RiverCamera c,float x,float y,float z){return c.screenY(x,y)-z*c.scale;}
    private static void markers(Game g,Painter p,RiverCamera c,IslandArena a){
        for(int i=0;i<a.npcs.length;i++){
            Body b=a.npcs[i];if(!b.active)continue;
            if(a.stunned[i]>0)dizzy(g,p,c,b,a.stunned[i]);
            if(a.shoutTicks[i]>0)BoatCallout.draw(g,p,b,a.shout[i],110-a.shoutTicks[i],a.shoutTicks[i]);
        }
    }
    /** Stunned boat: stars circling over the hull. */
    private static void dizzy(Game g,Painter p,RiverCamera c,Body b,int left){
        float x=sx(c,b.x,b.y),y=sy(c,b.x,b.y,32),r=10*c.scale;
        for(int k=0;k<3;k++){double t=g.visualTicks*.18+k*2.094;ScreenView.star(p,x+(float)Math.cos(t)*r,y+(float)Math.sin(t)*r*.45f,3.5f*c.scale,SoftCue.alpha(0xffffe27a,Math.min(1,left/20f)));}
    }

    /** Mission clock and active boost. */
    static void hud(Game g,Painter p){
        IslandArena a=g.arena;if(a==null || g.mode!=Game.PLAY)return;
        if(a.islands!=null)IslandMissionView.hud(g,p);
        if(a.islands!=null && !a.islands.started)return;
        if(a.islands!=null && a.islands.brawl!=null){BargeBrawlView.hud(g,p,a.islands.brawl);return;}
        int left=a.secondsLeft();String text=left/60+":"+(left%60<10?"0":"")+left%60;boolean hurry=left<=10;
        float x=g.layout.width-84,y=66,size=hurry?26+4*(.5f+.5f*(float)StrictMath.sin(g.visualTicks*.3f)):24;
        Lettering.center(p,text,x+1.5f,y+1.5f,size,0xcc0a1016);Lettering.center(p,text,x,y,size,hurry?0xffff5a4a:0xffffe27a);
        if(a.islands!=null && a.islands.boosts!=null)IslandBoostView.hud(g,p,a.islands.boosts);
    }
}
