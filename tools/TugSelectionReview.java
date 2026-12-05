package com.bargeboss.game;
import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.*;
/** Actual shared title and practice scenes for both player hulls. */
public final class TugSelectionReview {
 static void capture(Game g,String name,int width)throws Exception{
  g.configureCanvas(width,600);BufferedImage image=new BufferedImage(width,600,BufferedImage.TYPE_INT_RGB);Graphics2D p=image.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);Renderer.draw(g,new DesktopPainter(p));p.dispose();ImageIO.write(image,"png",new File("out/"+name+".png"));
 }
 public static void main(String[] args)throws Exception{
  for(int choice=0;choice<2;choice++){Game g=new Game();g.settings.setTugChoice(choice);capture(g,"tug-choice-"+choice,960);capture(g,"tug-choice-wide-"+choice,1300);g.startTutorial();for(int i=0;i<360;i++)g.step();capture(g.activeGame(),"tug-practice-"+choice,960);}
 }
}
