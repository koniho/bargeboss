package com.bargeboss.game;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

/** Local queries against the surveyed river. Geometry is shared, immutable and camera independent. */
final class HarborPolygonGeometry {
    static final int CELL=256,DRY_CACHE_LIMIT=128;
    private final float[] coast;
    private final float[][] water,waterBounds,walls,wallBounds;
    private final Index waterIndex,wallIndex;
    private final boolean[] waterPositive;
    private final float maxX,maxY,openMinX,openMinY;
    /** Default land height above the water; convex zones override it, so a shore can have any heights. */
    final float rise;
    /** Tallest land anywhere (screen margins and mask search bounds). */
    final float maxRise;
    private final float[][] zones;private final float[] zoneRise;
    private final LinkedHashMap<Long,float[][]> DRY=new LinkedHashMap<Long,float[][]>(64,.75f,true){
        protected boolean removeEldestEntry(Map.Entry<Long,float[][]> e){return size()>DRY_CACHE_LIMIT;}
    };
    private final ThreadLocal<MaskCache> maskCache=new ThreadLocal<MaskCache>(){protected MaskCache initialValue(){return new MaskCache();}};
    private static final class MaskCache {
        RiverCamera camera;final float[][] keys=new float[32][6],masks=new float[32][];int next,retained;
        float[] get(RiverCamera c,float l,float t,float r,float b,float depth,boolean union){
            if(camera!=c){Arrays.fill(masks,null);camera=c;next=retained=0;return null;}
            for(int i=0;i<masks.length;i++){float[] k=keys[i];if(masks[i]!=null && k[0]==l && k[1]==t && k[2]==r && k[3]==b && k[4]==depth && k[5]==(union?1:0))return masks[i];}return null;
        }
        void put(float l,float t,float r,float b,float depth,boolean union,float[] mask){if(mask.length>65536)return;
            if(masks[next]!=null){retained-=masks[next].length;masks[next]=null;}
            while(retained+mask.length>65536){if(masks[next]!=null){retained-=masks[next].length;masks[next]=null;}next=(next+1)%masks.length;}
            float[] k=keys[next];k[0]=l;k[1]=t;k[2]=r;k[3]=b;k[4]=depth;k[5]=union?1:0;masks[next]=mask;retained+=mask.length;next=(next+1)%masks.length;
        }
    }
    HarborPolygonGeometry(float[] coast,float[][] water,float maxX,float maxY){this(coast,water,maxX,maxY,Float.NaN);}
    HarborPolygonGeometry(float[] coast,float[][] water,float maxX,float maxY,float openMinX){this(coast,water,maxX,maxY,openMinX,Float.NaN);}
    HarborPolygonGeometry(float[] coast,float[][] water,float maxX,float maxY,float openMinX,float openMinY){this(coast,water,maxX,maxY,openMinX,openMinY,GroundArt.LAND_RISE);}
    HarborPolygonGeometry(float[] coast,float[][] water,float maxX,float maxY,float openMinX,float openMinY,float rise){this(coast,water,maxX,maxY,openMinX,openMinY,rise,new float[0][],new float[0]);}
    /** rise: default land height above the water, in world screen units. zones: convex world polygons
     * (first match wins) whose land stands at zoneRise instead. Levels set heights from their own
     * structures (Chicago's streets meet its bridge decks, Navy Pier sits near the lake); there is no
     * single land height. Dry pieces are split along zone edges, seawalls take the height of the land
     * behind them, and a step wall stands wherever two heights meet. */
    HarborPolygonGeometry(float[] coast,float[][] water,float maxX,float maxY,float openMinX,float openMinY,float rise,float[][] zones,float[] zoneRise){
        this.rise=rise;this.coast=coast;this.water=water;this.maxX=maxX;this.maxY=maxY;this.openMinX=openMinX;this.openMinY=openMinY;
        this.zones=zones;this.zoneRise=zoneRise;float top=rise;for(float z:zoneRise)top=Math.max(top,z);maxRise=top;
        for(float[] zone:zones)if(!convex(zone))throw new IllegalArgumentException("Height zones must be convex");
        waterPositive=new boolean[water.length];
        for(int i=0;i<water.length;i++)waterPositive[i]=PolygonWater.area(water[i])>0;
        waterBounds=bounds(water);waterIndex=new Index(waterBounds);
        walls=walls();wallBounds=new float[walls.length][];
        for(int i=0;i<walls.length;i++){float[] w=walls[i];wallBounds[i]=new float[]{Math.min(w[0],w[2]),Math.min(w[1],w[3]),Math.max(w[0],w[2]),Math.max(w[1],w[3])};}
        wallIndex=new Index(wallBounds);
    }
    private static boolean convex(float[] p){float sign=0;for(int i=0;i<p.length;i+=2){int j=(i+2)%p.length,k=(i+4)%p.length;
        float c=PolygonWater.cross(p[i],p[i+1],p[j],p[j+1],p[k],p[k+1]);if(Math.abs(c)<.0001f)continue;if(sign==0)sign=Math.signum(c);else if(Math.signum(c)!=sign)return false;}
        return true;}
    /** Land height at a world point (meaningful on land; water points report the land rule there). */
    float riseAt(float x,float y){for(int i=0;i<zones.length;i++)if(PolygonWater.contains(zones[i],x,y))return zoneRise[i];return rise;}
    /** Height of the land behind a coast edge (its midpoint, stepped toward the dry side). */
    float edgeRise(float ax,float ay,float bx,float by){float dx=bx-ax,dy=by-ay,len=Math.max(.001f,Physics.length(dx,dy)),nx=-dy/len,ny=dx/len,mx=(ax+bx)*.5f,my=(ay+by)*.5f;
        return contains(mx+nx,my+ny)?riseAt(mx-nx,my-ny):riseAt(mx+nx,my+ny);}
    /** Height of a dry piece returned by dry(): pieces never straddle a zone edge. */
    float riseOf(float[] piece){float x=0,y=0;int n=piece.length/2;for(int i=0;i<piece.length;i+=2){x+=piece[i];y+=piece[i+1];}return riseAt(x/n,y/n);}
    /** Splits a convex world polygon along zone edges so each part has one height. */
    float[][] splitByHeight(float[] piece){if(zones.length==0)return new float[][]{piece};
        ArrayList<float[]> done=new ArrayList<float[]>(),rest=new ArrayList<float[]>();rest.add(piece);
        for(float[] zone:zones){ArrayList<float[]> next=new ArrayList<float[]>();
            for(float[] q:rest){float[] in=PolygonWater.clip(q,zone);if(solid(in))done.add(in);PolygonWater.subtract(q,zone,next);}
            rest=new ArrayList<float[]>();for(float[] q:next)if(solid(q))rest.add(q);}
        done.addAll(rest);return done.toArray(new float[done.size()][]);}
    private static float[][] bounds(float[][] shapes){float[][] result=new float[shapes.length][];for(int i=0;i<shapes.length;i++)result[i]=PolygonWater.bounds(shapes[i]);return result;}
    /** Unique cell key; the odd multiplier is a bijection that spreads Long.hashCode (plain
     * (x<<32)^y hashes to x^y, collapsing diagonals into tree bins, which J2ObjC resolves via
     * reflection). */
    static long key(int x,int y){return (((long)x<<32)^(y&0xffffffffL))*0x9E3779B97F4A7C15L;}
    /** Exact floor for in-range cells without Android's bit-level StrictMath.floor. */
    private static int cell(float v){float q=v/CELL;int i=(int)q;return q<i?i-1:i;}
    /** Immutable bucket contents; query scratch is per thread and never escapes. */
    static final class Index {
        private static final int[] EMPTY=new int[0];
        final HashMap<Long,int[]> buckets=new HashMap<Long,int[]>();
        final int count;
        final ThreadLocal<Scratch> scratch;
        Index(float[][] boxes){count=boxes.length;
            HashMap<Long,ArrayList<Integer>> build=new HashMap<Long,ArrayList<Integer>>();
            for(int i=0;i<boxes.length;i++){float[] b=boxes[i];for(int x=cell(b[0]);x<=cell(b[2]);x++)for(int y=cell(b[1]);y<=cell(b[3]);y++){
                Long k=key(x,y);ArrayList<Integer> values=build.get(k);if(values==null){values=new ArrayList<Integer>();build.put(k,values);}values.add(i);
            }}
            for(Map.Entry<Long,ArrayList<Integer>> e:build.entrySet()){int[] v=new int[e.getValue().size()];for(int i=0;i<v.length;i++)v[i]=e.getValue().get(i);buckets.put(e.getKey(),v);}
            scratch=new ThreadLocal<Scratch>(){protected Scratch initialValue(){return new Scratch(count);}};
        }
        int[] area(float l,float t,float r,float b){int x0=cell(l),x1=cell(r),y0=cell(t),y1=cell(b);
            if(x0==x1 && y0==y1){int[] v=buckets.get(key(x0,y0));return v==null?EMPTY:v;}
            Scratch s=scratch.get();if(++s.generation==0){Arrays.fill(s.seen,0);s.generation=1;}int n=0;
            for(int x=x0;x<=x1;x++)for(int y=y0;y<=y1;y++){int[] v=buckets.get(key(x,y));if(v==null)continue;
                for(int i:v)if(s.seen[i]!=s.generation){s.seen[i]=s.generation;s.ids[n++]=i;}}
            Arrays.sort(s.ids,0,n);return n==0?EMPTY:Arrays.copyOf(s.ids,n);
        }
        private static final class Scratch {final int[] seen,ids;int generation;Scratch(int n){seen=new int[n];ids=new int[n];}}
    }
    /** Consecutive wake samples and hull probes usually lie in the same convex
     * piece. This hint changes search order only. Recheck the exact bounds and
     * signed edge tests on every hit, including after a thread or scene change. */
    private volatile int recentWater=-1;
    private boolean insideWater(int i,float x,float y){
        float[] b=waterBounds[i];
        if(x<b[0] || x>b[2] || y<b[1] || y>b[3])return false;
        float[] p=water[i];boolean positive=waterPositive[i];
        for(int j=0;j<p.length;j+=2){
            int next=j+2==p.length?0:j+2;
            float cross=PolygonWater.cross(p[j],p[j+1],p[next],p[next+1],x,y);
            if(positive?cross<-.001f:cross>.001f)return false;
        }
        return true;
    }
    boolean contains(float x,float y){
        int recent=x==x && y==y?recentWater:-1;
        if(recent>=0 && insideWater(recent,x,y))return true;
        for(int i:waterIndex.area(x,y,x,y))if(i!=recent && insideWater(i,x,y)){
            recentWater=i;return true;
        }
        return false;
    }
    int waterCandidates(float l,float t,float r,float b){return waterIndex.area(l,t,r,b).length;}
    void paintWater(Painter p,float[] points,int color){if(points.length<6 || (color>>>24)==0)return;
        float[] box=PolygonWater.bounds(points);
        for(int i:waterIndex.area(box[0],box[1],box[2],box[3]))if(PolygonWater.overlaps(box,waterBounds[i])){
            float[] q=PolygonWater.clip(points,water[i]);if(solid(q))p.poly(q,color);
        }
    }
    private synchronized float[][] dryCell(int col,int row){Long key=key(col,row);float[][] cached=DRY.get(key);if(cached!=null)return cached;
        float l=col*CELL,t=row*CELL,r=l+CELL,b=t+CELL;ArrayList<float[]> pieces=new ArrayList<float[]>();pieces.add(new float[]{l,t,r,t,r,b,l,b});
        float[] box={l,t,r,b};
        for(int i:waterIndex.area(l,t,r,b))if(PolygonWater.overlaps(box,waterBounds[i])){
            ArrayList<float[]> next=new ArrayList<float[]>();
            for(float[] piece:pieces){if(PolygonWater.overlaps(PolygonWater.bounds(piece),waterBounds[i]))PolygonWater.subtract(piece,water[i],next);else next.add(piece);}
            for(int j=next.size()-1;j>=0;j--)if(!solid(next.get(j)))next.remove(j);pieces=next;if(pieces.isEmpty())break;
        }
        if(zones.length>0){ArrayList<float[]> split=new ArrayList<float[]>();for(float[] q:pieces)for(float[] part:splitByHeight(q))split.add(part);pieces=split;}
        cached=pieces.toArray(new float[pieces.size()][]);DRY.put(key,cached);return cached;
    }
    /** Convex dry pieces, bounded to the query and disjoint; callers may safely transform the result. */
    float[][] dry(float l,float t,float r,float b){ArrayList<float[]> result=new ArrayList<float[]>();
        if(r<=l || b<=t)return new float[0][];
        for(int x=cell(l);x<=cell(r);x++)for(int y=cell(t);y<=cell(b);y++)for(float[] p:dryCell(x,y)){
            float[] q=PolygonWater.rectangle(p,l,t,r,b);if(solid(q))result.add(q);
        }return result.toArray(new float[result.size()][]);
    }
    int dryCacheSize(){synchronized(this){return DRY.size();}}
    /** Visible wall faces {x,y,xx,yy,low,high}: seawalls (water to the land behind, split at zone edges)
     * and steps where land of two heights meets. Faces turned away from the fixed camera are dropped. */
    private float[][] walls(){ArrayList<float[]> out=new ArrayList<float[]>();
        for(int i=0;i<coast.length;i+=2){int j=(i+2)%coast.length;float ax=coast[i],ay=coast[i+1],bx=coast[j],by=coast[j+1];
            if(Math.abs(ax-bx)+Math.abs(ay-by)<.01f || !shoreEdge(ax,ay,bx,by))continue;
            float dx=bx-ax,dy=by-ay,len=Physics.length(dx,dy),nx=-dy/len,ny=dx/len;if(!contains(ax+dx*.5f+nx,ay+dy*.5f+ny)){nx=-nx;ny=-ny;}
            if(ny-nx<=0)continue;
            float[] cuts=cuts(ax,ay,bx,by);
            for(int k=1;k<cuts.length;k++){float t0=cuts[k-1],t1=cuts[k];if(t1-t0<1e-4f)continue;float tm=(t0+t1)*.5f;
                float high=riseAt(ax+dx*tm-nx,ay+dy*tm-ny);
                out.add(new float[]{ax+dx*t0,ay+dy*t0,ax+dx*t1,ay+dy*t1,0,high});}
        }
        for(int z=0;z<zones.length;z++){float[] zone=zones[z];
            for(int i=0;i<zone.length;i+=2){int j=(i+2)%zone.length;float ax=zone[i],ay=zone[i+1],dx=zone[j]-ax,dy=zone[j+1]-ay,len=Physics.length(dx,dy);
                if(len<.01f)continue;float sx=dx/len,sy=dy/len;int steps=(int)Math.ceil(len/STEP_SAMPLE);float start=-1;float low=0,high=0;
                for(int k=0;k<=steps;k++){boolean wall=false;float lo=0,hi=0,nx=0,ny=0;
                    if(k<steps){float t=(k+.5f)/steps,mx=ax+dx*t,my=ay+dy*t;nx=-sy;ny=sx;
                        float ix=mx-nx,iy=my-ny;if(!PolygonWater.contains(zone,ix,iy)){nx=-nx;ny=-ny;ix=mx-nx;iy=my-ny;}
                        float ox=mx+nx,oy=my+ny;
                        if(!contains(ix,iy) && !contains(ox,oy)){float in=riseAt(ix,iy),outside=riseAt(ox,oy);
                            // n points out of the zone; the face looks toward the lower side.
                            float fx=in>outside?nx:-nx,fy=in>outside?ny:-ny;
                            if(Math.abs(in-outside)>.01f && fy-fx>0 && z==firstZone(ix,iy)){wall=true;lo=Math.min(in,outside);hi=Math.max(in,outside);}}}
                    if(wall && start<0){start=k;low=lo;high=hi;}
                    else if(start>=0 && (!wall || lo!=low || hi!=high)){float t0=start/steps,t1=(float)k/steps;
                        out.add(new float[]{ax+dx*t0,ay+dy*t0,ax+dx*t1,ay+dy*t1,low,high});start=wall?k:-1;low=lo;high=hi;}
                }
            }
        }
        return out.toArray(new float[out.size()][]);
    }
    /** Sample length for locating steps along zone edges (world units). */
    private static final float STEP_SAMPLE=4;
    private int firstZone(float x,float y){for(int i=0;i<zones.length;i++)if(PolygonWater.contains(zones[i],x,y))return i;return -1;}
    /** Sorted parameters 0..1 where a segment crosses zone edges. */
    private float[] cuts(float ax,float ay,float bx,float by){ArrayList<Float> t=new ArrayList<Float>();t.add(0f);t.add(1f);
        for(float[] zone:zones)for(int i=0;i<zone.length;i+=2){int j=(i+2)%zone.length;
            float ex=zone[j]-zone[i],ey=zone[j+1]-zone[i+1],dx=bx-ax,dy=by-ay,den=dx*ey-dy*ex;if(Math.abs(den)<1e-6f)continue;
            float u=((zone[i]-ax)*ey-(zone[i+1]-ay)*ex)/den,v=((zone[i]-ax)*dy-(zone[i+1]-ay)*dx)/den;
            if(u>0 && u<1 && v>=0 && v<=1)t.add(u);}
        java.util.Collections.sort(t);float[] out=new float[t.size()];for(int i=0;i<out.length;i++)out[i]=t.get(i);return out;}
    /** The clipped outer lake edge is a play bound, not a seawall. */
    boolean shoreEdge(float ax,float ay,float bx,float by){
        return !(Math.abs(ax-maxX)<.1f && Math.abs(bx-maxX)<.1f
                || Math.abs(ay-maxY)<.1f && Math.abs(by-maxY)<.1f
                || Math.abs(ax-openMinX)<.1f && Math.abs(bx-openMinX)<.1f
                || Math.abs(ay-openMinY)<.1f && Math.abs(by-openMinY)<.1f);
    }
    float[] tops(RiverCamera c,float l,float t,float r,float b,float depth){ArrayList<float[]> pieces=new ArrayList<float[]>();
        for(float[] q:dry(l,t,r,b)){float rise=riseOf(q)*c.scale;for(int i=0;i<q.length;i+=2){float sx=c.screenX(q[i],q[i+1]);q[i+1]=c.screenY(q[i],q[i+1])-rise;q[i]=sx;}
            if(depth!=Float.NEGATIVE_INFINITY)q=PolygonWater.edge(q,0,depth-rise,1,depth-rise,true);
            if(solid(q))pieces.add(q);
        }return fan(pieces);
    }
    float[] shore(RiverCamera c,float l,float t,float r,float b,float depth,boolean union){MaskCache cache=maskCache.get();
        float[] value=cache.get(c,l,t,r,b,depth,union);if(value!=null)return value;
        value=buildShore(c,l,t,r,b,depth,union);
        cache.put(l,t,r,b,depth,union,value);return value;
    }
    /** Whole-view full-depth mask (water surface and wave clips). Small local queries use
     * shore(). The camera enters only through a uniform scale and translation:
     * screen = origin + scale * unit, where unit is the scale-1 isometric projection with raised
     * points lifted by the level rise. Unit space is cut into fixed tiles; each tile holds the land
     * tops and seawall faces projecting into it, clipped to the tile and (for hosts without
     * union clips) made disjoint. Tiles partition the plane, so the mask is disjoint overall,
     * and a tile depends only on its coordinates: output never depends on cache history, and a
     * moving camera only re-projects cached tiles. */
    float[] viewShore(RiverCamera c,float l,float t,float r,float b,boolean union){MaskCache cache=maskCache.get();
        // l,t,r,b is the padded screen rectangle in pixels.
        float[] value=cache.get(c,l,t,r,b,Float.MAX_VALUE,union);if(value!=null)return value;
        TileCache tiles=(union?unionTiles:disjointTiles).get();
        float ox=c.screenX(0,0),oy=c.screenY(0,0),sc=c.scale;
        float u0=(l-ox)/sc,u1=(r-ox)/sc,v0=(t-oy)/sc,v1=(b-oy)/sc;
        int i0=tile(u0),i1=tile(u1),j0=tile(v0),j1=tile(v1);
        ArrayList<float[]> parts=new ArrayList<float[]>();int total=0;
        for(int i=i0;i<=i1;i++)for(int j=j0;j<=j1;j++){Long key=key(i,j);float[] part=tiles.get(key);
            if(part==null){part=unitTile(i,j,union);tiles.put(key,part);}
            if(part.length>0){parts.add(part);total+=part.length;}}
        float[] out=new float[total];int at=0;
        for(float[] part:parts)for(int n=0;n<part.length;n+=6){
            // Tiles are cached whole; draw only triangles touching the query's unit box.
            float pu0=part[n],pu1=part[n+2],pu2=part[n+4],pv0=part[n+1],pv1=part[n+3],pv2=part[n+5];
            if(pu0<u0 && pu1<u0 && pu2<u0 || pu0>u1 && pu1>u1 && pu2>u1 || pv0<v0 && pv1<v0 && pv2<v0 || pv0>v1 && pv1>v1 && pv2>v1)continue;
            float ax=ox+part[n]*sc,ay=oy+part[n+1]*sc,bx=ox+part[n+2]*sc,by=oy+part[n+3]*sc,cx=ox+part[n+4]*sc,cy=oy+part[n+5]*sc;
            float area=PolygonWater.cross(ax,ay,bx,by,cx,cy);if(area<=.0001f && area>=-.0001f)continue;
            out[at++]=ax;out[at++]=ay;out[at++]=bx;out[at++]=by;out[at++]=cx;out[at++]=cy;}
        value=at==out.length?out:Arrays.copyOf(out,at);if(union)sealRasterSeams(value);
        cache.put(l,t,r,b,Float.MAX_VALUE,union,value);return value;
    }
    /** Unit-space tile edge. Bounded LRU per thread and union mode. */
    static final float UNIT_TILE=1024;
    private static final int TILE_LIMIT=256;
    private static int tile(float v){float q=v/UNIT_TILE;int i=(int)q;return q<i?i-1:i;}
    private static final class TileCache extends java.util.LinkedHashMap<Long,float[]> {
        TileCache(){super(64,.75f,true);}
        protected boolean removeEldestEntry(Map.Entry<Long,float[]> eldest){return size()>TILE_LIMIT;}
    }
    private final ThreadLocal<TileCache> unionTiles=new ThreadLocal<TileCache>(){protected TileCache initialValue(){return new TileCache();}};
    private final ThreadLocal<TileCache> disjointTiles=new ThreadLocal<TileCache>(){protected TileCache initialValue(){return new TileCache();}};
    private static float unitX(float x,float y){return RiverCamera.Q*(x+y);}
    private static float unitY(float x,float y,float height){return RiverCamera.Q*RiverCamera.DEPTH*(y-x)-height;}
    /** Positively wound triangles of everything projecting into one unit tile. */
    private float[] unitTile(int i,int j,boolean union){float u0=i*UNIT_TILE,u1=u0+UNIT_TILE,v0=j*UNIT_TILE,v1=v0+UNIT_TILE;
        // World rectangle covering every ground (raised=0) or raised (1) point that lands in the tile.
        float l=Float.MAX_VALUE,t=Float.MAX_VALUE,r=-Float.MAX_VALUE,b=-Float.MAX_VALUE;
        for(int k=0;k<8;k++){float u=(k&1)==0?u0:u1,v=((k&2)==0?v0:v1)+((k&4)==0?0:maxRise);
            float sum=u/RiverCamera.Q,diff=v/(RiverCamera.Q*RiverCamera.DEPTH),x=(sum-diff)*.5f,y=(sum+diff)*.5f;
            l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}
        ArrayList<float[]> pieces=new ArrayList<float[]>();
        for(float[] q:dry(l,t,r,b)){float h=riseOf(q);float[] p=new float[q.length];for(int n=0;n<q.length;n+=2){p[n]=unitX(q[n],q[n+1]);p[n+1]=unitY(q[n],q[n+1],h);}
            p=PolygonWater.rectangle(p,u0,v0,u1,v1);if(solid(p))pieces.add(p);}
        for(float[] e:shoreWalls(l,t,r,b)){float x=e[0],y=e[1],xx=e[2],yy=e[3],lo=e[4],hi=e[5];
            float[] p=PolygonWater.rectangle(new float[]{unitX(x,y),unitY(x,y,lo),unitX(xx,yy),unitY(xx,yy,lo),unitX(xx,yy),unitY(xx,yy,hi),unitX(x,y),unitY(x,y,hi)},u0,v0,u1,v1);
            if(solid(p))pieces.add(p);}
        if(!union)pieces=disjoint(pieces);
        return fan(pieces);
    }
    /** Visible wall faces inside a rect, as clipped world segments {x,y,xx,yy,low,high}. */
    ArrayList<float[]> shoreWalls(float l,float t,float r,float b){ArrayList<float[]> out=new ArrayList<float[]>();
        for(int i:wallIndex.area(l,t,r,b)){float[] e=walls[i];float ax=e[0],ay=e[1],dx=e[2]-ax,dy=e[3]-ay;
            float start=0,end=1;
            for(int axis=0;axis<2;axis++){float d=axis==0?dx:dy,o=axis==0?ax:ay,min=axis==0?l:t,max=axis==0?r:b;
                if(Math.abs(d)<.001f){if(o<min || o>max){end=-1;break;}}
                else{float low=(min-o)/d,high=(max-o)/d;start=Math.max(start,Math.min(low,high));end=Math.min(end,Math.max(low,high));}}
            if(end<=start)continue;
            out.add(new float[]{ax+dx*start,ay+dy*start,ax+dx*end,ay+dy*end,e[4],e[5]});
        }
        return out;
    }
    private float[] buildShore(RiverCamera c,float l,float t,float r,float b,float depth,boolean union){
        float[] top=tops(c,l,t,r,b,depth);ArrayList<float[]> pieces=new ArrayList<float[]>();
        for(int i=0;i<top.length;i+=6)pieces.add(Arrays.copyOfRange(top,i,i+6));
        for(float[] e:shoreWalls(l,t,r,b)){float ax=e[0],ay=e[1],dx=e[2]-ax,dy=e[3]-ay,lo=e[4]*c.scale,hi=e[5]*c.scale;
            float start=0,end=1;
            float ground=c.screenY(ax,ay)-lo,slope=c.screenY(ax+dx,ay+dy)-c.screenY(ax,ay);
            if(depth!=Float.NEGATIVE_INFINITY){if(Math.abs(slope)<.00001f){if(ground<depth)continue;}
                else if(slope>0)start=Math.max(start,(depth-ground)/slope);else end=Math.min(end,(depth-ground)/slope);}
            if(end<=start)continue;
            float x=c.screenX(ax+dx*start,ay+dy*start),y=c.screenY(ax+dx*start,ay+dy*start);
            float xx=c.screenX(ax+dx*end,ay+dy*end),yy=c.screenY(ax+dx*end,ay+dy*end);
            pieces.add(new float[]{x,y-lo,xx,yy-lo,xx,yy-hi,x,y-hi});
        }
        if(!union)pieces=disjoint(pieces);
        float[] mask=fan(pieces);
        if(union)sealRasterSeams(mask);
        return mask;
    }
    /** Conservative 1/8-screen-pixel guard prevents native hard clips from
     * rasterizing cracks between independently clipped geographic triangles.
     * Same positive winding is required by the union-capable painter contract. */
    /** Render-only: Math.sqrt is correctly rounded and uses the Android intrinsic. */
    private static void sealRasterSeams(float[] mask){float[] original=new float[6];
        for(int i=0;i<mask.length;i+=6){
            System.arraycopy(mask,i,original,0,6);
            for(int v=0;v<3;v++){
                int a=(v+2)%3*2,b=v*2,c=(v+1)%3*2;
                float dx=original[b]-original[a],dy=original[b+1]-original[a+1],ex=original[c]-original[b],ey=original[c+1]-original[b+1];
                float dl=(float)Math.sqrt(dx*dx+dy*dy),el=(float)Math.sqrt(ex*ex+ey*ey);if(dl<.0001f || el<.0001f)continue;
                float nx=dy/dl,ny=-dx/dl,mx=ey/el,my=-ex/el,den=1+nx*mx+ny*my;
                if(den<.01f)continue;
                float ox=(nx+mx)*.125f/den,oy=(ny+my)*.125f/den,len=(float)Math.sqrt(ox*ox+oy*oy);
                if(len>1){ox/=len;oy/=len;}
                mask[i+b]+=ox;mask[i+b+1]+=oy;
            }
        }
    }
    private static ArrayList<float[]> disjoint(ArrayList<float[]> sources){ArrayList<float[]> output=new ArrayList<float[]>(),blockers=new ArrayList<float[]>(),boxes=new ArrayList<float[]>();
        for(float[] source:sources){if(!solid(source))continue;float[] box=PolygonWater.bounds(source);ArrayList<float[]> pending=new ArrayList<float[]>();pending.add(source);
            for(int i=0;i<blockers.size()&&!pending.isEmpty();i++)if(PolygonWater.overlaps(box,boxes.get(i))){ArrayList<float[]> next=new ArrayList<float[]>();
                for(float[] piece:pending){if(PolygonWater.overlaps(PolygonWater.bounds(piece),boxes.get(i)))PolygonWater.subtract(piece,blockers.get(i),next);else next.add(piece);}
                for(int j=next.size()-1;j>=0;j--)if(!solid(next.get(j)))next.remove(j);pending=next;}
            output.addAll(pending);blockers.add(source);boxes.add(box);
        }return output;
    }
    private static boolean solid(float[] p){
        if(p.length<6)return false;
        float perimeter=0;for(int i=0;i<p.length;i+=2){int j=(i+2)%p.length;perimeter+=Physics.length(p[j]-p[i],p[j+1]-p[i+1]);}
        // Repeated geographic triangle subtraction can leave sub-millimetre
        // slivers. They have no visible surface but destabilize native path unions.
        return Math.abs(PolygonWater.area(p))>Math.max(.0001f,perimeter*.003f);
    }
    private static float[] fan(ArrayList<float[]> pieces){int n=0;for(float[] q:pieces)n+=(q.length/2-2)*6;float[] result=new float[n];int at=0;
        for(float[] q:pieces)for(int i=2;i<q.length-2;i+=2){float area=PolygonWater.cross(q[0],q[1],q[i],q[i+1],q[i+2],q[i+3]);if(Math.abs(area)<=.0001f)continue;boolean reverse=area<0;
            result[at++]=q[0];result[at++]=q[1];int a=reverse?i+2:i,b=reverse?i:i+2;result[at++]=q[a];result[at++]=q[a+1];result[at++]=q[b];result[at++]=q[b+1];}
        return at==result.length?result:Arrays.copyOf(result,at);
    }
}
