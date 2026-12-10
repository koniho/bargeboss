package com.bargeboss.game;

/** One colour scheme per effect source, so a player reads the cause of any flash at a glance.
 * Every ArcadeFx material derives its white-hot core and dark rim from these, so each source keeps
 * the same arcade look: POWER is electric cyan with magenta sparks (boosts, pickups), IMPACT is hot
 * amber with red sparks (collisions), GOAL is green with gold stars (deliveries, rescues, finishes),
 * DIRECTION is the yellow of every guidance cue, and WATER is aqua-white spray (wake streaks and crests).
 * Cyan, yellow and red match SoftCue so effects and HUD cues agree. */
public final class EffectStyle {
    private EffectStyle(){}
    public static final int WATER=0,POWER=1,IMPACT=2,GOAL=3,DIRECTION=4;
    private static final int[] PRIMARY={0xffaef6ff,SoftCue.CYAN,0xffff8a24,0xff4dff88,SoftCue.YELLOW};
    private static final int[] ACCENT={0xffffffff,0xffff4fd8,SoftCue.RED,0xffffd329,0xffffffff};
    public static int primary(int source){return PRIMARY[source];}
    public static int accent(int source){return ACCENT[source];}
}
