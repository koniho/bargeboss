package com.bargeboss.game;
public final class StageWeatherTest {
 static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
 public static void run(){
  Game g=new Game();g.selectChallenge(Challenges.MONTROSE);g.selectLighting(1);g.reset();
  check(g.timeOfDay()==LightingProfile.DUSK && g.lutActive(),"Every Montrose arrival begins at dusk through the LUT");
  g.montroseArrival.clear();g.dialogue.close(g);g.weather.evening=true;
  LightingProfile stable=g.lighting();float before=0;
  for(int i=0;i<1800;i++){g.weather.step(g);float now=g.weather.night();check(now>=before && now-before<.001f,"Continuous bounded evening ramp");check(g.lighting()==stable,"No lighting snapshot/cache churn");before=now;}
  check(before==1,"Nightfall reaches its endpoint");
  g=ReplayInput.montroseJob(Challenges.RAFT_RESCUE);g.rescue.distress(g);g.dialogue.close(g);g.rescue.rafted=false;
  for(int i=0;i<600;i++)g.weather.step(g);
  check(g.weather.fog(g)==1 && g.weather.waves(g)==1 && g.weather.rain(g)==.35f,"Initial storm haze and light rain before tow");
  check(g.tow.attach(g,g.cargo[0],g.tug),"Fixture starts real tow");g.tug.vy=-12;
  before=0;for(int i=0;i<3600;i++){g.weather.step(g);float now=g.weather.returnStorm();check(now>=before && now-before<.001f,"No return-storm jump");before=now;}
  check(g.weather.fog(g)==2 && g.weather.waves(g)==2 && g.weather.rain(g)==3,"Return tow reaches double waves/fog and heavy rain");
  int phase=g.weather.towTicks;g.mode=Game.PAUSE;for(int i=0;i<60;i++)g.advance(1f/60);check(g.weather.towTicks==phase,"Pause freezes weather progression");
  WaveControls.adjust(g,5);check(g.weather.fog(g)==0 && g.weather.waves(g)==1 && g.weather.night()==0,"Developer reset overrides scripted weather");
  // A standard blizzard's gusts shove the tug and loose hulls on any stage, downwind.
  Game calm=new Game();calm.challengeId=Challenges.INDIANA;calm.reset();Game wind=new Game();wind.challengeId=Challenges.INDIANA;wind.reset();
  wind.settings.adjustBlizzard(3);
  for(int i=0;i<240;i++){calm.visualTicks=wind.visualTicks=i;calm.weather.wind(calm);wind.weather.wind(wind);}
  float a=wind.weather.windAngle(239),dx=wind.tug.vx-calm.tug.vx,dy=wind.tug.vy-calm.tug.vy;
  check(dx*(float)StrictMath.cos(a)+dy*(float)StrictMath.sin(a)>5,"whiteout gusts push the tug downwind");
  Game deep=new Game();deep.challengeId=Challenges.INDIANA;deep.reset();deep.settings.adjustBlizzard(3);deep.weather.blizzard=.5f;float vx=deep.tug.vx;deep.weather.wind(deep);
  check(deep.tug.vx==vx,"a mission blizzard owns its own wind, never doubled");
  // Mission time changes ease the LUT forward over 15 s of simulation, never jumping, and pause freezes them.
  g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);g.dialogue.close(g);g.mode=Game.PLAY;
  check(g.timeOfDay()==LightingProfile.NIGHT && !g.easingTime() && g.gradeTime()==3,"a direct mission start sits at its time immediately");
  g.ticks=600;g.easeLighting(LightingProfile.DAWN.id);
  check(g.easingTime() && g.gradeTime()==3,"easing starts from the current time");
  float last=3,unwrapped=3;
  for(int i=0;i<Game.TIME_EASE;i++){
   if(i==300){g.mode=Game.PAUSE;float held=g.gradeTime();for(int k=0;k<120;k++)g.step();check(g.gradeTime()==held,"pause freezes the time ease");g.mode=Game.PLAY;}
   g.step();float now=g.gradeTime(),delta=now-last;if(delta<-2)delta+=4;
   check(delta>=0 && delta<.004f,"night eases forward into dawn in small steps");unwrapped+=delta;last=now;
  }
  check(!g.easingTime() && g.gradeTime()==0 && Math.abs(unwrapped-4)<.01f,"dawn arrives after exactly 15 s, the short way round");
  g.easeLighting(LightingProfile.DAYLIGHT.id);g.changeLighting(LightingProfile.NIGHT.id);
  check(!g.easingTime() && g.gradeTime()==3,"manual time controls stay immediate");
  System.out.println("Dusk entry, continuous evening and tow-driven double waves/fog, bounded rain and pause, blizzard wind tests passed");
 }
 public static void main(String[] args){run();}
}
