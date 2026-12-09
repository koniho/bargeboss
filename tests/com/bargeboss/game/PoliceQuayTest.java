package com.bargeboss.game;

final class PoliceQuayTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void run(){
        Game g=ReplayInput.montroseJob(Challenges.WAKE_PATROL);WakePatrolJob job=(WakePatrolJob)g.job;g.mode=Game.PLAY;
        for(int i=0;i<PoliceQuay.COUNT;i++){
            check(!MontroseHarbor.openWater(PoliceQuay.cleatX(i,1),PoliceQuay.cleatY(i,1)),"mooring cleat is fixed on seawall land");
            check(MontroseHarbor.contains(PoliceQuay.X[i],PoliceQuay.Y[i]),"alongside berth stays in water");
            Body b=job.speeders[i];b.x=WakePatrolJob.RING_X;b.y=WakePatrolJob.RING_Y;b.vx=b.vy=0;b.awaitingPickup=false;job.ticketed[i]=true;g.cargo[i]=b;
            for(int t=0;t<WakePatrolJob.WARP+2;t++){
                job.step(g);float x=b.x,y=b.y;MontroseHarbor.collide(b,null);
                check(Physics.length(b.x-x,b.y-y)<.02f,"crew transfer clears seawall and docks: berth "+i+" tick "+t);
            }
            check(job.impounded[i],"six delivered boats secure alongside");
            check(Math.abs(Physics.angle(b.angle-PoliceQuay.ANGLE[i]))<.01f,"hull lies parallel to its seawall segment");
            for(int j=0;j<i;j++)check(!Physics.touching(b,job.speeders[j],5),"moored boats have separation");
        }
        for(int i=1;i<6;i++)check(PoliceQuay.depth(g,i)>=PoliceQuay.depth(g,i-1),"seawall fittings sort with vessels");
        System.out.println("Police quay: six shore cleats, parallel hulls, clear transfers and depth order passed");
    }
    public static void main(String[]args){run();}
}
