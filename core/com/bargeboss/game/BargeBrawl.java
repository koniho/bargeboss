package com.bargeboss.game;

/** Thousand Islands Barge Brawl: the tug and three rival tugs fight over drifting barges.
 * Tow barges into your home ring to bank them; first to bank GOAL wins. Ram a rival's bow to stun it
 * and cut its train loose; rivals ram your barges to knock them off your line. Fire-monitor and
 * fireworks barges are power-ups while they are on your line, then become plain barges to bank or fling.
 * Boat integration, lassos, towlines and collisions stay in the shared game and arena. */
final class BargeBrawl {
    static final int GOAL=5,AFLOAT=5,CARRY=1,RIVALS=3;
    /** Home rings: the player's, then one per rival. */
    static final float[] HOME_X={600,2090,1800,620},HOME_Y={580,580,1140,1100};
    static final float HOME_R=115,GRAB=95,SPAWN_CLEAR=460;
    static final String[] NAMES={"RICO","JUNE","OTTO"};
    static final int[] COLORS={0xffff6a4d,0xff5ee08a,0xffb48cff};
    static final int HOSE_TICKS=6*60,FIREWORK_SHOTS=2,SOAK_STUN=28,KNOCK_COOLDOWN=120,SPAWN_COOLDOWN=75,RAID_PERIOD=540,RAID_WINDOW=240;
    /** Rival pacing: a slowed approach and a held throw to rope a barge, then a pause in the ring after banking. */
    static final int ROPE_TICKS=100,BANK_PAUSE=300;
    static float CRUISE=46,RAID_CRUISE=78,ROPE_SPEED=22;
    /** Minimum closing speeds: a rival ramming a barge off your line, a tail whip or flung barge stunning a rival. */
    static final float KNOCK_SPEED=18,WHIP_SPEED=34,FLING_SPEED=28;
    static final float FIREWORK_BLAST=340;
    final IslandArena a;
    final int[] banked=new int[RIVALS+1];
    final int[] knockCooldown=new int[RIVALS],raidOffset=new int[RIVALS],lastStun=new int[RIVALS],rope=new int[RIVALS],pause=new int[RIVALS];
    final float[] soak=new float[RIVALS];
    /** Remaining power per cargo slot: hose ticks or firework shots. */
    int[] charge=new int[0],launches=new int[0];
    final Body[] target=new Body[RIVALS];
    int spawned,spawnCooldown,winner=-1;
    private final float[] spawnX,spawnY;

    BargeBrawl(IslandArena arena){
        a=arena;
        ArenaCourse.Islands course=(ArenaCourse.Islands)a.course;
        int n=0;float[] sx=new float[a.course.nodeX.length],sy=new float[sx.length];
        for(int i=0;i<sx.length;i++){
            float x=a.course.nodeX[i],y=a.course.nodeY[i];
            if(course.clearance(x,y)<60 || nearHome(x,y,SPAWN_CLEAR))continue;
            sx[n]=x;sy[n]=y;n++;
        }
        spawnX=java.util.Arrays.copyOf(sx,n);spawnY=java.util.Arrays.copyOf(sy,n);
    }
    static boolean nearHome(float x,float y,float distance){
        for(int h=0;h<HOME_X.length;h++)if(Physics.length(x-HOME_X[h],y-HOME_Y[h])<distance)return true;
        return false;
    }
    int spawnPoints(){return spawnX.length;}

