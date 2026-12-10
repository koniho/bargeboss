package com.bargeboss.game;

import java.util.ArrayList;

/** Chicago River traffic: pleasure cruisers idling up and down the river at no-wake speed, a Navy
 * Pier tour, lake loops with one speeding hooligan, sailboats south of the lock, and boats that lock
 * through in both directions. Lock-goers queue at the approach walls, enter on green, ride the
 * chamber along its north wall and leave when the far gates open. The working tug has priority:
 * the lock cycles to it first, and the boaters, who never give way, have to be shoved aside.
 * Everything is a {@link HarborTraffic.Craft}: it collides, throws wakes and complains. */
final class ChicagoTraffic {
    /** Chicago is no-wake from the forks to the lake (world units per second). */
    static final float NO_WAKE=16;
    private static final HarborLock LOCK=new HarborLock();
    /** Distance of the first queue place outside a gate, spacing between queued boats, and the
     * offset toward the north wall where boats queue and ride (the tug keeps the middle). */
    static final float QUEUE=150,SPACING=58,ACROSS=-24;
    /** Chamber berths as fractions of the chamber, deepest first for boats entering from the river. */
    static final float[] SLOTS={.8f,.6f,.4f,.22f};
    static final float[] RIVER_WAIT=lockPoint(-QUEUE,ACROSS),LAKE_WAIT=lockPoint(LOCK.length+QUEUE,ACROSS);
    /** River centerline from the forks to the mouth (generated from the survey water, west to east). */
    static final float[] RIVER=centerline();

    static float[] lockPoint(float along,float across){
        return new float[]{LOCK.originX+LOCK.axisX*along-LOCK.axisY*across,LOCK.originY+LOCK.axisY*along+LOCK.axisX*across};}

    /** Walks east down the river, keeping to the water span nearest the last centre. */
    private static float[] centerline(){
        ArrayList<Float> out=new ArrayList<Float>();float prev=-170;
        for(float y=-4300;y<=2300;y+=200){float best=Float.NaN,bestGap=Float.MAX_VALUE;boolean in=false;float start=0;
            for(float x=-700;x<=1000;x+=4){boolean w=ChicagoRiver.contains(x,y);
                if(w && !in){start=x;in=true;}
                if((!w || x>=1000) && in){in=false;float mid=(start+x)*.5f;if(x-start>60 && Math.abs(mid-prev)<bestGap){bestGap=Math.abs(mid-prev);best=mid;}}}
            if(Float.isNaN(best))continue;prev=best;out.add(best);out.add(y);}
        float[] line=new float[out.size()];for(int i=0;i<line.length;i++)line[i]=out.get(i);return line;}
    /** Keep-right lane: the centerline offset to the right of the direction of travel. */
    static float[] lane(float[] line,int direction,float offset){float[] route=new float[line.length];int n=route.length/2;
        for(int i=0;i<n;i++){int a=Math.max(0,i-1),b=Math.min(n-1,i+1);
            float dx=line[b*2]-line[a*2],dy=line[b*2+1]-line[a*2+1],d=Math.max(.001f,Physics.length(dx,dy));
            route[i*2]=line[i*2]-dy/d*offset*direction;route[i*2+1]=line[i*2+1]+dx/d*offset*direction;}
        return route;}
    private static float[] slice(float[] line,int from,int to){return java.util.Arrays.copyOfRange(line,from*2,Math.min(line.length,to*2));}
    private static float[] join(float[]... parts){int n=0;for(float[] p:parts)n+=p.length;float[] out=new float[n];int at=0;
        for(float[] p:parts){System.arraycopy(p,0,out,at,p.length);at+=p.length;}return out;}

    // Lake and harbor lanes (north = X, east = Y), clear of the piers and breakwaters.
    static final float[] PIER_TOUR={850,3500,850,6000,1750,6150,1750,3250};
    static final float[] LAKE_LOOP={300,6300,-1400,6100,-1500,6700,1200,6750,2100,6450,2100,5600,1300,5950};
    static final float[] SOUTH_BASIN={-300,3400,-300,5200,-1200,5200,-1200,3400};
    /** Lake to river through the lock: lake, the lake queue place, the river queue place, upriver. */
    static final float[] THROUGH=join(new float[]{600,6100,330,5050,LAKE_WAIT[0],LAKE_WAIT[1],RIVER_WAIT[0],RIVER_WAIT[1],150,2650},
        reverse(slice(lane(RIVER,-1,20),12,RIVER.length/2)));

