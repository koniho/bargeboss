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
    /** Trees, then four gate cabins, the lock house, two signal masts and the lockmaster's cart. */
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
        TREES=TREE_AT.length;COUNT=TREES+8;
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
        static final ArticulatedModel.Rigid CABIN=cabin(),HOUSE=house(),MAST=mast(),CART=cart();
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
    /** Landmark slots after the trees. */
    static final int CABINS=0,HOUSE=4,MASTS=5,CART=7,EXTRA=8;
    private static final HarborLock GEOMETRY=new HarborLock();
    /** Signal mast at each end of the lock, on the south wall beside the gate cabin, facing
     * approaching boats: red, amber and green lamps stacked on a pole. */
    static float mastX(int gate){int leaf=southLeaf(gate);return cabinX(GEOMETRY,leaf)+GEOMETRY.axisX*(gate==0?-1:1)*4*U;}
    static float mastY(int gate){int leaf=southLeaf(gate);return cabinY(GEOMETRY,leaf)+GEOMETRY.axisY*(gate==0?-1:1)*4*U;}
    private static int southLeaf(int gate){int leaf=gate*2;return GEOMETRY.across(GEOMETRY.leafX(leaf),GEOMETRY.leafY(leaf))>0?leaf:leaf+1;}
    static final float MAST_HEIGHT=10*U;
    /** Unlit lens: the lamp colour at a quarter strength. */
    private static int dim(int c){return 0xff000000|((c>>16&255)/4)<<16|((c>>8&255)/4)<<8|(c&255)/4;}
    private static final int[] LAMP={0xffff3b2e,0xffffb02e,0xff59f08a};
    /** Lamp height above the land, model units: red on top, then amber, then green. */
    private static float lampZ(int lamp){return MAST_HEIGHT-1.2f*U-lamp*1.2f*U;}
    private static ArticulatedModel.Rigid mast(){ArticulatedModel.Builder b=new ArticulatedModel.Builder();b.node("root",-1,0,0,0,0,0);
        float base=ChicagoRiver.LAKE_RISE/ArticulatedModel.Z_SCALE;
        b.box(0,0,0,base+.6f,2.2f,2.2f,1.2f,0xff7d8084,SurfaceMaterial.CONCRETE);
        b.beam(0,0,0,base,0,0,base+MAST_HEIGHT,1.6f,0xff8f969c,SurfaceMaterial.STEEL);
        b.box(0,1.4f,0,base+MAST_HEIGHT-2.4f*U,2.6f,4.6f,4.0f*U,0xff22262a,SurfaceMaterial.PAINTED_METAL);
        b.box(0,1.4f,0,base+MAST_HEIGHT-.25f*U,3.2f,5.4f,.5f*U,0xffd8c27a,SurfaceMaterial.SAFETY);
        for(int lamp=0;lamp<3;lamp++)b.box(0,2.85f,0,base+lampZ(lamp),.6f,3.4f,3.4f,dim(LAMP[lamp]),SurfaceMaterial.PAINTED_METAL);
        return b.build().rigid();}
    /** The lit lamp of a mast: RED, AMBER or GREEN. */
    static int lamp(Game g,int gate){return g.chicago.lock.signal(gate);}
    static int lampColor(int lamp){return LAMP[lamp];}
    /** World position and height of a mast's lit lamp, for scenery lights. */
    static float lampHeight(int lamp){return ChicagoRiver.LAKE_RISE/ArticulatedModel.Z_SCALE+lampZ(lamp);}

    /** Lockmaster's cart route: along the straight lake-side edge of the south wall between the gates,
     * clear of the gate niches and the lawn row. */
    static final float[] PATH;static final float PATH_LENGTH;
    static {
        HarborLock l=GEOMETRY;ArrayList<float[]> pts=new ArrayList<float[]>();
        for(float s=8*U;s<=l.length-8*U;s+=6){float ox=l.originX+l.axisX*s,oy=l.originY+l.axisY*s,nx=-l.axisY,ny=l.axisX;
            float far=l.halfWidth+70,a=far;while(a>l.halfWidth && ChicagoRiver.contains(ox+nx*a,oy+ny*a))a-=1;
            if(a<=l.halfWidth || a>=far)continue;pts.add(new float[]{s,a-2.6f*U});}
        // Smooth the edge offsets so the cart runs straight past the bulges at the gates.
        float[] across=new float[pts.size()];
        for(int i=0;i<across.length;i++){float best=Float.MAX_VALUE;for(int k=Math.max(0,i-4);k<=Math.min(across.length-1,i+4);k++)best=Math.min(best,pts.get(k)[1]);across[i]=best;}
        PATH=new float[pts.size()*2];float length=0;
        for(int i=0;i<pts.size();i++){float s=pts.get(i)[0];PATH[i*2]=l.originX+l.axisX*s-l.axisY*across[i];PATH[i*2+1]=l.originY+l.axisY*s+l.axisX*across[i];
            if(i>0)length+=Physics.length(PATH[i*2]-PATH[i*2-2],PATH[i*2+1]-PATH[i*2-1]);}
        PATH_LENGTH=length;
    }
    /** Point and heading at a distance along the route. */
    static void along(float d,float[] out){d=Physics.clamp(d,0,PATH_LENGTH);int n=PATH.length/2;
        for(int i=1;i<n;i++){float ax=PATH[i*2-2],ay=PATH[i*2-1],bx=PATH[i*2],by=PATH[i*2+1],len=Physics.length(bx-ax,by-ay);
            if(d<=len || i==n-1){float t=len<.001f?0:Math.min(1,d/len);out[0]=ax+(bx-ax)*t;out[1]=ay+(by-ay)*t;out[2]=(float)StrictMath.atan2(by-ay,bx-ax);return;}
            d-=len;}}
    /** The lockmaster's cart: drives to the gate being worked, watches the chamber while it levels,
     * and patrols the wall between cycles, pausing at each end. Advanced at 60 Hz. */
    static final class Cart {
        float at,speed;int heading=1,wait;
        void reset(){at=PATH_LENGTH*.35f;speed=0;heading=1;wait=0;}
        void step(HarborLock lock){
            float goal;
            if(lock.phase==HarborLock.LEVELLING)goal=PATH_LENGTH*.5f;
            else if(lock.phase!=HarborLock.IDLE && lock.gate>=0)goal=lock.gate==HarborLock.RIVER?0:PATH_LENGTH;
            else{if(wait>0){wait--;speed*=.9f;return;}goal=heading>0?PATH_LENGTH:0;}
            float gap=goal-at,top=Math.min(.42f,Math.max(.05f,Math.abs(gap)*.03f)),want=Math.abs(gap)<.5f?0:Math.signum(gap)*top;
            speed+=Physics.clamp(want-speed,-.008f,.008f);at=Physics.clamp(at+speed,0,PATH_LENGTH);
            if(Math.abs(speed)>.01f)heading=speed>0?1:-1;
            if(lock.phase==HarborLock.IDLE && Math.abs(gap)<1 && Math.abs(speed)<.02f){wait=300;heading=-heading;}
        }
    }
    private static ArticulatedModel.Rigid cart(){ArticulatedModel.Builder b=new ArticulatedModel.Builder();b.node("root",-1,0,0,0,0,0);
        // Drawn half again as large as a real cart so it reads at play zoom (style guide: playability first).
        float z=0,l=2.7f*U,w=1.35f*U;
        for(int i=0;i<4;i++)b.box(0,(i<2?.32f:-.32f)*l,(i%2==0?.5f:-.5f)*w,z+.9f,1.6f,.8f,1.8f,0xff202326,SurfaceMaterial.STEEL);
        b.box(0,0,0,z+1.9f,l,w,1.4f,0xffe6e4de,SurfaceMaterial.PAINTED_METAL);
        b.box(0,.36f*l,0,z+3.4f,.28f*l,w,1.8f,0xffe6e4de,SurfaceMaterial.PAINTED_METAL);
        b.box(0,0,0,z+2.4f,l*1.01f,w*1.02f,.45f,0xffb8322c,SurfaceMaterial.PAINTED_METAL);
        b.box(0,-.32f*l,0,z+3.1f,.34f*l,w*.9f,.5f,0xff6d7176,SurfaceMaterial.STEEL);
        b.box(0,.02f*l,0,z+3.3f,.2f*l,w*.8f,1.4f,0xff2b2e33,SurfaceMaterial.PAINTED_METAL);
        b.box(0,.06f*l,0,z+5.2f,.6f,1.6f,2.6f,0xffe87a2a,SurfaceMaterial.SAFETY);
        b.box(0,.06f*l,0,z+7,1.3f,1.3f,1.2f,0xffe9dcc8,SurfaceMaterial.PAINTED_METAL);
        b.box(0,.06f*l,0,z+7.8f,1.6f,1.6f,.6f,0xfff1f1ee,SurfaceMaterial.PAINTED_METAL);
        for(int i=0;i<4;i++)b.beam(0,(i<2?.42f:-.1f)*l,(i%2==0?.45f:-.45f)*w,z+2.6f,(i<2?.42f:-.1f)*l,(i%2==0?.45f:-.45f)*w,z+8.6f,.35f,0xff3a3d42,SurfaceMaterial.STEEL);
        b.box(0,.16f*l,0,z+8.8f,.62f*l,w*1.05f,.4f,0xfff1f1ee,SurfaceMaterial.PAINTED_METAL);
        b.box(0,.16f*l,0,z+9.4f,.7f,.7f,.8f,0xffffb02e,SurfaceMaterial.EMISSIVE);
        return b.buildScaled(CART_SCALE,0,0,0).rigid();}
    private static final float CART_SCALE=1.6f;
    private static final ThreadLocal<float[]> POSE=new ThreadLocal<float[]>(){protected float[] initialValue(){return new float[3];}};
    static float x(Game g,int i){int k=i-TREES;
        if(i<TREES)return TREE_AT[i][0];if(k<HOUSE)return cabinX(g.chicago.lock,k);if(k==HOUSE)return ChicagoSurvey.LOCK_HOUSE[0];
        if(k<CART)return mastX(k-MASTS);float[] p=POSE.get();along(g.chicago.cart.at,p);return p[0];}
    static float y(Game g,int i){int k=i-TREES;
        if(i<TREES)return TREE_AT[i][1];if(k<HOUSE)return cabinY(g.chicago.lock,k);if(k==HOUSE)return ChicagoSurvey.LOCK_HOUSE[1];
        if(k<CART)return mastY(k-MASTS);float[] p=POSE.get();along(g.chicago.cart.at,p);return p[1];}
    /** The hall sorts by its far (west) end so boats in the chamber below it draw over it. */
    static float depth(Game g,int i){HarborLock lock=g.chicago.lock;float x=x(g,i),y=y(g,i);
        if(i==TREES+HOUSE){float d=HOUSE_LENGTH*.5f;RiverCamera c=g.layout.camera;return Math.min(c.screenY(x-lock.axisX*d,y-lock.axisY*d),c.screenY(x+lock.axisX*d,y+lock.axisY*d));}
        return g.layout.camera.screenY(x,y);}
    /** Conservative screen box: trees to their crowns, cabins, masts and the cart to their tops. */
    static void box(Game g,int i,float[] out){RiverCamera c=g.layout.camera;float x=x(g,i),y=y(g,i),sx=c.screenX(x,y),sy=c.screenY(x,y);
        if(i==TREES+HOUSE){float reach=HOUSE_LENGTH*.6f*c.scale;out[0]=sx-reach;out[2]=sx+reach;out[1]=sy-reach-(ChicagoRiver.LAKE_RISE+15*U)*c.scale;out[3]=sy+reach;return;}
        float size=i<TREES?Models.TREE[i].size:i-TREES>=MASTS && i-TREES<CART?MAST_HEIGHT:6*U;
        float reach=(i<TREES?size*.5f:6*U)*c.scale,up=(ChicagoRiver.LAKE_RISE+size)*c.scale;
        out[0]=sx-reach;out[2]=sx+reach;out[1]=sy-up-reach;out[3]=sy+reach;}
    static void draw(Game g,Painter p,int i){
        if(i<TREES){MontroseTree t=Models.TREE[i];t.shadow(g,p);t.draw(g,p);return;}
        HarborLock lock=g.chicago.lock;int k=i-TREES;float yaw=(float)StrictMath.atan2(lock.axisY,lock.axisX);
        if(k<HOUSE){Models.CABIN.drawSolid(g,p,cabinX(lock,k),cabinY(lock,k),0,yaw,0,0);return;}
        if(k==HOUSE){Models.HOUSE.drawSolid(g,p,ChicagoSurvey.LOCK_HOUSE[0],ChicagoSurvey.LOCK_HOUSE[1],0,yaw,0,0);return;}
        if(k<CART){int gate=k-MASTS;float x=mastX(gate),y=mastY(gate);
            // Lamps face the approach: west for the river gate, east for the lake gate.
            Models.MAST.drawSolid(g,p,x,y,0,gate==0?yaw+(float)Math.PI:yaw,0,0);
            int lit=lamp(g,gate);RiverCamera c=g.layout.camera;float sx=c.screenX(x,y),sy=c.screenY(x,y)-lampHeight(lit)*ArticulatedModel.Z_SCALE*c.scale;
            p.material(sx,sy,18*c.scale,0,0,18*c.scale,EffectMaterial.GLOW,0,1,LAMP[lit]);
            p.material(sx,sy,4f*c.scale,0,0,4f*c.scale,EffectMaterial.DOT,0,1,0xffffffff);return;}
        float[] pose=POSE.get();along(g.chicago.cart.at,pose);
        Models.CART.drawSolid(g,p,pose[0],pose[1],ChicagoRiver.LAKE_RISE,pose[2]+(g.chicago.cart.heading<0?(float)Math.PI:0),0,0);
    }
    private ChicagoHarbor(){}
}
