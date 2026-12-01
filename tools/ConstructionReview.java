package com.bargeboss.game;
import java.awt.*;import java.awt.image.BufferedImage;import java.io.File;import javax.imageio.ImageIO;
/** Shared-renderer construction fleet and continuous work-cycle review. */
public final class ConstructionReview {
 public static void main(String[] args)throws Exception{
  new File("out/construction").mkdirs();Game root=new Game();root.startTutorial();Game g=root.activeGame();g.changeLighting(LightingProfile.DUSK.id);
  for(int tick=0;tick<=2600;tick++){
   if(tick>0)g.constructionYard.step();
   if(tick==0 || tick==400 || tick==1500 || tick==2300 || tick==2600){
    BufferedImage image=new BufferedImage(1600,1000,BufferedImage.TYPE_INT_RGB);Graphics2D gr=image.createGraphics();gr.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
    for(int site=0;site<4;site++){Graphics2D q=(Graphics2D)gr.create((site%2)*800,(site/2)*500,800,500);float[] at=ConstructionSites.PLOTS[site];g.layout=Layout.focused(800,500,at[0]+96,at[1]+96,2.6f,400,290);TrainingChannelView.draw(g,new DesktopPainter(q));q.setColor(Color.WHITE);q.drawString("SITE "+site+" / TICK "+tick,20,25);q.dispose();}
    gr.dispose();ImageIO.write(image,"png",new File("out/construction/worksites-"+tick+".png"));
   }
  }
 }
}
