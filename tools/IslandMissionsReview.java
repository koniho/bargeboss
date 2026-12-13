package com.bargeboss.game;
import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.*;
/** Actual shared composition for Barge Brawl, all eight events plus organizer and island tie-up. */
public final class IslandMissionsReview {
 public static void main(String[] args)throws Exception{
  File dir=new File("out/island-missions");dir.mkdirs();
  for(String scene:new String[]{"islands-brawl","islands-brawl-fight","islands-race-radio","islands-race","islands-showdown","islands-slalom","islands-courier","islands-cove","islands-rescue","islands-rematch","islands-tie-review","islands-sweep"}){
   Game g=new Game();ProfileScenario.prepare(g,scene,1440,900);
   if(scene.endsWith("radio"))for(int i=0;i<30;i++)g.step();
   BufferedImage b=new BufferedImage(1440,900,BufferedImage.TYPE_INT_RGB);Graphics2D p=b.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Renderer.draw(g,new DesktopPainter(p));p.dispose();ImageIO.write(b,"png",new File(dir,scene+".png"));
  }
 }
}
