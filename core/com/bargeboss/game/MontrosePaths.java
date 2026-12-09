package com.bargeboss.game;

/** Prepared Montrose road ribbons; shared geometry and bounded terrain-cache painting. */
final class MontrosePaths {
    private MontrosePaths(){}
    private static void patch(Painter p,float[] q,int color,float l,float t,float r,float b){q=PolygonWater.rectangle(q,l,t,r,b);if(q.length>=6)p.poly(q,p.lighting().scenery(color));}
    static float[][] edges(float[] points,float width){int segments=points.length/2-1,count=segments*12+1;float[] center=new float[count*2];
        for(int k=0;k<count;k++){int segment=Math.min(segments-1,k/12);float u=(k-segment*12)/12f;int a=Math.max(0,segment-1)*2,b=segment*2,c=b+2,d=Math.min(points.length-2,b+4);
            for(int axis=0;axis<2;axis++){float p0=points[a+axis],p1=points[b+axis],p2=points[c+axis],p3=points[d+axis];
                float value=.5f*((2*p1)+(-p0+p2)*u+(2*p0-5*p1+4*p2-p3)*u*u+(-p0+3*p1-3*p2+p3)*u*u*u);
                center[k*2+axis]=axis==0?MontroseHarbor.mapX(value):MontroseHarbor.mapY(value);
            }
        }
        float[][] edge=new float[2][count*2];for(int k=0;k<count;k++){int before=Math.max(0,k-1)*2,after=Math.min(count-1,k+1)*2;float dx=center[after]-center[before],dy=center[after+1]-center[before+1],length=Physics.length(dx,dy);
            for(int side=0;side<2;side++){float w=(side==0?1:-1)*width*.5f;edge[side][k*2]=center[k*2]-dy/length*w;edge[side][k*2+1]=center[k*2+1]+dx/length*w;}
        }return edge;
    }
    static void draw(Painter p,float[][] edges,float l,float t,float r,float b){float[] a=edges[0],z=edges[1];
        for(int i=0;i<a.length-2;i+=2){int j=i+2;float ax=(a[j]-a[i])*.035f,ay=(a[j+1]-a[i+1])*.035f,zx=(z[j]-z[i])*.035f,zy=(z[j+1]-z[i+1])*.035f;
            patch(p,new float[]{a[i]-ax,a[i+1]-ay,a[j]+ax,a[j+1]+ay,z[j]+zx,z[j+1]+zy,z[i]-zx,z[i+1]-zy},0xff646969,l,t,r,b);
            for(int side=0;side<2;side++){float[] edge=edges[side],other=edges[1-side];
                patch(p,new float[]{edge[i],edge[i+1],edge[j],edge[j+1],edge[j]+(other[j]-edge[j])*.035f,edge[j+1]+(other[j+1]-edge[j+1])*.035f,edge[i]+(other[i]-edge[i])*.035f,edge[i+1]+(other[i+1]-edge[i+1])*.035f},0xff92938a,l,t,r,b);
            }
        }
    }
}
