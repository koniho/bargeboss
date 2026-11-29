package com.bargeboss.game;

/** Fixed granite/moss mesh. Its exact outer vertices also own the solid-shore mask. */
final class IslandTerrain {
    final float x,y,r;final float[] rim;final ArticulatedModel model;final float[][] surface;
    IslandTerrain(int id,float x,float y,float r){
        this.x=x;this.y=y;this.r=r;
        float[] outline=IslandGroundContours.POINTS[id%4];float[] raw=new float[outline.length];
        float size=r*2*384/360;
        for(int k=0;k<raw.length;k+=2){float sx=(outline[k]-.5f)*size,sy=(outline[k+1]-.5f)*size*2/3;
            raw[k]=(sx-sy/RiverCamera.DEPTH)/(2*RiverCamera.Q);raw[k+1]=(sx+sy/RiverCamera.DEPTH)/(2*RiverCamera.Q);}
        rim=hull(raw);java.util.ArrayList<float[]> surfaces=new java.util.ArrayList<float[]>();
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();int node=b.node("island-granite-"+id,-1,x,y,0,0,0);
        float z=IslandArt.TOP/ArticulatedModel.Z_SCALE;
        float low=IslandArt.RIM/ArticulatedModel.Z_SCALE,inset=.83f;
        float[] grass=new float[rim.length/2*3];
        for(int k=0;k<rim.length;k+=2){int next=(k+2)%rim.length,j=k/2;
            float ax=rim[k],ay=rim[k+1],bx=rim[next],by=rim[next+1];
            float[] cliff={ax,ay,0,bx,by,0,bx,by,low,ax,ay,low};
            float[] shelf={ax,ay,low,bx,by,low,bx*inset,by*inset,z,ax*inset,ay*inset,z};
            b.materialPolygon(node,0xff798583,SurfaceMaterial.CONCRETE,cliff);
            b.materialPolygon(node,0xff8a9289,SurfaceMaterial.CONCRETE,shelf);
            surfaces.add(cliff);surfaces.add(shelf);
            grass[j*3]=ax*inset;grass[j*3+1]=ay*inset;grass[j*3+2]=z;
        }
        b.polygon(node,0xff586b54,grass);surfaces.add(grass);surface=surfaces.toArray(new float[surfaces.size()][]);
        // Sparse angular moss patches break up broad flat areas.
        for(int j=0;j<3;j++){
            double angle=(id*.7+j*2.1);float px=(float)StrictMath.cos(angle)*r*.45f,py=(float)StrictMath.sin(angle)*r*.45f,w=r*.13f;
            b.polygon(node,j%2==0?0xff60715a:0xff52664f,px-w,py-w*.5f,z+.03f,px+w*.8f,py-w*.8f,z+.03f,px+w,py+w*.5f,z+.03f,px-w*.6f,py+w*.7f,z+.03f);
        }
        model=b.build();model.prepare(model.pose(0));
    }
    /** Convex granite shelves remove the painted contour's tiny scallops and radial seams. */
    private static float[] hull(float[] q){
        java.util.ArrayList<float[]> pts=new java.util.ArrayList<float[]>();for(int i=0;i<q.length;i+=2)pts.add(new float[]{q[i],q[i+1]});
        java.util.Collections.sort(pts,new java.util.Comparator<float[]>(){public int compare(float[] a,float[] b){int c=Float.compare(a[0],b[0]);return c!=0?c:Float.compare(a[1],b[1]);}});
        java.util.ArrayList<float[]> out=new java.util.ArrayList<float[]>();
        for(float[] p:pts){while(out.size()>1 && turn(out.get(out.size()-2),out.get(out.size()-1),p)<=0)out.remove(out.size()-1);out.add(p);}
        int lower=out.size();for(int i=pts.size()-2;i>=0;i--){float[] p=pts.get(i);while(out.size()>lower && turn(out.get(out.size()-2),out.get(out.size()-1),p)<=0)out.remove(out.size()-1);out.add(p);}out.remove(out.size()-1);
        float[] result=new float[out.size()*2];for(int i=0;i<out.size();i++){result[i*2]=out.get(i)[0];result[i*2+1]=out.get(i)[1];}return result;
    }
    private static float turn(float[] a,float[] b,float[] c){return (b[0]-a[0])*(c[1]-a[1])-(b[1]-a[1])*(c[0]-a[0]);}
    void draw(Game g,Painter p){model.draw(g,p,model.pose(0));}
}
