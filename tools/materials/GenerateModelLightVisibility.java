package com.bargeboss.game;
import java.io.*;import java.util.*;
/** Offline camera rays against the same rigid model used for all64 sprite poses. */
public final class GenerateModelLightVisibility {
 static boolean hit(double[] o,double[] d,double[] a,double[] b,double[] c,double min,double max){
  double[] e={b[0]-a[0],b[1]-a[1],b[2]-a[2]},f={c[0]-a[0],c[1]-a[1],c[2]-a[2]};
  double[] p={d[1]*f[2]-d[2]*f[1],d[2]*f[0]-d[0]*f[2],d[0]*f[1]-d[1]*f[0]};
  double det=e[0]*p[0]+e[1]*p[1]+e[2]*p[2];if(Math.abs(det)<1e-9)return false;
  double[] t={o[0]-a[0],o[1]-a[1],o[2]-a[2]};double u=(t[0]*p[0]+t[1]*p[1]+t[2]*p[2])/det;if(u<0||u>1)return false;
  double[] q={t[1]*e[2]-t[2]*e[1],t[2]*e[0]-t[0]*e[2],t[0]*e[1]-t[1]*e[0]};
  double v=(d[0]*q[0]+d[1]*q[1]+d[2]*q[2])/det;if(v<0||u+v>1)return false;
  double distance=(f[0]*q[0]+f[1]*q[1]+f[2]*q[2])/det;return distance>min&&distance<max;
 }
 public static void main(String[] args)throws Exception{
  if(!hit(new double[]{0,0,0},new double[]{0,0,1},new double[]{-1,-1,5},new double[]{1,-1,5},new double[]{0,1,5},1,10))throw new AssertionError("Ray misses opaque wall");
  if(hit(new double[]{0,0,0},new double[]{0,0,-1},new double[]{-1,-1,5},new double[]{1,-1,5},new double[]{0,1,5},1,10))throw new AssertionError("Wall behind camera blocks light");
  boolean compact=Arrays.asList(args).contains("--short");
  String className=compact?"ShortTugLightVisibility":"ModelLightVisibility";
  WatercraftMesh m=WatercraftModelCatalog.build(WatercraftModelCatalog.load(new File(compact?"models/watercraft/hero-tug.properties":"models/watercraft/long-harbor-tug.properties")));
  String[] ids=compact?new String[]{"light.mast","light.bow.port","light.bow.starboard"}:new String[]{"light.mast","light.bridge.port","light.bridge.starboard"};
  StringBuilder out=new StringBuilder("package com.bargeboss.game;\n/** Generated camera-ray visibility; opaque model geometry,64 headings. */\nfinal class "+className+" {\nstatic final boolean[][] V={\n");
  for(String id:ids){WatercraftMesh.Anchor lamp=null;for(WatercraftMesh.Anchor a:m.anchors)if(a.id.equals(id))lamp=a;if(lamp==null)throw new AssertionError(id);
   out.append("{");int visible=0;
   for(int h=0;h<64;h++){
    double angle=h*Math.PI/32,eyeY=WatercraftCamera.DISTANCE*WatercraftCamera.HEIGHT,eyeZ=WatercraftCamera.DISTANCE*WatercraftCamera.DEPTH;
    double[] origin={lamp.x,lamp.y,lamp.z},dir={Math.sin(angle)*eyeY-lamp.x,Math.cos(angle)*eyeY-lamp.y,eyeZ-lamp.z};
    double len=Math.sqrt(dir[0]*dir[0]+dir[1]*dir[1]+dir[2]*dir[2]);for(int k=0;k<3;k++)dir[k]/=len;
    boolean blocked=false;
    for(WatercraftMesh.Face f:m.faces){if(f.color==0x52747b)continue;for(int i=1;i<f.xyz.length-1;i++)if(hit(origin,dir,f.xyz[0],f.xyz[i],f.xyz[i+1],lamp.radius*2,len)){blocked=true;break;}if(blocked)break;}
    if(h>0)out.append(',');out.append(!blocked);if(!blocked)visible++;
   }out.append("},\n");System.out.println(id+": "+visible+" visible / "+(64-visible)+" occluded headings");
  }out.append("};}\n");File target=new File("core/com/bargeboss/game/"+className+".java");
  if(Arrays.asList(args).contains("--check")){if(!new String(java.nio.file.Files.readAllBytes(target.toPath()),"UTF-8").equals(out.toString()))throw new AssertionError("Stale light visibility; regenerate from model");}
  else try(PrintWriter p=new PrintWriter(target,"UTF-8")){p.print(out);}
 }
}
