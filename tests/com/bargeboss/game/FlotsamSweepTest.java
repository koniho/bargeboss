package com.bargeboss.game;

/** Physical mouth crossings, recoverable contents and exact banking through the production update. */
public final class FlotsamSweepTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Game game(){return IslandMissionsTest.game(Challenges.ISLAND_SWEEP);}
    static void emptyPatch(FlotsamSweep s){for(int i=0;i<FlotsamSweep.PIECES;i++){s.x[i]=2000+i*2;s.y[i]=1100;s.vx[i]=s.vy[i]=0;}}
    static void crossing(Game g,int i,float side){
        FlotsamSweep s=g.arena.islands.sweep;Body b=s.boom.body;
        b.x=1100;b.y=600;b.angle=0;b.vx=b.vy=0;g.tug.x=1200;g.tug.y=600;g.tug.angle=0;g.tug.vx=g.tug.vy=0;
        s.previousX=1090;s.previousY=600;s.previousAngle=0;s.x[i]=1095;s.y[i]=600+side;s.vx[i]=s.vy[i]=0;s.step(g);
    }
    public static void run(){
        Game g=game();FlotsamSweep s=g.arena.islands.sweep;
        check(g.cargo[3]==s.boom.body && g.tow.connected(s.boom.body,g.tug),"boom starts attached through shared tow system");
        check(g.automationStatus().contains("bollard none"),"arena diagnostics never index a nonexistent berth");
        check(!g.overTiePoint(g.arena.npcs[0],0,0),"arena lasso misses do not access harbor bollards");
        check(g.aimX(g.arena.npcs[0],1800,1200)==1800 && g.aimY(g.arena.npcs[0],1800,1200)==1200,"arena lasso aims use arena bounds");
        emptyPatch(s);crossing(g,0,60);check(s.load==0,"outside boom mouth is not collected");
        for(int i=0;i<FlotsamSweep.CAPACITY;i++)crossing(g,i,0);
        check(s.load==8,"mouth crossings fill exactly eight slots");crossing(g,8,0);check(s.state[8]==FlotsamSweep.FREE && s.load==8,"full boom leaves further debris in water");
        s.spill(g);check(s.load==6 && s.spills==2,"impact spills two pieces");s.spill(g);check(s.load==6,"spill cooldown prevents per-tick emptying");
        int loose=7;check(s.state[loose]==FlotsamSweep.FREE && s.cooldown[loose]>0,"spilled pieces remain recoverable with recapture cooldown");
        s.x[8]=2000;s.y[8]=1100;s.cooldown[loose]=0;crossing(g,loose,0);check(s.state[loose]==FlotsamSweep.HELD && s.load==7,"spilled piece can be scooped again");
        int limit=g.arena.limit;Body b=s.boom.body;b.x=FlotsamSweep.DEPOT_X;b.y=FlotsamSweep.DEPOT_Y;b.angle=1.57f;b.vx=b.vy=0;g.tug.x=b.x;g.tug.y=b.y+95;g.tug.vx=g.tug.vy=0;
        for(int t=0;t<89;t++)s.step(g);check(s.banked==0,"unloading needs full hold duration");s.step(g);
        check(s.banked==7 && s.load==0 && g.delivered==7 && g.arena.limit==limit+1200,"banking scores once and grants twenty seconds");int score=g.score;for(int t=0;t<120;t++)s.step(g);check(g.score==score,"banked debris cannot score twice");
        g.tow.release(g);check(!g.tow.connected(b,g.tug) && g.tow.canAttach(g,b,g.tug),"detached boom can be recovered with lasso");
        g=game();s=g.arena.islands.sweep;emptyPatch(s);crossing(g,0,0);crossing(g,1,0);s.spillCooldown=0;g.tug.angle=1.57f;g.tug.vx=70;s.step(g);check(s.load==0 && s.spills==2,"fast tight turn spills the load");
        g=game();s=g.arena.islands.sweep;
        for(int batch=0;batch<3;batch++){
            for(int i=batch*8;i<(batch+1)*8;i++)s.state[i]=FlotsamSweep.HELD;s.load=8;s.bank(g);
        }
        s.step(g);check(g.goalComplete() && s.banked==24,"banking at least twenty pieces completes the eighth mission");
        SweepBoomVehicleModel one=VehicleCatalog.sweepBoom(90,500,600,0),two=VehicleCatalog.sweepBoom(91,800,900,0);
        check(SweepBoomVehicleModel.faces()<400,"bounded prepared boom geometry");
        for(int t=0;t<360;t++){one.body.angle=t*.017f;float span=Physics.length(one.x(0,-48)-one.x(0,48),one.y(0,-48)-one.y(0,48));check(Math.abs(span-96)<.001f,"continuous rigid mouth width");}
        check(two.body.angle==0 && two.body.x==800,"catalog boom state is per instance");
        // Wave poses follow the shared field continuously and keep the bridle rigid.
        g=game();s=g.arena.islands.sweep;FloatingPose pose=s.boom.body.floatingPose;
        float min=100,max=-100,maxTilt=0;
        for(int t=0;t<240;t++){
            g.visualTicks=t;g.water.floatBoats(g);Body boom=s.boom.body;
            min=Math.min(min,pose.heave);max=Math.max(max,pose.heave);maxTilt=Math.max(maxTilt,Math.abs(pose.pitch)+Math.abs(pose.roll));
            float px=pose.localX(16,0,2),py=pose.localY(16,0,2),pz=(pose.rise(16,0,2)-pose.heave)/ArticulatedModel.Z_SCALE;
            check(Math.abs(px*px+py*py+pz*pz-260)<.001f,"wave rotation preserves rigid bridle length");
            check(Math.abs(RopeAttachment.height(boom)+WaterSurface.lift(g,boom)-(1+pose.rise(16,0,2)))<.00001f,"tow rope shares transformed bridle elevation");
            check(Math.abs(RopeAttachment.x(boom,1)-s.boom.x(px,py))<.0001f && Math.abs(RopeAttachment.y(boom,1)-s.boom.y(px,py))<.0001f,"tow rope shares transformed bridle position");
        }
        check(max-min>.1f && maxTilt>.001f,"boom rises falls and tilts through wave cycle");
        s.step(g);FloatingPose loosePose=s.poses[0];float height=loosePose.heave;g.visualTicks+=90;s.step(g);
        check(Math.abs(loosePose.heave-height)>.001f,"loose debris follows evolving water");
        check(two.body.floatingPose.heave==0,"wave pose belongs to each boom instance");
        s.boom.body.floatingPose.heave=-6;s.boom.body.floatingPose.pitch=.1f;
        TowView.Segments rope=new TowView.Segments(g);Body boom=s.boom.body;boolean endpoint=false;
        for(int i=0;i<rope.x.length;i++)if(Math.abs(rope.x[i]-RopeAttachment.x(boom,1))<.001f && Math.abs(rope.y[i]-RopeAttachment.y(boom,1))<.001f){
            check(Math.abs(rope.height[i]-RopeAttachment.height(boom)-WaterSurface.lift(g,boom))<.001f,"rope endpoint stays attached below mean waterline");endpoint=true;
        }
        check(endpoint,"rendered rope contains bridle endpoint");
        // Real tow integration transports the boom continuously with the player's throttle.
        g=game();s=g.arena.islands.sweep;g.tug.x=1000;g.tug.y=600;s.boom.body.x=895;s.boom.body.y=600;s.previousX=895;s.previousY=600;float start=s.boom.body.x;
        for(int t=0;t<360;t++){ReplayInput.throttle(g,700,0);g.step();}
        check(s.boom.body.x>start+100 && g.tow.connected(s.boom.body,g.tug),"boom moves under actual shared tow integration");
        check(s.load==8 && s.spills==0,"real throttle sweep fills boom through the first debris patch");
        System.out.println("Flotsam boom: mouth, capacity, spill/recovery, banking, rigid transforms and real towing passed");
    }
    public static void main(String[] args){run();}
}