    /** Replace the arena's racers with rival tugs at their homes and float the first barges. */
    void setup(Game g){
        charge=new int[g.cargo.length];launches=new int[g.cargo.length];
        g.tug.x=HOME_X[0]+60;g.tug.y=HOME_Y[0];g.tug.angle=0;g.tug.vx=g.tug.vy=g.tug.spin=0;
        for(int i=0;i<RIVALS;i++){
            float heading=(float)StrictMath.atan2(1000-HOME_Y[i+1],1300-HOME_X[i+1]);
            Body r=VehicleCatalog.rivalTug(g.nextId++,HOME_X[i+1],HOME_Y[i+1],heading);
            a.npcs[i]=r;g.cargo[i]=r;a.goal[i]=a.node(r.x,r.y);a.stunned[i]=0;
            raidOffset[i]=i*RAID_PERIOD/RIVALS;a.shoutCooldown[i]=90+i*70;
        }
        a.limit=Integer.MAX_VALUE/2;
        for(int i=0;i<AFLOAT;i++)spawn(g);
    }
    boolean rival(Body b){for(Body r:a.npcs)if(r==b)return true;return false;}
    boolean barge(Body b){return b!=null && b.active && b.berth>=0;}
    int slot(Game g,Body b){for(int i=0;i<g.cargo.length;i++)if(g.cargo[i]==b)return i;return -1;}
    /** Rival index leading this hull's train, -1 for the tug, -2 when free. */
    int owner(Game g,Body b){
        if(g.tow.connected(b,g.tug))return -1;
        for(int i=0;i<RIVALS;i++)if(g.tow.connected(b,a.npcs[i]))return i;
        return -2;
    }
    int afloat(Game g){int n=0;for(Body b:g.cargo)if(barge(b))n++;return n;}
    int carried(Game g,Body leader){int n=0;for(Body b:g.cargo)if(barge(b) && g.tow.connected(b,leader))n++;return n;}

    /** A new barge at a spawn point clear of every boat; every third one carries equipment. */
    void spawn(Game g){
        int slot=-1;for(int i=RIVALS;i<g.cargo.length;i++)if(g.cargo[i]==null || !g.cargo[i].active){slot=i;break;}
        if(slot<0 || spawnX.length==0)return;
        int pick=-1;
        for(int attempt=0;attempt<12 && pick<0;attempt++){
            int k=a.random(spawnX.length);boolean clear=Physics.length(spawnX[k]-g.tug.x,spawnY[k]-g.tug.y)>=150;
            for(Body b:g.cargo)if(b!=null && b.active && Physics.length(spawnX[k]-b.x,spawnY[k]-b.y)<110)clear=false;
            if(clear)pick=k;
        }
        if(pick<0)return;
        Body b=new Body(g.nextId++,a.random(3),spawnX[pick],spawnY[pick],a.random(628)/100f);
        spawned++;
        b.ability=spawned%3==0?(spawned%6==0?BargeAbilities.FIREWORKS:BargeAbilities.FIRE):BargeAbilities.NONE;
        charge[slot]=b.ability==BargeAbilities.FIRE?HOSE_TICKS:b.ability==BargeAbilities.FIREWORKS?FIREWORK_SHOTS:0;
        launches[slot]=0;g.cargo[slot]=b;
        if(b.ability!=BargeAbilities.NONE)g.tell(b.ability==BargeAbilities.FIRE?"POWER BARGE! FIRE MONITOR AFLOAT":"POWER BARGE! FIREWORKS AFLOAT");
    }

    boolean towable(Body b){return barge(b);}
    /** Equipment works only while the barge rides your line and still has charge. */
    boolean equipmentReady(Game g,Body b){
        if(b==g.tug)return true;
        int s=slot(g,b);
        return s>=0 && charge[s]>0 && g.tow.connected(b,g.tug);
    }

    void step(Game g){
        if(a.finished)return;
        for(int i=0;i<RIVALS;i++){
            if(knockCooldown[i]>0)knockCooldown[i]--;
            if(pause[i]>0)pause[i]--;
            soak[i]=Math.max(0,soak[i]-.35f);
            // Any new stun (ram, hose, fireworks, flung barge) cuts the rival's train loose.
            if(a.stunned[i]>0 && lastStun[i]==0)cut(g,i);
            lastStun[i]=a.stunned[i];
        }
        powers(g);
        contacts(g);
        bank(g);
        if(winner>=0 || a.finished)return;
        if(spawnCooldown>0)spawnCooldown--;
        else if(afloat(g)<AFLOAT){spawn(g);spawnCooldown=SPAWN_COOLDOWN;}
    }

