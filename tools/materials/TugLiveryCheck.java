package com.bargeboss.game;
import java.io.*;import java.awt.image.*;import javax.imageio.*;
/** Offline registration and protected ivory-paint regression across every heading. */
public final class TugLiveryCheck {
 public static void main(String[] args)throws Exception{
  File a=new File("docs/art-studies/tug-model-v7"),b=new File("docs/art-studies/short-teacher-tug-v1");
  for(String map:new String[]{"normal-height","material","occlusion"}){
   BufferedImage x=ImageIO.read(new File(a,map+"-64.png")),y=ImageIO.read(new File(b,map+"-64.png"));
   for(int j=0;j<x.getHeight();j++)for(int i=0;i<x.getWidth();i++)if(x.getRGB(i,j)!=y.getRGB(i,j))throw new AssertionError("Geometry/material registration changed: "+map);
  }
  BufferedImage x=ImageIO.read(new File(a,"albedo-64.png")),y=ImageIO.read(new File(b,"albedo-64.png"));int ivory=0,green=0;
  WatercraftModelCatalog.Recipe recipe=WatercraftModelCatalog.load(new File("models/watercraft/hero-tug.properties"));WatercraftMesh mesh=WatercraftModelCatalog.build(recipe);
  TugModelStudy player=new TugModelStudy(mesh,recipe.heightScale,false),teacher=new TugModelStudy(mesh,recipe.heightScale,true);
  for(int paint:new int[]{0xc6c6b4,0xcac9ba})for(int z=0;z<60;z++)for(int xx=-50;xx<50;xx++){if(player.color(paint,xx,0,z,0,0,1)!=teacher.color(paint,xx,0,z,0,0,1))throw new AssertionError("Ivory material changed");ivory++;}
  for(int j=0;j<x.getHeight();j++)for(int i=0;i<x.getWidth();i++){
   int old=x.getRGB(i,j),now=y.getRGB(i,j);if((old>>>24)!=(now>>>24))throw new AssertionError("Silhouette changed");
   if(old!=now && ((now>>8)&255)>((now>>16)&255))green++;
  }
  if(ivory<10000 || green<10000)throw new AssertionError("Missing protected whites or green panels");
  System.out.println("PASS: all 64 instructor poses retain geometry/maps, "+ivory+" ivory material samples unchanged; "+green+" authored green pixels");
 }
}
