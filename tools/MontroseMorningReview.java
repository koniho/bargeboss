package com.bargeboss.game;
/** Actual yacht mission at dawn, with both harbor traffic directions visible. */
public final class MontroseMorningReview {
    public static void main(String[] args)throws Exception{
        Game g=ReplayInput.montroseJob(Challenges.MONTROSE);g.configureCanvas(1440,900);g.dialogue.close(g);g.dialogue.clearQueue();
        for(int i=0;i<120;i++)g.step();
        g.layout=MontroseHarbor.overview(1440,900);MontroseReview.capture(g,"montrose-yacht-dawn-overview");
        g.layout=Layout.focused(1440,900,450,-300,.65f,720,450);MontroseReview.capture(g,"montrose-yacht-dawn-fairway");
    }
}
