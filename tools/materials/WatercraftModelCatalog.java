package com.bargeboss.game;
import java.io.*;
import java.util.*;

/** Reusable offline model recipes. Runtime actors remain owned by shared VehicleCatalog. */
public final class WatercraftModelCatalog {
    public static final class Recipe {
        public final String family;public final double length,beam,heightScale;
        public Recipe(String family,double length,double beam,double heightScale){
            if(!family.equals("barge")&&!family.equals("hero-tug")&&!family.equals("long-harbor-tug"))throw new IllegalArgumentException("Unknown watercraft family");
            if(!Double.isFinite(length)||!Double.isFinite(beam)||!Double.isFinite(heightScale))throw new IllegalArgumentException("Non-finite dimensions");
            if(family.equals("barge")&&(length<77.5||length>232.5||beam<35||beam>55||heightScale!=1))throw new IllegalArgumentException("Barge supported range: length77.5..232.5, beam35..55, heightScale1");
            if(family.equals("hero-tug")&&(length!=100||beam!=41||heightScale<.8||heightScale>1.3))throw new IllegalArgumentException("Tug hull fixed100x41; heightScale .8..1.3");
            if(family.equals("long-harbor-tug")&&(length!=145||beam!=40||heightScale!=1))throw new IllegalArgumentException("Long harbor tug fixed145x40; heightScale1");
            this.family=family;this.length=length;this.beam=beam;this.heightScale=heightScale;
        }
        /** Stretch the central hold, translating rigid bow/stern caps without stretching them. */
        public double x(double x){return Math.abs(x)<=31?x*(length-15.5)/62:x+Math.copySign((length-77.5)/2,x);}
        public double y(double y){return Math.abs(y)<=12?y*(beam-11)/24:y+Math.copySign((beam-35)/2,y);}
    }
    public static Recipe load(File file)throws IOException{
        Properties p=new Properties();try(InputStream in=new FileInputStream(file)){p.load(in);}
        return new Recipe(p.getProperty("family"),Double.parseDouble(p.getProperty("length")),Double.parseDouble(p.getProperty("beam")),Double.parseDouble(p.getProperty("heightScale","1")));
    }
    public static WatercraftMesh build(Recipe r){
        if(r.family.equals("long-harbor-tug"))return LongHarborTugModels.build();
        WatercraftMesh source=r.family.equals("barge")?WatercraftModels.barge():WatercraftModels.detailedTug(),out=new WatercraftMesh();
        for(WatercraftMesh.Face f:source.faces){
            double[][] v=new double[f.xyz.length][3];double mx=0,my=0;for(double[] p:f.xyz){mx+=p[0];my+=p[1];}mx/=f.xyz.length;my/=f.xyz.length;
            if(r.family.equals("hero-tug")){
                for(int i=0;i<v.length;i++){double[] p=f.xyz[i];v[i]=new double[]{p[0],p[1],f.color==0x24292b?5.6*r.heightScale+(p[2]-5.6):p[2]*r.heightScale};}
            }else{
                boolean tire=f.color==0x171f25;
                boolean fitting=f.color==0x313941||f.color==0x555b5b||f.color==0x343a3d||f.color==0x737774||f.color==0x363b3e||f.color==0xb99135;
                double cx=0,cy=0;
                if(tire){cx=mx < -35?-39:-27+18*Math.round((mx+27)/18);cy=mx < -35?Math.copySign(9,my):Math.copySign(18,my);}
                else if(fitting){cx=Math.abs(my)>8?(Math.abs(mx)>30?Math.copySign(33.8,mx):Math.copySign(18,mx)):-37;cy=Math.abs(my)>8?Math.copySign(Math.abs(mx)>30?12.5:16.3,my):0;}
                for(int i=0;i<v.length;i++){double[] p=f.xyz[i];v[i]=new double[]{tire||fitting?r.x(cx)+p[0]-cx:r.x(p[0]),tire||fitting?r.y(cy)+p[1]-cy:r.y(p[1]),p[2]};}
            }out.face(v,f.color);
        }
        for(WatercraftMesh.Anchor a:source.anchors){
            double x=a.x,y=a.y,z=a.z,nx=a.nx,ny=a.ny,nz=a.nz;
            if(r.family.equals("hero-tug")){z*=r.heightScale;nz/=r.heightScale;}
            else {x=r.x(x);y=r.y(y);}
            double n=Math.sqrt(nx*nx+ny*ny+nz*nz);out.anchor(a.id,a.kind,x,y,z,nx/n,ny/n,nz/n,a.radius);
        }
        return out;
    }
    public static void projectAnchors(WatercraftMesh mesh,File file,int headings,double span)throws IOException{
        projectAnchors(mesh,file,headings,span,WatercraftCamera.DISTANCE);
    }
    public static void projectAnchors(WatercraftMesh mesh,File file,int headings,double span,double cameraDistance)throws IOException{
        try(PrintWriter out=new PrintWriter(file,"UTF-8")){
            out.println("frame,id,kind,parent,x,y,z,nx,ny,nz,radius,u,v,visibility");
            for(int h=0;h<headings;h++)for(WatercraftMesh.Anchor a:mesh.anchors){double angle=h*Math.PI*2/headings,rx=a.x*Math.cos(angle)-a.y*Math.sin(angle),ry=a.x*Math.sin(angle)+a.y*Math.cos(angle);
                double perspective=WatercraftCamera.factor(ry*WatercraftCamera.HEIGHT+a.z*WatercraftCamera.DEPTH,cameraDistance);
                out.printf(Locale.ROOT,"%d,%s,%s,%s,%.7f,%.7f,%.7f,%.7f,%.7f,%.7f,%.7f,%.7f,%.7f,unverified%n",h,a.id,a.kind,a.parent,a.x,a.y,a.z,a.nx,a.ny,a.nz,a.radius,.5+rx/span*perspective,.72+(ry/Math.sqrt(3)-a.z*Math.sqrt(2.0/3))/span*perspective);
            }
        }
    }
    /** Portable editable geometry snapshot; Java recipes remain authoritative for materials. */
    public static void exportObj(WatercraftMesh mesh,File file)throws IOException{
        exportObj(mesh,file,null);
    }
    public static void exportObj(WatercraftMesh mesh,File file,BakeWatercraftMaterials.Surface surface)throws IOException{
        try(PrintWriter out=new PrintWriter(new File(file.getParentFile(),file.getName().replace(".obj","-anchors.csv")),"UTF-8")){
            out.println("id,kind,parent,x,y,z,nx,ny,nz,radius");
            for(WatercraftMesh.Anchor a:mesh.anchors)out.printf(Locale.ROOT,"%s,%s,%s,%.7f,%.7f,%.7f,%.7f,%.7f,%.7f,%.7f%n",a.id,a.kind,a.parent,a.x,a.y,a.z,a.nx,a.ny,a.nz,a.radius);
        }
        TreeSet<Integer> materials=new TreeSet<Integer>();for(WatercraftMesh.Face f:mesh.faces)materials.add(f.color);
        String mtl=file.getName().replace(".obj",".mtl");
        try(PrintWriter out=new PrintWriter(new File(file.getParentFile(),mtl),"UTF-8")){
            out.println("# Flat palette preview only. Object-space textures/AO are authored in Java.");
            for(int c:materials){out.printf(Locale.ROOT,"newmtl m%06x%nKd %.6f %.6f %.6f%n",c,((c>>16)&255)/255.0,((c>>8)&255)/255.0,(c&255)/255.0);if(surface!=null)out.printf(Locale.ROOT,"d %.6f%n",surface.opacity(c));}
        }
        try(PrintWriter out=new PrintWriter(file,"UTF-8")){
            out.println("# Barge Boss model: local XYZ, Z up. No bitmap-inferred geometry.");out.println("mtllib "+mtl);int vertex=1;
            for(WatercraftMesh.Face f:mesh.faces){out.printf(Locale.ROOT,"usemtl m%06x%n",f.color);for(double[] p:f.xyz)out.printf(Locale.ROOT,"v %.6f %.6f %.6f%n",p[0],p[1],p[2]);
                out.print("f");for(int i=0;i<f.xyz.length;i++)out.print(" "+(vertex+i));out.println();vertex+=f.xyz.length;
            }
        }
    }
    public static void main(String[] args)throws Exception{
        if(args.length!=2)throw new IllegalArgumentException("recipe.properties output.obj");Recipe r=load(new File(args[0]));WatercraftMesh mesh=build(r);exportObj(mesh,new File(args[1]));System.out.println(r.family+": "+r.length+" x "+r.beam+", "+mesh.faces.size()+" faces exported");
    }
}