    /** Hose time drains while spraying; fireworks blasts dazzle every rival nearby. Spent barges go plain. */
    private void powers(Game g){
        for(int s=RIVALS;s<g.cargo.length;s++){
            Body b=g.cargo[s];if(!barge(b) || b.ability==BargeAbilities.NONE)continue;
            if(b.ability==BargeAbilities.FIRE && g.abilities.spraying && g.abilities.selected==b)charge[s]--;
            if(b.ability==BargeAbilities.FIREWORKS && b.abilityLaunches>launches[s]){
                launches[s]=b.abilityLaunches;charge[s]--;
                int hits=0;
                for(int i=0;i<RIVALS;i++)if(a.stunned[i]==0 && Physics.length(a.npcs[i].x-b.x,a.npcs[i].y-b.y)<FIREWORK_BLAST){stun(g,i);hits++;}
                g.tell(hits==0?"FIREWORKS! GET CLOSER TO DAZZLE THEM":"DAZZLED "+hits+(hits==1?" RIVAL!":" RIVALS!"));
            }
            if(charge[s]>0)continue;
            if(g.abilities.selected==b)g.abilities.deselect();
            b.ability=BargeAbilities.NONE;
            g.tell("POWER SPENT / TAP THE BARGE TO CUT IT LOOSE AND FLING IT");
        }
    }

    /** Rivals ram barges off your line; a whipping tail or a flung barge stuns them instead. */
    private void contacts(Game g){
        for(int i=0;i<RIVALS;i++){
            Body r=a.npcs[i];if(!r.active || a.stunned[i]>0)continue;
            for(Body b:g.cargo){
                if(!barge(b) || !Physics.touching(r,b,4))continue;
                float dx=b.x-r.x,dy=b.y-r.y,d=Math.max(1,Physics.length(dx,dy));dx/=d;dy/=d;
                float rivalPush=r.vx*dx+r.vy*dy,bargePush=-(b.vx*dx+b.vy*dy),closing=rivalPush+bargePush;
                int owner=owner(g,b);
                if(owner==-2 && bargePush>=FLING_SPEED){stun(g,i);g.tell("DIRECT HIT! "+NAMES[i]+" IS SEEING STARS");break;}
                if(owner!=-1)continue;
                if(bargePush>rivalPush+8 && closing>=WHIP_SPEED){stun(g,i);g.tell("TAIL WHIP! "+NAMES[i]+" IS SEEING STARS");break;}
                if(knockCooldown[i]>0 || closing<KNOCK_SPEED)continue;
                knockCooldown[i]=KNOCK_COOLDOWN;
                g.tow.detach(g,b);b.vx+=dx*30;b.vy+=dy*30;
                a.yell(i,STOLE,true);g.haptic(Game.HAPTIC_IMPACT);g.tell("BARGE KNOCKED LOOSE! RAM "+NAMES[i]+" TO GET EVEN");
                break;
            }
        }
    }
    /** Stun and dizzy a rival; its train drifts free. */
    void stun(Game g,int i){
        if(a.stunned[i]==0)a.yell(i,IslandArena.DIZZY,true);
        a.stunned[i]=IslandArena.STUN_TICKS;soak[i]=0;g.haptic(Game.HAPTIC_IMPACT);
    }
    /** Release every line this rival leads; the barges keep their momentum and any followers. */
    void cut(Game g,int i){
        Body r=a.npcs[i];boolean dropped=false;
        for(Body b:g.cargo){
            if(!barge(b))continue;
            Towline line=g.tow.incoming(b);
            if(line==null || line.leader!=r)continue;
            g.tow.detach(g,b);dropped=true;
            float dx=b.x-r.x,dy=b.y-r.y,d=Math.max(1,Physics.length(dx,dy));b.vx+=dx/d*20;b.vy+=dy/d*20;
        }
        target[i]=null;rope[i]=0;
        if(dropped)g.tell(NAMES[i]+" DROPPED THE TOW! GRAB IT");
    }
    /** Fire-monitor water landing on a rival hull: shoves it and, held long enough, stuns it. */
    boolean douse(Game g,float x,float y,float vx,float vy){
        for(int i=0;i<RIVALS;i++){
            Body r=a.npcs[i];if(!r.active || !r.hit(x,y,6))continue;
            float v=Math.max(1,Physics.length(vx,vy));r.vx+=vx/v*1.6f;r.vy+=vy/v*1.6f;
            if(a.stunned[i]==0 && (soak[i]+=1)>=SOAK_STUN){stun(g,i);g.tell("HOSED! "+NAMES[i]+" IS DRENCHED");}
            return true;
        }
        return false;
    }

