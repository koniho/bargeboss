package com.bargeboss.game;

public final class BoatsAdriftTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void place(Game g,LooseBoatsJob job,int i){
        Body b=job.boats[i];MooredBoats.Berth s=job.slips[i];b.x=s.x;b.y=s.y;b.angle=s.angle;b.vx=b.vy=b.spin=0;
        g.tug.x=b.x+90*(float)StrictMath.cos(b.angle);g.tug.y=b.y+90*(float)StrictMath.sin(b.angle);
        g.layout=Layout.focused(1333,600,b.x,b.y,2,620,320);
    }
    static void drag(Game g,LooseBoatsJob j,int i){
        g.pointerDown(71,j.tie.handleX(g,i),j.tie.handleY(g,i));
        check(j.tie.owner==71,"line handle captures pointer");
        g.pointerMove(71,j.tie.targetX(g,i),j.tie.targetY(g,i));
        g.pointerUp(71,j.tie.targetX(g,i),j.tie.targetY(g,i));
    }
    static void aim(Game g,AdriftSuspects s,int i){
        int row=new int[]{5,2,0}[i];float[] dock=MontroseHarbor.DOCK_LINES[row];float dx=dock[2]-dock[0],dy=dock[3]-dock[1],d=Physics.length(dx,dy);
        g.tug.x=s.x[i]+dx/d*100;g.tug.y=s.y[i]+dy/d*100;
        g.spotlight.aim(g,(float)StrictMath.atan2(s.y[i]-g.tug.y,s.x[i]-g.tug.x));
    }
    public static void run(){
        Game g=ReplayInput.montroseJob(Challenges.LOOSE_BOATS);g.mode=Game.PLAY;LooseBoatsJob j=(LooseBoatsJob)g.job;
        check(g.weather.storm && g.weather.onset()==1 && g.timeOfDay()==LightingProfile.DUSK,"windstorm starts for direct mission entry");
        for(int i=0;i<3;i++){aim(g,j.suspects,i);for(int t=0;t<130;t++)j.step(g);check(!j.suspects.found[i],"search cannot skip securing boats");}
        for(int i=0;i<4;i++){
            place(g,j,i);Body b=j.boats[i];
            for(int t=0;t<100;t++)j.step(g);
            check(!b.deliveryRecorded && j.warp[i]==0,"arrival alone never auto ties");
            check(j.tieable(i),"safe dock permits tying");
            if(i==0){
                float hx=j.tie.handleX(g,i),hy=j.tie.handleY(g,i),tx=j.tie.targetX(g,i),ty=j.tie.targetY(g,i);
                g.pointerDown(71,hx,hy);g.pointerUp(72,tx,ty);check(j.tie.owner==71 && j.warp[i]==0,"other finger cannot commit");
                g.pointerCancel(71);g.pointerUp(71,tx,ty);check(j.warp[i]==0,"cancelled drag cannot commit");
                g.pointerDown(71,hx,hy);g.pointerUp(71,tx+100,ty+100);check(j.warp[i]==0,"missed pedestal cannot tie");
                g.pointerDown(71,hx,hy);g.background();g.pointerUp(71,tx,ty);check(j.warp[i]==0 && !j.inputActive(),"background cancels docking line");g.mode=Game.PLAY;
                g.pointerDown(71,hx,hy);g.configureCanvas(960,600);check(!j.inputActive(),"resize cancels docking line");place(g,j,i);
                g.tow.attach(g,b);check(g.tow.connected(b,g.tug),"test boat has a tug line");
            }
            drag(g,j,i);check(j.warp[i]==1 && !g.tow.connected(b,g.tug),"pedestal drop transfers the tug line");
            for(int t=0;t<LooseBoatsJob.WARP+2;t++)j.step(g);
            check(b.deliveryRecorded && b.awaitingPickup && g.delivered==i+1,"one confirmed tie records one boat");
            g.pointerUp(71,j.tie.targetX(g,i),j.tie.targetY(g,i));check(g.delivered==i+1,"duplicate release does not score twice");
            float x=b.x,y=b.y;for(int t=0;t<60;t++)j.motion(g);check(b.x==x && b.y==y && b.speed()==0,"tied boat resists wind");
        }
        j.step(g);check(j.suspects.searching && !j.done(g),"four ties unlock search without completing mission");
        for(int i=0;i<3;i++){
            check(!MontroseHarbor.contains(j.suspects.x[i],j.suspects.y[i]),"hooligan stands on a dock");
            aim(g,j.suspects,i);check(j.suspects.lit(g,i),"searchlight can reach dockside person");
            g.spotlight.on=false;for(int t=0;t<150;t++)j.step(g);check(!j.suspects.found[i],"proximity without beam cannot identify");
            g.spotlight.on=true;for(int t=0;t<50;t++)j.step(g);check(!j.suspects.found[i],"fleeting beam is insufficient");
            int progress=j.suspects.progress[i];g.mode=Game.PAUSE;for(int t=0;t<40;t++)j.step(g);check(j.suspects.progress[i]==progress,"pause freezes identification");g.mode=Game.PLAY;
            for(int t=0;t<AdriftSuspects.HOLD;t++)j.step(g);check(j.suspects.found[i] && j.suspects.identified==i+1,"steady beam identifies one culprit");
        }
        for(int t=0;t<90;t++)j.step(g);check(j.done(g),"all tied boats and identified hooligans complete mission");
        int score=g.score;for(int t=0;t<180;t++)j.step(g);check(g.score==score,"identified culprits cannot score again");
        System.out.println("Boats adrift: explicit line-to-pedestal pointer flow, cancellations, four secure boats and three searchlight identifications passed");
    }
    public static void main(String[]args){run();}
}
