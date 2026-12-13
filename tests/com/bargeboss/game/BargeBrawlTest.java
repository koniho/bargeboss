package com.bargeboss.game;

/** Barge Brawl: quiet entry, open-water layout, rival roping, ram/knock/whip/fling/hose/fireworks rules,
 * train banking, both endings, bumper hulls and a beatable pace. */
final class BargeBrawlTest {
    private static int checks;
    private static void check(boolean ok,String message){checks++;if(!ok)throw new AssertionError(message);}
    static Game game(){Game g=new Game();ReplayInput.veteran(g);g.selectChallenge(Challenges.ISLAND_TAG);g.reset();return g;}
    /** A started field with the tug clear of its own ring and every rival parked at home. */
    static Game field(){
        Game g=game();g.arena.islands.started=true;park(g.tug,1300,1050);
        for(int i=0;i<BargeBrawl.RIVALS;i++)park(g.arena.npcs[i],BargeBrawl.HOME_X[i+1],BargeBrawl.HOME_Y[i+1]);
        return g;
    }
    static void park(Body b,float x,float y){b.x=x;b.y=y;b.angle=0;b.vx=b.vy=b.spin=0;}
    static Body barge(Game g,int k){int n=0;for(int s=BargeBrawl.RIVALS;s<g.cargo.length;s++)if(g.arena.islands.brawl.barge(g.cargo[s]) && n++==k)return g.cargo[s];throw new AssertionError("no barge "+k);}
    static int slot(Game g,Body b){return g.arena.islands.brawl.slot(g,b);}