    /** A train entering its home ring banks every barge on it at once. */
    private void bank(Game g){
        for(int h=0;h<=RIVALS;h++){
            Body leader=h==0?g.tug:a.npcs[h-1];
            if(h>0 && a.stunned[h-1]>0)continue;
            boolean home=Physics.length(leader.x-HOME_X[h],leader.y-HOME_Y[h])<HOME_R;
            for(Body b:g.cargo)if(!home && barge(b) && g.tow.connected(b,leader) && Physics.length(b.x-HOME_X[h],b.y-HOME_Y[h])<HOME_R)home=true;
            if(!home)continue;
            // Collect the whole train first: retiring a hull releases the lines its followers hang from.
            int[] train=new int[g.cargo.length];int batch=0;
            for(int s=RIVALS;s<g.cargo.length;s++)if(barge(g.cargo[s]) && g.tow.connected(g.cargo[s],leader))train[batch++]=s;
            if(batch==0)continue;
            for(int k=0;k<batch;k++)retire(g,train[k]);
            banked[h]+=batch;
            if(h==0){
                g.delivered=banked[0];g.haptic(Game.HAPTIC_SUCCESS);
                g.tell(banked[0]>=GOAL?"BARGE BOSS! FIVE BANKED":"BANKED "+batch+" / "+banked[0]+" OF "+GOAL);
                int near=nearestRival(g);if(near>=0)a.yell(near,GRUMBLE,true);
            }else{
                a.yell(h-1,CASHED,true);target[h-1]=null;pause[h-1]=BANK_PAUSE;
                g.tell(NAMES[h-1]+" BANKS "+batch+" / "+banked[h]+" OF "+GOAL);
            }
            if(banked[h]<GOAL)continue;
            winner=h;
            if(h==0){a.islands.win(g,"BARGE BOSS! FIVE BANKED");return;}
            a.finished=true;a.won=false;g.tell(NAMES[h-1]+" BANKS FIVE. REMATCH!");return;
        }
    }
    /** Remove a banked barge from the water; it frees its cargo slot for a new spawn. */
    private void retire(Game g,int s){
        Body b=g.cargo[s];
        g.bursts.goal(b.x,b.y);g.abilities.forget(b);
        g.tow.detachBody(g,b);
        b.active=false;b.deliveryRecorded=true;g.cargo[s]=null;charge[s]=0;launches[s]=0;
    }
    private int nearestRival(Game g){
        int best=-1;float near=700;
        for(int i=0;i<RIVALS;i++){float d=Physics.length(a.npcs[i].x-g.tug.x,a.npcs[i].y-g.tug.y);if(d<near){near=d;best=i;}}
        return best;
    }

