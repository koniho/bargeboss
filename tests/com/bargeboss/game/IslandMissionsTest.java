package com.bargeboss.game;

/** Objective boundaries, race direction, continuous rivals, recovery and deterministic mission endings. */
public final class IslandMissionsTest {
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    static Game game(int id){Game g=new Game();ReplayInput.veteran(g);g.selectChallenge(Challenges.ISLAND_TAG);g.reset();g.startArenaRound(id);g.dialogue.close(g);g.arena.islands.briefed=g.arena.islands.started=true;return g;}
    static void cross(Game g,int sequence){IslandMissions m=g.arena.islands;int k=m.gate(sequence);float dx=m.legX(sequence),dy=m.legY(sequence);
        m.oldX[0]=m.gx(k)-dx*10;m.oldY[0]=m.gy(k)-dy*10;g.tug.x=m.gx(k)+dx*10;g.tug.y=m.gy(k)+dy*10;m.raceStep(g);
    }
    /** Every leg of the active route keeps full hull clearance from island rims and shore. */
    static void routeClear(Game g,String name){
        IslandMissions m=g.arena.islands;ArenaCourse.Islands course=(ArenaCourse.Islands)g.arena.course;
        for(int i=0;i<m.count();i++){int next=(i+1)%m.count();check(course.clearPath(m.gx(i),m.gy(i),m.gx(next),m.gy(next)),"full hull clearance on "+name+" leg "+i);}
    }
    /** Changes of turn direction round the lap. Wrapping one island takes same-direction turns, so a weave
     * past alternating sides of N islands gives about N changes; a plain loop gives none. */
    static int weaves(IslandMissions m){
        int n=m.count(),turns=0,last=0;
        for(int s=0;s<n;s++){
            float cross=m.legX(s)*m.legY(s+1)-m.legY(s)*m.legX(s+1);int sign=cross>.2f?1:cross<-.2f?-1:0;
            if(sign!=0 && last!=0 && sign!=last)turns++;if(sign!=0)last=sign;
        }
        return turns;
    }
    public static void run(){
        check(Challenges.locationJobs(Challenges.ISLAND_TAG).length==9 && Challenges.locationJobs(Challenges.ISLAND_TAG)[0]==Challenges.ISLAND_BRAWL,"Barge Brawl leads the nine island jobs in the saved catalog");
        Game g=game(Challenges.ISLAND_TAG);IslandMissions m=g.arena.islands;
        check(g.arena.course.gates()==0,"no island bridges or collision gates");
        routeClear(g,"race");check(m.count()==20 && weaves(m)>=6,"race weaves in and out of the islands: "+weaves(m)+" side changes");
        for(int s=0;s<m.count();s++){int k=m.gate(s);check(m.postLeft[k]>=40 && m.postRight[k]>=40,"gate "+k+" spans open water");}
        float sx=m.gx(0),sy=m.gy(0),dx0=m.legX(0),dy0=m.legY(0);
        check(!m.crossed(0,sx+dx0*10,sy+dy0*10,sx-dx0*10,sy-dy0*10),"reverse start crossing rejected");
        check(!m.crossed(0,sx-dx0*10-dy0*200,sy-dy0*10+dx0*200,sx+dx0*10-dy0*200,sy+dy0*10+dx0*200),"outside start flags rejected");
        check(((ArenaCourse.Islands)g.arena.course).contains(g.tug.x,g.tug.y),"tug grid on open water");
        for(Body r:g.arena.npcs)check(((ArenaCourse.Islands)g.arena.course).clearance(r.x,r.y)>=26,"rival grid on open water");
        check(m.boosts!=null && m.boosts.count()>=m.count(),"boost arrows on every race leg");
        for(int i=0;i<m.boosts.count();i++)check(((ArenaCourse.Islands)g.arena.course).clearance(m.boosts.x[i],m.boosts.y[i])>=26,"boost arrow "+i+" on open water");
        check(!g.tow.canAttach(g,g.arena.npcs[0],g.tug),"no lasso shortcuts during race");
        cross(g,3);check(m.progress==0,"skipped gates cannot advance race");
        Body first=g.arena.npcs[0];
        for(int i=0;i<m.finish()-1;i++)cross(g,i);check(!g.arena.won,"race needs every gate of both laps");
        cross(g,m.finish()-1);check(g.arena.won,"two ordered laps win");g.step();
        check(g.challengeId==Challenges.ISLAND_CHASE && g.arena.npcs[0]==first && g.career.bestStars(Challenges.ISLAND_TAG)>0,"same racers taunt after win and career banks race");
        check(!g.arena.islands.started && g.arena.islands.boosts==null,"showdown awaits owned radio reply without race arrows");
        g=game(Challenges.ISLAND_REMATCH);m=g.arena.islands;
        check(m.gate(1)==m.count()-1 && ((ArenaCourse.Islands)g.arena.course).contains(g.tug.x,g.tug.y),"rematch runs the weave in reverse from open water");
        check(m.boosts.dx[0]*m.legX(1)+m.boosts.dy[0]*m.legY(1)>.99f,"rematch arrows point the reverse way");
        for(int i=0;i<m.finish();i++)cross(g,i);check(g.arena.won,"reverse race wins its event");
        g=game(Challenges.ISLAND_TAG);m=g.arena.islands;int last=m.finish()-1;m.rivalProgress[0]=last;int k=m.gate(last);float dx=m.legX(last),dy=m.legY(last);m.oldX[1]=m.gx(k)-dx*10;m.oldY[1]=m.gy(k)-dy*10;g.arena.npcs[0].x=m.gx(k)+dx*10;g.arena.npcs[0].y=m.gy(k)+dy*10;m.raceStep(g);check(g.goalFailed(),"a rival can win the race");
        // Boost arrows: following one starts a burst, chaining builds a combo, the wrong way does nothing.
        g=game(Challenges.ISLAND_TAG);m=g.arena.islands;IslandBoosts boost=m.boosts;
        g.tug.x=boost.x[0];g.tug.y=boost.y[0];g.tug.vx=-boost.dx[0]*60;g.tug.vy=-boost.dy[0]*60;boost.step(g,new Body[0]);
        check(boost.ticks[0]==0 && g.arena.speedFactor()==1,"arrow taken the wrong way gives nothing");
        g.tug.vx=boost.dx[0]*60;g.tug.vy=boost.dy[0]*60;boost.step(g,new Body[0]);
        check(boost.ticks[0]==IslandBoosts.BOOST_TICKS && boost.combo[0]==1 && g.arena.speedFactor()==IslandBoosts.BOOST,"following an arrow boosts the tug");
        boost.step(g,new Body[0]);check(boost.combo[0]==1,"one arrow cannot retrigger while rearming");
        g.tug.x=boost.x[1];g.tug.y=boost.y[1];g.tug.vx=boost.dx[1]*60;g.tug.vy=boost.dy[1]*60;boost.step(g,new Body[0]);
        check(boost.combo[0]==2 && g.arena.speedFactor()>IslandBoosts.BOOST,"chained arrows build a stronger combo");
        Body racer=g.arena.npcs[1];racer.x=boost.x[2];racer.y=boost.y[2];racer.vx=boost.dx[2]*60;racer.vy=boost.dy[2]*60;boost.step(g,g.arena.npcs);
        check(boost.ticks[2]>0 && boost.factor(2)>1,"rivals ride the arrows too");
        for(int t=0;t<IslandBoosts.COMBO_TICKS+1;t++)boost.step(g,new Body[0]);check(boost.combo[0]==0 && boost.factor(0)==1,"combo and burst expire");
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
            for(int t=0;t<119;t++)m.tieStep(g);check(!g.arena.moored[i],"must hold full tie duration");m.tieStep(g);check(g.arena.moored[i] && b.awaitingPickup && !g.tow.connected(b,g.tug),"island tie detaches and anchors boat");
        }
        check(g.arena.won,"three tied racers complete showdown");
        g=game(Challenges.ISLAND_SLALOM);m=g.arena.islands;int initial=g.arena.limit;
        routeClear(g,"blitz");check(m.count()==16 && weaves(m)>=6,"blitz loops and weaves round the islands: "+weaves(m)+" side changes");
        for(int i=0;i<16;i++){int gate=m.gate(i);g.tug.x=m.gx(gate);g.tug.y=m.gy(gate);m.slalom(g);}
        check(g.arena.won && g.arena.limit==initial+16*IslandMissions.BLITZ_BONUS && initial==IslandMissions.BLITZ_START*60 && m.boosts.ticks[0]>0,"slalom banks time, boosts and finishes");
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
        for(int t=0;t<g.arena.limit && !g.arena.finished;t++){g.hull=100;g.step();}
        m=g.arena.islands;int best=Math.max(m.rivalProgress[0],Math.max(m.rivalProgress[1],m.rivalProgress[2]));
        check(g.arena.finished && !g.arena.won && best>=m.finish(),"integrated racers can finish the real weave: best "+best+" of "+m.finish()+" at tick "+g.arena.ticks);
        System.out.println("Eight island missions: ordered races, continuity, tie-ups, impact recovery and objective endings passed");
    }
    public static void main(String[] args){run();}
}
