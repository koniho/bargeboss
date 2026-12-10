package com.bargeboss.game;
public final class RescueBargeTest {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 static Game scene(){
  Game g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);MontroseRescue r=g.rescue;Body b=r.barge.boat;
  b.x=MontroseHarbor.mapX(1300);b.y=MontroseHarbor.mapY(-1600);b.angle=0;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;b.awaitingPickup=false;
  g.tug.vx=g.tug.vy=0;g.tug.x=b.x+100;g.tug.y=b.y+120;g.configureCanvas(1333,750);g.layout=Layout.focused(1333,750,b.x,b.y-30,2.8f,600,440);
  for(int i=0;i<MontroseRescue.PEOPLE;i++){r.x[i]=b.x+2000+i*60;r.y[i]=b.y-500;}
  r.x[0]=b.x;r.y[0]=b.y-100;r.found[0]=true;
  return g;
 }
 static void fling(Game g,float x,float y){
  Body b=g.rescue.barge.boat;g.abilities.reveal(g,b);if(g.abilities.selected!=b)g.abilities.reveal(g,b);
  float cx=g.abilities.buttonX(g,0),cy=g.abilities.buttonY(g),dx=x-b.x,dy=y-b.y;
  RiverCamera c=g.layout.camera;float sx=c.screenX(dx,dy)-c.screenX(0,0),sy=c.screenY(dx,dy)-c.screenY(0,0),len=Physics.length(sx,sy),drag=(float)StrictMath.sqrt(Math.max(0,(Physics.length(dx,dy)-18)/192))*60;
  g.pointerDown(8,cx,cy);g.pointerMove(8,cx+sx/len*drag,cy+sy/len*drag);g.pointerUp(8,cx+sx/len*drag,cy+sy/len*drag);
 }
 static void ticks(Game g,int count){for(int i=0;i<count;i++){g.visualTicks++;g.rescue.step(g);}}
 static void dock(Game g){
  Body b=g.rescue.barge.boat;g.dialogue.close(g);g.dialogue.clearQueue();g.cancel();g.tow.detachBody(g,b);
  // Left as a player would: off the alongside pose sideways, along the slip and turned; the winch draws it in.
  float c=(float)StrictMath.cos(RescueBarge.DOCK_ANGLE),sn=(float)StrictMath.sin(RescueBarge.DOCK_ANGLE);
  b.x=RescueBarge.DOCK_X-sn*24-c*30;b.y=RescueBarge.DOCK_Y+c*24-sn*30;b.angle=RescueBarge.DOCK_ANGLE+.2f;b.vx=b.vy=b.spin=0;b.awaitingPickup=false;g.rescue.barge.towed=true;
  check(!g.rescue.barge.fits() && g.rescue.barge.near(),"Offset return lies outside the alongside box but inside the tie window");
  g.tug.x=b.x;g.tug.y=b.y+110;g.tug.vx=g.tug.vy=0;
  g.configureCanvas(1333,750);g.layout=Layout.focused(1333,750,b.x,b.y,2.8f,600,400);
  check(g.canTie(b),"Loaded barge can tie alongside Dock N");ReplayInput.lasso(g,b);
  check(g.ropePhase==1,"Public gesture throws a line to the loading-area bollard");
  boolean attached=false;for(int i=0;i<240 && g.challengeId==Challenges.SWIMMER_RESCUE;i++){g.step();attached|=b.lineAttached;}
  check(attached && g.rescue.barge.returned && g.rescue.barge.fits(),"Actual lasso catches, winches alongside and secures the barge");
 }
 static void loadingBay(){
  Game g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);
  Body yacht=new Body(999,2,MontroseHarbor.SLIP_X,MontroseHarbor.SLIP_Y,MontroseHarbor.SLIP_ANGLE,true);yacht.deliveryRecorded=true;g.cargo[6]=yacht;
  g.rescue.barge.setup(g);Body b=g.rescue.barge.boat;
  check(yacht.active && yacht.awaitingPickup && yacht.deliveryRecorded,"Completed yacht is retained and secured inside the loading bay");
  float yachtX=yacht.x,yachtY=yacht.y;MontroseHarbor.collide(g,yacht,null);check(Physics.length(yacht.x-yachtX,yacht.y-yachtY)<.01f,"Stowed yacht clears the loading-bay quay and other marina boats");
  for(int step=0;step<=110;step++){
   b.x=RescueBarge.DOCK_X-step*(float)StrictMath.cos(RescueBarge.DOCK_ANGLE);b.y=RescueBarge.DOCK_Y-step*(float)StrictMath.sin(RescueBarge.DOCK_ANGLE);
   float x=b.x,y=b.y;MontroseHarbor.collide(g,b,null);
   check(Physics.length(b.x-x,b.y-y)<.01f && g.rescue.barge.blocker(g)==null,"Loading-bay pickup/return corridor clears docks, marina boats and retained yacht");
  }
 }
 static void rescueRules(){
  Game g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);MontroseRescue r=g.rescue;
  check(r.x.length==6 && g.quota()==6,"Six swimmer quota and population agree");
  check(g.weather.night()==1 && g.weather.rain(g)>=3 && g.weather.waves(g)==6,"Rescue starts fully rainy and night, not an evening ramp");
  check(r.barge.boat.x==RescueBarge.DOCK_X && r.barge.boat.y==RescueBarge.DOCK_Y && r.barge.fits(),"Rescue barge starts in the large loading area with full water clearance");
  check(!g.canTie(r.barge.boat),"Cannot finish or tie off before rescue");
  g.weather.reset();check(g.weather.waves(g)==g.settings.waveIntensity(),"Mission wave floor does not leak into other jobs");
  for(int i=0;i<r.x.length;i++){
   check(MontroseHarbor.planX(r.x[i])>1750 && MontroseHarbor.planY(r.y[i])>800,"Rescue group is outside southeast seawall");
   for(int n=0;n<12;n++){double a=n*Math.PI/6;check(MontroseHarbor.contains(r.x[i]+35*(float)StrictMath.cos(a),r.y[i]+35*(float)StrictMath.sin(a)),"Swimmers have open water clearance");}
  }
  g=scene();r=g.rescue;g.tug.x=r.x[0];g.tug.y=r.y[0];ticks(g,1);
  check(r.state[0]==0 && g.lost==0 && r.barge.swimming[0],"Touching a stationary tug is safe and swimmer escapes");
  g.tug.vx=4;ticks(g,1);check(g.lost==0,"Gentle nudges are safe");
  Body b=g.tug;b.vx=25;b.vy=0;
  check(RescueBarge.runOver(b,b.x,b.y),"A moving hull running over a swimmer is harmful");
  check(!RescueBarge.runOver(b,b.x-b.half,b.y),"A hull moving away does not kill by trailing touch");
  g=scene();r=g.rescue;r.barge.towed=true;b=r.barge.boat;
  fling(g,b.x,b.y+24);check(r.barge.throwsMade==1 && Math.abs(r.barge.ty[0]-b.y-24)<.1f,"Public short toss lands beside the hull rather than minimum 40 units away");
  ticks(g,RescueBarge.FLIGHT+RescueBarge.RING_LIFE-RescueBarge.RING_FADE/2);
  check(r.barge.phase[0]==2 && Math.abs(r.barge.ringAlpha(r,0)-.5f)<.03f,"Unreached ring fades during its final second");
  ticks(g,RescueBarge.RING_FADE/2);check(r.barge.phase[0]==0,"Unreached ring disappears five seconds after splashdown");
  g=scene();r=g.rescue;r.state[0]=1;r.barge.ring[0]=0;r.barge.person[0]=0;r.barge.phase[0]=2;r.barge.age[0]=RescueBarge.RING_LIFE-1;
  ticks(g,1);check(r.state[0]==0 && r.barge.ring[0]==-1 && r.barge.phase[0]==0,"Expired ring releases a swimmer who has not reached it");
  g=scene();r=g.rescue;b=r.barge.boat;r.state[0]=2;r.barge.ring[0]=0;r.barge.person[0]=0;r.barge.phase[0]=2;r.barge.age[0]=RescueBarge.RING_LIFE+10;
  g.tug.x=b.x;g.tug.y=b.y-50;g.tug.angle=0;
  boolean skirted=false;for(int tick=0;tick<1100 && r.state[0]!=4;tick++){ticks(g,1);skirted|=Math.abs(r.x[0]-g.tug.x)>g.tug.half+g.tug.radius;check(r.state[0]<5,"Swimmer survives routing around stationary tug");}
  check(skirted && r.state[0]==4,"Swimmer routes around the tug and reaches the boarding ladder");
  check(g.lost==0 && g.delivered==1,"Occupied ring remains available through the return and boarding");
 }
 public static void run(){
  loadingBay();rescueRules();
  Game g=scene();MontroseRescue r=g.rescue;Body b=r.barge.boat;
  check(b.ability==BargeAbilities.RESCUE && g.weather.rain(g)>=3 && g.weather.fog(g)>=2,"Storm mission supplies a rescue barge");
  fling(g,r.x[0]+15,r.y[0]);check(r.barge.throwsMade==0,"Player must tow barge before operating rescue");
  check(g.tow.attach(g,b,g.tug),"Rescue barge supports normal tow graph");r.barge.step(g);g.tow.detach(g,b);
  fling(g,r.x[0]+15,r.y[0]);check(r.barge.throwsMade==1 && r.barge.phase[0]==1,"Public equipment fling launches free-aim ring");
  ticks(g,RescueBarge.FLIGHT+1);check(r.state[0]==1 && g.delivered==0,"Nearby swimmer swims to landed ring; throw earns no rescue");
  float before=r.x[0];ticks(g,30);check(r.x[0]>before,"Swimmer approaches off-center ring");
  boolean floating=false,climbing=false;for(int i=0;i<1600 && r.state[0]!=4;i++){ticks(g,1);floating|=r.state[0]==2;climbing|=r.state[0]==3;}
  check(floating && climbing && r.state[0]==4 && g.delivered==1,"Ring flotation, return, ladder climb and aboard credit occur in sequence");
  check(r.barge.celebrating(r) && r.barge.cheer(r,0)==0,"Boarding starts a visual cheer");
  ticks(g,150);check(!r.barge.celebrating(r),"Cheer ends after its bounded lifetime");check(g.delivered==1 && g.score==100,"Aboard reward happens once");
  for(int i=1;i<MontroseRescue.PEOPLE;i++){r.x[i]=b.x;r.y[i]=b.y-100;r.found[i]=true;fling(g,r.x[i]+12,r.y[i]);for(int t=0;t<1600 && r.state[i]!=4;t++)ticks(g,1);check(r.state[i]==4,"Every survivor can board");}
  check(g.delivered==MontroseRescue.PEOPLE,"all six aboard");g.step();check(g.challengeId==Challenges.SWIMMER_RESCUE,"Final survivor has time to cheer before job transition");for(int i=0;i<RescueBarge.CHEER;i++)g.step();check(g.challengeId==Challenges.SWIMMER_RESCUE && !g.canTie(b),"All aboard offshore does not complete rescue or permit tying off");dock(g);check(g.challengeId==Challenges.MONTROSE && g.career.bestStars(Challenges.SWIMMER_RESCUE)>0,"Only return and dock tie-off completes rescue");
  g=scene();r=g.rescue;r.barge.towed=true;fling(g,b.x+190,b.y+40);ticks(g,RescueBarge.FLIGHT+10);check(r.state[0]==0,"Miss does not home in or rescue distant swimmer");
  g=scene();r=g.rescue;g.tug.x=r.x[0];g.tug.y=r.y[0];g.tug.vx=25;g.tug.vy=0;g.rescue.step(g);
  check(r.state[0]==5 && !g.goalFailed() && g.lost==1,"Impact starts visible injury instead of instant failure");
  ticks(g,RescueBarge.HURT-1);check(r.state[0]==5,"Hurt swimmer remains during flailing interval");ticks(g,1);
  check(r.state[0]==6 && !r.failed && !g.goalFailed(),"Hurt swimmer vanishes and the rescue carries on");
  check(g.quota()==MontroseRescue.PEOPLE-1,"a lost swimmer leaves the quota");
  ticks(g,RescueBarge.VANISH+5);check(r.barge.timer[0]==RescueBarge.HURT+RescueBarge.VANISH,"vanish effect clock stops");
  g=scene();r=g.rescue;g.tug.x=r.x[0];g.tug.y=r.y[0];g.tug.vx=25;g.tug.vy=0;g.rescue.step(g);check(SoundEffects.cue(g)==SoundEffects.SWIMMER_YELL,"a struck swimmer yells");
  System.out.println("Rescue barge tow gate, public free fling, misses, swim/ring/return/climb,6 aboard and delayed casualty passed");
 }
 public static void main(String[] args){run();}
}
