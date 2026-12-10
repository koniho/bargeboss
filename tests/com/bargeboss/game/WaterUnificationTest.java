package com.bargeboss.game;
import java.nio.charset.StandardCharsets;import java.nio.file.*;import java.util.regex.*;
/** Water and watercraft behave the same on every stage (AGENTS.md). Shared water/watercraft systems may
 * not branch on a stage, level or mission; stages hand data to SeaWaves (the one stage-data adapter) and
 * mission rules reach them through StageWater. */
public final class WaterUnificationTest {
    static final String[] FILES={"WaterSurface","WavePatch","WaveView","WaterFoam","VesselFoam","VesselRipples","CollisionSplashes",
        "BowShed","TransitEffects","FloatingPose","WaterRippleMesh","WaterTexture","HullDamage","Towline","TowView","Physics",
        "VesselView","TitleView","TitleHandoff","TitleWaterView"};
    /** Every gate is gone (2026-12-09). Stage and mission data enter only through SeaWaves and StageWater,
     * which are deliberately not in FILES. Keep this at zero. */
    static int allowed(String file){return 0;}
    static final Pattern GATE=Pattern.compile("(montroseStage|arenaStage)\\(\\)|challengeId *== *Challenges\\.|mode *[!=]= *(Game\\.)?TITLE\\b|instanceof +(MontroseHarbor|IslandArena|CalumetRiver)\\b");
    public static void run(){
        for(String f:FILES){
            String src;try{src=new String(Files.readAllBytes(Paths.get("core/com/bargeboss/game/"+f+".java")),StandardCharsets.UTF_8);}catch(java.io.IOException e){throw new IllegalStateException(f,e);}
            int n=0;Matcher m=GATE.matcher(src);while(m.find())n++;
            if(n>allowed(f))throw new AssertionError(f+" has "+n+" stage/mission/scene gates (allowed "+allowed(f)+"): make the behavior general, or pass stage data through SeaWaves/StageWater");
        }
        System.out.println("Water/watercraft unification ratchet passed");
    }
    public static void main(String[] a){run();}
}
