package com.bargeboss.game;
import java.awt.*;import java.awt.image.*;
/** A real offscreen grade ends before UI, and respects the host viewport transform. */
public final class WorldGradePixelTest {
 public static void main(String[] args){
  BufferedImage image=new BufferedImage(240,160,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();g.translate(20,10);g.scale(2,2);DesktopPainter p=new DesktopPainter(g);
  p.beginWorldGrade(100,60);p.rect(0,0,100,60,0xff808080);p.rect(30,10,20,20,0xffe5ad28);p.endWorldGrade(2.5f);p.rect(0,0,10,10,0xffffd464);
  if(image.getRGB(25,15)!=0xffffd464)throw new AssertionError("HUD was graded");
  if(image.getRGB(65,70)!=WorldGrade.apply(0xff808080,2.5f))throw new AssertionError("World grade/viewport mismatch");
  if(image.getRGB(85,45)!=WorldGrade.apply(0xffe5ad28,2.5f))throw new AssertionError("Material grade/viewport mismatch");
  if(image.getRGB(0,0)!=0)throw new AssertionError("Escaped viewport");g.dispose();System.out.println("World-only LUT, neutral UI and scaled viewport pixels passed");
 }
}
