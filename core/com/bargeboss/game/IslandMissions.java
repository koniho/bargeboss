package com.bargeboss.game;

/** Fixed-step island events; boat integration, lasso and towing remain owned by the shared arena. */
final class IslandMissions {
    static final float[] X={600,1100,1750,2090,2110,1800,1100,620};
    static final float[] Y={580,600,520,580,1080,1140,1100,1100};
    static final int[] DESTINATIONS={4,7,2},PICKUPS={1,5,0},COVES={1,4,7};
    static final int LAPS=2,FINISH=17,TIE_TICKS=120;
    final TagArena a;
    FlotsamSweep sweep;
    int job,prompt,countdown=180,progress,streak,lastGate=-10000,lineHits,hitCooldown,hold,parcel=-1;
    boolean briefed,started;
    final int[] rivalProgress=new int[3],tieTicks=new int[3];
    final boolean[] contact=new boolean[3],bumped=new boolean[3],reapproach=new boolean[3];
    final float[] oldX=new float[4],oldY=new float[4],moorX=new float[3],moorY=new float[3],cleatX=new float[3],cleatY=new float[3];
    float pickupX,pickupY;
    IslandMissions(TagArena arena,int job){a=arena;this.job=job;}
    boolean race(){return job==Challenges.ISLAND_TAG || job==Challenges.ISLAND_REMATCH;}
    boolean towing(){return job==Challenges.ISLAND_CHASE || job==Challenges.ISLAND_RESCUE;}
    int gate(int progress){int k=progress%X.length;return job==Challenges.ISLAND_REMATCH?(X.length-k)%X.length:k;}
    void setup(Game g){
        a.limit=(job==Challenges.ISLAND_SLALOM?30:job==Challenges.ISLAND_RESCUE?120:job==Challenges.ISLAND_COVE?150:240)*60;
        a.it=-1;
        g.tug.x=510;g.tug.y=580;g.tug.angle=race() && job==Challenges.ISLAND_REMATCH?1.57f:0;
        if(job==Challenges.ISLAND_REMATCH){g.tug.x=600;g.tug.y=490;}
        for(int i=0;i<3;i++){
            Body b=a.npcs[i];b.x=420-i*65;b.y=535+i*45;b.angle=0;b.vx=b.vy=b.spin=0;
            if(job==Challenges.ISLAND_REMATCH){b.x=555+i*45;b.y=420-i*65;b.angle=1.57f;}
            int island=new int[]{0,6,13}[i];float[] land=ArenaCourse.Islands.ISLES[island];
            cleatX[i]=land[0]+land[2]-8;cleatY[i]=land[1];moorX[i]=land[0]+land[2]+85;moorY[i]=land[1];
            if(!race()){int n=a.node(X[2+i*2],Y[2+i*2]);b.x=a.course.nodeX[n];b.y=a.course.nodeY[n];a.goal[i]=n;}
            oldX[i+1]=b.x;oldY[i+1]=b.y;
        }
        oldX[0]=g.tug.x;oldY[0]=g.tug.y;pickupX=X[1];pickupY=Y[1];
        if(job==Challenges.ISLAND_SWEEP){sweep=new FlotsamSweep(g);sweep.attach(g);FlotsamView.prepare();a.limit=300*60;}
    }
    String event(){return job==Challenges.ISLAND_TAG?"islands.race":job==Challenges.ISLAND_CHASE?"islands.showdown":job==Challenges.ISLAND_SLALOM?"islands.slalom":job==Challenges.ISLAND_COURIER?"islands.courier":job==Challenges.ISLAND_COVE?"islands.cove":job==Challenges.ISLAND_RESCUE?"islands.rescue":job==Challenges.ISLAND_REMATCH?"islands.rematch":"islands.sweep";}
    /** Own the acknowledgement token and freeze simulation until the organizer releases the field. */
    boolean briefing(Game g){
        if(!briefed){
            if(g.dialogue.active)return true;
            if(!DialogueBook.showOverride(g,event()))throw new IllegalStateException("Missing island briefing: "+event());
            prompt=g.dialogue.promptId();briefed=true;return true;
        }
        if(!started){
            if(g.dialogue.resultFor(prompt)<0)return true;
            if(g.dialogue.owns(prompt))g.dialogue.close(g);
            if(countdown>0){countdown--;if(countdown%60==0){g.haptic(Game.HAPTIC_TICK);g.tell(countdown==0?"GO!":Integer.toString(countdown/60));}return true;}
            started=true;
        }
        return false;
    }
    void showdown(Game g){
        job=g.challengeId=Challenges.ISLAND_CHASE;a.finished=a.won=false;a.ticks=0;a.limit=300*60;
        progress=g.delivered=0;briefed=started=false;prompt=0;countdown=0;
        g.tow.release(g);lineHits=0;
        for(int i=0;i<3;i++){a.goal[i]=a.node(a.npcs[i].x,a.npcs[i].y);a.yell(i,TAUNTS,true);}
    }
    private static final String[] TAUNTS={"LUCKY LAP, TUG!","CATCH US FIRST!","WINNER BUYS THE PAINT!"};
    void step(Game g){
        if(hitCooldown>0)hitCooldown--;
        impacts(g);
        if(sweep!=null)sweep.step(g);
        else if(race())raceStep(g);
        else if(towing())tieStep(g);
        else if(job==Challenges.ISLAND_SLALOM)slalom(g);
        else if(job==Challenges.ISLAND_COURIER)courier(g);
        else cove(g);
        oldX[0]=g.tug.x;oldY[0]=g.tug.y;
        for(int i=0;i<3;i++){oldX[i+1]=a.npcs[i].x;oldY[i+1]=a.npcs[i].y;}
        if(a.ticks>=a.limit && !a.finished){a.finished=true;a.won=false;g.tell("TIME! TRY ANOTHER RUN.");}
    }
    void impacts(Game g){
        for(int i=0;i<3;i++){
            Body b=a.npcs[i];boolean touching=!a.corralled[i] && Physics.touching(g.tug,b,6);
            if(touching && !contact[i] && Physics.length(g.tug.vx-b.vx,g.tug.vy-b.vy)>=TagArena.STUN_SPEED){
                bumped[i]=true;
                if(!a.towed(g,i) && hitCooldown==0){
                    hitCooldown=45;
                    if(sweep!=null && g.tow.connected(sweep.boom.body,g.tug))sweep.spill(g);
                    if(job==Challenges.ISLAND_CHASE && g.tow.count()>0){
                        if(++lineHits>=3){g.tow.release(g);lineHits=0;g.tug.lineSnapTicks=40;g.tell("SNAP! CATCH AND LASSO AGAIN.");}
                        else g.tell("LINE STRAIN / "+lineHits+" OF 3 HITS");
                    }
                    if(job==Challenges.ISLAND_COURIER && parcel>=0){parcel=-1;pickupX=g.tug.x;pickupY=g.tug.y;hold=0;g.tell("PARCEL OVERBOARD! SLOW DOWN TO RECOVER IT.");}
                }
            }
            contact[i]=touching;
        }
        if(g.tow.count()==0)lineHits=0;
    }
    /** Directed swept gate crossing. A skipped gate or a reverse crossing cannot earn a lap. */
    boolean crossed(int sequence,float ox,float oy,float x,float y){
        int k=gate(sequence),prev=gate(sequence+X.length-1);
        float dx=X[k]-X[prev],dy=Y[k]-Y[prev],len=Physics.length(dx,dy);dx/=len;dy/=len;
        // The grid approaches the first flag along +X (or +Y in the reverse race).
        if(sequence==0){dx=job==Challenges.ISLAND_REMATCH?0:1;dy=job==Challenges.ISLAND_REMATCH?1:0;}
        float before=(ox-X[k])*dx+(oy-Y[k])*dy,after=(x-X[k])*dx+(y-Y[k])*dy;
        if(before>=0 || after<0)return false;
        float f=-before/(after-before),cx=ox+(x-ox)*f-X[k],cy=oy+(y-oy)*f-Y[k];
        return Math.abs(cx*-dy+cy*dx)<=100;
    }
    void raceStep(Game g){
        if(crossed(progress,oldX[0],oldY[0],g.tug.x,g.tug.y)){
            progress++;g.score+=150;g.haptic(Game.HAPTIC_SUCCESS);
            if(progress>=FINISH){win(g,"CHECKERED FLAG! YOU WIN!");return;}
            g.tell(progress==9?"FINAL LAP!":"GATE "+((progress-1)%8+1)+" / 8");
        }
        for(int i=0;i<3;i++){
            Body b=a.npcs[i];if(crossed(rivalProgress[i],oldX[i+1],oldY[i+1],b.x,b.y)){rivalProgress[i]++;reapproach[i]=false;}
            if(rivalProgress[i]>=FINISH){a.finished=true;a.won=false;g.tell("RIVAL TAKES THE FLAG. RACE AGAIN!");return;}
        }
    }
    void slalom(Game g){
        int k=gate(progress);
        if(Physics.length(g.tug.x-X[k],g.tug.y-Y[k])>85)return;
        streak=a.ticks-lastGate<=8*60?streak+1:1;lastGate=a.ticks;progress++;g.delivered=progress;
        a.limit+=7*60;a.nitro=150;g.score+=100*streak;g.haptic(Game.HAPTIC_SUCCESS);g.tell("GATE! +7 SEC / NITRO / STREAK "+streak);
        if(progress>=16)win(g,"PERFECT RUN! ALL SIXTEEN GATES.");
    }
    void courier(Game g){
        if(parcel<0){
            if(Physics.length(g.tug.x-pickupX,g.tug.y-pickupY)<70 && g.tug.speed()<25){if(++hold>=45){parcel=progress;hold=0;g.tell("PARCEL ABOARD! RUN TO THE GOLD RING.");}}else hold=0;
        }else{
            int k=DESTINATIONS[progress];
            if(Physics.length(g.tug.x-X[k],g.tug.y-Y[k])<80){
                progress++;g.delivered=progress;g.score+=600;parcel=-1;hold=0;g.haptic(Game.HAPTIC_SUCCESS);
                if(progress==3){win(g,"ALL THREE DELIVERIES MADE!");return;}
                k=PICKUPS[progress];pickupX=X[k];pickupY=Y[k];g.tell("DELIVERED! COLLECT THE NEXT PARCEL.");
            }
        }
    }
    int coveGate(){return COVES[Math.min(progress,2)];}
    void cove(Game g){
        int k=coveGate();boolean inside=Physics.length(g.tug.x-X[k],g.tug.y-Y[k])<110,contested=false;
        for(int i=0;i<3;i++)if(a.stunned[i]==0 && Physics.length(a.npcs[i].x-X[k],a.npcs[i].y-Y[k])<110)contested=true;
        if(inside && !contested)hold++;
        if(hold>=600){hold=0;progress++;g.delivered=progress;g.score+=750;g.haptic(Game.HAPTIC_SUCCESS);g.tell("COVE CLAIMED! ON TO THE NEXT.");if(progress==3)win(g,"KING OF ALL THREE COVES!");}
    }
    boolean towable(Body b){
        if(job==Challenges.ISLAND_SWEEP)return sweep!=null && b==sweep.boom.body;
        if(!towing() && job!=Challenges.ISLAND_COVE)return false;
        for(int i=0;i<3;i++)if(a.npcs[i]==b)return !a.corralled[i] && (job!=Challenges.ISLAND_CHASE || bumped[i] || a.stunned[i]>0);
        return false;
    }
    boolean tieable(Game g,int i){Body b=a.npcs[i];return !a.corralled[i] && a.towed(g,i) && (job==Challenges.ISLAND_RESCUE || bumped[i]) && Physics.length(b.x-moorX[i],b.y-moorY[i])<65 && b.speed()<25;}
    void tieStep(Game g){
        for(int i=0;i<3;i++){
            if(a.corralled[i])continue;
            if(!tieable(g,i)){tieTicks[i]=0;continue;}
            if(++tieTicks[i]<TIE_TICKS)continue;
            Body b=a.npcs[i];g.tow.detachBody(g,b);a.corralled[i]=a.caught[i]=true;
            b.awaitingPickup=b.deliveryRecorded=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;b.vx=b.vy=b.spin=0;b.tieBurstTicks=45;
            for(int slot=0;slot<g.cargo.length;slot++)if(g.cargo[slot]==b)g.cargo[slot]=null;
            g.delivered++;g.score+=800;g.haptic(Game.HAPTIC_SUCCESS);g.tell("TIED TO THE ISLAND / "+g.delivered+" OF 3");
            if(job==Challenges.ISLAND_RESCUE)a.limit+=30*60;
        }
        if(g.delivered==3)win(g,job==Challenges.ISLAND_RESCUE?"ALL CREWS SAFE!":"THAT QUIETED THEM DOWN!");
    }
    void win(Game g,String message){if(race())g.delivered=1;a.finished=a.won=true;g.score+=Math.max(0,a.limit-a.ticks)/6;g.tell(message);}
    boolean pilot(Game g,int i){
        Body b=a.npcs[i];
        if(job==Challenges.ISLAND_RESCUE){b.vx*=.995f;b.vy*=.995f;return true;}
        if(race()){
            int k=gate(rivalProgress[i]);float tx=X[k],ty=Y[k];
            // Aim beyond the gate plane, then turn only after a valid crossing.
            int prev=gate(rivalProgress[i]+7);float dx=X[k]-X[prev],dy=Y[k]-Y[prev],len=Physics.length(dx,dy);
            if(rivalProgress[i]==0){dx=job==Challenges.ISLAND_REMATCH?0:1;dy=job==Challenges.ISLAND_REMATCH?1:0;len=1;}
            float ahead=(b.x-X[k])*dx/len+(b.y-Y[k])*dy/len;
            if(ahead>15)reapproach[i]=true;
            if(ahead<-45)reapproach[i]=false;
            float approach=reapproach[i]?-90:65;
            tx+=dx/len*approach;ty+=dy/len*approach;
            if(!reapproach[i] && job==Challenges.ISLAND_REMATCH && Physics.length(b.x-g.tug.x,b.y-g.tug.y)<140 && a.ticks%360<100){tx=g.tug.x;ty=g.tug.y;}
            TagArena.steer(b,tx,ty,job==Challenges.ISLAND_REMATCH?88+i*3:70+i*4);return true;
        }
        boolean attack=job==Challenges.ISLAND_COVE || job==Challenges.ISLAND_COURIER && parcel>=0 || job==Challenges.ISLAND_CHASE && g.tow.count()>0;
        if(!attack)return false;
        float tx=g.tug.x,ty=g.tug.y;
        if(job==Challenges.ISLAND_COVE){int k=coveGate();tx=X[k]+(i-1)*55;ty=Y[k]+(float)StrictMath.sin(a.ticks*.015f+i)*80;}
        if(!((ArenaCourse.Islands)a.course).clearPath(b.x,b.y,tx,ty)){int hop=a.nextHop(a.node(b.x,b.y),a.node(tx,ty));tx=a.course.nodeX[hop];ty=a.course.nodeY[hop];}
        TagArena.steer(b,tx,ty,job==Challenges.ISLAND_COVE?57:82);return true;
    }
    String status(Game g){
        if(!started)return countdown>0 && briefed && g.dialogue.resultFor(prompt)>=0?"START IN "+((countdown+59)/60):"RACE CONTROL / NELL";
        if(a.finished)return a.won?"MISSION COMPLETE":"TRY AGAIN";
        if(sweep!=null)return sweep.status(g);
        if(race())return "LAP "+Math.min(2,1+Math.max(0,progress-1)/8)+" / 2 / GATE "+(gate(progress)+1)+" / 8";
        if(towing()){
            for(int i=0;i<3;i++)if(a.towed(g,i))return "TOW TO CYAN / HOLD STEADY / TIED "+g.delivered+" OF 3"+(job==Challenges.ISLAND_CHASE?" / LINE HITS "+lineHits+" OF 3":"");
            return (job==Challenges.ISLAND_RESCUE?"LASSO A DRIFTER":"BUMP THEN LASSO A RACER")+" / TIED "+g.delivered+" OF 3";
        }
        if(job==Challenges.ISLAND_SLALOM)return "GATES "+progress+" / 16 / STREAK "+streak;
        if(job==Challenges.ISLAND_COURIER)return "DELIVERIES "+progress+" / 3 / "+(parcel<0?"SLOW AT CYAN PICKUP":"DELIVER TO GOLD RING");
        return "COVE "+Math.min(3,progress+1)+" / 3 / CLEAR THE RING / "+hold/60+" OF 10 SEC";
    }
}
