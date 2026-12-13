package com.bargeboss.game;

/** Open water markers and island mooring ropes for the eight shared island missions. */
final class IslandMissionView {
    private IslandMissionView(){}
    static void water(Game g,Painter p){
        IslandMissions m=g.arena.islands;RiverCamera c=g.layout.camera;
        if(m.sweep!=null){FlotsamView.draw(g,p,m.sweep);return;}
        if(m.brawl!=null){BargeBrawlView.water(g,p,m.brawl);return;}
        if(m.race()){raceGates(g,p,m);
        }else if(m.job==Challenges.ISLAND_SLALOM){
            int n=m.count(),current=m.gate(m.progress),next=m.gate(m.progress+1);
            for(int k=0;k<n;k++){
                boolean now=k==current;
                MontroseJob.ring(g,p,m.gx(k),m.gy(k),now?85:k==next?50:28,now?SoftCue.CYAN:k==next?SoftCue.alpha(SoftCue.CYAN,.55f):0xff597b89,1);
            }
        }else if(m.towing()){
            for(int i=0;i<3;i++){
                Body b=m.a.npcs[i];
                if(m.a.moored[i]){
                    p.ropeSegment(c.screenX(b.x,b.y),c.screenY(b.x,b.y)-4*c.scale,c.screenX(m.cleatX[i],m.cleatY[i]),c.screenY(m.cleatX[i],m.cleatY[i])-6*c.scale,Math.max(1,1.5f*c.scale),0,100,0xffd4be83);
                }else if(m.a.towed(g,i)){
                    MontroseJob.ring(g,p,m.moorX[i],m.moorY[i],65,SoftCue.CYAN,1);
                    float x=c.screenX(m.moorX[i],m.moorY[i]),y=c.screenY(m.moorX[i],m.moorY[i]);
                    if(m.tieTicks[i]>0)SoftCue.ring(p,x,y,24,m.tieTicks[i]/(float)IslandMissions.TIE_TICKS,SoftCue.YELLOW,2);
                    SoftCue.target(g,p,c.screenX(m.cleatX[i],m.cleatY[i]),c.screenY(m.cleatX[i],m.cleatY[i])-6*c.scale,12,1,SoftCue.YELLOW,1.5f);
                }
            }
        }else if(m.job==Challenges.ISLAND_COURIER){
            int k=IslandMissions.DESTINATIONS[Math.min(2,m.progress)];
            MontroseJob.ring(g,p,m.parcel<0?m.pickupX:IslandMissions.X[k],m.parcel<0?m.pickupY:IslandMissions.Y[k],75,m.parcel<0?SoftCue.CYAN:SoftCue.YELLOW,1);
        }else{
            int k=m.coveGate();MontroseJob.ring(g,p,IslandMissions.X[k],IslandMissions.Y[k],110,SoftCue.CYAN,1);
            SoftCue.ring(p,c.screenX(IslandMissions.X[k],IslandMissions.Y[k]),c.screenY(IslandMissions.X[k],IslandMissions.Y[k]),32,m.hold/600f,SoftCue.YELLOW,2);
        }
    }
    /** Race gates: a buoy pair across the open channel, the live gate joined by a cyan line,
     * the next one dimmer, plus a checkered start/finish stripe. */
    private static void raceGates(Game g,Painter p,IslandMissions m){
        RiverCamera c=g.layout.camera;Painter water=new RiverPainter(p,c);int n=m.count();
        int current=m.gate(m.progress),next=m.gate(m.progress+1);
        for(int s=0;s<n;s++){
            int k=m.gate(s);float x=m.gx(k),y=m.gy(k),nx=-m.legY(s),ny=m.legX(s);
            float lx=x-nx*m.postLeft[k],ly=y-ny*m.postLeft[k],rx=x+nx*m.postRight[k],ry=y+ny*m.postRight[k];
            if(s==0)for(int i=0;i<12;i++){
                float a=i/12f,b=(i+1)/12f;
                water.line(lx+(rx-lx)*a,ly+(ry-ly)*a,lx+(rx-lx)*b,ly+(ry-ly)*b,5,i%2==0?0xffffeed0:0xff11212b);
            }
            boolean now=k==current,soon=k==next;
            if(now)water.line(lx,ly,rx,ry,2.6f,SoftCue.alpha(SoftCue.CYAN,.55f+.25f*(float)StrictMath.sin(g.visualTicks*.12f)));
            int col=now?SoftCue.CYAN:soon?SoftCue.alpha(SoftCue.CYAN,.6f):0xff597b89;float r=now?9:soon?7:5;
            buoy(g,p,c,lx,ly,r,col,now);buoy(g,p,c,rx,ry,r,col,now);
        }
    }
    private static void buoy(Game g,Painter p,RiverCamera c,float x,float y,float r,int col,boolean glow){
        float sx=c.screenX(x,y),sy=c.screenY(x,y),bob=2*(float)StrictMath.sin(g.visualTicks*.1f+x*.01f);
        if(glow)p.material(sx,sy,r*3.2f*c.scale,0,0,r*1.6f*c.scale,EffectMaterial.GLOW,0,1,SoftCue.alpha(col,.4f));
        p.circle(sx,sy-(6+bob)*c.scale,r*c.scale,col);p.circle(sx,sy-(6+bob)*c.scale,r*.55f*c.scale,0xff101418);
    }
    static void hud(Game g,Painter p){
        IslandMissions m=g.arena.islands;
        if(!m.started && m.briefed && !g.dialogue.active){Lettering.center(p,m.countdown>0?Integer.toString((m.countdown+59)/60):"GO!",g.layout.width*.5f,160,44,SoftCue.YELLOW);return;}
        float tx,ty;
        if(m.brawl!=null){
            Body goal=m.brawl.carried(g,g.tug)>0?null:m.brawl.nearestFree(g,-1,g.tug.x,g.tug.y);
            tx=goal==null?BargeBrawl.HOME_X[0]:goal.x;ty=goal==null?BargeBrawl.HOME_Y[0]:goal.y;
        }else if(m.sweep!=null){
            FlotsamSweep s=m.sweep;int nearest=s.nearestFree(g);
            if(!g.tow.connected(s.boom.body,g.tug)){tx=s.boom.body.x;ty=s.boom.body.y;}
            else if(s.load>=FlotsamSweep.CAPACITY || nearest<0){tx=FlotsamSweep.DEPOT_X;ty=FlotsamSweep.DEPOT_Y;}
            else{tx=s.x[nearest];ty=s.y[nearest];}
        }else if(m.towing()){
            int target=-1;float nearest=Float.MAX_VALUE;
            for(int i=0;i<3;i++)if(!m.a.moored[i]){
                if(m.a.towed(g,i)){target=i;break;}
                Body b=m.a.npcs[i];float d=Physics.length(b.x-g.tug.x,b.y-g.tug.y);if(d<nearest){nearest=d;target=i;}
            }
            if(target<0)return;
            boolean tow=m.a.towed(g,target);tx=tow?m.moorX[target]:m.a.npcs[target].x;ty=tow?m.moorY[target]:m.a.npcs[target].y;
        }else if(m.job==Challenges.ISLAND_COURIER && m.parcel<0){tx=m.pickupX;ty=m.pickupY;}
        else if(m.routed()){int k=m.gate(m.progress);tx=m.gx(k);ty=m.gy(k);}
        else{int k=m.job==Challenges.ISLAND_COVE?m.coveGate():IslandMissions.DESTINATIONS[Math.min(2,m.progress)];tx=IslandMissions.X[k];ty=IslandMissions.Y[k];}
        RiverCamera c=g.layout.camera;float x=c.screenX(tx,ty),y=c.screenY(tx,ty);
        float cx=Physics.clamp(x,48,g.layout.width-48),cy=Physics.clamp(y,140,g.layout.height-140);
        if(cx!=x || cy!=y){
            float dx=x-cx,dy=y-cy,len=Math.max(1,Physics.length(dx,dy));dx/=len;dy/=len;
            p.line(cx-dx*10-dy*8,cy-dy*10+dx*8,cx+dx*9,cy+dy*9,3,SoftCue.CYAN);
            p.line(cx-dx*10+dy*8,cy-dy*10-dx*8,cx+dx*9,cy+dy*9,3,SoftCue.CYAN);
        }
    }
}
