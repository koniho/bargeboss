package com.bargeboss.game;
import java.io.File;
/** Fixed-step shared-renderer checkpoints for tug approach, takeover, retreat and reversal. */
public final class TitleHandoffReview {
 public static void main(String[] args)throws Exception{
  new File("out").mkdirs();
  for(int width:new int[]{960,1300}){
   Game g=new Game();g.configureCanvas(width,600);g.titleHandoff.select(0);g.settings.setTugChoice(0);
   for(int tick=0;tick<=1000;tick++){
    if(tick==570){g.settings.setTugChoice(1);g.titleHandoff.select(1);}
    if(tick%90==0 || tick==569 || tick==571)TugSelectionReview.capture(g,"handoff-"+width+"-"+tick,width);
    g.advance(1.0/60);
   }
  }
 }
}
