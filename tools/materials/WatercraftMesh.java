package com.bargeboss.game;

import java.util.ArrayList;
import java.util.List;

/** Offline material-authoring geometry; never used by simulation or native hosts. */
public final class WatercraftMesh {
    public static final class Face {
        public final double[][] xyz;
        public final int color;
        Face(double[][] p,int c){xyz=new double[p.length][];for(int i=0;i<p.length;i++)xyz[i]=p[i].clone();color=c;}
    }
    public static final class Anchor {
        public final String id,kind,parent;public final double x,y,z,nx,ny,nz,radius;
        public Anchor(String id,String kind,String parent,double x,double y,double z,double nx,double ny,double nz,double radius){this.id=id;this.kind=kind;this.parent=parent;this.x=x;this.y=y;this.z=z;this.nx=nx;this.ny=ny;this.nz=nz;this.radius=radius;}
    }
    public final List<Anchor> anchors=new ArrayList<Anchor>();
    public void anchor(String id,String kind,double x,double y,double z,double nx,double ny,double nz,double radius){
        for(Anchor a:anchors)if(a.id.equals(id))throw new IllegalArgumentException("Duplicate anchor "+id);
        anchors.add(new Anchor(id,kind,"hull",x,y,z,nx,ny,nz,radius));
    }
    public final List<Face> faces=new ArrayList<Face>();
    public void face(double[][] vertices,int color){faces.add(new Face(vertices,color));}
}
