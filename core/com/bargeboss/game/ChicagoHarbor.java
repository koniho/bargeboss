package com.bargeboss.game;

import java.util.ArrayList;

/** Chicago harbor lock and lake piers, dressed after aerial reference: rows of lawn panels between
 * paved strips on the lock walls, the southeast guidewall and South Pier, trees among them,
 * gate-control cabins beside the sector gates and the fire station helipad. Shared Java only. */
final class ChicagoHarbor {
    private static final float U=ChicagoSurvey.UNITS_PER_METRE;
    /** Lines the lawn rows follow, {x,y,xx,yy}; each panel re-centres across the land it sits on.
     * South lock wall, guidewall, north lock wall (two runs) and South Pier. */
    private static final float[][] LAWN_LINES={{95,3330,108,3880},{110,3950,124,4620},{218,3340,230,3900},{226,3950,231,4080},{26,2700,90,3250}};
    /** Lines whose lawns carry trees (the north wall is open, as in the photos). */
    private static final boolean[] TREED={true,true,false,false,true};
    private static final float PANEL=6.5f*U,GAP=2.6f*U,MARGIN=1.2f*U;
    /** Lawn quads in world units. */
    static final float[][] LAWNS;
    /** Helipad paint on the river-mouth jetty: white frame and H, yellow touchdown ring. */
    static final float[][] PAD_WHITE,PAD_YELLOW;
    private static final float[][] TREE_AT;
    /** Trees, then four gate cabins. */
    static final int TREES,COUNT;
    static {
        ArrayList<float[]> lawns=new ArrayList<float[]>(),trees=new ArrayList<float[]>();
        for(int line=0;line<LAWN_LINES.length;line++){float[] l=LAWN_LINES[line];float dx=l[2]-l[0],dy=l[3]-l[1],len=Physics.length(dx,dy),ux=dx/len,uy=dy/len,nx=-uy,ny=ux;
            int k=0;
            for(float s=0;s+PANEL<=len;s+=PANEL+GAP,k++){float cx=l[0]+ux*(s+PANEL*.5f),cy=l[1]+uy*(s+PANEL*.5f);
                float hi=reach(cx,cy,nx,ny),lo=reach(cx,cy,-nx,-ny),width=hi+lo;if(width<7*U)continue;
                float shift=(hi-lo)*.5f,half=Math.min(2.6f*U,width*.5f-1.8f*U);cx+=nx*shift;cy+=ny*shift;
                float ax=ux*PANEL*.5f,ay=uy*PANEL*.5f,bx=nx*half,by=ny*half;
                float[] q={cx-ax-bx,cy-ay-by,cx+ax-bx,cy+ay-by,cx+ax+bx,cy+ay+by,cx-ax+bx,cy-ay+by};
                if(!clear(q,ux,uy,nx,ny))continue;
                lawns.add(q);
                if(TREED[line] && (k*5+line)%3==0)trees.add(new float[]{cx,cy,MontroseTree.seed(line,k)});
            }
        }
        LAWNS=lawns.toArray(new float[lawns.size()][]);TREE_AT=trees.toArray(new float[trees.size()][]);
        TREES=TREE_AT.length;COUNT=TREES+4;
        float px=-150,py=2672,h=7.5f*U,t=.45f*U;
        ArrayList<float[]> white=new ArrayList<float[]>();
        white.add(rect(px-h,py-h,px+h,py-h+t));white.add(rect(px-h,py+h-t,px+h,py+h));white.add(rect(px-h,py-h,px-h+t,py+h));white.add(rect(px+h-t,py-h,px+h,py+h));
        float a=h*.55f,b=h*.38f,w=.9f*U;
        white.add(rect(px-a,py-b,px+a,py-b+w));white.add(rect(px-a,py+b-w,px+a,py+b));white.add(rect(px-w*.5f,py-b,px+w*.5f,py+b));
        PAD_WHITE=white.toArray(new float[white.size()][]);
        ArrayList<float[]> ring=new ArrayList<float[]>();float rx=px+16*U,ry=py,r=5.5f*U;int sides=20;
        for(int i=0;i<sides;i++){double u=2*Math.PI*i/sides,v=2*Math.PI*(i+1)/sides;float c0=(float)StrictMath.cos(u),s0=(float)StrictMath.sin(u),c1=(float)StrictMath.cos(v),s1=(float)StrictMath.sin(v);
            ring.add(new float[]{rx+c0*r,ry+s0*r,rx+c1*r,ry+s1*r,rx+c1*(r-t),ry+s1*(r-t),rx+c0*(r-t),ry+s0*(r-t)});}
        PAD_YELLOW=ring.toArray(new float[ring.size()][]);
    }
    private static float[] rect(float x,float y,float xx,float yy){return new float[]{x,y,xx,y,xx,yy,x,yy};}
    private static boolean pier(float x,float y){return !ChicagoRiver.contains(x,y) && ChicagoRiver.riseAt(x,y)==ChicagoRiver.LAKE_RISE;}
    /** Distance from a point to the pier edge along a direction (capped). */
    private static float reach(float x,float y,float dx,float dy){float d=0;while(d<16*U && pier(x+dx*(d+1),y+dy*(d+1)))d+=1;return d;}
    /** All corners, pushed out by MARGIN, stay on pier deck and off building footprints. */
    private static boolean clear(float[] q,float ux,float uy,float nx,float ny){float cx=0,cy=0;for(int i=0;i<8;i+=2){cx+=q[i]*.25f;cy+=q[i+1]*.25f;}
        for(int i=0;i<8;i+=2){float ox=q[i]-cx,oy=q[i+1]-cy,su=Math.signum(ox*ux+oy*uy),sn=Math.signum(ox*nx+oy*ny);
            float x=q[i]+(ux*su+nx*sn)*MARGIN,y=q[i+1]+(uy*su+ny*sn)*MARGIN;if(!pier(x,y) || building(x,y))return false;}
        return !building(cx,cy);}
    private static boolean building(float x,float y){for(int i=0;i<ChicagoCity.COUNT;i++){float[] b=ChicagoCity.bounds(i);
        if(x>=b[0]-MARGIN && x<=b[2]+MARGIN && y>=b[1]-MARGIN && y<=b[3]+MARGIN)return true;}return false;}

