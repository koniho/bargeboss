package com.bargeboss.game;
/** Position-triggered rescue call and all reply branches use the public dialogue controls. */
public final class MontroseCrewTest {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 static void answer(Game g,int n){for(int i=0;i<30;i++)g.step();Layout.Box b=g.dialogue.choiceBox(g,n);ReplayInput.tap(g,b.centerX(),b.centerY());for(int i=0;i<36;i++)g.step();}
 /** Explore phase: two wide crossings, each spanning shore to shore and counting wherever the tug crosses. */
 static void tourGates(){
  for(int k=0;k<MontroseRescue.TOUR_GATES.length;k++){
   float[] gate=MontroseRescue.TOUR_GATES[k];
   boolean near=!MontroseHarbor.contains(MontroseHarbor.mapX(gate[0]),MontroseHarbor.mapY(gate[1])),far=!MontroseHarbor.contains(MontroseHarbor.mapX(gate[2]),MontroseHarbor.mapY(gate[3]));
   check(near && (far || k==1),"Gate "+k+" starts ashore; the harbor exit closes bank to bank");
   float dx=gate[2]-gate[0],dy=gate[3]-gate[1],len=Physics.length(dx,dy),nx=dy/len,ny=-dx/len;int open=0,crossings=0;
   for(float f=.005f;f<.999f;f+=.005f){float px=gate[0]+dx*f,py=gate[1]+dy*f;
    if(!MontroseHarbor.contains(MontroseHarbor.mapX(px),MontroseHarbor.mapY(py)))continue;open++;
    check(!MontroseRescue.crossed(gate,px-nx*30,py-ny*30),"Gate "+k+" does not count from the near side");
    if(MontroseRescue.crossed(gate,px+nx*30,py+ny*30))crossings++;}
   check(open>=4 && crossings==open,"Gate "+k+" counts anywhere across its water ("+crossings+"/"+open+")");
  }
  Game g=ReplayInput.montroseJob(Challenges.RAFT_RESCUE);g.rescue.touring=true;g.dialogue.close(g);g.dialogue.clearQueue();
  float[] a=MontroseRescue.TOUR_GATES[0],b=MontroseRescue.TOUR_GATES[1];
  g.tug.x=MontroseHarbor.mapX(250);g.tug.y=MontroseHarbor.mapY(1040);g.rescue.step(g);check(g.rescue.tourLeg()==1,"Harbor exit counts near its west bank");
  g.tug.x=MontroseHarbor.mapX(1780);g.tug.y=MontroseHarbor.mapY(1600);g.rescue.step(g);check(g.rescue.tourLeg()==2,"Lake crossing counts far south of the old waypoint");
  float[] beach=g.rescue.tourTarget(g);check(Math.abs(MontroseHarbor.planX(beach[0])-2370)<1,"Final leg points at the beach");
 }
 public static void run(){
  tourGates();
  for(int choice=0;choice<2;choice++){
   Game g=ReplayInput.montroseJob(Challenges.RAFT_RESCUE);g.rescue.touring=true;
   g.tug.x=MontroseHaulout.X;g.tug.y=MontroseHaulout.APPROACH_Y;MontroseDockmaster.dispatch(g);
   check(g.dialogue.content().title.contains("KNOW THE AREA"),"Gavin offers beach exploration after haulout");answer(g,0);
   for(int i=0;i<120;i++)g.step();check(!g.dialogue.active && g.rescue.touring,"Idle at lift cannot trigger distress");
   g.tug.x=MontroseHarbor.mapX(2370);g.tug.y=MontroseHarbor.mapY(500);g.step();
   check(g.dialogue.crewConversation() && !g.rescue.touring,"Chas interrupts the trip outside the headland");
   check(g.dialogue.content().title.contains("THREE KIDS") && g.radio.transmitting(g,g.cargo[1]),"Children aboard and source boat radio animation");
   check(SpeakerPortrait.atlas(g,g.dialogue.content().header)==SpriteAtlas.CHAS_PORTRAIT,"Chas uses his own portrait");
   answer(g,choice);check(g.dialogue.content().title.contains("BATTERIES") && g.dialogue.content().first.contains("MUSIC"),"Both batteries drained by music");
   answer(g,choice);check(g.dialogue.content().first.contains("HORN"),"Crew gives lighthouse location");answer(g,0);
   check(!g.dialogue.active && g.rescue.rafted && g.delivered==0,"Replies leave rescue playable without granting completion");
   for(int i=0;i<2;i++){Body boat=g.cargo[i];for(int disc=0;disc<3;disc++)check(MontroseHarbor.contains(boat.discX(disc),boat.discY(disc)),"Rafted hull clear of lighthouse shore");}
  }
  System.out.println("Beach cruise trigger, Chas portrait, crew radio and both dialogue branches passed");
 }
 public static void main(String[] args){run();}
}
