package com.bargeboss.game;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
/** Actual shared renderer at ladder approach, climb, deck transition and aboard. */
public final class RescueBoardingReview {
 public static void main(String[] args)throws Exception {
  BufferedImage sheet=new BufferedImage(1920,1200,BufferedImage.TYPE_INT_RGB);
  Graphics2D out=sheet.createGraphics();
  for(int frame=0;frame<4;frame++) {
   Game g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);MontroseRescue r=g.rescue;Body b=r.barge.boat;
   b.x=MontroseRescue.SEARCH_X;b.y=MontroseRescue.SEARCH_Y;b.angle=0;b.awaitingPickup=false;
   g.tug.x=b.x-200;g.tug.y=b.y+200;g.tug.vx=g.tug.vy=0;r.barge.towed=true;
   r.state[0]=3;r.found[0]=true;r.barge.timer[0]=new int[]{12,70,125,149}[frame];
   r.barge.step(g);g.visualTicks=80;
   g.layout=Layout.focused(960,600,b.x,b.y,7,480,360);
   BufferedImage im=new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB);Graphics2D p=im.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
   Renderer.draw(g,new DesktopPainter(p));p.dispose();out.drawImage(im,frame%2*960,frame/2*600,null);
  }
  out.dispose();new File("out").mkdirs();ImageIO.write(sheet,"png",new File("out/rescue-boarding.png"));
  Game g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);RescueBarge b=g.rescue.barge;
  b.phase[0]=2;b.age[0]=6;b.x[0]=b.tx[0]=MontroseRescue.SEARCH_X;b.y[0]=b.ty[0]=MontroseRescue.SEARCH_Y;b.z[0]=.6f;
  g.layout=Layout.focused(960,600,b.x[0],b.y[0],9,480,300);
  BufferedImage landing=new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB);Graphics2D p=landing.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
  Renderer.draw(g,new DesktopPainter(p));p.dispose();ImageIO.write(landing,"png",new File("out/rescue-ring-landing.png"));
 }
}
