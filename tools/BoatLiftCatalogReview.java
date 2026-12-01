package com.bargeboss.game;
import java.awt.*;import java.awt.image.BufferedImage;import java.io.File;import javax.imageio.ImageIO;
/** Rotated catalog lift review and independent whole-world BSP comparison. */
public final class BoatLiftCatalogReview {
 static final int BG=0xff182734;
 static ArticulatedModel reference(BoatLiftModel.Rig rig)throws Exception{
  ArticulatedModel.Builder b=new ArticulatedModel.Builder();int n=b.node("reference",-1,0,0,0,0,0);
  for(ArticulatedModel.Pose pose:new ArticulatedModel.Pose[]{rig.farPose,rig.nearPose,rig.topPose,rig.slingPose[0],rig.slingPose[1]}){
   Object[] faces=(Object[])ConstructionDepthReview.field(pose,"polygons");int count=(Integer)ConstructionDepthReview.field(pose,"polygonCount");
   for(int i=0;i<count;i++){Object f=faces[i];b.materialPolygon(n,(Integer)ConstructionDepthReview.field(f,"color"),(Integer)ConstructionDepthReview.field(f,"material"),(float[])ConstructionDepthReview.field(f,"xyz"));}
  }return b.build();
 }
 static BufferedImage draw(Game g,BoatLiftModel.Rig rig,ArticulatedModel ref,boolean texture){
  BufferedImage image=new BufferedImage(600,480,BufferedImage.TYPE_INT_RGB);Graphics2D q=image.createGraphics();DesktopPainter canvas=new DesktopPainter(q);canvas.lighting(g.lighting());Painter p=texture?canvas:new Flat(canvas);p.rect(0,0,600,480,BG);
  if(ref==null)rig.model.drawRange(g,p,rig,Float.NEGATIVE_INFINITY,Float.POSITIVE_INFINITY,new BoatLiftModel.Clips());else ref.draw(g,p,ref.pose(0));q.dispose();return image;
 }
 public static void main(String[] args)throws Exception{
  new File("out/catalog").mkdirs();Game g=new Game();g.changeLighting(LightingProfile.DUSK.id);int cases=0,worst=0;BufferedImage sheet=new BufferedImage(1600,800,BufferedImage.TYPE_INT_RGB);Graphics2D grid=sheet.createGraphics();
  for(int heading=0;heading<8;heading++){
   BoatLiftModel.Rig rig=VehicleCatalog.boatLift(320,-470,24,.9f,heading*(float)Math.PI/4);g.layout=Layout.focused(600,480,320,-470,2.5f,300,335);
   for(float amount:new float[]{0,.371f,1}){rig.update(amount);rig.move(9,-7);BufferedImage actual=draw(g,rig,null,false),expected=draw(g,rig,reference(rig),false);int covered=0,different=0;
    for(int y=0;y<480;y++)for(int x=0;x<600;x++){int a=actual.getRGB(x,y),b=expected.getRGB(x,y);if(a!=BG || b!=BG)covered++;if(Math.abs((a>>16&255)-(b>>16&255))>12 || Math.abs((a>>8&255)-(b>>8&255))>12 || Math.abs((a&255)-(b&255))>12)different++;}
    int permille=1000*different/Math.max(1,covered);worst=Math.max(worst,permille);cases++;if(permille>12){ImageIO.write(actual,"png",new File("out/catalog/lift-failed-live.png"));ImageIO.write(expected,"png",new File("out/catalog/lift-failed-reference.png"));throw new AssertionError("Lift order heading "+heading+" phase "+amount+" mismatch "+different+"/"+covered);}
   }
   rig.update(.22f);grid.drawImage(draw(g,rig,null,true),(heading%4)*400,(heading/4)*400,400,400,null);
  }grid.dispose();ImageIO.write(sheet,"png",new File("out/catalog/boat-lift-headings.png"));System.out.println(cases+" catalog lift exact BSP comparisons, worst "+worst+"/1000 coverage");
 }
 static final class Flat implements Painter {
  final Painter p;Flat(Painter p){this.p=p;}public LightingProfile lighting(){return p.lighting();}
  public void surfacePolygon(float[] xy,float[] uv,int m,int c,float wet){p.poly(xy,c);}public void poly(float[] xy,int c){p.poly(xy,c);}public void rect(float x,float y,float w,float h,int c){p.rect(x,y,w,h,c);}public void line(float x,float y,float xx,float yy,float w,int c){}public void circle(float x,float y,float r,int c){p.circle(x,y,r,c);}public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float blend,float alpha){}
 }
}
