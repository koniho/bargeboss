package com.bargeboss.game;

/** Chicago River traffic: lanes stay on the water, boats lock through in both directions without
 * deadlocking the lock, and the tug still gets its turn while sharing cycles with them. */
public final class ChicagoTrafficTest {
    private static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    private static Game stage(){Game g=new Game();g.challengeId=Challenges.CHICAGO;g.reset();return g;}
    private static void route(float[] r,boolean loop,String name){int n=r.length/2;
        for(int i=0;i<n;i++){check(ChicagoRiver.contains(r[i*2],r[i*2+1]),name+" point "+i+" is water");
            if(i==n-1 && !loop)break;int j=(i+1)%n;
            for(int k=1;k<20;k++){float t=k/20f;check(ChicagoRiver.contains(r[i*2]+(r[j*2]-r[i*2])*t,r[i*2+1]+(r[j*2+1]-r[i*2+1])*t),name+" leg "+i+" stays on the water");}}}
    public static void run(){
        Game g=stage();
        check(g.harborTraffic.craft.length>=18,"Chicago has a busy river");
        for(HarborTraffic.Craft c:g.harborTraffic.craft)check(ChicagoRiver.contains(c.body.x,c.body.y),"every boat starts on the water");
        route(ChicagoTraffic.PIER_TOUR,false,"pier tour");route(ChicagoTraffic.LAKE_LOOP,true,"lake loop");route(ChicagoTraffic.SOUTH_BASIN,true,"south basin");
        float[] loop=ChicagoTraffic.lane(ChicagoTraffic.RIVER,1,22);route(loop,false,"downriver lane");route(ChicagoTraffic.lane(ChicagoTraffic.RIVER,-1,22),false,"upriver lane");
        route(ChicagoTraffic.THROUGH,false,"lock route");
        check(ChicagoTraffic.count(g,ChicagoTraffic.Trip.WAIT,HarborLock.LAKE)==2 && ChicagoTraffic.count(g,ChicagoTraffic.Trip.WAIT,HarborLock.RIVER)==1,"boats start queued at both lock walls");

        // Left alone (tug parked out on the lake), the lock serves the queues in both directions.
        g.tug.x=-1400;g.tug.y=6500;
        HarborLock lock=g.chicago.lock;int cycles=0,last=lock.phase;boolean lakeToRiver=false,riverToLake=false;
        java.util.HashMap<Body,Integer> start=new java.util.HashMap<Body,Integer>();
        for(HarborTraffic.Craft c:g.harborTraffic.craft)if(c.trip!=null)start.put(c.body,lock.side(c.body.x,c.body.y));
        for(int t=0;t<9000;t++){g.tug.x=-1400;g.tug.y=6500;g.tug.vx=g.tug.vy=0;g.step();
            if(lock.phase!=last){if(lock.phase==HarborLock.LEVELLING)cycles++;last=lock.phase;}
            if(lock.phase==HarborLock.OPEN)check(lock.signal(lock.gate)==HarborLock.GREEN,"recreational-only lockage shows green");
            for(HarborTraffic.Craft c:g.harborTraffic.craft){if(c.trip==null || !c.body.active)continue;
                check(ChicagoRiver.contains(c.body.x,c.body.y),"lock-goers stay on the water");
                int was=start.get(c.body),now=lock.side(c.body.x,c.body.y);
                if(c.trip.state==ChicagoTraffic.Trip.NONE && now!=was && !lock.nearChamber(c.body)){if(was==HarborLock.LAKE)lakeToRiver=true;else riverToLake=true;}}}
        check(cycles>=2,"lock cycles for queued boats without the tug ("+cycles+")");
        check(lakeToRiver && riverToLake,"boats lock through in both directions");
        int sunk=0;for(HarborTraffic.Craft c:g.harborTraffic.craft)if(!c.body.active || !ChicagoRiver.contains(c.body.x,c.body.y))sunk++;
        check(sunk==0,"no boat ends up beached or lost");

        // The tug calls at the lake gate in the middle of all this: it gets in within a few cycles.
        g=stage();lock=g.chicago.lock;final HarborLock l=lock;final Game a=g;
        float west=(float)StrictMath.atan2(-lock.axisY,-lock.axisX);int waited=0;boolean in=false;
        for(int t=0;t<12000 && !in;t++){
            if(!(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.LAKE && !lock.exiting())){
                place(g.tug,lock,lock.length+110,10,west);g.step();waited++;continue;}
            place(g.tug,lock,lock.length*.5f,6,west);g.step();
            in=lock.inside(g.tug);
        }
        check(in,"tug gets its turn through the lake gate");
        check(waited<16*60,"commercial priority: the lock cycles straight to the tug ("+waited/60+" s)");
        int s=0;while(s<3000 && !(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER)){place(g.tug,lock,lock.length*.5f,6,west);g.step();s++;}
        check(lock.phase==HarborLock.OPEN && lock.gate==HarborLock.RIVER,"the shared cycle lowers the tug to the river ("+waited+" ticks waiting)");
        // Boaters never give way: a cruiser on a collision course with the stopped tug keeps coming and yells.
        g=stage();HarborTraffic.Craft boat=null;for(HarborTraffic.Craft c:g.harborTraffic.craft)if(c.trip==null && !c.loop){boat=c;break;}
        if(boat==null)boat=g.harborTraffic.craft[0];
        float hx=(float)StrictMath.cos(boat.body.angle),hy=(float)StrictMath.sin(boat.body.angle);
        g.tug.x=boat.body.x+hx*70;g.tug.y=boat.body.y+hy*70;float gap=Physics.length(g.tug.x-boat.body.x,g.tug.y-boat.body.y);
        for(int t=0;t<120;t++){g.tug.vx=g.tug.vy=0;g.step();}
        check(Physics.length(g.tug.x-boat.body.x,g.tug.y-boat.body.y)<gap-20 && boat.shoutTicks>0 || boat.shoutCooldown>0,"boaters hold course at the tug and yell instead of yielding");
        System.out.println("Chicago traffic: "+a.harborTraffic.craft.length+" boats, lock cycles both ways, tug waited "+waited/60+" s for its turn");
    }
    private static void place(Body b,HarborLock lock,float along,float across,float angle){
        b.x=lock.originX+lock.axisX*along-lock.axisY*across;b.y=lock.originY+lock.axisY*along+lock.axisX*across;b.angle=angle;b.vx=b.vy=b.spin=0;}
    public static void main(String[] a){run();}
}
