package com.bargeboss.game;

/** Shared environmental soundtrack selection; independent of music and engine throttle. */
public final class AmbienceAudio {
    public static final int COUNT=8,TRAINING=6,STORM=7;
    private static final String[] ASSETS={"audio/ambience-calumet-v1.wav","audio/ambience-montrose-v1.wav",
        "audio/ambience-indiana-v1.wav","audio/ambience-chicago-v1.wav","audio/ambience-canal-v1.wav",
        "audio/ambience-islands-v1.wav","audio/ambience-training-v1.wav","audio/ambience-montrose-storm-v1.wav"};
    private AmbienceAudio(){}
    public static int track(Game root){Game g=root.activeGame();return g.tutorial!=null?TRAINING:g.challengeId==Challenges.SWIMMER_RESCUE || g.challengeId==Challenges.LOOSE_BOATS?STORM:Math.max(0,Challenges.locationIndex(g.challengeId));}
    public static String asset(int track){return ASSETS[track];}
    public static String asset(Game root){return asset(track(root));}
    public static float gain(Game root){Game g=root.activeGame();return g.mode==Game.PLAY?.175f*g.settings.soundGain()*SoundEffects.ambienceGain(root):0;}
}
