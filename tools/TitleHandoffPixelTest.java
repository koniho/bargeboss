package com.bargeboss.game;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
/** Production color silhouettes, including cabins/masts, must stay separate during relief. */
public final class TitleHandoffPixelTest {
 static final int SIZE=160,ANCHOR=80;
 static final boolean[][][] MASKS=new boolean[2][64][];
 static boolean[] mask(Body b){int kind=b.longTug?1:0,atlas=VehicleCatalog.tugAtlas(b),frame=SpriteAtlas.pose(atlas,b.angle,true);boolean[] m=MASKS[kind][frame];if(m!=null)return m;
  BufferedImage image=new BufferedImage(SIZE,SIZE,BufferedImage.TYPE_INT_ARGB);Graphics2D g=image.createGraphics();
  float size=2*(b.half+b.radius)/TugArt.HULL_FRACTION;new DesktopPainter(g).sprite(atlas,frame,ANCHOR,ANCHOR,size,size,0,1);g.dispose();
  m=new boolean[SIZE*SIZE];for(int y=0;y<SIZE;y++)for(int x=0;x<SIZE;x++)m[y*SIZE+x]=(image.getRGB(x,y)>>>24)>32;
  MASKS[kind][frame]=m;return m;
 }
 static int overlap(Body a,Body b){boolean[] am=mask(a),bm=mask(b);int dx=Math.round(TitleHandoff.along(b)-TitleHandoff.along(a)),dy=Math.round((TitleHandoff.lateral(b)-TitleHandoff.lateral(a))*RiverCamera.DEPTH-b.heave+a.heave),count=0;
  for(int y=Math.max(0,dy);y<Math.min(SIZE,SIZE+dy);y++)for(int x=Math.max(0,dx);x<Math.min(SIZE,SIZE+dx);x++)if(am[y*SIZE+x]&&bm[(y-dy)*SIZE+x-dx])count++;
  return count;
 }
 public static void main(String[] args){int checks=0,max=0;
  for(int direction=0;direction<2;direction++)for(int reverse=-1;reverse<170;reverse++){
   Game g=new Game();g.titleHandoff.reset(direction);g.settings.setTugChoice(1-direction);g.titleHandoff.select(1-direction);
   for(int n=0;n<360;n++){if(n==reverse){g.settings.setTugChoice(direction);g.titleHandoff.select(direction);}g.advance(1.0/60);
    int pixels=overlap(g.titleHandoff.boats[0],g.titleHandoff.boats[1]);checks++;max=Math.max(max,pixels);
    if(pixels>0)throw new AssertionError("silhouettes overlap: direction="+direction+" reverse="+reverse+" frame="+n+" pixels="+pixels);
   }
  }
  for(int interval=1;interval<=20;interval++){
   Game g=new Game();
   for(int n=0;n<600;n++){
    if(n%interval==0){g.settings.setTugChoice(1-g.titleHandoff.selected);g.titleHandoff.select(g.settings.tugChoice());}
    g.advance(1.0/60);int pixels=overlap(g.titleHandoff.boats[0],g.titleHandoff.boats[1]);checks++;
    if(pixels>0)throw new AssertionError("rapid-selection silhouette overlap: interval="+interval+" frame="+n+" pixels="+pixels);
   }
  }
  System.out.println(checks+" actual tug silhouette separation checks passed; overlap="+max);
 }
}
