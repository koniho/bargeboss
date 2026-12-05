package com.bargeboss.game;

import java.util.*;

/** Offline deterministic hemisphere occlusion against the actual triangle mesh. */
final class WatercraftOcclusion {
    private static final int SAMPLES=48,MAX_CACHE=500000;
    private static final double REACH=8,BIAS=.12;
    private static final class Triangle {
        final double[] a,e,f,lo=new double[3],hi=new double[3];
        Triangle(double[] a,double[] b,double[] c){this.a=a;e=new double[3];f=new double[3];for(int k=0;k<3;k++){e[k]=b[k]-a[k];f[k]=c[k]-a[k];lo[k]=Math.min(a[k],Math.min(b[k],c[k]));hi[k]=Math.max(a[k],Math.max(b[k],c[k]));}}
        boolean hit(double x,double y,double z,double dx,double dy,double dz){
            double px=dy*f[2]-dz*f[1],py=dz*f[0]-dx*f[2],pz=dx*f[1]-dy*f[0],det=e[0]*px+e[1]*py+e[2]*pz;
            if(Math.abs(det)<1e-10)return false;double inv=1/det,tx=x-a[0],ty=y-a[1],tz=z-a[2],u=(tx*px+ty*py+tz*pz)*inv;if(u<0||u>1)return false;
            double qx=ty*e[2]-tz*e[1],qy=tz*e[0]-tx*e[2],qz=tx*e[1]-ty*e[0],v=(dx*qx+dy*qy+dz*qz)*inv;if(v<0||u+v>1)return false;
            double t=(f[0]*qx+f[1]*qy+f[2]*qz)*inv;return t>1e-5&&t<REACH;
        }
    }
    private static final class Node {
        final double[] lo={Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY,Double.POSITIVE_INFINITY},hi={Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY,Double.NEGATIVE_INFINITY};
        final int from,to;Node left,right;
        Node(Triangle[] triangles,int from,int to){this.from=from;this.to=to;for(int i=from;i<to;i++)for(int k=0;k<3;k++){lo[k]=Math.min(lo[k],triangles[i].lo[k]);hi[k]=Math.max(hi[k],triangles[i].hi[k]);}
            if(to-from>10){int axis=0;for(int k=1;k<3;k++)if(hi[k]-lo[k]>hi[axis]-lo[axis])axis=k;final int split=axis;Arrays.sort(triangles,from,to,Comparator.comparingDouble(t->t.lo[split]+t.hi[split]));int mid=(from+to)/2;left=new Node(triangles,from,mid);right=new Node(triangles,mid,to);}
        }
        boolean hit(Triangle[] triangles,double x,double y,double z,double dx,double dy,double dz){
            double near=0,far=REACH;
            for(int k=0;k<3;k++){double o=k==0?x:k==1?y:z,d=k==0?dx:k==1?dy:dz;
                if(Math.abs(d)<1e-12){if(o<lo[k]||o>hi[k])return false;continue;}
                double a=(lo[k]-o)/d,b=(hi[k]-o)/d;near=Math.max(near,Math.min(a,b));far=Math.min(far,Math.max(a,b));if(near>far)return false;
            }
            if(left!=null)return left.hit(triangles,x,y,z,dx,dy,dz)||right.hit(triangles,x,y,z,dx,dy,dz);
            for(int i=from;i<to;i++)if(triangles[i].hit(x,y,z,dx,dy,dz))return true;return false;
        }
    }
    private final Triangle[] triangles;private final Node root;
    private final HashMap<Long,Double> cache=new HashMap<Long,Double>();
    WatercraftOcclusion(WatercraftMesh mesh){ArrayList<Triangle> ts=new ArrayList<Triangle>();for(WatercraftMesh.Face f:mesh.faces)for(int i=1;i<f.xyz.length-1;i++)ts.add(new Triangle(f.xyz[0],f.xyz[i],f.xyz[i+1]));triangles=ts.toArray(new Triangle[0]);root=new Node(triangles,0,triangles.length);}
    double sample(int source,double x,double y,double z,double[] n){
        // Quantized object-space reuse, bounded and confined to offline export.
        long key=(Math.round(x*6)+1024)&2047;key=key<<10|((Math.round(y*6)+512)&1023);key=key<<10|((Math.round(z*6)+128)&1023);
        for(int k=0;k<3;k++)key=key<<5|((Math.round(n[k]*12)+16)&31);
        key=key*31+source;
        Double cached=cache.get(key);if(cached!=null)return cached;
        double value=uncached(x,y,z,n);if(cache.size()<MAX_CACHE)cache.put(key,value);return value;
    }
    double uncached(double x,double y,double z,double[] n){
        double tx=Math.abs(n[2])<.9?-n[1]:0,ty=Math.abs(n[2])<.9?n[0]:n[2],tz=Math.abs(n[2])<.9?0:-n[1];double len=Math.sqrt(tx*tx+ty*ty+tz*tz);tx/=len;ty/=len;tz/=len;
        double bx=n[1]*tz-n[2]*ty,by=n[2]*tx-n[0]*tz,bz=n[0]*ty-n[1]*tx;int blocked=0;
        for(int i=0;i<SAMPLES;i++){
            double radius=Math.sqrt((i+.5)/SAMPLES),angle=i*2.399963229728653,cos=Math.cos(angle)*radius,sin=Math.sin(angle)*radius,up=Math.sqrt(1-radius*radius);
            double dx=tx*cos+bx*sin+n[0]*up,dy=ty*cos+by*sin+n[1]*up,dz=tz*cos+bz*sin+n[2]*up;
            if(root.hit(triangles,x+n[0]*BIAS,y+n[1]*BIAS,z+n[2]*BIAS,dx,dy,dz))blocked++;
        }
        return 1-blocked/(double)SAMPLES;
    }
    public static void main(String[] args){
        WatercraftMesh m=new WatercraftMesh();m.face(new double[][]{{-20,-20,0},{20,-20,0},{20,20,0},{-20,20,0}},0);
        double open=new WatercraftOcclusion(m).uncached(0,0,0,new double[]{0,0,1});
        m.face(new double[][]{{-20,-20,2},{20,-20,2},{20,20,2},{-20,20,2}},0);
        WatercraftOcclusion bounded=new WatercraftOcclusion(m);
        double covered=bounded.sample(0,0,0,0,new double[]{0,0,1});
        double elevated=bounded.sample(0,0,0,256.0/6,new double[]{0,0,1});
        if(elevated!=1)throw new AssertionError("Tall fixture AO cache alias");
        if(open!=1||covered>.15)throw new AssertionError("AO plane/occluder response "+open+" / "+covered);
        System.out.println("Geometry AO: open plane="+open+", overhead occluder="+covered+"; deterministic 48-ray hemisphere");
    }
}