    private static float[] reverse(float[] route){float[] out=new float[route.length];int n=route.length/2;
        for(int i=0;i<n;i++){out[i*2]=route[(n-1-i)*2];out[i*2+1]=route[(n-1-i)*2+1];}return out;}

    static HarborTraffic.Craft[] fleet(Game g){
        ArrayList<HarborTraffic.Craft> out=new ArrayList<HarborTraffic.Craft>();
        // River cruisers: down the right-hand lane to the mouth, round, and back up the other side.
        float[] loop=join(lane(RIVER,1,22),reverse(lane(RIVER,-1,22)));int n=loop.length/2;
        for(int i=0;i<8;i++)out.add(HarborTraffic.make(g,loop,true,(i*5+2)%6,NO_WAKE,(i*n/8+3)%n));
        out.add(HarborTraffic.make(g,PIER_TOUR,false,5,NO_WAKE,0));
        out.add(HarborTraffic.make(g,PIER_TOUR,false,2,NO_WAKE,2));
        out.add(HarborTraffic.make(g,LAKE_LOOP,true,1,30,0));
        out.add(HarborTraffic.make(g,LAKE_LOOP,true,4,30,3));
        HarborTraffic.Craft hooligan=HarborTraffic.make(g,LAKE_LOOP,true,HarborTraffic.RACER,140,5);hooligan.hooligan=true;out.add(hooligan);
        out.add(HarborTraffic.make(g,SOUTH_BASIN,true,0,22,0));
        out.add(HarborTraffic.make(g,SOUTH_BASIN,true,3,22,2));
        // Lock-goers start queued so the lock is busy when the tug arrives: two at the lake wall,
        // one at the river wall, one coming down the river.
        int lake=lakeQueueLeg(),river=lake+1;
        out.add(lockGoer(g,lake,1,3,0));out.add(lockGoer(g,lake,1,1,1));
        out.add(lockGoer(g,river,-1,4,0));
        out.add(lockGoer(g,THROUGH.length/2-1,-1,0,-1));
        return out.toArray(new HarborTraffic.Craft[out.size()]);
    }
    private static int lakeQueueLeg(){return 2;}
    /** A lock-goer parked at a queue place (queue>=0) or starting at a route point (queue<0). */
    private static HarborTraffic.Craft lockGoer(Game g,int at,int dir,int kind,int queue){
        HarborTraffic.Craft c=HarborTraffic.make(g,THROUGH,false,kind,NO_WAKE,at);c.dir=dir;c.leg=Math.max(0,Math.min(c.points()-1,at+dir));
        c.trip=new Trip();
        if(queue>=0){int side=dir>0?HarborLock.LAKE:HarborLock.RIVER;float[] q=queuePoint(side,queue);c.body.x=q[0];c.body.y=q[1];c.trip.state=Trip.WAIT;c.trip.side=side;}
        else{c.body.x=THROUGH[at*2];c.body.y=THROUGH[at*2+1];}
        point(c);return c;}
    private static void point(HarborTraffic.Craft c){Body b=c.body;b.angle=(float)StrictMath.atan2(c.targetY()-b.y,c.targetX()-b.x);
        b.vx=(float)StrictMath.cos(b.angle)*c.cruise*.5f;b.vy=(float)StrictMath.sin(b.angle)*c.cruise*.5f;}
    static float[] queuePoint(int side,int place){float along=side==HarborLock.RIVER?-QUEUE-place*SPACING:LOCK.length+QUEUE+place*SPACING;
        return lockPoint(along,ACROSS);}
    static float[] slot(int entry,int place){float f=SLOTS[Math.min(place,SLOTS.length-1)];return lockPoint((entry==HarborLock.RIVER?f:1-f)*LOCK.length,ACROSS);}