    static void run(){
        entry();layout();roping();ramming();powers();banking();endings();bumpers();pace();
        System.out.println(checks+" Barge Brawl entry, rival, power, banking, ending and pace assertions passed");
    }
    private static void entry(){
        Game g=game();
        check(g.challengeId==Challenges.ISLAND_BRAWL && g.brawl(),"Thousand Islands opens on Barge Brawl");
        check(Challenges.locationJobs(Challenges.ISLAND_TAG)[0]==Challenges.ISLAND_BRAWL && Challenges.stageEntry(Challenges.ISLAND_BRAWL)==Challenges.ISLAND_TAG,"brawl belongs to the island location");
        for(int t=0;t<170;t++){g.step();check(!g.dialogue.active,"no radio briefing gates the brawl");}
        check(!g.arena.islands.started,"countdown holds the field");
        for(int t=0;t<20;t++)g.step();
        check(g.arena.islands.started && !g.dialogue.active,"field opens after the countdown alone");
    }
    private static void layout(){
        Game g=game();BargeBrawl b=g.arena.islands.brawl;ArenaCourse.Islands course=(ArenaCourse.Islands)g.arena.course;
        for(int h=0;h<BargeBrawl.HOME_X.length;h++)check(course.clearance(BargeBrawl.HOME_X[h],BargeBrawl.HOME_Y[h])>=60,"home ring "+h+" sits in open water");
        check(b.spawnPoints()>=20,"many open-water barge spawn points: "+b.spawnPoints());
        check(b.afloat(g)==BargeBrawl.AFLOAT,"field opens with a full set of barges");
        for(Body x:g.cargo)if(b.barge(x))check(!BargeBrawl.nearHome(x.x,x.y,BargeBrawl.SPAWN_CLEAR) && course.clearance(x.x,x.y)>=60,"barges spawn clear of homes and land");
        Body service=VehicleCatalog.serviceTug(0,0,0);
        for(int i=0;i<BargeBrawl.RIVALS;i++){
            Body r=g.arena.npcs[i];
            check(r.rivalTug && g.cargo[i]==r && r.id>0,"rival "+i+" is a liftable tug in its cargo slot");
            check(r.half==service.half && r.radius==service.radius && r.mass==service.mass,"rival tugs share the short tug hull");
            check(VehicleCatalog.hullAtlas(g,r,true)==SpriteAtlas.TEACHER_TUG,"rivals wear the registered instructor paint");
            check(!g.tow.canAttach(g,r,g.tug),"rival tugs cannot be lassoed");
        }
        check(g.tow.canAttach(g,barge(g,0),g.tug),"free barges can be lassoed");
    }
    private static void roping(){
        Game g=field();BargeBrawl b=g.arena.islands.brawl;Body r=g.arena.npcs[0],x=barge(g,0);
        park(r,x.x-60,x.y);String before=g.notice;
        for(int t=0;t<BargeBrawl.ROPE_TICKS-1;t++)b.pilot(g,0);
        check(!g.tow.connected(x,r),"rival needs the full throw time to rope a barge");
        b.pilot(g,0);
        check(g.tow.connected(x,r) && b.owner(g,x)==0,"rival ropes the barge after its throw");
        check(g.tow.incoming(x).leaderEnd==-(r.half+7),"rival tows from its stern");
        check(before==null?g.notice==null || !g.notice.startsWith("TOWLINE"):g.notice.equals(before),"a rival catch stays out of the player's notices");
        check(b.pilot(g,0) && b.target[0]==null,"loaded rival heads home");
    }
    private static void ramming(){
        // Ramming a rival's bow stuns it and cuts its train loose.
        Game g=field();BargeBrawl b=g.arena.islands.brawl;Body r=g.arena.npcs[0],x=barge(g,0);
        park(r,1500,700);park(x,1440,700);check(g.tow.attach(g,x,r,false),"rival takes a tow");
        park(g.tug,1500,724);g.tug.vy=-30;g.arena.step(g,g.splashes);
        check(g.arena.stunned[0]>0 && !g.tow.connected(x,r) && b.owner(g,x)==-2,"ram stuns the rival and drops its tow");
        // A rival ramming a barge on your line knocks it (and anything behind it) loose.
        g=field();b=g.arena.islands.brawl;r=g.arena.npcs[1];x=barge(g,0);Body y=barge(g,1);
        park(g.tug,1300,1050);park(x,1240,1050);park(y,1180,1050);
        check(g.tow.attach(g,x,g.tug) && g.tow.attach(g,y,x),"two-barge train");
        park(r,1160,1022);r.vy=40;b.step(g);
        check(!g.tow.connected(y,g.tug) && g.tow.connected(x,g.tug) && b.knockCooldown[1]>0 && g.arena.stunned[1]==0,"rival ram knocks the tail barge off your line");
        b.step(g);check(b.knockCooldown[1]==BargeBrawl.KNOCK_COOLDOWN-1,"one knock per contact window");
        // A tail whipping into a rival stuns it instead.
        g=field();b=g.arena.islands.brawl;r=g.arena.npcs[2];x=barge(g,0);
        park(g.tug,1300,1050);park(x,1240,1050);check(g.tow.attach(g,x,g.tug),"towing one barge");
        park(r,1240,1022);x.vy=-50;b.step(g);
        check(g.arena.stunned[2]>0 && g.tow.connected(x,g.tug),"tail whip stuns the rival and keeps your barge");
        // A flung (free, fast) barge stuns the rival it hits.
        g=field();b=g.arena.islands.brawl;r=g.arena.npcs[0];x=barge(g,0);
        park(x,1500,700);park(r,1560,700);x.vx=45;b.step(g);
        check(g.arena.stunned[0]>0,"a flung barge stuns a rival");
        park(x,1500,900);park(r,1560,900);x.vx=10;g.arena.stunned[1]=0;park(g.arena.npcs[1],1560,900);g.arena.npcs[0].x=2000;b.step(g);
        check(g.arena.stunned[1]==0,"a drifting barge does not");
    }
    private static void powers(){
        // Fire monitor: usable only on your line; water soaks and shoves; the hose runs dry.
        Game g=field();BargeBrawl b=g.arena.islands.brawl;Body x=barge(g,0),r=g.arena.npcs[0];int s=slot(g,x);
        x.ability=BargeAbilities.FIRE;b.charge[s]=BargeBrawl.HOSE_TICKS;
        check(!b.equipmentReady(g,x) && !g.abilities.reveal(g,x),"free power barge cannot be used");
        park(g.tug,1300,1050);park(x,1240,1050);check(g.tow.attach(g,x,g.tug),"power barge on the line");
        check(b.equipmentReady(g,x) && g.abilities.reveal(g,x) && g.abilities.selected==x,"power barge on your line selects");
        for(int k=0;k<BargeBrawl.SOAK_STUN-1;k++)check(b.douse(g,r.x,r.y,120,0),"water on a rival hull lands");
        check(g.arena.stunned[0]==0 && r.vx>0,"water shoves before it stuns");
        b.douse(g,r.x,r.y,120,0);check(g.arena.stunned[0]>0,"a full soak stuns the rival");
        check(!b.douse(g,r.x+400,r.y,120,0),"water on open water hits no rival");
        g.abilities.spraying=true;for(int t=0;t<BargeBrawl.HOSE_TICKS;t++)b.step(g);
        check(x.ability==BargeAbilities.NONE && g.abilities.selected==null,"the hose runs dry and the barge goes plain");
        check(!g.abilities.reveal(g,x),"spent barge no longer selects, so a tap releases it");
        // Fireworks: each launch dazzles rivals in range; two shots.
        g=field();b=g.arena.islands.brawl;x=barge(g,0);s=slot(g,x);x.ability=BargeAbilities.FIREWORKS;b.charge[s]=BargeBrawl.FIREWORK_SHOTS;
        park(g.tug,1300,1050);park(x,1240,1050);check(g.tow.attach(g,x,g.tug),"fireworks barge on the line");
        park(g.arena.npcs[0],1240,1250);park(g.arena.npcs[1],1240,1050+BargeBrawl.FIREWORK_BLAST+60);
        x.abilityLaunches++;b.step(g);
        check(g.arena.stunned[0]>0 && g.arena.stunned[1]==0 && x.ability==BargeAbilities.FIREWORKS,"a launch dazzles rivals in range only");
        x.abilityLaunches++;b.step(g);check(x.ability==BargeAbilities.NONE,"two launches spend the fireworks");
    }
    private static void banking(){
        Game g=field();BargeBrawl b=g.arena.islands.brawl;Body x=barge(g,0),y=barge(g,1);int sx=slot(g,x),sy=slot(g,y);
        park(g.tug,1300,1050);park(x,1240,1050);park(y,1180,1050);
        check(g.tow.attach(g,x,g.tug) && g.tow.attach(g,y,x),"two-barge train");
        park(g.tug,BargeBrawl.HOME_X[0],BargeBrawl.HOME_Y[0]);park(x,BargeBrawl.HOME_X[0]+60,BargeBrawl.HOME_Y[0]);park(y,BargeBrawl.HOME_X[0]+120,BargeBrawl.HOME_Y[0]);
        b.step(g);
        check(b.banked[0]==2 && g.delivered==2 && !x.active && !y.active && g.cargo[sx]!=x && g.cargo[sy]!=y && g.tow.count()==0,"the whole train banks at once and leaves the water");
        int afloat=b.afloat(g);for(int t=0;t<=BargeBrawl.SPAWN_COOLDOWN;t++)b.step(g);
        check(b.afloat(g)==afloat+1,"new barges float in after a bank");
        int power=0;for(int k=0;k<12;k++)b.spawn(g);for(Body c:g.cargo)if(b.barge(c) && c.ability!=BargeAbilities.NONE)power++;
        check(power>0,"every third spawn is a power barge");
        // A stunned rival in its own ring banks nothing.
        g=field();b=g.arena.islands.brawl;Body r=g.arena.npcs[1];x=barge(g,0);
        park(x,BargeBrawl.HOME_X[2]-60,BargeBrawl.HOME_Y[2]);check(g.tow.attach(g,x,r,false),"rival tows into its ring");
        g.arena.stunned[1]=50;b.lastStun[1]=50;b.step(g);check(b.banked[2]==0,"stunned rival cannot bank");
        g.arena.stunned[1]=0;b.lastStun[1]=0;b.step(g);check(b.banked[2]==1 && b.pause[1]==BargeBrawl.BANK_PAUSE,"rival banks in its ring, then pauses there");
    }
    private static void endings(){
        Game g=field();BargeBrawl b=g.arena.islands.brawl;Body x=barge(g,0);
        b.banked[0]=BargeBrawl.GOAL-1;park(g.tug,1300,1050);park(x,1240,1050);check(g.tow.attach(g,x,g.tug),"last barge on the line");
        park(g.tug,BargeBrawl.HOME_X[0],BargeBrawl.HOME_Y[0]);park(x,BargeBrawl.HOME_X[0]+60,BargeBrawl.HOME_Y[0]);
        b.step(g);check(b.winner==0 && g.arena.won && g.goalComplete() && !g.goalFailed(),"banking five wins");
        g.step();check(g.mode==Game.FINISH && g.career.bestStars(Challenges.ISLAND_BRAWL)==1 && g.challengeId==Challenges.ISLAND_BRAWL,"a win ends on results and records completion, no rating");
        g=field();b=g.arena.islands.brawl;Body r=g.arena.npcs[0];x=barge(g,0);b.banked[1]=BargeBrawl.GOAL-1;
        park(x,BargeBrawl.HOME_X[1]-60,BargeBrawl.HOME_Y[1]);check(g.tow.attach(g,x,r,false),"rival hauls its last barge");
        b.step(g);check(b.winner==1 && g.arena.finished && !g.arena.won && g.goalFailed() && !g.goalComplete(),"a rival banking five ends the brawl in a loss");
    }
    private static void bumpers(){
        Game g=field();Body r=g.arena.npcs[0],x=barge(g,0);
        park(g.tug,1300,1050);park(r,1300,1010);r.vy=160;park(x,1300,1100);x.vy=-160;
        for(int t=0;t<4;t++)g.step();
        check(g.hull==100 && r.health==100,"brawl hulls are bumper boats: hard contacts cost no hull");
    }
    /** Uncontested rivals take over a minute; a plain greedy bot still beats them. */
    private static void pace(){
        Game g=game();int t=0;
        for(;t<60*60*5 && !g.arena.finished;t++)g.step();
        check(g.arena.finished && !g.arena.won && t>=70*60 && t<=180*60,"idle tug loses to rivals in "+t/60+" s");
        g=game();BargeBrawl b=g.arena.islands.brawl;
        for(t=0;t<60*60*5 && !g.arena.finished;t++){
            if(!g.arena.islands.started){g.step();continue;}
            Body free=b.nearestFree(g,-1,g.tug.x,g.tug.y);
            boolean loaded=b.carried(g,g.tug)>0 || free==null;
            float tx=loaded?BargeBrawl.HOME_X[0]:free.x,ty=loaded?BargeBrawl.HOME_Y[0]:free.y;
            if(!loaded && Physics.length(free.x-g.tug.x,free.y-g.tug.y)<150)g.tow.attach(g,free,g.tug);
            if(!((ArenaCourse.Islands)g.arena.course).clearPath(g.tug.x,g.tug.y,tx,ty)){int hop=g.arena.nextHop(g.arena.node(g.tug.x,g.tug.y),g.arena.node(tx,ty));tx=g.arena.course.nodeX[hop];ty=g.arena.course.nodeY[hop];}
            ReplayInput.throttle(g,tx-g.tug.x,ty-g.tug.y);g.step();
        }
        check(g.arena.won && b.winner==0,"a greedy throttle bot wins the brawl in "+t/60+" s");
    }
}
