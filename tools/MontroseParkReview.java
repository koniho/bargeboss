package com.bargeboss.game;
/** Actual shared scene, with a fixed lawn camera for material/elevation review. */
public final class MontroseParkReview {
    public static void main(String[] args)throws Exception{
        Game g=new Game();g.selectChallenge(Challenges.MONTROSE);g.reset();g.montroseArrival.clear();g.changeLighting(2);
        g.layout=Layout.focused(1440,900,MontroseHarbor.mapX(560),MontroseHarbor.mapY(-270),1.3f,720,480);
        MontroseReview.capture(g,"montrose-park-relief");
        g.layout=Layout.focused(1440,900,MontroseHarbor.mapX(1450),MontroseHarbor.mapY(-130),1.1f,720,480);
        MontroseReview.capture(g,"montrose-park-east");
        System.out.println("Retained park slope triangles: "+MontrosePark.faceCount());
    }
}
