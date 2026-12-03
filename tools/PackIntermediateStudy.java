package com.bargeboss.game;
import java.awt.image.BufferedImage;import java.io.File;import javax.imageio.ImageIO;
/** Lossless square-cell padding for eight four-view candidate strips; never repairs geometry. */
public final class PackIntermediateStudy {
 public static void main(String[] args)throws Exception{
  if(args.length!=2)throw new IllegalArgumentException("input directory, output atlas");
  BufferedImage[] strips=new BufferedImage[8];int cell=0;
  for(int i=0;i<8;i++){strips[i]=ImageIO.read(new File(args[0]+"/segment-"+i+"-v1.png"));if(strips[i].getWidth()%4!=0)throw new IllegalArgumentException("Unequal strip cells");cell=Math.max(cell,Math.max(strips[i].getWidth()/4,strips[i].getHeight()));}
  BufferedImage out=new BufferedImage(cell*8,cell*4,BufferedImage.TYPE_INT_ARGB);
  for(int i=0;i<8;i++){BufferedImage s=strips[i];int w=s.getWidth()/4,h=s.getHeight();for(int j=0;j<4;j++){int f=i*4+j,ox=f%8*cell+(cell-w)/2,oy=f/8*cell+(cell-h)/2;for(int y=0;y<h;y++)for(int x=0;x<w;x++)out.setRGB(ox+x,oy+y,s.getRGB(j*w+x,y));}}
  ImageIO.write(out,"png",new File(args[1]));System.out.println("32 padded cells, "+cell+" pixels; source pixels unchanged");
 }
}
