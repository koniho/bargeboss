package com.bargeboss.game;

/** Two compact Calumet reaches. A chain of convex sections defines the actual
 * channel as well as the shipping lanes. U runs upstream, V towards the camera.
 * Neither the coast nor any mooring depends on the viewport. */
final class DefenseBasin extends SurveyLevel {
    static final float ENTER=1000,EXIT=0,OUT=-55;
    static final int GUNS=6,STATIONS=3;
    static final int MILL=0,CUT=1;
    static final class Site {
        final float u,v,x,y;
        Site(float u,float v){this.u=u;this.v=v;x=x(u,v);y=y(u,v);}
        float distance(Body b){return Physics.length(b.x-x,b.y-y);}
        float screenX(RiverCamera c){return c.screenX(x,y);}
        float screenY(RiverCamera c){return c.screenY(x,y);}
    }
    static float x(float u,float v){return (u-v)*RiverCamera.Q;}
    static float y(float u,float v){return (u+v)*RiverCamera.Q;}
    static float along(float x,float y){return (x+y)*RiverCamera.Q;}
    static float across(float x,float y){return (y-x)*RiverCamera.Q;}
    static float along(Body b){return along(b.x,b.y);}
    static float across(Body b){return across(b.x,b.y);}

    // Stations in world units. The strip extends beyond both gates, including on tablets.
    private static final int START=-400,STEP=50;
    private static final float[] MILL_LINE={
        -158,-136,-84,-14,58,101,104,61,-8,-76,-124,-146,-147,-127,-86,-24,44,103,143,
        159,157,134,91,30,-39,-102,-144,-159,-144,-105,-42,19,54,59,39,0,-48
    };
    private static final float[] CUT_LINE={
        -66,-97,-85,-49,11,83,132,153,158,140,111,85,75,80,70,23,-45,-112,-151,-155,
        -132,-112,-107,-80,-15,67,136,159,153,124,64,-7,-59,-77,-48,3,69
    };
    private static final float[][] NO_MARKERS=new float[0][];
    private static final LandmarkBridge[] NO_BRIDGES=new LandmarkBridge[0];
    private static final class Mill {static final DefenseBasin MAP=new DefenseBasin(MILL);}
    private static final class Cut {static final DefenseBasin MAP=new DefenseBasin(CUT);}
    static DefenseBasin get(int variant){return variant==MILL?Mill.MAP:Cut.MAP;}
    final int variant;
    final String name;
    final Site[] berths=new Site[GUNS],cranes=new Site[STATIONS],pick=new Site[STATIONS],crew=new Site[STATIONS],lots;
    final Site home;
    private final float[] axis,half,bank;
    private final HarborPolygonGeometry water;
    private final float[] bounds;
    final DefenseYard yard;

