package com.bargeboss.game;
import java.io.*;
import java.nio.file.*;
import java.util.*;

/** Model recipe and attachment invariants, independent of rendered pixel similarity. */
public final class WatercraftCatalogCheck {
    static void require(boolean value,String message){if(!value)throw new AssertionError(message);}
    static double distance(double[] p,double[] a,double[] b){double t=0,den=0;for(int k=0;k<3;k++){t+=(p[k]-a[k])*(b[k]-a[k]);den+=(b[k]-a[k])*(b[k]-a[k]);}t=den==0?0:Math.max(0,Math.min(1,t/den));double d=0;for(int k=0;k<3;k++){double v=p[k]-a[k]-t*(b[k]-a[k]);d+=v*v;}return d;}
    static double faceDistance(double[] p,double[] a,double[] b,double[] c){
        double[] u={b[0]-a[0],b[1]-a[1],b[2]-a[2]},v={c[0]-a[0],c[1]-a[1],c[2]-a[2]},w={p[0]-a[0],p[1]-a[1],p[2]-a[2]};
        double uu=0,vv=0,uv=0,wu=0,wv=0;for(int k=0;k<3;k++){uu+=u[k]*u[k];vv+=v[k]*v[k];uv+=u[k]*v[k];wu+=w[k]*u[k];wv+=w[k]*v[k];}
        double det=uu*vv-uv*uv;if(det>1e-15){double s=(wu*vv-wv*uv)/det,t=(wv*uu-wu*uv)/det;if(s>=0&&t>=0&&s+t<=1){double d=0;for(int k=0;k<3;k++){double q=w[k]-s*u[k]-t*v[k];d+=q*q;}return d;}}
        return Math.min(distance(p,a,b),Math.min(distance(p,b,c),distance(p,c,a)));
    }
    static void validate(WatercraftMesh mesh){
        Set<String> ids=new HashSet<String>();
        for(WatercraftMesh.Anchor a:mesh.anchors){require(ids.add(a.id),"Duplicate identity");require(Double.isFinite(a.x+a.y+a.z+a.radius),"Non-finite anchor");double len=Math.sqrt(a.nx*a.nx+a.ny*a.ny+a.nz*a.nz);require(Math.abs(len-1)<1e-6,"Normal "+a.id);
            if(a.kind.equals("light")||a.kind.equals("mooring")){
                double d=Double.POSITIVE_INFINITY;double[] p={a.x,a.y,a.z};
                for(WatercraftMesh.Face f:mesh.faces)for(int i=1;i<f.xyz.length-1;i++)d=Math.min(d,faceDistance(p,f.xyz[0],f.xyz[i],f.xyz[i+1]));
                require(d<=(a.radius+.1)*(a.radius+.1),"Detached fixture anchor "+a.id+" distance "+Math.sqrt(d));
            }
        }
    }
    public static void main(String[] args)throws Exception{
        WatercraftModelCatalog.Recipe standard=WatercraftModelCatalog.load(new File("models/watercraft/barge-standard.properties")),longSpec=WatercraftModelCatalog.load(new File("models/watercraft/barge-long.properties")),tugSpec=WatercraftModelCatalog.load(new File("models/watercraft/hero-tug.properties"));
        WatercraftMesh barge=WatercraftModelCatalog.build(standard),longBarge=WatercraftModelCatalog.build(longSpec),wide=WatercraftModelCatalog.build(new WatercraftModelCatalog.Recipe("barge",110,45,1)),tug=WatercraftModelCatalog.build(tugSpec);
        for(WatercraftMesh m:new WatercraftMesh[]{barge,longBarge,wide,tug})validate(m);
        require(barge.anchors.size()==32&&longBarge.anchors.size()==32,"Barge anchor inventory");
        for(int i=0;i<barge.anchors.size();i++){WatercraftMesh.Anchor a=barge.anchors.get(i),b=longBarge.anchors.get(i);require(a.id.equals(b.id)&&a.radius==b.radius&&a.z==b.z,"Parametric fitting identity/size changed");require(Math.abs(b.x-longSpec.x(a.x))<1e-9,"Anchor not transformed with hull");}
        Set<String> tugIds=new HashSet<String>();for(WatercraftMesh.Anchor a:tug.anchors)tugIds.add(a.id);
        for(String line:Files.readAllLines(Paths.get("docs/art-studies/tug-isometric-v5-64-guide-anchors.csv")))if(line.startsWith("0,"))require(tugIds.contains(line.split(",")[1]),"Lost original tug anchor "+line);
        // Moving the cabin carries only its own fixtures; hull lamps and cleats stay fixed.
        Map<String,String[]> previous=new HashMap<String,String[]>();
        for(String line:Files.readAllLines(Paths.get("docs/art-studies/tug-model-v1/model-anchors.csv"))){String[] row=line.split(",");previous.put(row[0],row);}
        for(WatercraftMesh.Anchor a:tug.anchors)if(a.kind.equals("light")||a.kind.equals("mooring")||a.id.equals("stack.main")){
            String[] row=previous.get(a.id);require(row!=null,"Lost fixture identity "+a.id);
            double forward=a.id.equals("stack.main")||a.id.equals("light.mast")||a.id.equals("light.roof.work")||a.id.startsWith("light.cabin.")||a.id.startsWith("light.window.")?WatercraftModels.TUG_CABIN_FORWARD:0;
            double raised=a.id.equals("light.mast")?.24:a.id.equals("light.bow.port")||a.id.equals("light.bow.starboard")||a.id.equals("light.stern")?3.84:0;
            double inward=a.id.startsWith("light.cabin.")||a.id.startsWith("light.window.")?-Math.signum(a.y):0;
            require(Math.abs(a.x-Double.parseDouble(row[3])-forward)<1e-6&&Math.abs(a.y-Double.parseDouble(row[4])-inward)<1e-6&&Math.abs(a.z-Double.parseDouble(row[5])-raised)<1e-6,"Fixture registration drift "+a.id);
        }
        int lights=0,tires=0,cleats=0;for(WatercraftMesh.Anchor a:tug.anchors){if(a.kind.equals("light"))lights++;if(a.kind.equals("tire"))tires++;if(a.kind.equals("mooring"))cleats++;}
        require(lights==15&&tires==10&&cleats==4,"Tug fixture inventory");
        File registration=new File("build/materials/catalog-registration-check.csv");
        WatercraftModelCatalog.projectAnchors(tug,registration,64,100/.78);
        List<String> projected=Files.readAllLines(registration.toPath());
        require(projected.size()==1+64*tug.anchors.size(),"Missing heading registration");
        for(int h=0;h<64;h++)for(int i=0;i<tug.anchors.size();i++){
            WatercraftMesh.Anchor a=tug.anchors.get(i);String[] row=projected.get(1+h*tug.anchors.size()+i).split(",");
            require(Integer.parseInt(row[0])==h&&row[1].equals(a.id),"Heading attachment identity changed");
            double u=Double.parseDouble(row[11]),v=Double.parseDouble(row[12]);
            require(u>0&&u<1&&v>0&&v<1,"Attachment outside frame "+a.id);
            double angle=h*Math.PI/32,rx=a.x*Math.cos(angle)-a.y*Math.sin(angle),ry=a.x*Math.sin(angle)+a.y*Math.cos(angle);
            double depth=ry*Math.sqrt(2.0/3)+a.z/Math.sqrt(3),factor=600/(600-depth);
            require(Math.abs(u-(.5+rx/(100/.78)*factor))<1e-7,"Perspective horizontal registration drift");
            require(Math.abs(v-(.72+(ry/Math.sqrt(3)-a.z*Math.sqrt(2.0/3))/(100/.78)*factor))<1e-7,"Perspective height registration drift");
        }
        boolean rejected=false;try{new WatercraftModelCatalog.Recipe("barge",Double.NaN,35,1);}catch(IllegalArgumentException ok){rejected=true;}require(rejected,"Invalid recipe accepted");
        System.out.println("Standard/long/wide barge recipes and tug: stable fixture IDs, rigid attachment radii, transformed registration, fixture-to-mesh proximity; tug15 lights/10 tires/4 cleats");
    }
}
