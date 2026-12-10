package com.bargeboss.game;

/** Bounded fixed-step one-shot bus. Radio has priority over contact chatter. */
public final class SoundEffects {
    public static final int COUNT=26,LOCK_HORN=25,MOORING_THUD=24,TUG_SELECT=23,OTHER_HIT_A=20,OTHER_HIT_B=21,OTHER_HIT_C=22,METAL_SHORT=16,METAL_HEAVY=17,METAL_CLANG=18,BOOST_REV=19,LASSO_WHOOSH=13,LASSO_HIT=14,SWIMMER_YELL=15,VOICES=5,FIREWORK_LAUNCH=9,FIREWORK_BURST=10,BUMP=2,THUD=3,CRUNCH=4,TUG_THUD=5,SPLASH_SMALL=6,SPLASH_LARGE=7,COMPLETE=8;
    private int sequence,cue,age=1000,cooldown,pendingComplete,impactAge=1000,fireworkBursts;
    private int metalVariants,otherVariants;
    private int pendingHorn=-1,hornWait;
    static boolean contactCue(int value){return value==MOORING_THUD || value>=BUMP && value<=TUG_THUD || value>=METAL_SHORT && value<=METAL_CLANG || value>=OTHER_HIT_A && value<=OTHER_HIT_C;}
    void metalImpact(float speed){impact(speed,true);}
    void otherImpact(float speed){impact(speed,false);}
    /** Soft mooring floats tap quietly without ducking the engine bed. */
    void mooringImpact(float speed){
        if(!Float.isFinite(speed) || speed<12 || cooldown>0 || cue<2 && age<54 || cue==BOOST_REV && age<18)return;
        emit(MOORING_THUD);cooldown=18;
    }
    private void impact(float speed,boolean metal){
        if(!Float.isFinite(speed) || speed<12 || cooldown>0 || cue<2 && age<54 || cue==BOOST_REV && age<18)return;
        int selected=metal?(speed>=65?METAL_HEAVY:(metalVariants++%2==0?METAL_SHORT:METAL_CLANG))
                :(speed>=65?OTHER_HIT_C:(otherVariants++%2==0?OTHER_HIT_A:OTHER_HIT_B));
        emit(selected);
        impactAge=0;cooldown=18;
    }
    /** A successful chevron crossing owns one rev, not every tick of the boost. */
    void boost(){if(cue<2 && age<54)return;emit(BOOST_REV);impactAge=0;cooldown=18;}
    /** Horn signals wait out the first frames of a radio cue (so the host starts both) and drop if held too long. */
    void horn(int value){pendingHorn=value;hornWait=150;}
    public static boolean hornCue(int value){return value==LOCK_HORN;}
    void step(){
        if(age<1000)age++;if(impactAge<1000)impactAge++;if(cooldown>0)cooldown--;
        if(pendingHorn>=0){if(!(cue<2 && age<6) && !(hornCue(cue) && age<30)){emit(pendingHorn);pendingHorn=-1;}else if(--hornWait<=0)pendingHorn=-1;}
        if(pendingComplete>0){
            pendingComplete--;
            if(cooldown==0 && (cue>=2 || age>=54)){
                pendingComplete=0;emit(COMPLETE);cooldown=24;
            }
        }
    }
    /** Coalesce simultaneous milestones and leave room for instructor radio. */
    void complete(){pendingComplete=120;}
    void emit(int value){
        if(value<2 && cue==COMPLETE && age==0)pendingComplete=120;
        cue=value;sequence++;age=0;
    }
    /** Real launch transient, emitted with the rocket; never interrupt instructor speech. */
    void firework(){
        if(cue<2 && age<54 || contactCue(cue) && age<6)return;
        emit(FIREWORK_LAUNCH);impactAge=0;
    }
    /** Lasso throw and catch: immediate player feedback; only a fresh radio chirp is protected. */
    void lassoThrow(){if(cue<2 && age<12)return;emit(LASSO_WHOOSH);}
    void lassoHit(){if(cue<2 && age<12)return;emit(LASSO_HIT);}
    /** A struck swimmer's yell: player-caused, so it plays over contact chatter. */
    void yell(){if(cue<2 && age<12)return;emit(SWIMMER_YELL);}
    void fireworkBurst(){
        if(cue<2 && age<54 || contactCue(cue) && age<6)return;
        emit(FIREWORK_BURST+fireworkBursts++%3);impactAge=0;
    }
    public static boolean fireworkCue(int value){return value>=FIREWORK_LAUNCH && value<=FIREWORK_BURST+2;}
    public static boolean lassoCue(int value){return value==LASSO_WHOOSH || value==LASSO_HIT;}
    /** Firework tails overlap each other; radio/contact cues remain exclusive. */
    /** The lock horn is an outdoor sound: it overlaps radio and contacts, and only another horn restarts it. */
    public static boolean interrupts(int incoming,int playing){
        if(incoming!=playing && hornCue(incoming)!=hornCue(playing))return false;
        return incoming==playing || !fireworkCue(incoming) || !fireworkCue(playing);}
    public static float ambienceGain(Game root){SoundEffects s=root.activeGame().sounds;return s.cue<2 && s.age<54?.25f:1;}
    void splash(float power){
        if(!Float.isFinite(power) || power<.18f || cooldown>0 || cue<2 && age<54)return;
        emit(power<.6f?SPLASH_SMALL:SPLASH_LARGE);cooldown=24;
    }
    /** Short engine duck exposes the contact, then smoothly restores the diesel bed. */
    public static float engineGain(Game root){
        float t=Physics.clamp((root.activeGame().sounds.impactAge-6)/18f,0,1);
        return .28f+.72f*t*t*(3-2*t);
    }
    public static float gain(Game root){return .85f*root.activeGame().settings.soundGain()*(root.activeGame().sounds.cue==MOORING_THUD?.08f:1);}
    public static int sequence(Game root){return root.activeGame().sounds.sequence;}
    public static int cue(Game root){return root.activeGame().sounds.cue;}
    /** Drop stale contact events instead of replaying a late bump after host recovery. */
    public static boolean titleRadioActive(Game root){Game g=root.activeGame();return g.mode==Game.TITLE && g.titleHandoff.transmitting() && g.sounds.cue<2 && g.sounds.age<54 && gain(root)>0;}
    public static boolean titleEffectsActive(Game root){Game g=root.activeGame();return titleRadioActive(root) || g.mode==Game.TITLE && gain(root)>0 && (g.sounds.cue==BOOST_REV && g.sounds.age<120 || g.sounds.cue==TUG_SELECT && g.sounds.age<30);}
    /** Title chime, radio and acceleration are separate overlapping voices. */
    public static boolean interrupts(Game root,int incoming,int playing){
        if(root.activeGame().mode==Game.TITLE && incoming!=playing && titleCue(incoming) && titleCue(playing))return false;
        return interrupts(incoming,playing);
    }
    private static boolean titleCue(int cue){return cue<2 || cue==BOOST_REV || cue==TUG_SELECT;}
    public static boolean audible(Game root){Game g=root.activeGame();return (g.mode==Game.PLAY || titleEffectsActive(root)) && gain(root)>0 && g.sounds.age<(contactCue(g.sounds.cue) || g.sounds.cue==BOOST_REV || fireworkCue(g.sounds.cue) || lassoCue(g.sounds.cue) || g.sounds.cue==SWIMMER_YELL?6:30);}
    public static String asset(int cue){
        return new String[]{"audio/radio-receive-recorded-v1.wav","audio/radio-reply-recorded-v1.wav","audio/collision-thunk-light-v1.wav","audio/collision-thunk-medium-v1.wav","audio/collision-thunk-heavy-v1.wav","audio/collision-thunk-medium-v1.wav","audio/water-splash-small-v1.wav","audio/water-splash-large-v1.wav","audio/step-clear-kenney-v1.wav","audio/firework-launch-recorded-v2.wav","audio/firework-burst-a-v1.wav","audio/firework-burst-b-v1.wav","audio/firework-burst-c-v1.wav","audio/lasso-whoosh-v1.wav","audio/lasso-hit-v1.wav","audio/swimmer-yell-v1.wav","audio/container-impact-short-v1.wav","audio/container-shunt-heavy-v1.wav","audio/container-steel-clang-v1.wav","audio/boost-diesel-rev-v1.wav","audio/collision-hit-low-a-v1.wav","audio/collision-hit-low-b-v1.wav","audio/collision-hit-low-c-v1.wav","audio/tug-select-chime-v1.wav","audio/collision-thunk-light-v1.wav","audio/lock-horn-v1.wav"}[cue];
    }
}
