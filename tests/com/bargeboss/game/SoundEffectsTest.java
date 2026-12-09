package com.bargeboss.game;
/** Contact threshold, priority, cooldown and fixed-step event ownership. */
public final class SoundEffectsTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void run(){
        // Hosts loop the soundtrack: a missing one creates no player, a shipped one must be long.
        // A 50 ms looped stand-in restarted Android's MediaPlayer ~20x/s and cut pacing to ~37 FPS.
        if(MusicAudio.available())try{javax.sound.sampled.AudioFileFormat f=javax.sound.sampled.AudioSystem.getAudioFileFormat(new java.io.File("assets/"+MusicAudio.asset()));
            check(f.getFrameLength()/f.getFormat().getFrameRate()>=10,"looped soundtrack lasts at least 10 s");}catch(Exception e){throw new AssertionError(e);}
        Game g=new Game();g.mode=Game.PLAY;
        // Material pairs, closing speed and cooldown determine collision Foley.
        for(float speed:new float[]{3,11.9f,12,64.9f,65,100,200}){
            Game tugs=new Game();tugs.resetPracticeYard();tugs.mode=Game.PLAY;
            Body other=new Body(0,-1,330,500,0);
            tugs.splashes.contact(tugs.tug,other,300,500,speed,0,0,0,speed);
            tugs.splashes.step(tugs);
            check(SoundEffects.sequence(tugs)==(speed>=12?1:0),"only forceful steel pairs sound");
            if(speed>=12)check(SoundEffects.cue(tugs)==(speed>=65?SoundEffects.METAL_HEAVY:SoundEffects.METAL_SHORT),"strength chooses impact");
            int before=SoundEffects.sequence(tugs);
            tugs.splashes.step(tugs);check(SoundEffects.sequence(tugs)==before,"one sound per contact event");
        }
        Body steel=new Body(1,0,300,500,0),plastic=new Body(2,-1,300,500,0,true);
        check(ContactMaterial.of(steel)==ContactMaterial.METAL && ContactMaterial.of(plastic)==ContactMaterial.FIBERGLASS,"catalog hull materials");
        Body police=new Body(3,-1,300,500,0,false,true);police.hullKind=7;
        check(ContactMaterial.of(police)==ContactMaterial.METAL,"police aluminum hull overrides cruiser role");
        for(boolean reverse:new boolean[]{false,true}){
            Game mixed=new Game();mixed.mode=Game.PLAY;
            mixed.splashes.contact(reverse?plastic:mixed.tug,reverse?mixed.tug:plastic,300,500,90,0,0,0,90);
            mixed.splashes.step(mixed);check(SoundEffects.sequence(mixed)==1 && SoundEffects.cue(mixed)==SoundEffects.OTHER_HIT_C,"mixed hull pair uses pitched impact in either order");
        }
        Game other=new Game();other.mode=Game.PLAY;
        other.sounds.otherImpact(11.9f);check(SoundEffects.sequence(other)==0,"soft contact remains silent");
        other.sounds.otherImpact(20);check(SoundEffects.cue(other)==SoundEffects.OTHER_HIT_A,"first pitched hit");
        int beforeOther=SoundEffects.sequence(other);other.sounds.metalImpact(90);
        check(SoundEffects.sequence(other)==beforeOther,"cooldown is shared across material families");
        for(int i=0;i<18;i++)other.sounds.step();other.sounds.otherImpact(20);
        check(SoundEffects.cue(other)==SoundEffects.OTHER_HIT_B,"pitched lighter hits alternate");
        for(int i=0;i<6;i++)other.sounds.step();check(!SoundEffects.audible(other),"stale pitched hits expire");
        Game shore=new Game();shore.mode=Game.PLAY;
        shore.splashes.contact(shore.tug,null,300,500,40,0,0,0,40);shore.splashes.step(shore);
        check(SoundEffects.cue(shore)==SoundEffects.OTHER_HIT_A,"shore uses pitched hit rather than container impact");
        Game soft=new Game();soft.mode=Game.PLAY;
        soft.splashes.contact(soft.tug,new Buoys.Buoy(300,500,30,true),300,500,40,0,0,0,40);soft.splashes.step(soft);
        check(SoundEffects.cue(soft)==SoundEffects.MOORING_THUD,"mooring ball uses soft thud");
        check(Math.abs(SoundEffects.gain(soft)-SoundEffects.gain(shore)*.08f)<.00001f,"mooring thud is 8 percent of regular contact volume");
        check(SoundEffects.asset(SoundEffects.cue(soft)).equals(SoundEffects.asset(SoundEffects.BUMP)),"reuse existing soft thud recording");
        check(SoundEffects.engineGain(soft)==1,"quiet mooring tap does not duck engine");
        int mooringSequence=SoundEffects.sequence(soft);soft.sounds.mooringImpact(90);
        check(SoundEffects.sequence(soft)==mooringSequence,"mooring taps share the collision cooldown");
        for(int n=0;n<18;n++)soft.sounds.step();soft.sounds.mooringImpact(90);
        check(SoundEffects.cue(soft)==SoundEffects.MOORING_THUD && SoundEffects.gain(soft)<.07f,"harder mooring contact remains a very quiet thud");
        Game reversed=new Game();reversed.mode=Game.PLAY;
        reversed.splashes.contact(new Buoys.Buoy(300,500,30,true),reversed.tug,300,500,0,0,40,0,40);reversed.splashes.step(reversed);
        check(SoundEffects.cue(reversed)==SoundEffects.MOORING_THUD,"mooring sound is independent of solver argument order");
        Game gate=new Game();gate.mode=Game.PLAY;
        gate.splashes.contact(gate.tug,null,300,500,90,0,0,0,90,ContactMaterial.METAL);
        gate.splashes.step(gate);check(SoundEffects.cue(gate)==SoundEffects.METAL_HEAVY,"explicit steel machinery sounds");
        int gateSequence=SoundEffects.sequence(gate);gate.sounds.metalImpact(100);
        check(SoundEffects.sequence(gate)==gateSequence,"contact cooldown coalesces simultaneous hits");
        for(int i=0;i<18;i++)gate.sounds.step();gate.sounds.metalImpact(20);
        check(SoundEffects.cue(gate)==SoundEffects.METAL_SHORT,"light variant starts deterministically");
        for(int i=0;i<18;i++)gate.sounds.step();gate.sounds.metalImpact(20);
        check(SoundEffects.cue(gate)==SoundEffects.METAL_CLANG,"lighter impacts alternate");
        gate.sounds.boost();check(SoundEffects.cue(gate)==SoundEffects.BOOST_REV,"boost has dedicated rev");
        gateSequence=SoundEffects.sequence(gate);gate.sounds.metalImpact(100);
        check(SoundEffects.sequence(gate)==gateSequence,"fresh boost is protected from contact chatter");
        for(int i=0;i<6;i++)gate.sounds.step();check(!SoundEffects.audible(gate),"stale boost is discarded");
        gate.radio.transmit(RadioAudio.TEACHER);gateSequence=SoundEffects.sequence(gate);
        gate.sounds.boost();gate.sounds.metalImpact(100);
        check(SoundEffects.sequence(gate)==gateSequence,"new Foley protects instructor radio");
        int sequence;
        for(int i=0;i<30;i++)g.sounds.step();g.sounds.splash(.3f);
        check(SoundEffects.cue(g)==SoundEffects.SPLASH_SMALL,"small spray return uses light splash");
        for(int i=0;i<30;i++)g.sounds.step();g.sounds.splash(.9f);
        check(SoundEffects.cue(g)==SoundEffects.SPLASH_LARGE,"heavy spray return uses full splash");
        g.radio.transmit(RadioAudio.TEACHER);sequence=SoundEffects.sequence(g);g.sounds.splash(1);
        check(SoundEffects.sequence(g)==sequence,"water Foley cannot interrupt the instructor");
        g.sounds.complete();g.sounds.complete();
        for(int i=0;i<53;i++)g.sounds.step();
        check(SoundEffects.sequence(g)==sequence,"completion waits for radio grace period");
        g.sounds.step();
        check(SoundEffects.cue(g)==SoundEffects.COMPLETE && SoundEffects.sequence(g)==sequence+1,"simultaneous milestones produce one completion cue");
        g.radio.transmit(RadioAudio.REPLY);sequence=SoundEffects.sequence(g);
        for(int i=0;i<54;i++)g.sounds.step();
        check(SoundEffects.sequence(g)==sequence+1 && SoundEffects.cue(g)==SoundEffects.COMPLETE,"same-tick radio takes priority without losing completion");
        sequence=SoundEffects.sequence(g);
        for(int i=0;i<180;i++)g.sounds.step();
        check(SoundEffects.sequence(g)==sequence,"completion never repeats without a milestone");
        g.sounds.complete();
        for(int i=0;i<150;i++){if(i%30==0)g.radio.transmit(RadioAudio.TEACHER);g.sounds.step();}
        sequence=SoundEffects.sequence(g);
        for(int i=0;i<60;i++)g.sounds.step();
        check(SoundEffects.sequence(g)==sequence,"long radio exchange expires old milestone instead of playing a stale reward");
        g.mode=Game.PAUSE;check(!SoundEffects.audible(g),"paused host cannot play cues");
        // The real tutorial seawall solver emits spray for slow contact without audible thumps.
        Game wall=new Game();wall.resetPracticeYard();wall.mode=Game.PLAY;
        wall.tug.x=-1600;wall.tug.y=TrainingChannel.BASIN_TOP+wall.tug.half+wall.tug.radius-.5f;
        wall.tug.angle=-(float)Math.PI/2;wall.tug.vx=0;wall.tug.vy=-5;
        wall.step();wall.step();
        check(wall.splashes.emitted>0 && SoundEffects.sequence(wall)==0,"slow seawall contact through the real solver is silent");
        Game launch=new Game();launch.mode=Game.PLAY;
        launch.sounds.firework();check(SoundEffects.cue(launch)==SoundEffects.FIREWORK_LAUNCH && SoundEffects.audible(launch),"launch cue is immediate and shared");
        check(SoundEffects.engineGain(launch)<.3f,"engine ducks for the launch transient");
        for(int i=0;i<6;i++)launch.sounds.step();check(!SoundEffects.audible(launch),"late launch cue is dropped rather than played out of sync");
        launch.radio.transmit(RadioAudio.TEACHER);int launchSequence=SoundEffects.sequence(launch);launch.sounds.firework();
        check(SoundEffects.sequence(launch)==launchSequence,"rocket cannot cut off instructor radio");
        for(int i=0;i<54;i++)launch.sounds.step();launch.sounds.firework();
        check(SoundEffects.cue(launch)==SoundEffects.FIREWORK_LAUNCH,"new rockets sound after radio grace period");
        System.out.println("Material collisions, boost, splash/completion priority, cooldown and stale-event checks passed");
    }
}
