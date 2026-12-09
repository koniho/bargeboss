package com.bargeboss.game;
/** Actual shared building and shore receivers, with an identical no-flash baseline. */
public final class FireworksShoreReview {
    public static void main(String[] args)throws Exception {
        for(String scene:new String[]{"montrose-burst-scenery","montrose-burst-shore"}){
            Game g=new Game();ProfileScenario.prepare(g,scene,1333,600);MontroseReview.capture(g,scene+"-red");
            g.abilities.burstLight.color[0]=0xff28e7ff;MontroseReview.capture(g,scene+"-cyan");
            g.abilities.burstLight.reset();MontroseReview.capture(g,scene+"-baseline");
        }
    }
}
