package com.bargeboss.game;
public final class BoatsAdriftReview {
    public static void main(String[]args)throws Exception{
        for(String name:new String[]{"montrose-adrift-brief","montrose-adrift-dock","montrose-adrift-tied","montrose-adrift-search"}){
            Game g=new Game();ProfileScenario.prepare(g,name,1333,600);MontroseReview.capture(g,name);
        }
    }
}
