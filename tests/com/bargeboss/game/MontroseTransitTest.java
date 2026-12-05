package com.bargeboss.game;
/** Open-water speed, boost markers and the travel radio between the marina and the beach. */
public final class MontroseTransitTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Game towScene(int loads,boolean yacht){
        Game g=ReplayInput.montroseJob(Challenges.MONTROSE);g.dialogue.close(g);g.dialogue.clearQueue();g.harborTraffic.craft=new HarborTraffic.Craft[0];g.settings.adjustWaves(-12);g.weather.reset();
        java.util.Arrays.fill(g.cargo,null);int marker=10;float dx=MontroseTransit.axisX(marker),dy=MontroseTransit.axisY(marker);
        g.tug.x=MontroseTransit.BUOYS[marker*2]-dx*300;g.tug.y=MontroseTransit.BUOYS[marker*2+1]-dy*300;g.tug.angle=(float)StrictMath.atan2(dy,dx);g.tug.vx=g.tug.vy=0;
        for(int i=0;i<loads;i++){Body b=new Body(g.nextId++,2,g.tug.x-dx*110*(i+1),g.tug.y-dy*110*(i+1),g.tug.angle,yacht);g.cargo[i]=b;check(g.tow.attach(g,b,i==0?g.tug:g.cargo[i-1]),"connect boost test train");}
        return g;
    }
    private static float loadedSpeed(int loads,boolean yacht,boolean boosted){
        Game g=towScene(loads,yacht);java.util.Arrays.fill(g.transit.spent,5000);
        ReplayInput.throttle(g,MontroseTransit.axisX(10)*90,MontroseTransit.axisY(10)*90);
        for(int i=0;i<360;i++)g.step();g.transit.boostTicks=boosted?MontroseTransit.BOOST_TICKS:0;
        float speed=0;for(int i=0;i<90;i++){g.step();if(i>=30)speed+=g.cargo[loads-1].speed();}
        check(g.tow.loadCount(g.tug)==loads,"boost preserves every towline");return speed/60;
    }
    private static void loadedBoosts(){
        for(int loads:new int[]{1,3})for(boolean yacht:new boolean[]{false,true}){
            Game g=towScene(loads,yacht);int marker=10;float normal=loadedSpeed(loads,yacht,false),boost=loadedSpeed(loads,yacht,true);
            g.tug.x=MontroseTransit.BUOYS[marker*2];g.tug.y=MontroseTransit.BUOYS[marker*2+1];
            for(int sign:new int[]{-1,1}){g.transit.reset();g.tug.vx=MontroseTransit.axisX(marker)*normal*sign;g.tug.vy=MontroseTransit.axisY(marker)*normal*sign;g.transit.step(g);
                check(g.transit.boostTicks>0 && g.transit.speedFactor(g)==MontroseTransit.TOW_BOOST,"heavy tow can activate and receive either-direction boost");}
            g.transit.boostTicks=0;check(g.transit.speedFactor(g)==1,"normal loaded speed returns after boost");
            check(boost>normal*1.2f,"boost materially accelerates the last loaded hull: "+normal+" -> "+boost);
            System.out.println("Loaded boost "+loads+(yacht?" yachts":" barges")+": "+normal+" -> "+boost);
        }
    }
    public static void run(){
        check(BoostPickupArt.idleOffset(0)==0 && BoostPickupArt.idleOffset(60)==3.5f && BoostPickupArt.idleOffset(120)==0,"idle chevrons breathe outward in a bounded cycle");
        loadedBoosts();
        for(int i=0;i<MontroseTransit.count();i++){float x=MontroseTransit.BUOYS[i*2],y=MontroseTransit.BUOYS[i*2+1];
            check(MontroseHarbor.contains(x,y) && !HarborTraffic.noWake(x,y),"marker "+i+" sits on open water outside the no-wake zone");}
        // Every bend and endpoint accepts either travel direction, with a 35-degree cone.
        for(int i=0;i<MontroseTransit.count();i++)for(int sign:new int[]{-1,1})for(int degrees:new int[]{-90,-36,-34,0,34,36,90}){
            double angle=degrees*StrictMath.PI/180;float x=MontroseTransit.axisX(i),y=MontroseTransit.axisY(i);
            float vx=sign*80*(float)(x*StrictMath.cos(angle)-y*StrictMath.sin(angle));
            float vy=sign*80*(float)(y*StrictMath.cos(angle)+x*StrictMath.sin(angle));
            check(MontroseTransit.aligned(i,vx,vy)==(Math.abs(degrees)<=34),"bidirectional angular tolerance at marker "+i);
        }
        Game crossing=ReplayInput.montroseJob(Challenges.WATER_TAXI);crossing.mode=Game.PLAY;
        int marker=10;float dx=MontroseTransit.axisX(marker),dy=MontroseTransit.axisY(marker);
        crossing.tug.x=MontroseTransit.BUOYS[marker*2];crossing.tug.y=MontroseTransit.BUOYS[marker*2+1];
        crossing.tug.vx=-dy*80;crossing.tug.vy=dx*80;int initialScore=crossing.score;
        crossing.transit.step(crossing);
        check(crossing.transit.spent[marker]==0 && crossing.transit.boostTicks==0 && crossing.score==initialScore && crossing.transit.flash==0,"sideways crossing awards nothing and leaves marker ready");
        for(int sign:new int[]{-1,1}){
            crossing.transit.reset();crossing.tug.vx=dx*20*sign;crossing.tug.vy=dy*20*sign;crossing.transit.step(crossing);
            check(crossing.transit.spent[marker]==0,"alignment alone is not enough below minimum speed");
            for(int tick=0;tick<54;tick++)crossing.sounds.step();
            int soundBefore=SoundEffects.sequence(crossing);
            crossing.tug.vx=dx*80*sign;crossing.tug.vy=dy*80*sign;crossing.transit.step(crossing);
            check(SoundEffects.sequence(crossing)==soundBefore+1 && SoundEffects.cue(crossing)==SoundEffects.BOOST_REV,"aligned crossing emits one engine rev");
            crossing.transit.step(crossing);
            check(SoundEffects.sequence(crossing)==soundBefore+1,"spent marker cannot retrigger engine rev");
            check(crossing.transit.flashDirection==sign,"activation animation captures actual travel direction");
            check(crossing.transit.spent[marker]>0 && crossing.transit.boostTicks>0 && crossing.transit.flashBuoy==marker,"either aligned direction awards the boost");
        }
        Game g=ReplayInput.montroseJob(Challenges.WATER_TAXI);g.mode=Game.PLAY;g.dialogue.close(g);g.dialogue.clearQueue();
        g.tug.x=-60;g.tug.y=-100;g.tug.vx=g.tug.vy=0;g.step();
        check(!g.transit.open && g.transit.speedFactor(g)==1,"the marina keeps its normal throttle");
        // Out past the harbor mouth, between markers.
        g.tug.x=1300;g.tug.y=1000;g.tug.vx=60;g.tug.vy=0;g.step();
        check(g.transit.open && Math.abs(g.transit.speedFactor(g)-MontroseTransit.OPEN_WATER)<1e-4f,"open water runs faster");
        // Run three markers in a row.
        int score=g.score;
        for(int k=2;k<5;k++){g.tug.x=MontroseTransit.BUOYS[k*2];g.tug.y=MontroseTransit.BUOYS[k*2+1];g.tug.vx=80;g.tug.vy=0;g.step();}
        check(g.transit.combo==3 && g.transit.boostTicks>0 && g.score>score,"back-to-back markers boost and build a combo");
        check(g.transit.speedFactor(g)>MontroseTransit.OPEN_WATER,"a boost stacks on the open-water speed");
        g.tug.x=MontroseTransit.BUOYS[4*2];g.tug.y=MontroseTransit.BUOYS[4*2+1];g.step();check(g.transit.combo==3,"a spent marker can't be farmed");
        for(int t=0;t<MontroseTransit.REARM_TICKS+5;t++){g.tug.x=2000;g.tug.y=1100;g.tug.vx=g.tug.vy=0;g.step();}
        check(g.transit.combo==0 && g.transit.spent[4]==0,"the combo lapses and markers re-arm");
        for(int t=0;t<200;t++)g.step();
        check(g.transit.speedFactor(g)>=1,"no slowdown");
        // Long missions and repeated harbor crossings must not generate idle chatter.
        Game quiet=ReplayInput.montroseJob(Challenges.WATER_TAXI);
        quiet.mode=Game.PLAY;quiet.dialogue.close(quiet);quiet.dialogue.clearQueue();quiet.transit.reset();
        quiet.tug.x=1300;quiet.tug.y=1000;quiet.tug.vx=60;quiet.tug.vy=0;
        for(int t=0;t<600;t++){quiet.radio.step();quiet.transit.step(quiet);}
        int heard=quiet.radio.transmission();
        for(int t=0;t<7200;t++){quiet.radio.step();quiet.transit.step(quiet);}
        check(quiet.radio.transmission()==heard,"two minutes in open water never triggers idle banter");
        quiet.tug.x=-60;quiet.tug.y=-100;
        for(int t=0;t<600;t++){quiet.radio.step();quiet.transit.step(quiet);}
        heard=quiet.radio.transmission();
        for(int trip=0;trip<4;trip++){
            quiet.tug.x=1300;quiet.tug.y=1000;
            for(int t=0;t<600;t++){quiet.radio.step();quiet.transit.step(quiet);}
            quiet.tug.x=-60;quiet.tug.y=-100;
            for(int t=0;t<600;t++){quiet.radio.step();quiet.transit.step(quiet);}
        }
        check(quiet.radio.transmission()==heard,"harbor crossings do not repeat travel notices");
        quiet.challengeId=Challenges.SANDBAR;quiet.tug.x=1300;quiet.tug.y=1000;
        for(int t=0;t<600;t++){quiet.radio.step();quiet.transit.step(quiet);}
        check(quiet.radio.transmission()==heard,"changing jobs does not rearm travel chatter");
        System.out.println("transit: open water, marker boosts, combo, re-arm and travel radio");
    }
    public static void main(String[] a){run();}
}