    /** Rival skipper: fetch the nearest free barge, raid the tug's tail now and then, run full loads home. */
    boolean pilot(Game g,int i){
        Body r=a.npcs[i];
        if(pause[i]>0){r.vx*=.96f;r.vy*=.96f;r.spin*=.9f;r.engineLoad*=.97f;return true;}
        int load=carried(g,r);
        float tx,ty,speed=CRUISE+i*2;
        Body free=nearestFree(g,i,r.x,r.y);
        boolean raid=load==0 && carried(g,g.tug)>=1 && Physics.length(g.tug.x-r.x,g.tug.y-r.y)<480
                && (a.ticks+raidOffset[i])%RAID_PERIOD<RAID_WINDOW;
        if(load>=CARRY || load>0 && free==null){
            tx=HOME_X[i+1];ty=HOME_Y[i+1];target[i]=null;rope[i]=0;
        }else if(raid){
            Body tail=tail(g);target[i]=null;rope[i]=0;
            tx=tail.x;ty=tail.y;speed=RAID_CRUISE;a.yell(i,RAID,false);
        }else if(free!=null){
            if(target[i]!=free)rope[i]=0;
            target[i]=free;tx=free.x;ty=free.y;
            // Ease in and hold position while the throw flies: a ram in this window still breaks it up.
            if(Physics.length(free.x-r.x,free.y-r.y)<GRAB){
                speed=ROPE_SPEED;
                if(++rope[i]>=ROPE_TICKS && g.tow.attach(g,free,r,false)){target[i]=null;rope[i]=0;a.yell(i,GRAB_LINES,true);}
            }else rope[i]=0;
        }else{
            tx=HOME_X[i+1];ty=HOME_Y[i+1];
        }
        if(!((ArenaCourse.Islands)a.course).clearPath(r.x,r.y,tx,ty)){
            int hop=a.nextHop(a.node(r.x,r.y),a.node(tx,ty));tx=a.course.nodeX[hop];ty=a.course.nodeY[hop];
        }
        speed*=g.tow.speedFactor(r);
        r.engineLoad+=((load>0?.85f:.45f)-r.engineLoad)*.05f;
        IslandArena.steer(r,tx,ty,speed);
        return true;
    }
    /** Nearest barge nobody tows, skipping barges another rival has claimed. */
    Body nearestFree(Game g,int rival,float x,float y){
        Body best=null;float near=Float.MAX_VALUE;
        for(Body b:g.cargo){
            if(!barge(b) || g.tow.incoming(b)!=null || owner(g,b)!=-2)continue;
            boolean claimed=false;for(int j=0;j<RIVALS;j++)if(j!=rival && target[j]==b)claimed=true;
            if(claimed)continue;
            float d=Physics.length(b.x-x,b.y-y);if(d<near){near=d;best=b;}
        }
        return best;
    }
    /** The last barge on the tug's line (the tug itself when it tows nothing). */
    Body tail(Game g){
        Body last=g.tug;float far=-1;
        for(Body b:g.cargo){
            if(!barge(b) || !g.tow.connected(b,g.tug))continue;
            float d=Physics.length(b.x-g.tug.x,b.y-g.tug.y);if(d>far){far=d;last=b;}
        }
        return last;
    }

    /** Contextual hint; the scoreboard carries the counts. */
    String status(Game g){
        int load=carried(g,g.tug);
        if(load>0)return "TOWING "+load+" / RUN TO YOUR GOLD RING / GUARD YOUR TAIL";
        return "LASSO A BARGE / RAM A RIVAL TO STEAL ITS TOW / BANK "+GOAL+" TO WIN";
    }

    static final String[] GRAB_LINES={"MINE!","FINDERS KEEPERS!","DIBS!","THANKS, TUGGY!"};
    static final String[] CASHED={"CHA-CHING!","ANOTHER ONE FOR THE PILE!","READ IT AND WEEP!"};
    static final String[] GRUMBLE={"LUCKY TOW!","THAT WAS MINE!","ENJOY IT WHILE IT LASTS!"};
    static final String[] RAID={"NICE BARGE. SHAME IF...","INCOMING!","HAND IT OVER!"};
    static final String[] STOLE={"THANKS FOR THE BARGE!","SNIP SNIP!","SPECIAL DELIVERY... FOR ME!"};
}
