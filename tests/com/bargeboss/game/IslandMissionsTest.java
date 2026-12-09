package com.bargeboss.game;

/** Objective boundaries, race direction, continuous rivals, recovery and deterministic mission endings. */
public final class IslandMissionsTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Game game(int id){Game g=new Game();ReplayInput.veteran(g);g.selectChallenge(Challenges.ISLAND_TAG);g.reset();g.startArenaRound(id);g.dialogue.close(g);g.arena.islands.briefed=g.arena.islands.started=true;return g;}
    static void cross(Game g,int sequence){IslandMissions m=g.arena.islands;int k=m.gate(sequence),prev=m.gate(sequence+7);float dx=IslandMissions.X[k]-IslandMissions.X[prev],dy=IslandMissions.Y[k]-IslandMissions.Y[prev],len=Physics.length(dx,dy);dx/=len;dy/=len;
        if(sequence==0){dx=m.job==Challenges.ISLAND_REMATCH?0:1;dy=m.job==Challenges.ISLAND_REMATCH?1:0;}
        m.oldX[0]=IslandMissions.X[k]-dx*10;m.oldY[0]=IslandMissions.Y[k]-dy*10;g.tug.x=IslandMissions.X[k]+dx*10;g.tug.y=IslandMissions.Y[k]+dy*10;m.raceStep(g);
    }
    public static void run(){
        check(Challenges.locationJobs(Challenges.ISLAND_TAG).length==8,"eight island missions in saved catalog");
        Game g=game(Challenges.ISLAND_TAG);IslandMissions m=g.arena.islands;
        check(g.arena.course.gates()==0,"no island bridges or collision gates");
        for(int i=0;i<8;i++){int next=(i+1)%8;check(((ArenaCourse.Islands)g.arena.course).clearPath(IslandMissions.X[i],IslandMissions.Y[i],IslandMissions.X[next],IslandMissions.Y[next]),"full hull clearance on race leg "+i);}
        check(!m.crossed(0,610,580,590,580),"reverse start crossing rejected");
        check(!m.crossed(0,590,800,610,800),"outside start flags rejected");
        check(!g.tow.canAttach(g,g.arena.npcs[0],g.tug),"no lasso shortcuts during race");
        cross(g,3);check(m.progress==0,"skipped gates cannot advance race");
        Body first=g.arena.npcs[0];
        for(int i=0;i<17;i++)cross(g,i);
        check(g.arena.won,"two ordered laps win");g.step();
        check(g.challengeId==Challenges.ISLAND_CHASE && g.arena.npcs[0]==first && g.career.bestStars(Challenges.ISLAND_TAG)>0,"same racers taunt after win and career banks race");
        check(!g.arena.islands.started,"showdown awaits owned radio reply");
        g=game(Challenges.ISLAND_REMATCH);for(int i=0;i<17;i++)cross(g,i);check(g.arena.won,"reverse race wins its event");
        g=game(Challenges.ISLAND_TAG);m=g.arena.islands;m.rivalProgress[0]=16;int k=m.gate(16),prev=m.gate(23);float dx=IslandMissions.X[k]-IslandMissions.X[prev],dy=IslandMissions.Y[k]-IslandMissions.Y[prev],len=Physics.length(dx,dy);dx/=len;dy/=len;m.oldX[1]=IslandMissions.X[k]-dx*10;m.oldY[1]=IslandMissions.Y[k]-dy*10;g.arena.npcs[0].x=IslandMissions.X[k]+dx*10;g.arena.npcs[0].y=IslandMissions.Y[k]+dy*10;m.raceStep(g);check(g.goalFailed(),"a rival can win the race");
        g=game(Challenges.ISLAND_CHASE);m=g.arena.islands;Body b=g.arena.npcs[0];
        check(!g.tow.canAttach(g,b,g.tug),"showdown requires a bump first");
        b.x=g.tug.x;b.y=g.tug.y;b.angle=g.tug.angle=0;b.vx=10;g.tug.vx=20;
        g.arena.step(g,g.splashes);check(m.bumped[0] && g.arena.stunned[0]>0,"stun records bump before impact changes velocity");
        m.bumped[0]=true;check(g.tow.attach(g,b,g.tug),"bumped rival accepts tow");
        Body attacker=g.arena.npcs[1];g.arena.npcs[2].x=2300;g.arena.npcs[2].y=1100;
        for(int hit=1;hit<=3;hit++){
            m.hitCooldown=0;m.contact[1]=false;attacker.x=g.tug.x;attacker.y=g.tug.y;attacker.vx=40;g.tug.vx=0;m.impacts(g);
            check(g.tow.count()==(hit<3?1:0),"separate impact "+hit+" has correct tow result");
            m.impacts(g);check(m.lineHits==(hit<3?hit:0),"sustained contact is not a second hit");
        }
        check(!g.arena.finished,"snapped line is recoverable, not mission failure");
        for(int i=0;i<3;i++){
            b=g.arena.npcs[i];m.bumped[i]=true;check(g.tow.attach(g,b,g.tug),"recapture after line snap");b.x=m.moorX[i];b.y=m.moorY[i];b.vx=b.vy=0;
            for(int t=0;t<119;t++)m.tieStep(g);check(!g.arena.corralled[i],"must hold full tie duration");m.tieStep(g);check(g.arena.corralled[i] && b.awaitingPickup && !g.tow.connected(b,g.tug),"island tie detaches and anchors boat");
        }
        check(g.arena.won,"three tied racers complete showdown");
        g=game(Challenges.ISLAND_SLALOM);m=g.arena.islands;int initial=g.arena.limit;
        for(int i=0;i<16;i++){g.tug.x=IslandMissions.X[i%8];g.tug.y=IslandMissions.Y[i%8];m.slalom(g);}
        check(g.arena.won && g.arena.limit==initial+16*420 && g.arena.nitro>0,"slalom banks time, boosts and finishes");
        g=game(Challenges.ISLAND_COURIER);m=g.arena.islands;
        for(int delivery=0;delivery<3;delivery++){
            g.tug.x=m.pickupX;g.tug.y=m.pickupY;g.tug.vx=g.tug.vy=0;for(int t=0;t<45;t++)m.courier(g);check(m.parcel==delivery,"slow boarding loads parcel");
            int dest=IslandMissions.DESTINATIONS[delivery];g.tug.x=IslandMissions.X[dest];g.tug.y=IslandMissions.Y[dest];m.courier(g);
        }
        check(g.arena.won,"three distinct courier runs complete");
        g=game(Challenges.ISLAND_COVE);m=g.arena.islands;
        for(int cove=0;cove<3;cove++){
            int point=m.coveGate();g.tug.x=IslandMissions.X[point];g.tug.y=IslandMissions.Y[point];
            for(Body rival:g.arena.npcs){rival.x=g.tug.x;rival.y=g.tug.y;}m.cove(g);check(m.hold==0,"occupied cove does not score");
            for(Body rival:g.arena.npcs){rival.x=150;rival.y=150;}for(int t=0;t<600;t++)m.cove(g);
        }
        check(g.arena.won,"three ten-second cove captures complete");
        g=game(Challenges.ISLAND_RESCUE);m=g.arena.islands;initial=g.arena.limit;
        for(int i=0;i<3;i++){b=g.arena.npcs[i];check(g.tow.attach(g,b,g.tug),"rescue needs no ram");b.x=m.moorX[i];b.y=m.moorY[i];b.vx=b.vy=0;for(int t=0;t<120;t++)m.tieStep(g);}
        check(g.arena.won && g.arena.limit==initial+5400,"each rescue adds thirty seconds");
        for(int id:Challenges.locationJobs(Challenges.ISLAND_TAG)){g=game(id);g.arena.ticks=g.arena.limit-1;g.arena.step(g,g.splashes);check(g.goalFailed(),"timeout fails mission "+id);}
        for(int id=Challenges.ISLAND_CHASE;id<Challenges.ISLAND_SWEEP;id++){
            g=game(id);g.arena.finished=g.arena.won=true;g.step();
            check(g.challengeId==id+1 && g.career.bestStars(id)>0 && g.mode==Game.PLAY,"series advances from mission "+id);
            int retry=g.challengeId;g.reset();check(g.challengeId==retry,"retry keeps current island mission");
        }
        g=game(Challenges.ISLAND_TAG);m=g.arena.islands;m.briefed=m.started=false;
        int ticks=g.arena.ticks;float gridX=g.tug.x;g.step();int token=m.prompt;
        for(int t=0;t<120;t++)g.step();check(g.dialogue.owns(token) && g.arena.ticks==ticks && g.tug.x==gridX,"briefing freezes clock and grid");
        DialogueLifecycleTest.answer(g,0);for(int t=0;t<181;t++)g.step();check(m.started && g.arena.ticks>ticks,"owned reply releases countdown and race");
        g.reset();check(!g.arena.islands.briefed,"retry gets fresh mission-owned briefing");
        // Real integrated rivals must navigate the circuit rather than just pass teleported gate tests.
        g=game(Challenges.ISLAND_TAG);g.hull=100;g.tug.x=150;g.tug.y=1000;
        for(int t=0;t<180*60 && !g.arena.finished;t++){g.hull=100;g.step();}
        check(g.arena.finished && !g.arena.won && g.arena.islands.rivalProgress[0]+g.arena.islands.rivalProgress[1]+g.arena.islands.rivalProgress[2]>=17,"integrated racers can finish a real circuit");
        System.out.println("Eight island missions: ordered races, continuity, tie-ups, impact recovery and objective endings passed");
    }
    public static void main(String[] args){run();}
}
