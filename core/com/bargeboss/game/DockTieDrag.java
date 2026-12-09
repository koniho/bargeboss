package com.bargeboss.game;

/** One pointer owns the visible docking line. Only a valid release on its pedestal secures the boat. */
final class DockTieDrag {
    final LooseBoatsJob job;int owner=-1,boat=-1;float x,y,startX,startY;
    DockTieDrag(LooseBoatsJob job){this.job=job;}
    float handleX(Game g,int i){Body b=job.boats[i];return g.layout.camera.screenX(b.x,b.y);}
    float handleY(Game g,int i){Body b=job.boats[i];return g.layout.camera.screenY(b.x,b.y)-22*g.layout.camera.scale;}
    float targetX(Game g,int i){return g.layout.camera.screenX(job.cleatX[i],job.cleatY[i]);}
    float targetY(Game g,int i){return g.layout.camera.screenY(job.cleatX[i],job.cleatY[i])-12*g.layout.camera.scale;}
    boolean down(Game g,int id,float px,float py){
        if(g.mode!=Game.PLAY || g.conversation() || g.dying() || g.ropePhase!=0)return false;
        if(owner>=0)return Physics.length(px-x,py-y)<28;
        for(int i=0;i<LooseBoatsJob.BOATS;i++)if(job.tieable(i) && Physics.length(px-handleX(g,i),py-handleY(g,i))<24){
            if(g.pointer || g.joystick.active || g.pinchZoom.active())return true;
            owner=id;boat=i;x=startX=px;y=startY=py;g.haptic(Game.HAPTIC_TICK);return true;
        }return false;
    }
    boolean move(int id,float px,float py){if(id!=owner || owner<0)return false;x=px;y=py;return true;}
    boolean up(Game g,int id,float px,float py){
        if(id!=owner || owner<0)return false;
        int i=boat;boolean dropped=g.mode==Game.PLAY && !g.conversation() && job.tieable(i)
                && Physics.length(px-startX,py-startY)>12 && Physics.length(px-targetX(g,i),py-targetY(g,i))<28;
        cancel();if(dropped)job.tie(g,i);return true;
    }
    void cancel(){owner=boat=-1;}
    void draw(Game g,Painter p){
        if(g.mode!=Game.PLAY || g.conversation())return;
        for(int i=0;i<LooseBoatsJob.BOATS;i++)if(job.tieable(i)){
            float hx=handleX(g,i),hy=handleY(g,i),tx=targetX(g,i),ty=targetY(g,i);
            if(hx<-30 || hy<-30 || hx>g.layout.width+30 || hy>g.layout.height+30)continue;
            SoftCue.target(g,p,tx,ty,17,1,SoftCue.CYAN,1.5f);
            p.circle(hx,hy,13,0xee102535);SoftCue.ring(p,hx,hy,13,1,SoftCue.YELLOW,1.2f);
            p.line(hx-6,hy+3,hx+6,hy-3,3,0xffffe29a);
            if(owner>=0 && boat==i){p.ropeSegment(hx,hy,x,y,2,0,Physics.length(x-hx,y-hy),0xffffdc89);}
        }
    }
    void tiedLine(Game g,Painter p,int i){
        RiverCamera c=g.layout.camera;Body b=job.boats[i];
        float x=c.screenX(b.x,b.y),y=c.screenY(b.x,b.y)-4*c.scale,tx=c.screenX(job.cleatX[i],job.cleatY[i]),ty=c.screenY(job.cleatX[i],job.cleatY[i])-6*c.scale;
        p.ropeSegment(x,y,tx,ty,Math.max(1,1.2f*c.scale),0,Physics.length(tx-x,ty-y),0xffd4be83);
    }
}
