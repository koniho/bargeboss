package com.bargeboss.game;
import java.awt.*;import java.awt.image.BufferedImage;import java.io.File;import javax.imageio.ImageIO;
/** Actual shared building rendering; no mockup artwork. Native fixture names match these exports. */
public final class ChicagoFacadeReview {
 public static void main(String[] args)throws Exception{
  new File("out/facades").mkdirs();
  for(String name:new String[]{"chicago-marina-study","chicago-marina-overview","chicago-glass-study","chicago-stone-study","chicago-brick-study","chicago-overview"}){
   Game g=new Game();ProfileScenario.prepare(g,name,1333,700);
   BufferedImage image=new BufferedImage(1333,700,BufferedImage.TYPE_INT_RGB);Graphics2D q=image.createGraphics();q.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
   long at=System.nanoTime();Renderer.draw(g,new DesktopPainter(q));q.dispose();ImageIO.write(image,"png",new File("out/facades/"+name+".png"));System.out.println(name+" "+(System.nanoTime()-at)/1000000+" ms cold desktop");
  }
 }
}
