package com.bargeboss.game;

import static com.bargeboss.game.DefenseControls.*;
import static com.bargeboss.game.DefenseSalvage.*;
import static com.bargeboss.game.RiverDefense.*;

/** Exercises physical recovery with time to think, loss of control of a tow,
 * and enemy ownership. No private or simulated UI on the player path. */
final class DefenseSalvageTest {
    private static int checks;
    private static void check(boolean ok,String why){checks++;if(!ok)throw new AssertionError(why);}
    private static void advance(DefenseReplay s,int n){for(int i=0;i<n;i++)s.root.step();}
    private static Wreck wreck(DefenseReplay s,int kind,float u){
        DefenseBasin m=s.d.basin;
        DefenseBasin.Site a=new DefenseBasin.Site(u,m.center(u));
        Body b=VehicleCatalog.barge(s.g.nextId++,kind,a.x,a.y,m.heading(u,-1));
        s.d.salvage.mark(s.d,b);
        return s.d.salvage.sites[s.d.salvage.count-1];
    }
    private static void pads(){
        DefenseReplay s=new DefenseReplay(960,600,1,DefenseBasin.CUT);
        Game g=s.g;RiverDefense d=s.d;DefensePilot pilot=d.pilot;
        float hx=DefensePilot.padX(g,false),jx=DefensePilot.padX(g,true),y=DefensePilot.padY(g);
        check(hx<jx && !g.tug.longTug && g.tug.ability==BargeAbilities.FIRE,"Dedicated powered deck and independent pads");
        float x0=g.tug.x,y0=g.tug.y;
        s.root.pointerDown(2,hx,y);s.root.pointerMove(2,hx+45,y+16);
        s.jet(true);s.root.pointerMove(7,jx-37,y-5);
        advance(s,32);
        check(pilot.steering() && pilot.firing() && pilot.stickX<-.8f && g.tug.automaticAim,"Drive and aim together");
        check(Physics.length(g.tug.x-x0,g.tug.y-y0)>10,"The player moves a real barge");
        s.root.pointerCancel(2);
        check(!pilot.steering() && pilot.firing() && !g.joystick.active,"Cancelling only the wheel preserves the other finger");
        advance(s,DefensePilot.PRESSURE-32);
        check(pilot.pumping && pilot.pressure==0,"Continuous spray exhausts pressure");
        advance(s,DefensePilot.PRESSURE/2);
        check(!pilot.pumping && pilot.pressure==DefensePilot.PRESSURE,"Both monitors refill together");
        s.root.pointerDown(2,hx,y);
        s.action(GUIDE);int tick=g.ticks;advance(s,30);
        check(g.ticks==tick && !pilot.firing() && !pilot.steering(),"Guide freezes the river and drops pad ownership");
        s.action(DISMISS);s.jet(true);s.root.configureCanvas(1360,600);
        check(!pilot.firing() && !g.tug.automaticAim,"Resize releases a live jet");
        s.root.settings.setJoystickSide(GameSettings.RIGHT);
        check(DefensePilot.padX(g,false)>DefensePilot.padX(g,true),"Pads follow the user's handedness");
        s.jet(true);s.root.background();
        check(!pilot.firing() && g.mode==Game.PAUSE,"No spray survives backgrounding");
        ReplayInput.tap(s.root,Layout.RESTART);
        check(g.defense.basin.variant==DefenseBasin.CUT && g.defense.pilot.pressure==DefensePilot.PRESSURE,"Restart keeps the reach");
    }
    private static void persistent(){
        DefenseReplay s=new DefenseReplay(960,600,0);
        RiverDefense d=s.d;Game g=s.g;DefenseSalvage sal=d.salvage;
        s.plan();s.action(LAUNCH);s.action(FIRE_ORDER);
        // Isolate the riverbed ledger over a long period without a recovery tug.
        sal.searchTicks=18000;
        int steel=d.steel,parts=d.parts;
        for(int t=0;t<2400 && d.running;t++){
            s.root.step();
            for(Shipment shipment:d.ships)if(shipment!=null && shipment.inbound()){
                d.damage(g,shipment,shipment.hp,true);
                check(shipment.hull.sinkTicks>0,"Unguarded arrival actually sinks");
            }
        }
        check(!d.running && d.sunk==4 && sal.free()==4 && d.captured==0,"Plunge registers a single marker per lost hull");
        check(d.steel==steel && d.parts==parts && d.scrap==0,"No payout at sinking");
        Wreck first=sal.sites[0];float x=first.x,y=first.y;
        advance(s,3600);s.action(LAUNCH);advance(s,90);
        check(d.wave==1 && sal.free()==4 && first.x==x && first.y==y && !g.cargoSunk,"Loads survive planning and wave boundaries");
        s.hook(first);check(sal.order==first && d.pilot.guiding,"A far hook is a standing navigation order");
        s.action(CANCEL);check(sal.order==null && !d.pilot.guiding && first.state==FREE,"Cancelling leaves the cargo available");
    }
    private static void recovery(int map){
        DefenseReplay s=new DefenseReplay(960,600,0,map);
        RiverDefense d=s.d;Game g=s.g;DefenseSalvage sal=d.salvage;
        s.order(CREW,0,ASSIGN);
        Wreck w=wreck(s,1,650);
        s.hook(w);check(w.state==PLAYER && g.tow.incoming(w.tray).leader==g.tug,"Winch raises a real load");
        check(StageWater.towable(g,w.tray) && w.tray.sled!=null && g.tow.count()==1,"One registered floating lifting tray");
        float x=w.x,y=w.y;
        s.action(TOW_IN);advance(s,96);
        check(w.state==PLAYER && w.distance(w.tray)>4 && w.tray.floatingInitialized,"Tension moves the floating tray");
        s.action(CAST_OFF);
        check(w.state==FREE && w.tray==null && g.tow.count()==0 && Physics.length(w.x-x,w.y-y)>4,"Cast off at the new position");
        s.hook(w);for(int t=0;t<400 && w.state==FREE;t++)s.root.step();
        check(w.state==PLAYER,"The same load can be recovered again");
        Body tray=w.tray;g.tow.detach(g,tray);s.root.step();
        check(w.state==FREE && !tray.active && d.earnedSteel==0,"Parting a line leaves no duplicate physical tray or credit");
        s.hook(w);for(int t=0;t<400 && w.state==FREE;t++)s.root.step();
        check(w.state==PLAYER,"Second recovery succeeds");
        s.action(TOW_IN);
        for(int t=0;t<1800 && w.state==PLAYER;t++)s.root.step();
        check(w.state==HOIST && d.docks[0].load==w.tray && g.tow.count()==0,"Crew takes over only at the slip");
        check(d.basin.pick[0].distance(w.tray)<=SLIP,"Tray physically arrived inside the crane's recovery ring");
        while(d.docks[0].load.unloadingTicks<CargoTransfer.LAND-1)s.root.step();
        check(w.state==HOIST && sal.recovered==0 && d.earnedParts==0 && d.scrap==0,"No payment with the load in the air");
        s.root.step();
        check(w.state==LANDED && sal.recovered==1 && d.earnedSteel==LOAD_STEEL[1]+2
                && d.earnedParts==LOAD_PARTS[1]+1 && d.scrap==1,"One whole load and one hull scrap on touchdown");
        advance(s,600);check(d.scrap==1 && !d.lifting() && sal.free()==0,"Empty hooks and returning cranes pay nothing");
    }
    private static void enemy(int map,boolean intercept){
        DefenseReplay s=new DefenseReplay(960,600,0,map);Game g=s.g;
        RiverDefense d=s.d;DefenseSalvage sal=d.salvage;DefenseDamage yard=d.structures;
        d.steel=d.parts=60;s.order(LOT,1,SHOP);
        int plant=d.basin.yard.pads+1;
        Wreck w=wreck(s,0,826);
        for(int t=0;t<1600 && sal.enemy==null;t++)s.root.step();
        check(sal.enemy==w && w.state==ENEMY && sal.stolen==0 && g.tow.incoming(w.tray).leader==sal.rival,"Rival physically wins the first hook");
        check(sal.exit()==DefenseBasin.EXIT,"A load near the inlet must be hauled across the river");
        if(intercept){
            Body rival=sal.rival;RiverCamera c=g.layout.camera;
            ReplayInput.tap(s.root,c.screenX(rival.x,rival.y),c.screenY(rival.x,rival.y)-10*c.scale);
            check(d.priority==rival,"A rival can be designated as a target");
            for(int t=0;t<1300 && sal.enemy!=null;t++){
                if(Physics.length(g.tug.x-rival.x,g.tug.y-rival.y)<DefensePilot.REACH-10)s.jet(true);
                s.root.step();
            }
            check(sal.repelled==1 && w.state==FREE && d.priority==null && g.tow.count()==0,"Droplets sink the tug and release the load");
            check(sal.stolen==0 && !yard.busy() && d.scrap==0,"No one is paid for an intercepted tow");
            s.jet(false);s.hook(w);
            for(int t=0;t<600 && sal.player==null;t++)s.root.step();
            check(sal.player==w && sal.count==1,"Player can recover the exact same load");
            return;
        }
        advance(s,180);
        check(sal.stolen==0 && sal.enemy==w && w.tray.floatingInitialized,"Still time to intercept the returning tow");
        for(int t=0;t<2800 && sal.stolen==0;t++)s.root.step();
        check(w.state==LOST && w.tray==null && sal.stolen==1 && d.scrap==0 && d.earnedSteel==0,"An unattended tow leaves with all of its cargo");
        check(yard.target==plant && yard.power==2 && yard.ticks==DefenseDamage.AIR,"Stolen cargo funds a heavy shell");
        advance(s,DefenseDamage.AIR);
        check(yard.hp[plant]==0 && yard.destroyed==1 && !d.powered(SHOP),"A ruined workshop stops producing");
        int steel=d.steel,parts=d.parts;
        s.order(LOT,1,REPAIR);
        check(d.powered(SHOP) && d.steel==steel-4 && d.parts==parts-2,"Rebuilding spends resources and restores production");
        wreck(s,1,350);advance(s,170);
        check(sal.active() && sal.chase==sal.sites[1],"Rival returns for another wreck during planning");
    }
    private static void yard(){
        DefenseReplay s=new DefenseReplay(960,600,0);Game g=s.g;RiverDefense d=s.d;
        DefenseDamage a=d.structures;int crane=d.basin.yard.towers;
        d.steel=d.parts=60;
        s.order(CREW,0,ASSIGN);s.order(CREW,1,HIRE);
        a.strike(g,crane,2);a.strike(g,crane+1,2);
        check(!d.craneReady(0) && d.craneReady(1),"The last working recovery post remains available");
        s.order(CREW,0,REPAIR);check(d.craneReady(0),"Rebuild a crane at its crew post");
        s.order(LOT,0,MILL);int mill=d.basin.yard.pads;
        a.strike(g,mill,1);check(a.hp[mill]==1 && d.powered(MILL),"Damaged industry still works");
        int steel=d.steel,parts=d.parts;s.order(LOT,0,REPAIR);
        check(a.hp[mill]==DefenseDamage.FULL && d.steel==steel-2 && d.parts==parts-1,"Repair costs less than rebuilding");
        check(!d.afford(POWER) && !d.afford(REFIT_2),"Top-tier equipment needs reclaimed hull scrap");
        s.order(BERTH,2,JET);s.action(LAUNCH);s.action(FIRE_ORDER);
        for(int i=0;i<300 && a.shooter==null;i++)s.root.step();
        check(a.shooter!=null && a.ticks>DefenseDamage.AIR,"Raid gives a visible interception window");
        int target=a.target;Body hull=a.shooter;
        for(Shipment cargo:d.ships)if(cargo!=null && cargo.hull==hull)d.damage(g,cargo,cargo.hp,true);
        s.root.step();check(!a.busy() && a.hp[target]==DefenseDamage.FULL,"Kill the gunboat during aim to spare the bank");
    }
    static void run(){
        pads();persistent();yard();
        for(int map=0;map<2;map++){
            recovery(map);enemy(map,false);enemy(map,true);
        }
        System.out.println(checks+" active barge, contested salvage and industrial damage checks passed");
    }
    public static void main(String[] args){run();}
}
