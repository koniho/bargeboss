package com.bargeboss.game;

/** Study cameras remain reproducible and the Calumet fixture exercises a complete working crane cycle. */
public final class SceneryProfileTest {
 public static void main(String[] args){
  for(String scene:new String[]{"montrose-powerup-review","montrose-pavilion-study","montrose-concession-study","islands-cottage-study","islands-channel-study","islands-lift-study","montrose-markers-review","montrose-boost-review","damage-sink-review","damage-impact-review"}){
   Game a=new Game(),b=new Game();ProfileScenario.prepare(a,scene,1320,600);ProfileScenario.prepare(b,scene,1320,600);
   if(a.tug.x!=b.tug.x || a.tug.y!=b.tug.y || a.layout.camera.scale!=b.layout.camera.scale)throw new AssertionError("Non-repeatable study: "+scene);
   int tick=a.visualTicks;ProfileScenario.replayTick(a);if(a.visualTicks!=tick+1)throw new AssertionError("Study replay skips shared ticks");
   if(scene.equals("montrose-powerup-review") && (a.transit.spent[3]!=0 || a.transit.boostTicks!=0))throw new AssertionError("Ready powerup fixture starts uncollected");
   if(scene.equals("montrose-boost-review")){for(int k=0;k<35;k++)ProfileScenario.replayTick(a);if(a.developerPanel.open || a.transit.boostTicks<=0)throw new AssertionError("Boost replay must remain in gameplay");}
  }
  defense();
  System.out.println("Ten scenery/effects replays and a full Calumet crane cycle passed");
 }
 static void defense(){
  // The island course no longer has lift gates. Exercise moving machinery on
  // the live Calumet scene, tracking one real load for every lift/return tick.
  Game root=new Game();ProfileScenario.prepare(root,"calumet-defense",1320,600);
  Game g=root.activeGame();int index=-1;Body load=null;
  for(int tick=0;tick<900 && load==null;tick++){
   ProfileScenario.replayTick(root);
   for(int i=0;i<g.dockCranes.length;i++){
    Body b=g.defense.docks[i].load;
    if(b!=null && b.unloadingTicks==1){index=i;load=b;break;}
   }
  }
  if(load==null)throw new AssertionError("Defense fixture never started a lift");
  float old=0;
  for(int tick=1;tick<Game.UNLOAD_TICKS;tick++){
   CargoTransfer.Pose pose=new CargoTransfer.Pose(g,g.dockCranes[index],index);
   if(pose.load!=load || pose.tick!=tick || tick>CargoTransfer.LIFT && tick<=CargoTransfer.SWING && pose.phase<=old
       || tick>CargoTransfer.CLEAR && pose.phase>=old)throw new AssertionError("Discontinuous crane travel at "+tick);
   old=pose.phase;ProfileScenario.replayTick(root);
  }
  if(!load.deliveryRecorded || load.awaitingPickup || g.defense.docks[index].load==load)throw new AssertionError("Crane did not release the empty hull");
 }
}
