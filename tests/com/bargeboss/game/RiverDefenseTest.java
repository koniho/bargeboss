package com.bargeboss.game;

import static com.bargeboss.game.DefenseControls.*;
import static com.bargeboss.game.RiverDefense.*;

/** A real five-wave run, plus boundary, loss, economy and lifecycle regressions. */
final class RiverDefenseTest {
    private static int checks;
    private static void check(boolean ok,String reason){checks++;if(!ok)throw new AssertionError(reason);}
    private static void geometry(Game g){
        for(DefenseBasin.Site a:g.defense.basin.berths){
            for(int u=-21;u<=21;u+=21)for(int i=0;i<16;i++){
                double rad=i*StrictMath.PI/8;
                float along=a.u+u+17.5f*(float)StrictMath.cos(rad),across=a.v+17.5f*(float)StrictMath.sin(rad);
                check(g.inWater(DefenseBasin.x(along,across),DefenseBasin.y(along,across)),"Every mooring fits a barge");
            }
        }
        for(int lane=0;lane<2;lane++)for(float u=DefenseBasin.EXIT;u<=DefenseBasin.ENTER;u+=3){
            float v=g.defense.basin.lane(u,lane);
            check(g.inWater(DefenseBasin.x(u,v),DefenseBasin.y(u,v)),"Channel follows the survey");
        }
        for(int i=0;i<g.dockCranes.length;i++){
            DockView.Crane crane=g.dockCranes[i];
            check(!g.inWater(crane.x,crane.y) && g.inWater(crane.pickX,crane.pickY),"Crane reaches the channel from land");
            // Any possible orientation of the landed load fits inside its bounding circle.
            float radius=Physics.length(CargoArt.HOLD_LENGTH/2,CargoArt.HOLD_WIDTH/2);
            for(int j=0;j<32;j++){
                double rad=j*StrictMath.PI/16;
                check(!g.inWater(crane.landX()+radius*(float)StrictMath.cos(rad),crane.landY()+radius*(float)StrictMath.sin(rad)),"Whole cargo lands on concrete");
            }
            DefenseBasin.Site a=g.defense.basin.crew[i];
            for(int u=-16;u<=16;u+=32)
                check(!g.inWater(DefenseBasin.x(a.u+u,a.v),DefenseBasin.y(a.u+u,a.v)),"Both crew members stand on land");
        }
        for(DefenseBasin.Site a:g.defense.basin.lots)for(int i=0;i<32;i++){
            double rad=StrictMath.PI*i/16;
            check(!g.inWater(a.x+46*(float)StrictMath.cos(rad),a.y+46*(float)StrictMath.sin(rad)),"Plant footprints stay dry");
        }
    }
    private static void controls(){
        DefenseReplay s=new DefenseReplay(960,600,0);RiverDefense d=s.d;
        Game g=s.g,root=s.root;
        check(g.level()==DefenseBasin.get(0) && g.tug.berth==0 && g.tug.ability==BargeAbilities.FIRE && g.tutorial==null,
                "Powered fire barge in a standalone Calumet run");
        check(!Joystick.visible(g) && !OverviewMap.visible(g),"Defense owns both HELM and JET");
        geometry(g);
        for(int[] size:new int[][]{{960,600},{1320,600},{960,760}}){
            root.configureCanvas(size[0],size[1]);
            for(int k=BERTH;k<=LOT;k++)for(int i=0;i<sites(g,k).length;i++){
                float y=markerY(g,k,i);
                check(y-26>=64 && y+26<top(g),"Projected site stays clear of HUD");
                s.site(k,i);
                check(d.controls.kind==k && d.controls.site==i,"Projected site selects itself");
                float end=0;
                for(int a:d.controls.actions(d)){
                    Layout.Box b=d.controls.box(g,a);
                    check(b.x>end && b.x+b.w<=g.layout.width && b.y+b.h<=g.layout.height,"Actions fit without overlap");
                    end=b.x+b.w;
                }
                s.action(CLOSE);
            }
        }
        s.action(LAUNCH);check(!d.running,"Need a battery");
        s.site(BERTH,2);Layout.Box fire=d.controls.box(g,JET);
        float x=fire.centerX(),y=fire.centerY();
        root.pointerDown(3,x,y);root.pointerDown(4,x,y);root.pointerUp(4,x,y);root.pointerCancel(3);
        root.pointerDown(1,x,y);root.pointerMove(1,x-52,y);root.pointerUp(1,x,y);ReplayInput.finishMenu(root);
        check(d.gunCount()==0 && d.steel==8,"Cancelled, dragged and secondary pointers cannot buy");
        root.pointerDown(0,x,y);root.pointerUp(0,x,y);root.configureCanvas(1180,600);ReplayInput.finishMenu(root);
        check(d.gunCount()==0 && !d.controls.held(),"Resize cancels a pending purchase");
        s.action(JET);s.action(LAUNCH);check(!d.running && d.gunCount()==1,"Need a crew");
        s.order(CREW,1,ASSIGN);s.order(CREW,0,HIRE);
        check(d.crewCount()==1 && d.parts==2 && d.steel==4,"Unfunded hire is atomic");
        s.action(CLOSE);s.order(CREW,1,MOVE);s.site(CREW,0);
        check(d.docks[0].staffed && !d.docks[1].staffed && d.crewCount()==1,"Idle crew can change assignment");
        s.order(BERTH,2,RECALL);
        check(d.steel==8 && d.parts==2 && d.gunCount()==0 && g.cargo[2]==null,"Recall refunds the hull");
        s.order(LOT,0,MILL);
        check(d.plantCount()==0 && d.steel==8,"Cannot spend the last barge on a factory and get stuck");
        s.action(CLOSE);s.order(BERTH,2,MORTAR);s.action(LAUNCH);
        s.action(FIRE_ORDER);s.action(HORN);s.action(HORN);
        check(d.hold && d.horn==HORN_TICKS && d.cooldown==HORN_RELOAD,"Horn has a cooldown");
        root.step();s.action(GUIDE);
        int tick=g.ticks;root.advance(.2);
        check(d.controls.guide && g.ticks==tick,"Guide freezes the simulation");
        root.back();check(!d.controls.guide && g.mode==Game.PLAY,"Back dismisses the guide");
        s.action(PAUSE);root.advance(.2);check(g.ticks==tick && g.mode==Game.PAUSE,"Pause freezes the simulation");
        ReplayInput.tap(root,Layout.RESUME);root.step();
        check(g.ticks==tick+1 && d.hold,"Resume preserves orders");
        Body lead=d.ships[0].hull;
        for(int i=0;i<610;i++)root.step();
        check(d.stopped==0 && d.guns[2].flight==0 && d.horn==0,"Ceasefire is durable and the horn expires");
        RiverCamera c=g.layout.camera;
        ReplayInput.tap(root,c.screenX(lead.x,lead.y),c.screenY(lead.x,lead.y)-10*c.scale);
        check(d.priority==lead,"Focus targets the touched moving load");
        s.action(FIRE_ORDER);
        check(!d.hold && !d.recall(g,2),"Open fire, with no live refunds");
        root.background();check(g.mode==Game.PAUSE,"Background pauses the child");
        ReplayInput.tap(root,Layout.RESTART);
        check(g.defense!=d && g.defense.wave==0 && g.defense.crewCount()==0 && g.defense.gunCount()==0,"Restart is a fresh blockade");
        root.back();ReplayInput.tap(root,Layout.TITLE_SCREEN);
        check(root.activeGame()==root && root.mode==Game.TITLE && root.saveProgress().equals(s.save),"Exit preserves first play and career");
    }
    private static void liveClock(){
        Game a=new Game(),b=new Game();b.configureCanvas(1400,600);
        for(Game root:new Game[]{a,b}){
            Layout.Box button=root.controlBox(Layout.DEFENSE);
            root.pointerDown(0,button.centerX(),button.centerY());root.pointerUp(0,button.centerX(),button.centerY());
            for(int i=0;i<12;i++)root.advance(1.0/60);
            Game g=root.activeGame();RiverDefense d=g.defense;
            check(d!=null && g.mode==Game.PLAY,"Real host clock dispatches title action");
            d.assign(1,-1);d.deploy(g,2,JET);d.launch(g);
        }
        for(int i=0;i<180;i++)a.advance(1.0/30);
        for(int i=0;i<864;i++)b.advance(1.0/144);
        Game x=a.activeGame(),y=b.activeGame();
        check(x.ticks==y.ticks && x.defense.launched==2 && y.defense.launched==2,"30/144 Hz same launch schedule");
        for(int i=0;i<2;i++){
            Body u=x.defense.ships[i].hull,v=y.defense.ships[i].hull;
            check(u.x==v.x && u.y==v.y && u.angle==v.angle && u.heave==v.heave,"Launch geometry independent of canvas and refresh");
        }
    }
    private static void economy(){
        DefenseReplay s=new DefenseReplay(960,600,1);Game g=s.g;RiverDefense d=s.d;
        d.steel=d.parts=60;d.scrap=2;
        s.order(BERTH,5,JET);s.order(BERTH,5,REFIT);s.order(BERTH,5,REFIT_2);
        check(d.guns[5].level==MAX_LEVEL && !d.upgrade(5),"Only two refits");
        s.order(BERTH,5,RECALL);
        check(d.steel==60 && d.parts==60 && d.scrap==2,"All refits and scrap refunded exactly");
        s.plan();s.order(LOT,2,MILL);s.order(LOT,0,SHOP);s.order(LOT,1,MILL);
        check(d.controls.kind==LOT && d.plantCount()==2,"Only one of each factory");
        s.action(POWER);
        for(int i=0;i<440;i++)s.root.step();
        check(d.earnedSteel==0 && d.earnedParts==0,"No farming between waves");
        s.action(LAUNCH);
        for(int i=0;i<429;i++)s.root.step();
        check(d.earnedSteel==1 && d.earnedParts==1 && d.plantCount()==3,"Both production clocks run on active ticks");
        for(int i=0;i<260 && d.guns[2].flight==0;i++)s.root.step();
        check(d.guns[2].cooldown==30 && g.cargo[2].automaticAim,"Power shortens the jet reload by a quarter");
    }
    private static void runWaves(boolean develop,int map){
        DefenseReplay s=new DefenseReplay(develop && map==0?1320:960,600,1,map);
        Game g=s.g;RiverDefense d=s.d;
        boolean working=false,landed=false,released=false;
        for(int wave=0;wave<COUNT && g.mode==Game.PLAY;wave++){
            if(develop || wave==0)s.plan();
            s.action(LAUNCH);check(d.running && d.wave==wave,"Planned wave launched");
            int ticks=0;
            while(d.running && g.mode==Game.PLAY && ++ticks<3000){
                int captures=d.captured,recovered=d.salvage.recovered;
                if(develop)s.patrol();
                s.root.step();
                check(d.steel>=0 && d.parts>=0 && !g.cargoSunk && g.hull>0,"Resources and career failure flags valid");
                for(Shipment ship:d.ships)if(ship!=null && ship.hull.active){
                    Body b=ship.hull;
                    check(g.inWater(b.x,b.y) && !StageWater.towable(g,b) && !StageWater.requiredCargo(g,b),"Ordinary floating cargo without a tow objective");
                    if(b.deliveryRecorded)released|=!b.awaitingPickup && CargoArt.quantity(b)==0;
                }
                if(wave==0 && d.docks[1].load!=null){
                    Body b=d.docks[1].load;
                    check(b.awaitingPickup && CargoTransfer.load(g,1)==b,"Crane owns its stopped shipment");
                    if(!working){
                        check(!d.assign(0,1),"Working crew cannot move");
                        working=true;
                    }
                    if(b.unloadingTicks<CargoTransfer.LAND)check(captures==d.captured && recovered==d.salvage.recovered,"No resources credited in midair");
                    if(b.unloadingTicks==CargoTransfer.LAND){
                        check((b.sled==null?d.captured==captures+1:d.salvage.recovered==recovered+1) && CargoArt.quantity(b)==0,"Cargo credited once on landing");
                        landed=true;
                    }
                }
            }
            check(ticks<3000,"No convoy deadlock");
            if(!d.failed())check(d.cleared==wave+1 && d.stopped==WAVES[wave].length() && !d.running,"Wait for lifts, then pause for planning");
        }
        if(develop && d.cleanup()){
            check(!d.won() && g.mode==Game.PLAY,"Unclaimed wrecks keep the patrol open after the last ship");
            if(map==DefenseBasin.MILL){
                for(int i=0;i<5200 && d.cleanup();i++){s.patrol();s.root.step();}
                check(d.salvage.recovered+d.salvage.stolen==d.sunk,"Recovery can continue until the last wreck");
            }else{
                for(int i=0;i<600 && (d.lifting() || d.structures.busy());i++)s.root.step();
                if(d.cleanup()){s.action(FINISH);s.root.step();}
            }
        }
        check(working && landed && released,"Whole crane sequence completes");
        check(g.mode==Game.FINISH && g.goalFailed()!=g.goalComplete(),"One terminal outcome");
        if(develop){
            check(d.won() && d.gunCount()==GUNS && d.plantCount()==3 && d.crewCount()==3,"An affordable industrial strategy wins");
            check(d.pilot.hits>0 && d.salvage.recovered>0 && d.salvage.repelled>0,"Deck guns, recovery and interception all mattered");
            int total=0;for(String wave:WAVES)total+=wave.length();
            check(d.captured+d.sunk+d.escaped==total && d.captured>0 && d.sunk>0,"Every load resolves exactly once");
        }else check(d.failed() && d.escaped==LIMIT,"Unattended gun loses on the fifth escape");
        check(s.save.equals(s.root.saveProgress()),"No career reward or tutorial changes");
        if(develop){
            ReplayInput.tap(s.root,Layout.FINISH_CHALLENGES);
            check(s.root.activeGame()==s.root && s.root.mode==Game.TITLE,"Results return to the real title");
        }else{
            ReplayInput.tap(s.root,Layout.AGAIN);
            check(g.mode==Game.PLAY && g.defense!=null && g.defense.escaped==0 && g.score==0,"Replay starts an empty board");
        }
    }
    static void run(){
        controls();liveClock();economy();runWaves(true,0);runWaves(true,1);runWaves(false,0);
        System.out.println(checks+" Calumet River Defense placement, logistics, wave, input and career checks passed");
    }
    public static void main(String[] args){run();}
}
