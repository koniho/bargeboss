package com.bargeboss.game;
import java.io.File;
/** Fixed-step shared-renderer checkpoints for tug approach, takeover, retreat and reversal. */
public final class TitleHandoffReview {
 public static void main(String[] args)throws Exception{
  new File("out").mkdirs();
  for(int width:new int[]{960,1300}){
   Game g=new Game();g.configureCanvas(width,600);g.titleHandoff.select(0);g.settings.setTugChoice(0);
   int previous=-1;
   for(int tick=0;tick<=1500;tick++){
    if(tick==900){g.settings.setTugChoice(1);g.titleHandoff.select(1);}
    if(tick%90==0 || tick==899 || tick==901)TugSelectionReview.capture(g,"handoff-"+width+"-"+tick,width);
    if(g.titleHandoff.phase!=previous){
     previous=g.titleHandoff.phase;
     TugSelectionReview.capture(g,"handoff-stage-"+width+"-"+tick+"-"+previous,width);
    }
    if((g.titleHandoff.phase==TitleHandoff.RETRACT || g.titleHandoff.phase==TitleHandoff.THROW) && (g.titleHandoff.phaseTicks==8 || g.titleHandoff.phaseTicks==9))
     TugSelectionReview.capture(g,"handoff-rope-"+width+"-"+tick,width);
    g.advance(1.0/60);
   }
  }
 }
}
