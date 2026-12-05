package com.bargeboss.game;
import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.*;
/** Actual shared scene compositor, including production cargo and foreground coaming. */
public final class ModelPhoneReview {
 public static void main(String[] args)throws Exception{
  new File("out").mkdirs();Game g=new Game();capture(g,"model-title");g.resetPracticeYard();capture(g,"model-training");
 }
 private static void capture(Game g,String name)throws Exception{
  BufferedImage im=new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB);Graphics2D p=im.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Renderer.draw(g,new DesktopPainter(p));p.dispose();ImageIO.write(im,"png",new File("out/"+name+".png"));
 }
}
