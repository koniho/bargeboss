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
            b.materialPolygon(node,0xff798583,SurfaceMaterial.STONE,cliff);
            b.materialPolygon(node,0xff8a9289,SurfaceMaterial.STONE,shelf);
            // Broken mineral seams stay on the sloping rock face, not screen space.
            if(j%3==id%3){
                float[] seam=new float[12];
                float[] along={.24f,.29f,.49f,.43f},across={.13f,.13f,.85f,.85f};
                for(int v=0;v<4;v++){
                    float t=along[v],u=across[v],shrink=1-(1-inset)*u;
                    seam[v*3]=(ax+(bx-ax)*t)*shrink;
                    seam[v*3+1]=(ay+(by-ay)*t)*shrink;
                    seam[v*3+2]=low+(z-low)*u+.015f;
                }
                b.materialPolygon(node,0xff7e8880,SurfaceMaterial.STONE,seam);
            }
            surfaces.add(cliff);surfaces.add(shelf);
            grass[j*3]=ax*inset;grass[j*3+1]=ay*inset;grass[j*3+2]=z;
        }
        b.materialPolygon(node,0xff586b54,TerrainPreset.GRASS.material,grass);surfaces.add(grass);surface=surfaces.toArray(new float[surfaces.size()][]);
        // Sparse, irregular lichen and grass grain. All marks are retained geometry:
        // no per-frame noise, new textures, or changes to the solid-shore contour.
        for(int j=0;j<18;j++){
            double angle=id*.73+j*2.399963;
            float reach=r*(.17f+(j%5)*.105f),px=(float)StrictMath.cos(angle)*reach,py=(float)StrictMath.sin(angle)*reach;
            float w=r*(j%4==0?.065f:.027f),h=w*(.45f+(j%3)*.19f);
            int color=j%4==0?0xff68765b:j%3==0?0xff4e624c:0xff5f7054;
            b.polygon(node,color,px-w,py-h*.2f,z+.03f,px-w*.3f,py-h,z+.03f,
                    px+w*.72f,py-h*.57f,z+.03f,px+w,py+h*.3f,z+.03f,
                    px+w*.15f,py+h,z+.03f,px-w*.8f,py+h*.65f,z+.03f);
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
