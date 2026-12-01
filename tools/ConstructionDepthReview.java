package com.bargeboss.game;
import java.awt.*;import java.awt.image.BufferedImage;import java.lang.reflect.Field;import java.io.File;import javax.imageio.ImageIO;
/** Host-only independent world-BSP reference; reflection keeps test export APIs out of the game. */
public final class ConstructionDepthReview {
 static Object field(Object owner,String name)throws Exception{Field f=owner.getClass().getDeclaredField(name);f.setAccessible(true);return f.get(owner);}
 static ArticulatedModel reference(EquipmentRig rig)throws Exception{
  ArticulatedModel.Builder builder=new ArticulatedModel.Builder();int n=builder.node("world",-1,0,0,0,0,0);
  for(EquipmentRig.Part p:rig.parts)if(p.visible){ArticulatedModel source=(ArticulatedModel)field(p.mesh.near,"this$0");
   for(Object f:(Object[])field(source,"faces")){float[] xyz=(float[])field(f,"xyz"),world=new float[xyz.length];for(int i=0;i<xyz.length;i+=3){world[i]=p.pointX(xyz[i],xyz[i+1],xyz[i+2]);world[i+1]=p.pointY(xyz[i],xyz[i+1],xyz[i+2]);world[i+2]=p.pointZ(xyz[i],xyz[i+1],xyz[i+2]);}builder.polygon(n,(Integer)field(f,"color"),world);}
  }return builder.build();
 }
 static BufferedImage draw(Game g,EquipmentRig rig,int[] order,ArticulatedModel.Rigid exact,boolean sliced){
  BufferedImage image=new BufferedImage(600,480,BufferedImage.TYPE_INT_RGB);Graphics2D q=image.createGraphics();Painter p=new DesktopPainter(q);p.rect(0,0,600,480,0xff182734);
  float lo=Float.NEGATIVE_INFINITY;int count=sliced?4:1;
  for(int i=0;i<count;i++){float hi=i==count-1?Float.POSITIVE_INFINITY:-30+i*30;
   if(exact!=null)exact.drawSolidRange(g,p,0,0,GroundArt.LAND_RISE,0,0,0,lo,hi);
   else for(int id:order)rig.parts[id].draw(g,p,lo,hi);lo=hi;
  }q.dispose();return image;
 }
 public static void main(String[] args)throws Exception{
  Game g=new Game();g.changeLighting(LightingProfile.DUSK.id);g.layout=Layout.focused(600,480,0,0,3,300,320);int cases=0,worst=0;
  for(int kind=0;kind<4;kind++)for(int heading=0;heading<8;heading++)for(float phase:new float[]{0,.367f,1}){
   EquipmentRig rig=ConstructionModels.rig(kind);NpcWorld.Actor actor=new NpcWorld.Actor(0,kind,0,0,0,0,heading*(float)StrictMath.PI/4,new NpcScript(NpcScript.waitFor("TEST",1)));actor.pose[0]=phase;actor.pose[1]=phase;actor.pose[2]=phase;actor.pose[3]=phase;ConstructionModels.pose(rig,actor);
   int n=rig.parts.length;int[] order=new int[n];EquipmentRig.sort(rig.parts,order,new int[n],new boolean[n*n]);ArticulatedModel.Rigid exact=reference(rig).rigid();
   for(boolean sliced:new boolean[]{false,true}){BufferedImage live=draw(g,rig,order,null,sliced),ref=draw(g,rig,order,exact,sliced);int covered=0,different=0;
    for(int y=0;y<480;y++)for(int x=0;x<600;x++){int a=live.getRGB(x,y),b=ref.getRGB(x,y);if(a!=0xff182734 || b!=0xff182734)covered++;if(Math.abs((a>>16&255)-(b>>16&255))>12 || Math.abs((a>>8&255)-(b>>8&255))>12 || Math.abs((a&255)-(b&255))>12)different++;}
    int permille=1000*different/Math.max(1,covered);worst=Math.max(worst,permille);cases++;
    if(permille>12){new File("out/construction").mkdirs();ImageIO.write(live,"png",new File("out/construction/failed-live.png"));ImageIO.write(ref,"png",new File("out/construction/failed-reference.png"));throw new AssertionError(kind+" heading "+heading+" phase "+phase+" sliced "+sliced+" mismatch "+different+" / "+covered);}
   }
  }System.out.println(cases+" construction exact-world BSP and depth-slice pixel comparisons; worst "+worst+"/1000 coverage including raster seams");
 }
}