    /** One boat's passage through the lock. */
    static final class Trip {
        static final int NONE=0,WAIT=1,ENTER=2,INSIDE=3,EXIT=4;
        int state,side=-1,slot;
        /** Steering target this step and whether to stop on it. */
        float x,y;boolean hold;
        /** Overrides the route while the boat is passing the lock; false to follow the route. */
        boolean steer(Game g,HarborTraffic.Craft c){
            HarborLock lock=g.chicago.lock;Body b=c.body;
            if(state==NONE){
                // Leaving a queue place for the other one is a lock passage.
                int at=c.leg-c.dir;if(at<0 || at>=c.points())return false;
                boolean fromLake=near(c,at,LAKE_WAIT),fromRiver=near(c,at,RIVER_WAIT);
                boolean toRiver=near(c,c.leg,RIVER_WAIT),toLake=near(c,c.leg,LAKE_WAIT);
                if(!(fromLake && toRiver || fromRiver && toLake))return false;
                state=WAIT;side=fromLake?HarborLock.LAKE:HarborLock.RIVER;
            }
            if(state==WAIT){
                if(lock.phase==HarborLock.OPEN && lock.gate==side && !lock.exiting() && !lock.priority && count(g,ENTER,-1)+count(g,INSIDE,-1)<SLOTS.length){state=ENTER;slot=places(g,c,side);}
                else{float[] q=queuePoint(side,queuePlace(g,c,side));x=q[0];y=q[1];hold=true;return true;}
            }
            if(state==ENTER){
                if(lock.inside(b) && Physics.length(b.x-slot(side,slot)[0],b.y-slot(side,slot)[1])<20)state=INSIDE;
                else if((lock.phase!=HarborLock.OPEN || lock.priority) && !lock.inside(b) && !lock.nearGateMouth(b,side)){state=WAIT;return steer(g,c);}
                else{float[] s=slot(side,slot);x=s[0];y=s[1];hold=true;return true;}
            }
            if(state==INSIDE){
                if(lock.phase==HarborLock.OPEN && lock.gate==1-side)state=EXIT;
                else{float[] s=slot(side,slot);x=s[0];y=s[1];hold=true;return true;}
            }
            // EXIT: run out past the far queue, then pick the route up again.
            float[] out=queuePoint(1-side,0);
            if(!lock.nearChamber(b) && Physics.length(b.x-out[0],b.y-out[1])<40){state=NONE;side=-1;
                // The far queue place is behind us now: carry on along the route instead of queueing again.
                c.leg=Math.max(0,Math.min(c.points()-1,c.leg+c.dir));return false;}
            x=out[0];y=out[1];hold=false;return true;
        }
        private static boolean near(HarborTraffic.Craft c,int point,float[] p){return Math.abs(c.route[point*2]-p[0])<1 && Math.abs(c.route[point*2+1]-p[1])<1;}
    }
    /** Queue order at a side: boats waiting there sorted by distance to the gate. */
    private static int queuePlace(Game g,HarborTraffic.Craft c,int side){HarborLock lock=g.chicago.lock;int place=0;
        float mine=gateDistance(lock,c.body,side);
        for(HarborTraffic.Craft o:g.harborTraffic.craft)if(o!=c && o.trip!=null && o.trip.state==Trip.WAIT && o.trip.side==side && o.body.active){
            float theirs=gateDistance(lock,o.body,side);if(theirs<mine || theirs==mine && o.body.id<c.body.id)place++;}
        return place;}
    private static float gateDistance(HarborLock lock,Body b,int side){float s=lock.along(b.x,b.y);return side==HarborLock.RIVER?-s:s-lock.length;}
    /** First free chamber berth for a boat entering from a side. */
    private static int places(Game g,HarborTraffic.Craft c,int side){boolean[] taken=new boolean[SLOTS.length];
        for(HarborTraffic.Craft o:g.harborTraffic.craft)if(o!=c && o.trip!=null && (o.trip.state==Trip.ENTER || o.trip.state==Trip.INSIDE))taken[Math.min(o.trip.slot,SLOTS.length-1)]=true;
        for(int i=0;i<taken.length;i++)if(!taken[i])return i;return SLOTS.length-1;}

    /** Lock-goers by passage state, for the lock's cycle decisions. */
    static int count(Game g,int state,int side){int n=0;
        for(HarborTraffic.Craft c:g.harborTraffic.craft)if(c.trip!=null && c.body.active && c.trip.state==state && (side<0 || c.trip.side==side))n++;return n;}
    private ChicagoTraffic(){}
}