    private static final class Models {
        static final MontroseTree[] TREE=trees();
        static final ArticulatedModel.Rigid CABIN=cabin();
    }
    private static MontroseTree[] trees(){MontroseTree[] out=new MontroseTree[TREES];
        for(int i=0;i<TREES;i++){float[] t=TREE_AT[i];int seed=(int)t[2];out[i]=new MontroseTree(seed,t[0],t[1],ChicagoRiver.LAKE_RISE,(30+seed%9)*U*.32f);}
        return out;}
    /** Small flat-roofed gate cabin: pale render, dark window band, a darker roof slab. */
    private static ArticulatedModel.Rigid cabin(){ArticulatedModel.Builder b=new ArticulatedModel.Builder();b.node("root",-1,0,0,0,0,0);
        float base=ChicagoRiver.LAKE_RISE/ArticulatedModel.Z_SCALE,w=4.6f*U,d=3.8f*U,h=3.3f*U;
        b.box(0,0,0,base+h*.5f,w,d,h,0xffd3d4cf,SurfaceMaterial.CONCRETE);
        b.box(0,0,0,base+h*.62f,w+.3f,d+.3f,h*.32f,0xff34414b,SurfaceMaterial.STEEL);
        b.box(0,0,0,base+h+.6f,w+1.4f,d+1.4f,1.2f,0xff8f918e,SurfaceMaterial.CONCRETE);
        return b.build().rigid();}
    static void prepare(){Models.TREE.getClass();}
    /** Cabin beside a gate hinge: out along the chamber axis and onto the wall. */
    static float cabinX(HarborLock lock,int i){int gate=i/2;float out=gate==0?-1:1,side=lock.across(lock.leafX(i),lock.leafY(i))>0?1:-1;
        return lock.leafX(i)+lock.axisX*out*5*U-lock.axisY*side*4*U;}
    static float cabinY(HarborLock lock,int i){int gate=i/2;float out=gate==0?-1:1,side=lock.across(lock.leafX(i),lock.leafY(i))>0?1:-1;
        return lock.leafY(i)+lock.axisY*out*5*U+lock.axisX*side*4*U;}
    static float x(Game g,int i){return i<TREES?TREE_AT[i][0]:cabinX(g.chicago.lock,i-TREES);}
    static float y(Game g,int i){return i<TREES?TREE_AT[i][1]:cabinY(g.chicago.lock,i-TREES);}
    static float depth(Game g,int i){return g.layout.camera.screenY(x(g,i),y(g,i));}
    /** Conservative screen box: trees to their crowns, cabins to the roof. */
    static void box(Game g,int i,float[] out){RiverCamera c=g.layout.camera;float x=x(g,i),y=y(g,i),sx=c.screenX(x,y),sy=c.screenY(x,y);
        float reach=(i<TREES?Models.TREE[i].size*.5f:6*U)*c.scale,up=(ChicagoRiver.LAKE_RISE+(i<TREES?Models.TREE[i].size:6*U))*c.scale;
        out[0]=sx-reach;out[2]=sx+reach;out[1]=sy-up-reach;out[3]=sy+reach;}
    static void draw(Game g,Painter p,int i){
        if(i<TREES){MontroseTree t=Models.TREE[i];t.shadow(g,p);t.draw(g,p);return;}
        HarborLock lock=g.chicago.lock;int k=i-TREES;
        Models.CABIN.drawSolid(g,p,cabinX(lock,k),cabinY(lock,k),0,(float)StrictMath.atan2(lock.axisY,lock.axisX),0,0);
    }
    private ChicagoHarbor(){}
}
