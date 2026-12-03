package com.bargeboss.game;
import java.io.*;import java.nio.file.*;import java.util.*;
/** Repeatable offline geometry/fixture/projection checks for the separate long tug. */
public final class LongHarborTugCheck {
    static void need(boolean b,String message){if(!b)throw new AssertionError(message);}
    static double segment(double[] p,double[] a,double[] b){double n=0,d=0;for(int k=0;k<3;k++){n+=(p[k]-a[k])*(b[k]-a[k]);d+=(b[k]-a[k])*(b[k]-a[k]);}double t=d==0?0:Math.max(0,Math.min(1,n/d)),distance=0;for(int k=0;k<3;k++){double q=p[k]-a[k]-t*(b[k]-a[k]);distance+=q*q;}return distance;}
    static double triangle(double[] p,double[] a,double[] b,double[] c){double[] u={b[0]-a[0],b[1]-a[1],b[2]-a[2]},v={c[0]-a[0],c[1]-a[1],c[2]-a[2]},w={p[0]-a[0],p[1]-a[1],p[2]-a[2]};double uu=0,vv=0,uv=0,wu=0,wv=0;for(int k=0;k<3;k++){uu+=u[k]*u[k];vv+=v[k]*v[k];uv+=u[k]*v[k];wu+=w[k]*u[k];wv+=w[k]*v[k];}double det=uu*vv-uv*uv;if(det>1e-15){double s=(wu*vv-wv*uv)/det,t=(wv*uu-wu*uv)/det;if(s>=0&&t>=0&&s+t<=1){double d=0;for(int k=0;k<3;k++){double q=w[k]-s*u[k]-t*v[k];d+=q*q;}return d;}}return Math.min(segment(p,a,b),Math.min(segment(p,b,c),segment(p,c,a)));}
    public static void main(String[] args)throws Exception{
        WatercraftMesh mesh=WatercraftModelCatalog.build(WatercraftModelCatalog.load(new File("models/watercraft/long-harbor-tug.properties")));LongHarborTugStudy.checkMesh(mesh);need(mesh.anchors.size()==50,"Anchor inventory");
        Set<String> ids=new HashSet<String>();for(WatercraftMesh.Anchor a:mesh.anchors)ids.add(a.id);
        for(String id:new String[]{"stack.port","stack.starboard","light.navigation.port","light.navigation.starboard","light.mast","light.roof.work","tow.stern","contact.bow","mooring.port.stern","mooring.starboard.bow"})need(ids.contains(id),"Missing fixture "+id);
        double minX=1e9,maxX=-1e9,minY=1e9,maxY=-1e9;for(WatercraftMesh.Face f:mesh.faces)for(double[] p:f.xyz){for(double q:p)need(Double.isFinite(q),"Invalid vertex");minX=Math.min(minX,p[0]);maxX=Math.max(maxX,p[0]);minY=Math.min(minY,p[1]);maxY=Math.max(maxY,p[1]);}
        need(maxX-minX>145&&maxX-minX<155,"Hull plus fender length");need(maxY-minY>40&&maxY-minY<49,"Beam plus fenders");
        for(WatercraftMesh.Anchor a:mesh.anchors)if(a.kind.equals("light")||a.kind.equals("mooring")||a.kind.equals("smokestack")){
            double closest=Double.POSITIVE_INFINITY;double[] p={a.x,a.y,a.z};for(WatercraftMesh.Face f:mesh.faces)for(int i=1;i<f.xyz.length-1;i++)closest=Math.min(closest,triangle(p,f.xyz[0],f.xyz[i],f.xyz[i+1]));need(closest<=(a.radius+.1)*(a.radius+.1),"Detached anchor "+a.id);
        }
        File file=new File("build/long-harbor-tug/check-anchors.csv");file.getParentFile().mkdirs();WatercraftModelCatalog.projectAnchors(mesh,file,64,LongHarborTugModels.SPAN);List<String> rows=Files.readAllLines(file.toPath());need(rows.size()==3201,"Heading registration count");
        for(int h=0;h<64;h++)for(int i=0;i<50;i++){WatercraftMesh.Anchor a=mesh.anchors.get(i);String[] row=rows.get(1+h*50+i).split(","),back=rows.get(1+((h+32)%64)*50+i).split(",");double u=Double.parseDouble(row[11]),v=Double.parseDouble(row[12]);need(Integer.parseInt(row[0])==h&&row[1].equals(a.id),"Identity drift");need(u>0&&u<1&&v>0&&v<1,"Out of frame "+a.id);double angle=h*Math.PI/32,rx=a.x*Math.cos(angle)-a.y*Math.sin(angle),ry=a.x*Math.sin(angle)+a.y*Math.cos(angle);double factor=WatercraftCamera.factor(ry*WatercraftCamera.HEIGHT+a.z*WatercraftCamera.DEPTH,WatercraftCamera.DISTANCE);need(Math.abs(u-(.5+rx/LongHarborTugModels.SPAN*factor))<1e-7,"Perspective registration drift");}
        System.out.println("Long harbor tug: 145-unit hull, bounded geometry, 50 stable fixture IDs, mesh proximity and 3200 registered heading records pass");
    }
}
