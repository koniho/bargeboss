package com.bargeboss.game;
import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.regex.*;
/** Water and watercraft behave the same on every stage (AGENTS.md). Shared water/watercraft systems may
 * not branch on a stage, level or mission; stages hand data to SeaWaves (the one stage-data adapter) and
 * mission rules live in mission code. This is a ratchet: each count is existing debt and may only fall. */
public final class WaterUnificationTest {
    static final String[] FILES={"WaterSurface","WavePatch","WaveView","WaterFoam","VesselFoam","VesselRipples","CollisionSplashes",
        "BowShed","TransitEffects","FloatingPose","WaterRippleMesh","WaterTexture","HullDamage","Towline","TowView","Physics"};
    /** Known debt, 2026-12-09: WaterSurface wave push/clamps/clip, HullDamage mission immunity and moored slicks,
     * Towline per-stage shore tests, TowView capacity/mooring. Lower these as the code is unified. */
    static int allowed(String file){switch(file){case "WaterSurface":return 7;case "HullDamage":return 4;case "Towline":return 5;case "TowView":return 2;default:return 0;}}
    static final Pattern GATE=Pattern.compile("(montroseStage|arenaStage)\\(\\)|challengeId *== *Challenges\\.|instanceof +(MontroseHarbor|IslandArena|CalumetRiver)\\b");
    public static void run(){
        for(String f:FILES){
            String src;try{src=new String(Files.readAllBytes(Paths.get("core/com/bargeboss/game/"+f+".java")),StandardCharsets.UTF_8);}catch(java.io.IOException e){throw new IllegalStateException(f,e);}
            int n=0;Matcher m=GATE.matcher(src);while(m.find())n++;
            if(n>allowed(f))throw new AssertionError(f+" has "+n+" stage/mission gates (allowed "+allowed(f)+"): make the behavior general, or pass stage data through SeaWaves/stage geometry");
            if(n<allowed(f))throw new AssertionError(f+" dropped to "+n+" stage gates: lower its allowance in WaterUnificationTest to lock in the progress");
        }
        System.out.println("Water/watercraft unification ratchet passed");
    }
    public static void main(String[] a){run();}
}
