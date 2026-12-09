package com.bargeboss.game;

/** Actual shared daytime chase, holding pen and lighthouse foundations. */
public final class WakePatrolReview {
    public static void main(String[] args)throws Exception {
        for(String scene:new String[]{"montrose-wake-beach","montrose-wake-pen","montrose-wake-callouts"}){
            Game g=new Game();ProfileScenario.prepare(g,scene,1333,750);
            MontroseReview.capture(g,scene);
        }
        Game held=ReplayInput.montroseJob(Challenges.WAKE_PATROL);held.configureCanvas(1333,750);
        WakePatrolJob job=(WakePatrolJob)held.job;
        for(int i=0;i<WakePatrolJob.SPEEDERS;i++){
            Body b=job.speeders[i];held.tug.x=b.x;held.tug.y=b.y;job.step(held);
            b.awaitingPickup=false;b.x=WakePatrolJob.RING_X;b.y=WakePatrolJob.RING_Y;b.vx=b.vy=0;
            for(int t=0;t<WakePatrolJob.WARP+2;t++)job.step(held);
        }
        held.tug.x=WakePatrolJob.RING_X;held.tug.y=WakePatrolJob.RING_Y+80;
        held.layout=Layout.focused(1333,750,WakePatrolJob.RING_X,WakePatrolJob.SLOT_Y[2],.9f,666,420);
        MontroseReview.capture(held,"montrose-wake-pen-full");
        Game g=ReplayInput.montroseJob(Challenges.WAKE_PATROL);g.configureCanvas(1333,750);
        for(int id=0;id<3;id++){
            float x=MontroseBeaconArt.x(id),y=MontroseBeaconArt.y(id);
            g.layout=Layout.focused(1333,750,x,y,3,666,460);
            MontroseReview.capture(g,"montrose-lighthouse-foundation-"+id);
        }
    }
}
