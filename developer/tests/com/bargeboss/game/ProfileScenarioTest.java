package com.bargeboss.game;

/** Independent debug-tool checks; not shipped by the normal build. */
public final class ProfileScenarioTest {
    public static void main(String[] args) {
        int checks=0;
        for(String scene:args.length==0?ProfileScenario.NAMES:args){
            Game a=new Game(),b=new Game();
            ProfileScenario.prepare(a,scene,1320,600);ProfileScenario.prepare(b,scene,1320,600);
            Game x=a.activeGame(),y=b.activeGame();
            if((x.tutorial==null)!=(y.tutorial==null) || (x.tutorial!=null && x.tutorial.lesson!=y.tutorial.lesson) || x.visualTicks!=y.visualTicks
                    || x.tug.x!=y.tug.x || x.tug.y!=y.tug.y)throw new AssertionError("Non-repeatable fixture "+scene);
            if(scene.equals("calumet-bend-salvage") || scene.equals("calumet-cut-salvage")){
                RiverDefense d=x.defense;
                if(d==null || !d.running || d.salvage.player==null || !d.pilot.firing() || d.pilot.home!=0
                        || !x.tow.connected(d.salvage.player.tray,x.tug) || !d.salvage.player.tray.floatingInitialized
                        || !(d.basin.key()+"-salvage").equals(scene))throw new AssertionError("Expected live salvage "+scene);
                checks++;
            }
            if(scene.equals("calumet-defense")){
                RiverDefense d=x.defense;
                if(d==null || !d.running || d.launched<4 || d.crewCount()!=3 || d.plantCount()!=3 || d.gunCount()!=6)
                    throw new AssertionError("Expected a live, fully developed blockade");
                SceneryProfileTest.defense();checks++;
            }
            checks++;
            int tick=x.visualTicks;ProfileScenario.replayTick(a);
            if(x.visualTicks!=tick+1)throw new AssertionError("Replay step must be one shared tick");checks++;
            System.out.println(scene+" lesson="+(y.tutorial==null?-1:y.tutorial.lesson)+" tick="+y.visualTicks);
        }
        if(args.length>0){System.out.println(checks+" focused developer fixture checks passed");return;}
        Game cameraGame=new Game();ProfileScenario.prepare(cameraGame,"barge-push",1320,600);
        Game active=cameraGame.activeGame();RiverCamera old=active.layout.camera;
        float cx=660,cy=312,wx=old.worldX(cx,cy),wy=old.worldY(cx,cy);int tick=active.visualTicks;
        Layout expectedLayout=TrainingScenery.constrain(Layout.focused(1320,600,wx,wy,.65f,cx,cy),active.tug.x,active.tug.y);
        ProfileScenario.cameraZoom(cameraGame,1320,600,.65f);
        if(Math.abs(active.layout.camera.worldX(cx,cy)-expectedLayout.camera.worldX(cx,cy))>.001f || Math.abs(active.layout.camera.worldY(cx,cy)-expectedLayout.camera.worldY(cx,cy))>.001f || active.visualTicks!=tick)
            throw new AssertionError("Profile zoom disagrees with finite-stage camera bounds or advanced gameplay");
        try{ProfileScenario.cameraZoom(cameraGame,1320,600,Float.NaN);throw new AssertionError("Invalid zoom accepted");}catch(IllegalArgumentException expected){}
        offload();
        circle();
        try{ProfileScenario.prepare(new Game(),"invalid",960,600);throw new AssertionError("Unknown fixture accepted");}
        catch(IllegalArgumentException expected){checks++;}
        System.out.println(checks+" developer fixture checks passed");
    }
    private static void offload(){
        Game g=new Game();ProfileScenario.prepare(g,"calumet-offload",1320,600);Body b=g.cargo[0];
        for(int tick=0;tick<300;tick++)ProfileScenario.replayTick(g);
        if(!b.deliveryRecorded || !b.active || b.unloadingTicks!=Game.UNLOAD_TICKS || CargoArt.quantity(b)!=0)
            throw new AssertionError("Offload fixture must complete real unloading and retain empty hull");
        CargoTransfer.Pose pose=new CargoTransfer.Pose(g,g.dockCranes[b.destination],b.destination);
        if(pose.phase!=0 || !pose.cargo())throw new AssertionError("Offload fixture did not return idle with shore cargo");
        System.out.println("Offload fixture completes mooring, unloading and return in 300 replay ticks");
    }
    private static void circle(){
        Game a=new Game(),b=new Game();
        ProfileScenario.prepare(a,"tow-tight-circle",1320,600);
        ProfileScenario.prepare(b,"tow-tight-circle",1320,600);
        double sweep=0,previous=StrictMath.atan2(a.tug.y-ProfileScenario.circleY(),a.tug.x-ProfileScenario.circleX());
        for(int i=0;i<6000;i++){
            ProfileScenario.replayTick(a);ProfileScenario.replayTick(b);
            if(a.tug.x!=b.tug.x || a.tug.y!=b.tug.y || a.cargo[0].angle!=b.cargo[0].angle)throw new AssertionError("Circle replay diverged");
            if(a.tow.count()!=1 || !a.tow.connected(a.cargo[0],a.tug))throw new AssertionError("Circle tow detached at "+i);
            if(!a.inWater(a.tug.x,a.tug.y) || !a.inWater(a.cargo[0].x,a.cargo[0].y))throw new AssertionError("Circle left water");
            double angle=StrictMath.atan2(a.tug.y-ProfileScenario.circleY(),a.tug.x-ProfileScenario.circleX()),delta=angle-previous;
            while(delta>Math.PI)delta-=2*Math.PI;while(delta< -Math.PI)delta+=2*Math.PI;
            sweep+=delta;previous=angle;
        }
        if(sweep<4*Math.PI)throw new AssertionError("Circle did not complete two laps: "+sweep);
        System.out.println("Single-barge circle: "+(sweep/(2*Math.PI))+" laps over 6000 deterministic physical ticks");
    }
}
