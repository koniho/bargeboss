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
    /** Survey towers replaced by the authored lock house (their extruded boxes read wrong). */
    private static final boolean[] REPLACED=new boolean[ChicagoCity.COUNT];
    /** Trees, then four gate cabins, then the lock house. */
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
        TREES=TREE_AT.length;COUNT=TREES+5;
        for(int i=0;i<ChicagoCity.COUNT;i++){float[] b=ChicagoCity.bounds(i);float cx=(b[0]+b[2])*.5f,cy=(b[1]+b[3])*.5f;
            REPLACED[i]=Math.abs(cx-ChicagoSurvey.LOCK_HOUSE[0])<30 && Math.abs(cy-ChicagoSurvey.LOCK_HOUSE[1])<130;}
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
        static final ArticulatedModel.Rigid CABIN=cabin(),HOUSE=house();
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
    /** Lock house on the north wall: a long low hall with a pointed west end and a rounded east
     * end, a continuous window band, and a round glass control tower near the east end. Local x runs
     * along the lock axis (east), y across it. */
    private static final float HOUSE_LENGTH=68*U,HOUSE_WIDTH=8*U,TOWER_AT=20*U,TOWER_RADIUS=3.6f*U;
    private static ArticulatedModel.Rigid house(){ArticulatedModel.Builder b=new ArticulatedModel.Builder();b.node("root",-1,0,0,0,0,0);
        float base=ChicagoRiver.LAKE_RISE/ArticulatedModel.Z_SCALE,h=5.2f*U,w=HOUSE_WIDTH*.5f;
        prism(b,hall(w),base,h*.42f,0xffc9c7bf,SurfaceMaterial.CONCRETE);
        prism(b,hall(w+.25f),base+h*.42f,h*.36f,0xff3a4853,SurfaceMaterial.GLASS_FACADE);
        prism(b,hall(w),base+h*.78f,h*.22f,0xffb9b8b1,SurfaceMaterial.CONCRETE);
        prism(b,hall(w-1.2f),base+h,.9f,0xff6a7075,SurfaceMaterial.CONCRETE);
        float r=TOWER_RADIUS,th=15*U;
        prism(b,circle(TOWER_AT,0,r,14),base,th*.55f,0xffc2c1ba,SurfaceMaterial.CONCRETE);
        prism(b,circle(TOWER_AT,0,r+.3f,14),base+th*.55f,th*.33f,0xff6f8c9c,SurfaceMaterial.GLASS_FACADE);
        prism(b,circle(TOWER_AT,0,r+.9f,14),base+th*.88f,th*.06f,0xffd6d6d0,SurfaceMaterial.CONCRETE);
        prism(b,circle(TOWER_AT,0,r*.45f,10),base+th*.94f,th*.14f,0xff8b9196,SurfaceMaterial.STEEL);
        return b.build().rigid();}
    /** Hall outline, counter-clockwise: pointed west bow, rounded east end. */
    private static float[] hall(float w){float half=HOUSE_LENGTH*.5f,bow=half-w*1.3f,round=half-w;int arc=8;
        float[] o=new float[(4+arc+1)*2];int n=0;
        o[n++]=-bow;o[n++]=-w;
        for(int i=0;i<=arc;i++){double a=-Math.PI/2+Math.PI*i/arc;o[n++]=round+(float)StrictMath.cos(a)*w;o[n++]=(float)StrictMath.sin(a)*w;}
        o[n++]=-bow;o[n++]=w;o[n++]=-half;o[n++]=w*.35f;o[n++]=-half;o[n++]=-w*.35f;
        return o;}
    private static float[] circle(float x,float y,float r,int sides){float[] o=new float[sides*2];
        for(int i=0;i<sides;i++){double a=2*Math.PI*i/sides;o[i*2]=x+(float)StrictMath.cos(a)*r;o[i*2+1]=y+(float)StrictMath.sin(a)*r;}return o;}
    /** Upright prism over a counter-clockwise outline: sides, top and bottom faces wound outward. */
    private static void prism(ArticulatedModel.Builder b,float[] o,float z,float h,int color,int material){int n=o.length/2;
        float[] top=new float[n*3],bottom=new float[n*3];
        for(int i=0;i<n;i++){int j=(i+1)%n;float x=o[i*2],y=o[i*2+1],xx=o[j*2],yy=o[j*2+1];
            b.materialPolygon(0,color,material,x,y,z,xx,yy,z,xx,yy,z+h,x,y,z+h);
            top[i*3]=x;top[i*3+1]=y;top[i*3+2]=z+h;int k=n-1-i;bottom[k*3]=x;bottom[k*3+1]=y;bottom[k*3+2]=z;}
        b.materialPolygon(0,color,material,top);b.materialPolygon(0,color,material,bottom);}
    static boolean replaced(int building){return REPLACED[building];}
    static void prepare(){Models.TREE.getClass();}
    /** Cabin beside a gate hinge: out along the chamber axis and onto the wall. */
    static float cabinX(HarborLock lock,int i){int gate=i/2;float out=gate==0?-1:1,side=lock.across(lock.leafX(i),lock.leafY(i))>0?1:-1;
        return lock.leafX(i)+lock.axisX*out*5*U-lock.axisY*side*4*U;}
    static float cabinY(HarborLock lock,int i){int gate=i/2;float out=gate==0?-1:1,side=lock.across(lock.leafX(i),lock.leafY(i))>0?1:-1;
        return lock.leafY(i)+lock.axisY*out*5*U+lock.axisX*side*4*U;}
    static float x(Game g,int i){return i<TREES?TREE_AT[i][0]:i-TREES<4?cabinX(g.chicago.lock,i-TREES):ChicagoSurvey.LOCK_HOUSE[0];}
    static float y(Game g,int i){return i<TREES?TREE_AT[i][1]:i-TREES<4?cabinY(g.chicago.lock,i-TREES):ChicagoSurvey.LOCK_HOUSE[1];}
    /** The hall sorts by its far (west) end so boats in the chamber below it draw over it. */
    static float depth(Game g,int i){HarborLock lock=g.chicago.lock;float x=x(g,i),y=y(g,i);
        if(i==COUNT-1){float d=HOUSE_LENGTH*.5f;RiverCamera c=g.layout.camera;return Math.min(c.screenY(x-lock.axisX*d,y-lock.axisY*d),c.screenY(x+lock.axisX*d,y+lock.axisY*d));}
        return g.layout.camera.screenY(x,y);}
    /** Conservative screen box: trees to their crowns, cabins to the roof. */
    static void box(Game g,int i,float[] out){RiverCamera c=g.layout.camera;float x=x(g,i),y=y(g,i),sx=c.screenX(x,y),sy=c.screenY(x,y);
        if(i==COUNT-1){float reach=HOUSE_LENGTH*.6f*c.scale;out[0]=sx-reach;out[2]=sx+reach;out[1]=sy-reach-(ChicagoRiver.LAKE_RISE+15*U)*c.scale;out[3]=sy+reach;return;}
        float reach=(i<TREES?Models.TREE[i].size*.5f:6*U)*c.scale,up=(ChicagoRiver.LAKE_RISE+(i<TREES?Models.TREE[i].size:6*U))*c.scale;
        out[0]=sx-reach;out[2]=sx+reach;out[1]=sy-up-reach;out[3]=sy+reach;}
    static void draw(Game g,Painter p,int i){
        if(i<TREES){MontroseTree t=Models.TREE[i];t.shadow(g,p);t.draw(g,p);return;}
        HarborLock lock=g.chicago.lock;int k=i-TREES;float yaw=(float)StrictMath.atan2(lock.axisY,lock.axisX);
        if(i==COUNT-1){Models.HOUSE.drawSolid(g,p,ChicagoSurvey.LOCK_HOUSE[0],ChicagoSurvey.LOCK_HOUSE[1],0,yaw,0,0);return;}
        Models.CABIN.drawSolid(g,p,cabinX(lock,k),cabinY(lock,k),0,(float)StrictMath.atan2(lock.axisY,lock.axisX),0,0);
    }
    private ChicagoHarbor(){}
}
