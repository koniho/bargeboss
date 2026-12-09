package com.bargeboss.game;

/** Open water markers and island mooring ropes for the eight shared island missions. */
final class IslandMissionView {
    private IslandMissionView(){}
    static void water(Game g,Painter p){
        IslandMissions m=g.arena.islands;RiverCamera c=g.layout.camera;
        if(m.sweep!=null){FlotsamView.draw(g,p,m.sweep);return;}
        if(m.race() || m.job==Challenges.ISLAND_SLALOM){
            for(int i=0;i<8;i++){
                int col=i==m.gate(m.progress)?SoftCue.CYAN:0xff597b89;
                MontroseJob.ring(g,p,IslandMissions.X[i],IslandMissions.Y[i],i==m.gate(m.progress)?85:28,col,1);
            }
            if(m.race()){
                // Start / finish stripe across the first approach, in shared world coordinates.
                boolean reverse=m.job==Challenges.ISLAND_REMATCH;
                for(int i=0;i<12;i++){
                    float offset=-100+i*200f/12,next=offset+200f/12;
                    float x=IslandMissions.X[0],y=IslandMissions.Y[0];
                    p.line(c.screenX(x+(reverse?offset:0),y+(reverse?0:offset)),c.screenY(x+(reverse?offset:0),y+(reverse?0:offset)),
                        c.screenX(x+(reverse?next:0),y+(reverse?0:next)),c.screenY(x+(reverse?next:0),y+(reverse?0:next)),5*c.scale,i%2==0?0xffffeed0:0xff11212b);
                }
            }
        }else if(m.towing()){
            for(int i=0;i<3;i++){
                Body b=m.a.npcs[i];
                if(m.a.corralled[i]){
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
    static void hud(Game g,Painter p){
        IslandMissions m=g.arena.islands;
        if(!m.started && m.briefed && !g.dialogue.active){Lettering.center(p,m.countdown>0?Integer.toString((m.countdown+59)/60):"GO!",g.layout.width*.5f,160,44,SoftCue.YELLOW);return;}
        float tx,ty;
        if(m.sweep!=null){
            FlotsamSweep s=m.sweep;int nearest=s.nearestFree(g);
            if(!g.tow.connected(s.boom.body,g.tug)){tx=s.boom.body.x;ty=s.boom.body.y;}
            else if(s.load>=FlotsamSweep.CAPACITY || nearest<0){tx=FlotsamSweep.DEPOT_X;ty=FlotsamSweep.DEPOT_Y;}
            else{tx=s.x[nearest];ty=s.y[nearest];}
        }else if(m.towing()){
            int target=-1;float nearest=Float.MAX_VALUE;
            for(int i=0;i<3;i++)if(!m.a.corralled[i]){
                if(m.a.towed(g,i)){target=i;break;}
                Body b=m.a.npcs[i];float d=Physics.length(b.x-g.tug.x,b.y-g.tug.y);if(d<nearest){nearest=d;target=i;}
            }
            if(target<0)return;
            boolean tow=m.a.towed(g,target);tx=tow?m.moorX[target]:m.a.npcs[target].x;ty=tow?m.moorY[target]:m.a.npcs[target].y;
        }else if(m.job==Challenges.ISLAND_COURIER && m.parcel<0){tx=m.pickupX;ty=m.pickupY;}
        else{int k=m.job==Challenges.ISLAND_COVE?m.coveGate():m.job==Challenges.ISLAND_COURIER?IslandMissions.DESTINATIONS[Math.min(2,m.progress)]:m.gate(m.progress);tx=IslandMissions.X[k];ty=IslandMissions.Y[k];}
        RiverCamera c=g.layout.camera;float x=c.screenX(tx,ty),y=c.screenY(tx,ty);
        float cx=Physics.clamp(x,48,g.layout.width-48),cy=Physics.clamp(y,140,g.layout.height-140);
        if(cx!=x || cy!=y){
            float dx=x-cx,dy=y-cy,len=Math.max(1,Physics.length(dx,dy));dx/=len;dy/=len;
            p.line(cx-dx*10-dy*8,cy-dy*10+dx*8,cx+dx*9,cy+dy*9,3,SoftCue.CYAN);
            p.line(cx-dx*10+dy*8,cy-dy*10-dx*8,cx+dx*9,cy+dy*9,3,SoftCue.CYAN);
        }
    }
}
