package com.bargeboss.game;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
/** Actual pickup/return composition in Dock N, with the retained mission yacht. */
public final class RescueDockReview {
 public static void main(String[] args)throws Exception {
  new File("out").mkdirs();
  for(int returning=0;returning<2;returning++){
   Game g=ReplayInput.montroseJob(Challenges.SWIMMER_RESCUE);
   Body yacht=new Body(g.nextId++,2,MontroseHarbor.SLIP_X,MontroseHarbor.SLIP_Y,MontroseHarbor.SLIP_ANGLE,true);yacht.deliveryRecorded=true;g.cargo[6]=yacht;
   RescueBarge r=g.rescue.barge;r.setup(g);
   if(returning==1){r.towed=true;r.boat.awaitingPickup=false;g.delivered=MontroseRescue.PEOPLE;for(int i=0;i<MontroseRescue.PEOPLE;i++){g.rescue.state[i]=4;g.rescue.found[i]=true;r.timer[i]=RescueBarge.CLIMB+RescueBarge.CHEER;}r.step(g);}
   g.tug.x=r.boat.x;g.tug.y=r.boat.y+110;g.tug.vx=g.tug.vy=0;
   g.layout=Layout.focused(1200,750,RescueBarge.DOCK_X,RescueBarge.DOCK_Y-25,2.6f,650,380);
   BufferedImage im=new BufferedImage(1200,750,BufferedImage.TYPE_INT_RGB);Graphics2D p=im.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
   Renderer.draw(g,new DesktopPainter(p));p.dispose();ImageIO.write(im,"png",new File("out/rescue-dock-"+(returning==0?"pickup":"return")+".png"));
  }
 }
}
