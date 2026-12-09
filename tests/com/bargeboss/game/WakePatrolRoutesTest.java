package com.bargeboss.game;

/** Real collision and steering regression: connected fairways, long roaming, pursuit and stalled recovery. */
final class WakePatrolRoutesTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static void run(){
        int edges=0;
        for(int a=0;a<WakePatrolRoutes.COUNT;a++){
            check(WakePatrolRoutes.clearPoint(WakePatrolRoutes.x(a),WakePatrolRoutes.y(a)),"route pocket is hull clear: "+a);
            for(int b=0;b<WakePatrolRoutes.COUNT;b++){
                check(WakePatrolRoutes.NEXT[a][b]>=0,"all harbor/beach routes are connected");
                if(b<a && WakePatrolRoutes.LINKS[a][b]){
                    check(WakePatrolRoutes.clear(WakePatrolRoutes.x(a),WakePatrolRoutes.y(a),WakePatrolRoutes.x(b),WakePatrolRoutes.y(b)),"route span clears docks, shore, moored hulls and compound");edges++;
                }
            }
        }
        Game g=ReplayInput.montroseJob(Challenges.WAKE_PATROL);WakePatrolJob w=(WakePatrolJob)g.job;
        int[] oldArrivals=new int[6];float[] oldX=new float[6],oldY=new float[6];boolean[] seen=new boolean[WakePatrolRoutes.COUNT];
        g.tug.x=4000;g.tug.y=0;
        for(int t=0;t<36000;t++){
            if(t%1200==0)for(int i=0;i<6;i++){oldArrivals[i]=w.arrivals[i];oldX[i]=w.speeders[i].x;oldY[i]=w.speeders[i].y;}
            w.motion(g);
            for(int i=0;i<6;i++){
                Body b=w.speeders[i];seen[w.at[i]]=true;
                check(Float.isFinite(b.x) && Float.isFinite(b.y) && MontroseHarbor.contains(b.x,b.y),"roaming speeder remains afloat");
                if(t%1200==1199)check(w.arrivals[i]>oldArrivals[i] || Physics.length(b.x-oldX[i],b.y-oldY[i])>25,"speeder makes progress every twenty seconds: "+i+" tick "+t+" at "+b.x+","+b.y+" target "+w.spot[i]);
            }
        }
        int stars=0,rows=0,beach=0;
        for(int i=0;i<seen.length;i++)if(seen[i]){
            float x=WakePatrolRoutes.x(i),y=WakePatrolRoutes.y(i);
            if(x<550 && y<-400 && y>-1000)stars++;
            if(x>550 && x<2000 && y<-150 && y>-1150)rows++;
            if(y<-2200)beach++;
        }
        check(stars>=8 && rows>=20 && beach>=4,"speeders visit star docks, long rows and beach: "+stars+"/"+rows+"/"+beach);
        for(int i=0;i<6;i++)check(w.arrivals[i]>35,"every speeder keeps roaming");
        // Pursuit follows behind each speeder in turn; no mid-leg shortcuts through piers.
        for(int t=0;t<12000;t++){
            Body b=w.speeders[(t/2000)%6];g.tug.x=b.x-100*(float)StrictMath.cos(b.angle);g.tug.y=b.y-100*(float)StrictMath.sin(b.angle);
            w.motion(g);for(Body boat:w.speeders)check(MontroseHarbor.contains(boat.x,boat.y),"pursued speeder stays in navigable water");
        }
        g.tug.x=4000;g.tug.y=0;Body b=w.speeders[0];float x=WakePatrolRoutes.x(0),y=WakePatrolRoutes.y(0);
        b.x=x;b.y=y;b.vx=b.vy=0;int recovery=w.recoveries[0];
        for(int t=0;t<310;t++){b.x=x;b.y=y;b.vx=b.vy=0;w.motion(g);}
        check(w.recoveries[0]>recovery,"blocked progress triggers re-routing");
        for(int t=0;t<1200;t++)w.motion(g);
        check(Physics.length(b.x-x,b.y-y)>80,"released speeder escapes its blocked position");
        System.out.println("Wake routes: "+edges+" swept-clear spans, ten-minute roaming coverage, pursuit and stalled recovery passed");
    }
    public static void main(String[] args){run();}
}
