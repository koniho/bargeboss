package com.bargeboss.game;

/** Chicago River survey, harbor-lock cycle, fire-barge tow and wheel fire contract. */
public final class ChicagoRiverTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    /** Mission-flow checks run on a quiet river; ChicagoTrafficTest covers the traffic. */
    private static Game stage(){Game g=new Game();g.challengeId=Challenges.CHICAGO;g.reset();g.harborTraffic.craft=new HarborTraffic.Craft[0];return g;}
    private static void place(Body b,HarborLock lock,float along,float across,float angle){
        b.x=lock.originX+lock.axisX*along-lock.axisY*across;b.y=lock.originY+lock.axisY*along+lock.axisX*across;b.angle=angle;b.vx=b.vy=b.spin=0;
    }
    private static int stepUntil(Game g,int limit,java.util.function.BooleanSupplier done){int n=0;while(n<limit && !done.getAsBoolean()){g.step();n++;}return n;}
    /** Regression: a tug resting its bow on the closed lake gate (whose mitre leaves bow out past the
     * chamber's end line) still counts as aboard, so the lock closes behind it, levels and opens the
     * lake gate. It used to hold the river gate open forever. */
    private static void farGate(){Game g=stage();HarborLock lock=g.chicago.lock;
        float east=(float)StrictMath.atan2(lock.axisY,lock.axisX);
        place(g.tug,lock,-150,0,east);
        stepUntil(g,3000,()->lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER);
        float bow=0;for(int i=0;i<3;i++)bow=Math.max(bow,lock.along(g.tug.discX(i),g.tug.discY(i))-lock.along(g.tug.x,g.tug.y));
        int n=0;while(n<4000 && !(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.LAKE)){place(g.tug,lock,lock.length+7-bow,0,east);g.step();n++;}
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.LAKE,"lake gate opens with the tug's bow on it ("+n+" ticks)");
    }
    /** Regression: entering from the lake and stopping with the stern still in the lake gate's swing,
     * the lockmaster tells the tug to pull ahead, and the lock cycles once it does. */
    private static void pullAhead(){Game g=stage();HarborLock lock=g.chicago.lock;
        float west=(float)StrictMath.atan2(-lock.axisY,-lock.axisX);
        place(g.tug,lock,lock.length+150,0,west);
        stepUntil(g,3000,()->lock.phase==HarborLock.OPEN && lock.gate==HarborLock.LAKE);
        for(int t=0;t<300;t++){place(g.tug,lock,lock.length-43,0,west);g.step();}
        check(lock.phase==HarborLock.OPEN && lock.inSwing,"stern in the lake gate's swing holds the gate open");
        check(lock.signal().contains("PULL AHEAD") && g.notice!=null && g.notice.contains("PULL AHEAD"),"lockmaster tells the tug to pull ahead: "+lock.signal());
        int n=0;while(n<3000 && !(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER)){place(g.tug,lock,lock.length*.5f,0,west);g.step();n++;}
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER,"pulling ahead lets the lock cycle to the river");
    }
    public static void run(){farGate();pullAhead();
        // Regression: the title convoy never reads the selected location, even before any Chicago round.
        Game title=new Game();title.configureCanvas(1205,540);title.challengeId=Challenges.CHICAGO;title.chicago=null;
        for(int i=0;i<30;i++)title.step();Renderer.draw(title,new Parity());
        Game g=stage();
        check(g.chicagoStage() && g.surveyStage() && !g.indianaStage() && !g.montroseStage(),"Chicago is its own surveyed stage");
        check(Challenges.locationTitle(Challenges.CHICAGO).equals("CHICAGO RIVER") && Challenges.pageFor(Challenges.CHICAGO)==1,"Chicago is a selectable harbor on the second page");
        check(ChicagoRiver.COAST.length>800 && ChicagoRiver.WATER.length>300,"survey retains the detailed river and harbor ring");
        check(g.inWater(g.tug.x,g.tug.y),"tug starts in the Navy Pier basin");
        Body barge=g.chicago.barge;
        check(barge!=null && barge.ability==BargeAbilities.FIRE && barge.awaitingPickup && g.inWater(barge.x,barge.y),"fire barge waits at the Engine 2 pier");
        // Geography: confluence, both branches, Ogden Slip, the lock chamber; Navy Pier and the wheel are dry.
        check(ChicagoRiver.contains(ChicagoRiver.north(41.88690),ChicagoRiver.east(-87.63790)),"Wolf Point confluence is water");
        check(ChicagoRiver.contains(ChicagoRiver.north(41.88908),ChicagoRiver.east(-87.63949)),"North Branch is water");
        check(ChicagoRiver.contains(ChicagoRiver.north(41.88400),ChicagoRiver.east(-87.63800)),"South Branch is water");
        check(ChicagoRiver.contains(ChicagoRiver.north(41.89040),ChicagoRiver.east(-87.61600)),"Ogden Slip is water");
        check(!ChicagoRiver.contains(ChicagoRiver.north(41.88770),ChicagoRiver.east(-87.63780)),"Wolf Point itself is land");
        check(!ChicagoRiver.contains(ChicagoRiver.WHEEL_X,ChicagoRiver.WHEEL_Y),"wheel stands on Navy Pier");
        check(!ChicagoRiver.contains(ChicagoRiver.north(41.89170),ChicagoRiver.east(-87.60200)),"Navy Pier is solid");
        HarborLock lock=g.chicago.lock;
        check(lock.length>480 && lock.halfWidth*2>=2.8f*2*new Body(0,-1,0,0,0).radius && lock.halfWidth*2<=3.4f*2*new Body(0,-1,0,0,0).radius,"lock chamber fits about three tug beams");
        for(LandmarkBridge b:LocationBridges.chicago()){
            check(!b.opens() && b.rise>0,b.id+" stays closed: the tug passes beneath");
            check(b.height-18>=LandmarkBridge.CHICAGO_RISE,b.id+" deck clears the tug funnel");}
        check(ChicagoRiver.contains(lock.centerX(),lock.centerY()),"lock chamber is navigable");
        // Monitors reach every burning pavilion from the open-water spray station; flames sit
        // on the pier deck, low enough for the monitors' flat arc.
        for(int i=0;i<ChicagoFire.PILES;i++)check(!ChicagoRiver.contains(ChicagoFire.x(i),ChicagoFire.y(i)) && ChicagoFire.rise(i)<=25,"fire "+i+" burns on the pier, within the spray arc");
        check(ChicagoRiver.contains(ChicagoMission.SPRAY[0],ChicagoMission.SPRAY[1]),"spray station is open water");
        for(int i=0;i<ChicagoFire.PILES;i++)check(Physics.length(ChicagoFire.x(i)-ChicagoMission.SPRAY[0],ChicagoFire.y(i)-ChicagoMission.SPRAY[1])<200,"fire "+i+" within monitor range");
        check(LocationBridges.chicago().length>=15,"downtown movable bridges are represented");

        // Closed gates are solid.
        place(g.tug,lock,lock.length*.5f,0,(float)StrictMath.atan2(lock.axisY,lock.axisX));
        g.tug.vx=lock.axisX*160;g.tug.vy=lock.axisY*160;
        for(int i=0;i<180;i++){g.tug.vx=lock.axisX*160;g.tug.vy=lock.axisY*160;g.step();}
        check(lock.along(g.tug.x,g.tug.y)<lock.length,"closed lake gate stops the tug");

        // Inbound: approach from the lake, levels, opens, admits, lowers and releases upstream.
        g=stage();lock=g.chicago.lock;final Game a=g;final HarborLock la=lock;
        float west=(float)StrictMath.atan2(-lock.axisY,-lock.axisX);
        place(g.tug,lock,lock.length+110,0,west);
        check(lock.signal(HarborLock.LAKE)==HarborLock.RED,"closed lake gate shows red");
        final int[] horns={0};final int[] seen={SoundEffects.sequence(g)};
        stepUntil(g,2400,()->{if(SoundEffects.sequence(a)!=seen[0]){seen[0]=SoundEffects.sequence(a);if(SoundEffects.cue(a)==SoundEffects.LOCK_HORN)horns[0]++;}
            return la.phase==HarborLock.OPEN && la.gate==HarborLock.LAKE;});
        check(horns[0]==1,"lock horn sounds once as the gates start to open for the approach");
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.LAKE && lock.level==1,"lake approach levels the chamber and opens the lake gates");
        check(lock.signal(HarborLock.LAKE)==HarborLock.AMBER && lock.signal(HarborLock.RIVER)==HarborLock.RED,"open lake gate shows amber for the commercial tug");
        stepUntil(g,900,()->a.chicago.cart.at>ChicagoHarbor.PATH_LENGTH*.95f);
        check(g.chicago.cart.at>ChicagoHarbor.PATH_LENGTH*.95f,"lockmaster drives to the lake gate");
        check(!SoundEffects.interrupts(0,SoundEffects.LOCK_HORN) && SoundEffects.interrupts(SoundEffects.LOCK_HORN,SoundEffects.LOCK_HORN),"radio overlaps the horn; a new horn restarts it");
        place(g.tug,lock,lock.length*.5f,0,west);horns[0]=0;seen[0]=SoundEffects.sequence(g);
        stepUntil(g,2400,()->{if(SoundEffects.sequence(a)!=seen[0]){seen[0]=SoundEffects.sequence(a);if(SoundEffects.cue(a)==SoundEffects.LOCK_HORN)horns[0]++;}
            if(la.phase==HarborLock.OPENING && la.gate==HarborLock.RIVER && la.opening[HarborLock.RIVER]<.2f)check(horns[0]==1 || la.opening[HarborLock.RIVER]<.01f,"horn warns the party inside before the river gates open");
            return la.phase==HarborLock.OPEN && la.gate==HarborLock.RIVER;});
        check(horns[0]==1,"lock horn sounds once before the river gates open on the party inside");
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER && lock.level==0,"enclosed tug is lowered and the river gates open");
        place(g.tug,lock,-160,0,west);
        stepUntil(g,120,()->a.chicago.phase!=ChicagoMission.TO_LOCK);
        check(g.chicago.phase==ChicagoMission.FETCH,"passing the river gate starts the fire-barge fetch");

        // Fetch: a public line throw connects the Engine 2 barge.
        barge=g.chicago.barge;final Body fire=barge;
        g.tug.x=barge.x+20;g.tug.y=barge.y-110;g.tug.angle=west;g.tug.vx=g.tug.vy=0;
        g.layout=Layout.focused(g.layout.width,g.layout.height,g.tug.x,g.tug.y,Game.WORK_ZOOM,g.layout.width*.5f,g.layout.height*.52f);
        for(int i=0;i<10;i++)g.step();
        ReplayInput.down(g,barge.x,barge.y);ReplayInput.move(g,g.tug.x,g.tug.y);ReplayInput.up(g,g.tug.x,g.tug.y);
        stepUntil(g,240,()->a.tow.connected(fire,a.tug));g.step();
        check(g.tow.connected(barge,g.tug) && g.chicago.phase==ChicagoMission.TOW_OUT,"line throw collects the fire barge");

        // Outbound: tug and tow inside rise to the lake and clear into the harbor.
        float east=(float)StrictMath.atan2(lock.axisY,lock.axisX);
        place(g.tug,lock,-120,0,east);place(barge,lock,-210,0,east);
        stepUntil(g,2400,()->la.phase==HarborLock.OPEN && la.gate==HarborLock.RIVER);
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER,"river approach opens the river gates");
        place(g.tug,lock,lock.length-70,0,east);place(barge,lock,lock.length-170,0,east);
        stepUntil(g,2400,()->la.phase==HarborLock.OPEN && la.gate==HarborLock.LAKE);
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.LAKE && lock.level==1,"tow is raised and the lake gates open");
        place(g.tug,lock,lock.length+220,0,east);place(barge,lock,lock.length+130,0,east);
        stepUntil(g,120,()->a.chicago.phase==ChicagoMission.FIGHT);
        check(g.chicago.phase==ChicagoMission.FIGHT && g.tow.connected(barge,g.tug),"towing clear of the lock starts the firefight");

        // The real hose arc reaches the pavilions on the raised Navy Pier street.
        ChicagoFire f=g.chicago.fire;
        LandmarkBridge state=null;for(LandmarkBridge b:LocationBridges.chicago())if(b.id.equals("state"))state=b;
        check(g.landRise(state.x+state.dy*200,state.y-state.dx*200)==ChicagoRiver.STREET_RISE && ChicagoRiver.STREET_RISE>GroundArt.LAND_RISE,"Chicago streets stand at bridge-deck height");
        check(g.landRise(ChicagoRiver.WHEEL_X,ChicagoRiver.WHEEL_Y)==ChicagoRiver.LAKE_RISE && g.landRise(ChicagoFire.x(1),ChicagoFire.y(1))==ChicagoRiver.LAKE_RISE,"Navy Pier sits lower, near the lake");
        barge.x=ChicagoMission.SPRAY[0];barge.y=ChicagoMission.SPRAY[1];barge.vx=barge.vy=0;
        g.tug.x=barge.x-70;g.tug.y=barge.y;g.tug.vx=g.tug.vy=0;check(ChicagoRiver.contains(g.tug.x,g.tug.y),"tug stands off in open water");
        g.layout=Layout.focused(g.layout.width,g.layout.height,barge.x,barge.y,Game.WORK_ZOOM,g.layout.width*.5f,g.layout.height*.52f);
        ReplayInput.down(g,barge.x,barge.y);ReplayInput.up(g,barge.x,barge.y);
        check(g.abilities.selected==barge,"tap selects the fire barge's hose");
        g.pointerDown(91,g.abilities.buttonX(g,0),g.abilities.buttonY(g));for(int i=0;i<14;i++)g.step();
        int heat=f.total;
        for(int i=0;i<300 && f.total==heat;i++){barge.x=ChicagoMission.SPRAY[0];barge.y=ChicagoMission.SPRAY[1];barge.vx=barge.vy=0;g.tug.x=barge.x-70;g.tug.y=barge.y;g.tug.vx=g.tug.vy=0;
            ReplayInput.hoseAim(g,91,ChicagoFire.x(1),ChicagoFire.y(1));g.step();}
        check(g.abilities.spraying && f.total<heat,"hose spray lands on the raised pier fire");
        g.pointerCancel(91);

        // Only droplets at the burning pavilions cool them.
        float floor=g.landRise(ChicagoFire.x(1),ChicagoFire.y(1))/ArticulatedModel.Z_SCALE;
        check(!f.hit(ChicagoMission.SPRAY[0],ChicagoMission.SPRAY[1],floor+10,floor),"open water is not on fire");
        for(int pile=0;pile<ChicagoFire.PILES;pile++)for(int n=0;n<ChicagoFire.PILE_HEAT;n++)f.hit(ChicagoFire.x(pile),ChicagoFire.y(pile),floor+ChicagoFire.rise(pile),floor);
        check(f.total==0,"droplets at every pile cool all of them");
        g.step();
        check(f.out() && g.chicago.complete() && g.goalComplete() && g.mode==Game.FINISH,"extinguishing the wheel completes the call");
        System.out.println("Chicago River survey, harbor lock and Navy Pier fire pass");
    }
    public static void main(String[] args){run();}
}
