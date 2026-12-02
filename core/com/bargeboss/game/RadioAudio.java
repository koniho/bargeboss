package com.bargeboss.game;

/** Fixed-step one-shot events; hosts play identical predecoded CB clips. */
public final class RadioAudio {
    public static final int TEACHER=0,REPLY=1,COUNT=2,BRIDGE=2,DOCKMASTER=3,CREW=4,POLICE=5;
    private final SoundEffects sounds;
    RadioAudio(SoundEffects sounds){this.sounds=sounds;}
    private int sequence,cue,age=1000,transmitter;
    private Body crewBoat;
    private String replyText;
    private boolean ambient;
    /** Text belongs to this transmission, never to the last dialogue selection. */
    void reply(String text){if(text==null || text.trim().isEmpty())throw new IllegalArgumentException("Reply needs text");transmit(REPLY);replyText=text;}
    String replyText(){return replyText;}
    public void transmit(int cue){if(cue<0 || cue>=COUNT)throw new IllegalArgumentException("Unknown radio cue");replyText=null;ambient=false;this.cue=cue;transmitter=cue;sequence++;age=0;sounds.emit(cue);}
    public void receivePolice(){transmit(TEACHER);transmitter=POLICE;}
    public void receiveBridge(){transmit(TEACHER);transmitter=BRIDGE;}
    public void receiveDockmaster(){transmit(TEACHER);transmitter=DOCKMASTER;}
    public void receiveCrew(){receiveCrew(null);}
    public void receiveCrew(Body boat){transmit(TEACHER);transmitter=CREW;crewBoat=boat;}
    /** Ambient transmissions are listen-only; never synthesize a captain acknowledgement. */
    void receiveAmbientDockmaster(){receiveDockmaster();ambient=true;}
    void receiveAmbientCrew(Body boat){receiveCrew(boat);ambient=true;}
    boolean ambient(){return ambient;}
    public int transmitter(){return transmitter;}
    /** Increments on every new transmission, including relayed incoming calls. */
    int transmission(){return sequence;}
    public void step(){if(age<1000)age++;}
    public float progress(){return Physics.clamp(age/(cue==TEACHER?54f:30f),0,1);}
    public boolean transmitting(Game g,Body boat){if(transmitter==POLICE)return progress()<1 && boat!=null && boat.hullKind==PoliceBoatModel.KIND;if(transmitter==CREW)return progress()<1 && boat==(crewBoat==null?g.cargo[0]:crewBoat);return progress()<1 && sequence>0 && transmitter!=BRIDGE && transmitter!=DOCKMASTER && boat==(cue==TEACHER?g.teacherBoat():g.tug);}
    public static int sequence(Game root){return root.activeGame().radio.sequence;}
    public static int cue(Game root){return root.activeGame().radio.cue;}
    public static boolean audible(Game root){Game g=root.activeGame();return g.mode==Game.PLAY && g.radio.age<30;}
    public static String asset(int cue){return SoundEffects.asset(cue);}
}
