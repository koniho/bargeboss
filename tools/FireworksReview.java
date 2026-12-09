package com.bargeboss.game;
/** Actual shared fireworks mission and receiver lighting previews. */
public final class FireworksReview {
    public static void main(String[] args)throws Exception {
        for(String name:new String[]{"montrose-fireworks-pickup","montrose-fireworks-show"}){
            Game g=new Game();ProfileScenario.prepare(g,name,1333,600);MontroseReview.capture(g,name);
            if(name.endsWith("show")){g.abilities.burstLight.reset();MontroseReview.capture(g,name+"-unlit");
                g.abilities.burstLight.burst(g.tug.x,g.tug.y,110,0xffff534b);MontroseReview.capture(g,name+"-red");
                g.abilities.burstLight.reset();g.abilities.burstLight.burst(g.tug.x,g.tug.y,110,0xff28e7ff);MontroseReview.capture(g,name+"-cyan");}
        }
    }
}