    private DefenseBasin(int variant){
        super(variant==MILL?MILL_BEND:FOUNDRY_CUT);
        this.variant=variant;boolean mill=variant==MILL;
        name=mill?"MILL BEND":"FOUNDRY CUT";
        axis=mill?MILL_LINE:CUT_LINE;
        half=new float[axis.length];
        bank=new float[axis.length*4];
        float[][] pieces=new float[axis.length-1][];
        for(int i=0;i<axis.length;i++){
            float u=START+i*STEP;
            float slope=Math.abs(axis[Math.min(i+1,axis.length-1)]-axis[Math.max(0,i-1)])/(STEP*2);
            // Aprons at the bends, flared turning space where the channel runs diagonally.
            half[i]=158+slope*22+(i%5==0?7:0);
            int a=2*i,b=bank.length-2-a;
            bank[a]=x(u,axis[i]-half[i]);bank[a+1]=y(u,axis[i]-half[i]);
            bank[b]=x(u,axis[i]+half[i]);bank[b+1]=y(u,axis[i]+half[i]);
            if(i>0)pieces[i-1]=new float[]{bank[a-2],bank[a-1],bank[a],bank[a+1],bank[b],bank[b+1],bank[b+2],bank[b+3]};
        }
        bounds=PolygonWater.bounds(bank);
        water=new HarborPolygonGeometry(bank,pieces,maxX(),maxY());
        int[] posts=mill?new int[]{193,556,952}:new int[]{180,523,947};
        for(int i=0;i<posts.length;i++){
            float u=posts[i],side=center(u)<0?1:-1,edge=shore(u,side);
            // Foot, whole-load landing and pick are collinear in the crane's local frame.
            pick[i]=new Site(u,edge-side*42);
            crew[i]=new Site(u+40,shore(u+40,side)+side*49);
            cranes[i]=new Site(u-26,edge+side*183);
        }
        lots=mill?new Site[]{new Site(260,187),new Site(661,-172),new Site(991,205)}:
                new Site[]{new Site(61,-179),new Site(635,215),new Site(1034,-165)};
        int[] slots=mill?new int[]{66,253,453,632,764,895}:new int[]{76,238,451,660,796,927};
        for(int i=0;i<slots.length;i++){
            float u=slots[i],side=(i%2==0?1:-1)*(mill?1:-1);
            float v=shore(u,side)-side*49;
            // Keep even the end caps inside each oblique mooring pocket.
            for(int k=-40;k<=40;k++){
                float limit=shore(u+k,side)-side*(float)StrictMath.sqrt(1600-k*k);
                if(side*(v-limit)>0)v=limit;
            }
            berths[i]=new Site(u,v);
        }
        float u=mill?578:574;
        home=new Site(u,center(u));
        yard=new DefenseYard(this);
    }
    private static float sample(float[] values,float u){
        float t=Physics.clamp((u-START)/STEP,0,values.length-1);
        int i=Math.min((int)t,values.length-2);
        return values[i]+(values[i+1]-values[i])*(t-i);
    }
    float center(float u){return sample(axis,u);}
    float shore(float u,float side){return center(u)+side*sample(half,u);}
    float lane(float u,int lane){
        float offset=49+(sample(half,u)-158)*.45f;
        return center(u)+(lane==0?-offset:offset);
    }
    float heading(float u,int direction){
        float dv=center(u+direction*22)-center(u-direction*22),du=44*direction;
        return (float)StrictMath.atan2(y(du,dv),x(du,dv));
    }
    static void camera(Game g){
        float w=g.layout.width,h=g.layout.height;
        float scale=Math.min(w/1140,(h-144)/476);
        float base=Math.min(w/RiverCamera.BOARD_WIDTH,(h-104)/RiverCamera.BOARD_HEIGHT);
        g.layout=Layout.focused(w,h,x(500,0),y(500,0),scale/base,w*.5f,h*.5f+2);
    }
    DockView.Crane[] rigs(){
        DockView.Crane[] result=new DockView.Crane[cranes.length];
        for(int i=0;i<result.length;i++){
            Site from=cranes[i],to=pick[i];
            float dx=to.x-from.x,dy=to.y-from.y;
            result[i]=DockView.crane(from.x,from.y,(float)StrictMath.atan2(dy,dx),Physics.length(dx,dy));
        }
        return result;
    }
    String key(){return variant==MILL?"calumet-bend":"calumet-cut";}
    HarborPolygonGeometry geometry(){return water;}
    float[] coast(){return bank;}
    float minX(){return bounds[0];}float minY(){return bounds[1];}
    float maxX(){return bounds[2];}float maxY(){return bounds[3];}
    float[][] markers(){return NO_MARKERS;}
    LandmarkBridge[] bridges(){return NO_BRIDGES;}
    boolean clear(Game g,float x,float y,float xx,float yy){
        int n=1+(int)(Physics.length(xx-x,yy-y)/4);
        for(int i=0;i<=n;i++)if(!contains(x+(xx-x)*i/n,y+(yy-y)*i/n))return false;
        return true;
    }
    float obstacles(Game g,Body b,CollisionSplashes splashes){
        if(b!=g.tug)return 0;
        // The player's patrol stops at the two gates. Traffic enters and exits freely.
        float u=along(b),bounded=Physics.clamp(u,EXIT,ENTER);
        if(u!=bounded){
            float shift=(bounded-u)*RiverCamera.Q;
            b.x+=shift;b.y+=shift;
            float speed=along(b.vx,b.vy);
            if(speed*shift<0){b.vx-=speed*RiverCamera.Q;b.vy-=speed*RiverCamera.Q;}
        }
        return 0;
    }
    SurveyGround createGround(){return DefenseYard.terrain(water);}
    int landmarkCount(Game g){return yard.count();}
    float landmarkDepth(Game g,int i){return yard.depth(g,i);}
    void drawLandmark(Game g,Painter p,int i){yard.draw(g,p,i);}
    boolean landmarkBox(Game g,int i,float[] out){return yard.box(g,i,out);}
    void lights(Game g,SceneryLighting out){yard.lights(g,out);}
    void ground(Game g,Painter p){yard.ground(g,p);}
    void water(Game g,Painter world){DefenseView.water(g,world);}
    void prepare(Game g){super.prepare(g);yard.prepare();}
}
