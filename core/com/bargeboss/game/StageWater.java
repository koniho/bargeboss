package com.bargeboss.game;

/** The one place stage and mission data enter the shared water and watercraft systems (AGENTS.md).
 * Waves come from SeaWaves; everything else a stage or mission legitimately varies (shore geometry for
 * towlines and surface clips, tow slack, which hulls a mission protects) is answered here, so
 * WaterSurface, Towline, TowView and HullDamage never branch on a stage themselves. */
final class StageWater {
    private StageWater(){}
    /** Line of sight for a towline over this stage's water: shore, docks and lock gates block it. */
    static boolean lineClear(Game g,float x,float y,float xx,float yy){
        SurveyLevel level=g.level();if(level!=null)return level.clear(g,x,y,xx,yy);
        if(g.arenaStage())return g.arena!=null;
        if(g.montroseStage())return MontroseHarbor.clear(x,y,xx,yy);
        if(g.lockStage() && g.lock.blocksLine(x,y,xx,yy))return false;
        int steps=Math.max(1,(int)(Physics.length(xx-x,yy-y)/4));
        for(int i=0;i<=steps;i++)if(!TrainingChannel.contains(x+(xx-x)*i/steps,y+(yy-y)*i/steps))return false;
        return true;
    }
    /** Extra line beyond its rest length before a towline parts. Arena lassos land from farther away,
     * so the line reels a long catch in instead of parting. */
    static float towSlack(Game g){return g.arenaStage()?240:100;}
    /** Mission rule: whether this hull may take a line at all (island events tow only their targets). */
    static boolean towable(Game g,Body b){return g.defense!=null?b!=null && b.sled!=null:!(g.arenaStage() && g.arena!=null && g.arena.islands!=null && !g.arena.islands.towable(b));}
    /** The blockade resolves a shipment via armor and crane coverage. Bumper
     * events also use their own collision outcomes in place of hull damage. */
    static boolean hullsShielded(Game g){return g.defense!=null || g.arenaStage() && g.arena!=null && g.arena.islands!=null && (g.arena.islands.routed() || g.arena.islands.brawl!=null);}
    /** Mission rule: whether sinking this cargo-slot hull fails the job (arena rivals ride in cargo slots
     * for the shared lasso but are never required cargo). */
    static boolean requiredCargo(Game g,Body b){return g.defense==null && !(g.arenaStage() && g.arena!=null && (g.arena.rival(b) || g.arena.islands!=null && g.arena.islands.brawl!=null));}
    private static final Body[] NONE=new Body[0];
    /** Watercraft a stage owns outside the cargo/job/traffic lists; they float like every other hull. */
    static Body[] extraWatercraft(Game g){return g.arenaStage() && g.arena!=null?g.arena.npcs:NONE;}
    /** Open water at a point for wakes; the title scene is shoreless open water. */
    static boolean open(Game g,float x,float y){return g.mode==Game.TITLE || WaterEffectsPainter.contains(g,x,y);}
    /** Dry ground excluded from the water surface pass: Montrose keeps a cached exact harbor clip. */
    static float[] surfaceClip(Game g,WaterClip cache,RiverCamera c,float l,float t,float r,float b,boolean union){
        if(g.mode==Game.TITLE)return ShoreOcclusion.EMPTY;
        return g.montroseStage()?cache.get(g,c,l,t,r,b,union):ShoreOcclusion.view(g,c,8,union);
    }
}
