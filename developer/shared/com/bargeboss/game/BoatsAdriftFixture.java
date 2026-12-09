package com.bargeboss.game;

/** Review fixtures exercise the production mission and its existing public controls. */
final class BoatsAdriftFixture {
    static void prepare(Game g,String name,float width,float height){
        g.configureCanvas(width,height);g.challengeId=Challenges.MONTROSE;g.reset();g.montroseArrival.clear();g.dialogue.close(g);
        g.challengeId=Challenges.LOOSE_BOATS;for(int i=0;i<g.cargo.length;i++)g.cargo[i]=null;
        LooseBoatsJob j=new LooseBoatsJob();g.job=j;j.setup(g);g.mode=Game.PLAY;
        if(name.endsWith("brief")){MontroseDockmaster.dispatch(g);for(int t=0;t<60;t++)g.step();return;}
        if(name.endsWith("search")){
            for(int i=0;i<4;i++){Body b=j.boats[i];b.x=j.slips[i].x;b.y=j.slips[i].y;b.vx=b.vy=0;j.tie(g,i);for(int t=0;t<LooseBoatsJob.WARP+2;t++)j.step(g);}
            int i=2;float[] d=MontroseHarbor.DOCK_LINES[0];float dx=d[2]-d[0],dy=d[3]-d[1],n=Physics.length(dx,dy);
            g.tug.x=j.suspects.x[i]+dx/n*115;g.tug.y=j.suspects.y[i]+dy/n*115;
            g.tug.angle=(float)StrictMath.atan2(j.suspects.y[i]-g.tug.y,j.suspects.x[i]-g.tug.x);
            g.abilities.reveal(g,g.tug);g.spotlight.aim(g,g.tug.angle);
            for(int t=0;t<60;t++)j.step(g);
            g.layout=Layout.focused(width,height,j.suspects.x[i],j.suspects.y[i],2.8f,width*.45f,height*.50f);return;
        }
        Body b=j.boats[0];MooredBoats.Berth s=j.slips[0];b.x=s.x;b.y=s.y;b.angle=s.angle;b.vx=b.vy=b.spin=0;
        g.tug.x=b.x+90*(float)StrictMath.cos(b.angle);g.tug.y=b.y+90*(float)StrictMath.sin(b.angle);g.tow.attach(g,b);
        g.layout=Layout.focused(width,height,b.x,b.y,2.6f,width*.5f,height*.52f);
        if(name.endsWith("tied")){j.tie(g,0);for(int t=0;t<LooseBoatsJob.WARP+2;t++)j.step(g);}
    }
}
