package com.bargeboss.game;
import java.awt.image.BufferedImage;import java.io.File;import javax.imageio.ImageIO;
/** Same production world at all grades and a fractional transition. */
public final class WorldGradeReview {
 public static void main(String[] args)throws Exception{
  new File("out").mkdirs();
  BufferedImage lut=new BufferedImage(WorldGrade.WIDTH,WorldGrade.HEIGHT,BufferedImage.TYPE_INT_ARGB);lut.setRGB(0,0,WorldGrade.WIDTH,WorldGrade.HEIGHT,WorldGrade.pixels(),0,WorldGrade.WIDTH);ImageIO.write(lut,"png",new File("out/time-of-day-lut.png"));
  for(String time:new String[]{"baseline","baseline-night","dawn","day","dusk","night","blend"}){Game g=new Game();ProfileScenario.prepare(g,"montrose-lut-"+time,1200,600);MontroseReview.capture(g,"lut-"+time);}
 }
}
