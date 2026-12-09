package com.bargeboss.game;
/** Thousand Islands geometry, route and swell regressions. */
public final class IslandArenaTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Game game(int id){Game g=new Game();ReplayInput.veteran(g);g.challengeId=id;g.reset();g.mode=Game.PLAY;g.dialogue.close(g);if(id!=g.challengeId)g.startArenaRound(id);check(g.arenaStage() && g.arena!=null,"arena "+id+" sets up");Parity.frame(g);return g;}
    public static void run(){
        // Thousand Islands: routes stay on water, channels have no bridges, a heavy random swell, NPCs stay afloat.
        Game g=game(Challenges.ISLAND_TAG);IslandArena a=g.arena;ArenaCourse.Islands isles=(ArenaCourse.Islands)a.course;
        check(isles.nodeX.length>40,"the islands get a dense route graph ("+isles.nodeX.length+")");
        for(int i=0;i<isles.nodeX.length;i++){check(isles.contains(isles.nodeX[i],isles.nodeY[i]),"island route node "+i+" is on the water");
            for(int j:isles.links[i])check(isles.water(isles.nodeX[i],isles.nodeY[i],isles.nodeX[j],isles.nodeY[j],10),"island route "+i+"-"+j+" stays on the water");}
        check(g.weather.swell>1 && g.weather.waves(g)>2 && SeaWaves.openSea(g),"island rounds roll a heavy swell on the open-sea wave model");
        check(a.course.gates()==0,"island channels have no bridges or invisible gates");
        java.util.HashSet<Long> bearings=new java.util.HashSet<Long>();
        for(int r=0;r<6;r++){g.startArenaRound(Challenges.ISLAND_TAG);bearings.add(Math.round(g.weather.swellCos*100)*1000+Math.round(g.weather.swellSin*100));}
        check(bearings.size()>1,"each round picks its own swell direction");
        g=game(Challenges.ISLAND_CHASE);a=g.arena;a.islands.briefed=a.islands.started=true;
        for(int t=0;t<60*40;t++){g.step();if(a.finished)break;}
        for(Body b:a.npcs)check(a.course.contains(b.x,b.y),"island NPC stays on the water through the swell at "+(int)b.x+","+(int)b.y);

        System.out.println("Thousand Islands geometry, routes, swell and NPCs passed");
    }
    public static void main(String[] a){run();}
}
