package com.bargeboss.game;

/** Shared Thousand Islands rivals, collisions and towing. */
final class IslandArena {
    final ArenaCourse.Islands course;
    IslandMissions islands;
    Body[] npcs=new Body[0];
    int[] goal=new int[0],shoutTicks=new int[0],shoutCooldown=new int[0];
    boolean[] caught=new boolean[0];String[] shout=new String[0];
    /** Fuel for flat-out running (1 = full). Fleeing hard near the threat drains it over FUEL_BURN ticks;
     * an empty tank sputters at SPUTTER speed for SPUTTER_TICKS, opening a catch window. */
    float[] fuel=new float[0];int[] sputter=new int[0];
    /** Rammed boats are stunned (dizzy, drifting) for STUN_TICKS: easy to lasso. */
    int[] stunned=new int[0];static final int STUN_TICKS=100;static final float STUN_SPEED=8;
    boolean[] moored=new boolean[0];
    static final int FUEL_BURN=270,FUEL_REFILL=10*60,SPUTTER_TICKS=150;static final float SPUTTER=.45f;
    int ticks,limit;boolean finished,won;
    private int seed;

    IslandArena(int seed,ArenaCourse.Islands course){this.course=course;this.seed=seed*1103515245+12345;}
    int random(int n){seed=seed*1103515245+12345;return Math.floorMod(seed>>>8,n);}

    void setup(Game g){
        int count=3;
        npcs=new Body[count];goal=new int[count];caught=new boolean[count];
        shout=new String[count];shoutTicks=new int[count];shoutCooldown=new int[count];fuel=new float[count];sputter=new int[count];java.util.Arrays.fill(fuel,1);
        stunned=new int[count];moored=new boolean[count];
        float[] nx=course.nodeX,ny=course.nodeY;int nodes=nx.length,startNode=random(nodes);
        for(int i=0;i<count;i++){
            int node=(startNode+Math.max(2,nodes/(count+1))*(i+1))%nodes;
            Body b=new Body(g.nextId++,-1,nx[node]+random(40)-20,ny[node]+random(40)-20,random(628)/100f,false,true,i%3==0);
            b.traffic=true;b.hullKind=i%3==0?HarborTraffic.RACER:(i*5+1)%6;b.neon=WakePatrolJob.NEON[i%WakePatrolJob.NEON.length];
            int[] out=course.links[node];npcs[i]=b;goal[i]=out.length==0?node:out[random(out.length)];shoutCooldown[i]=60+random(200);
            // NPC hulls live in the cargo slots so the shared lasso and tow line work on them.
            g.cargo[i]=b;
        }
        g.tug.x=nx[startNode];g.tug.y=ny[startNode];g.tug.angle=0;g.tug.vx=g.tug.vy=g.tug.spin=0;
        limit=180*60;
    }
    boolean rival(Body b){for(Body n:npcs)if(n==b)return true;return false;}
    boolean towed(Game g,int i){return !moored[i] && g.tow.connected(npcs[i],g.tug);}
    /** Walls, islands and closed gates for one hull; returns the hardest inward impact speed. */
    float collide(Body b,CollisionSplashes splashes){
        float impact=0;
        for(int disc=0;disc<3;disc++){
            float x=b.discX(disc),y=b.discY(disc),r=b.radius;
            impact=Math.max(impact,course.walls(b,splashes,x,y,r));
        }
        return impact;
    }
    /** Nearest node to a point. */
    int node(float x,float y){float[] nx=course.nodeX,ny=course.nodeY;int best=0;float d=Float.MAX_VALUE;for(int i=0;i<nx.length;i++){float e=Physics.length(x-nx[i],y-ny[i]);if(e<d){d=e;best=i;}}return best;}
    /** First hop from node a toward node b (breadth-first over the node graph). */
    int nextHop(int a,int b){
        if(a==b)return b;
        int n0=course.nodeX.length;int[] from=new int[n0];java.util.Arrays.fill(from,-1);from[a]=a;int[] queue=new int[n0];int head=0,tail=0;queue[tail++]=a;
        while(head<tail){int n=queue[head++];if(n==b)break;for(int m:course.links[n])if(from[m]<0){from[m]=n;queue[tail++]=m;}}
        if(from[b]<0)return a;
        int step=b;while(from[step]!=a && from[step]>=0)step=from[step];
        return step;
    }

    /** One fixed step of rivals, impacts and mission objectives. */
    void step(Game g,CollisionSplashes splashes){
        if(finished)return;
        ticks++;
        // The swell pushes the NPC boats just as it pushes the tug.
        for(Body b:npcs)if(b.active)g.water.affect(g,b);
        for(int i=0;i<npcs.length;i++){if(moored[i] && npcs[i].tieBurstTicks>0)npcs[i].tieBurstTicks--;if(stunned[i]>0)stunned[i]--;if(sputter[i]>0)sputter[i]--;if(shoutTicks[i]>0)shoutTicks[i]--;if(shoutCooldown[i]>0)shoutCooldown[i]--;}
        // Ramming a boat stuns it: dizzy, drifting, easy to rope.
        for(int i=0;i<npcs.length;i++){Body b=npcs[i];
            if(moored[i] || stunned[i]>0 || !Physics.touching(g.tug,b,4))continue;
            float closing=Physics.length(g.tug.vx-b.vx,g.tug.vy-b.vy);
            if(closing>=STUN_SPEED){if(islands!=null)islands.bumped[i]=true;stunned[i]=STUN_TICKS;b.vx+=g.tug.vx*.5f;b.vy+=g.tug.vy*.5f;b.spin+=3;yell(i,DIZZY,true);g.haptic(Game.HAPTIC_IMPACT);}}
        for(int i=0;i<npcs.length;i++)if(npcs[i].sunk && npcs[i].sinkTicks>=HullDamage.SINK+HullDamage.FAIL_DELAY)refloat(g,i);
        islands.step(g);
    }
    /** A wrecked rival is towed off and back on the water: resurfaces at the nearest clear route
     * point away from the tug, dizzy, with a full hull. Events never stall on a missing boat. */
    private void refloat(Game g,int i){
        Body b=npcs[i];int n=node(b.x,b.y);
        if(Physics.length(course.nodeX[n]-g.tug.x,course.nodeY[n]-g.tug.y)<160){float far=-1;for(int m:course.links[n]){float d=Physics.length(course.nodeX[m]-g.tug.x,course.nodeY[m]-g.tug.y);if(d>far){far=d;n=m;}}}
        b.x=course.nodeX[n];b.y=course.nodeY[n];b.vx=b.vy=b.spin=0;
        b.active=true;b.sunk=false;b.sinkTicks=0;b.health=b.healthBefore=100;b.damagedTick=g.ticks;
        goal[i]=n;stunned[i]=STUN_TICKS;yell(i,REFLOAT,true);
        if(islands!=null){islands.oldX[i+1]=b.x;islands.oldY[i+1]=b.y;}
    }
    static final String[] REFLOAT={"I'M BACK, BABY!","STILL FLOATING!","YOU OWE ME A HULL!"};
    /** Tug drive multiplier from route boost arrows (1 when none are active). */
    float speedFactor(){return islands==null || islands.boosts==null?1:islands.boosts.factor(0);}
    /** Lasso reach multiplier: arena throws carry 30% farther. */
    float reach(){return 1.3f;}
    /** NPC pilots, motion, walls, gates and hull contacts; called once per physics sub-step. */
    /** NPC steering (Game integrates and collides the hulls as cargo); called once per physics sub-step. */
    void motion(Game g,CollisionSplashes splashes){
        for(int i=0;i<npcs.length;i++){
            Body b=npcs[i];if(!b.active || moored[i])continue;
            if(caught[i] || finished || stunned[i]>0){b.vx*=.97f;b.vy*=.97f;if(stunned[i]>0)b.spin=b.spin*.98f+.05f;else b.spin*=.9f;}
            else if(towed(g,i))struggle(g,i);
            else pilot(g,i);
        }
    }
    /** A roped boat fights the line: thrashes side to side and pulls away from the tug. */
    private void struggle(Game g,int i){
        Body b=npcs[i];float dx=b.x-g.tug.x,dy=b.y-g.tug.y,d=Math.max(1,Physics.length(dx,dy));
        float wiggle=(float)StrictMath.sin(ticks*.15f+i)*1.1f,ax=dx/d,ay=dy/d,cx=ax-ay*wiggle,cy=ay+ax*wiggle,l=Math.max(.001f,Physics.length(cx,cy));
        float pull=sputter[i]>0?12:24;b.vx+=cx/l*pull*Physics.DT;b.vy+=cy/l*pull*Physics.DT;b.spin+=wiggle*.4f*Physics.DT;
        yell(i,TOWED,false);
    }
    private void pilot(Game g,int i){
        if(islands!=null && islands.pilot(g,i))return;
        Body b=npcs[i],threat=g.tug;float tx,ty,speed=76;
            // Roam the island routes; when the threat is close, run for the neighbouring node farthest from it.
            if(Physics.length(course.nodeX[goal[i]]-b.x,course.nodeY[goal[i]]-b.y)<70){
                int at=goal[i],pick=course.links[at][random(course.links[at].length)];
                float danger=Physics.length(threat.x-b.x,threat.y-b.y);
                if(danger<500){float far=-1;for(int m:course.links[at]){float d=Physics.length(course.nodeX[m]-threat.x,course.nodeY[m]-threat.y);if(d>far){far=d;pick=m;}}}
                goal[i]=pick;
            }
            float danger=Physics.length(threat.x-b.x,threat.y-b.y);
            // Running flat out with the threat close burns fuel; an empty tank sputters.
            if(danger<300){fuel[i]-=1f/FUEL_BURN;if(fuel[i]<=0 && sputter[i]==0){fuel[i]=.35f;sputter[i]=SPUTTER_TICKS;yell(i,GAS,true);}}
            else fuel[i]=Math.min(1,fuel[i]+1f/FUEL_REFILL);
            if(danger<260){
                // Too close: turn tail if the current goal leads toward the threat.
                float gx=course.nodeX[goal[i]]-b.x,gy=course.nodeY[goal[i]]-b.y,ax=threat.x-b.x,ay=threat.y-b.y;
                if(gx*ax+gy*ay>0){int at=node(b.x,b.y);float far=-1;for(int m:course.links[at]){float d=Physics.length(course.nodeX[m]-threat.x,course.nodeY[m]-threat.y);if(d>far){far=d;goal[i]=m;}}}
                yell(i,RUN,false);
            }else yell(i,TAUNT,false);
            tx=course.nodeX[goal[i]];ty=course.nodeY[goal[i]];
        if(sputter[i]>0)speed*=SPUTTER;
        steer(b,tx,ty,speed);
    }
    static void steer(Body b,float tx,float ty,float speed){
        b.cruise=speed;
        float desired=(float)StrictMath.atan2(ty-b.y,tx-b.x),error=Physics.angle(desired-b.angle);
        b.spin+=Physics.clamp(error*5-b.spin*2.4f,-8,8)*Physics.DT;
        float c=(float)StrictMath.cos(b.angle),s=(float)StrictMath.sin(b.angle),go=speed*Math.max(.3f,1-Math.abs(error)*.45f);
        float dvx=c*go-b.vx,dvy=s*go-b.vy,f=Physics.length(dvx,dvy),max=120*Physics.DT;
        if(f>max){dvx*=max/f;dvy*=max/f;}
        b.vx+=dvx;b.vy+=dvy;
    }
    static final String[] TAUNT={"CATCH ME IF YOU CAN!","BEEP BEEP!","LATER, TUGBOAT!","WOOO!"};
    static final String[] RUN={"FLOOR IT!","HE'S ON ME!","SCATTER!","NOT TODAY!"};
    static final String[] DIZZY={"WHOA, WHOA!","SEEING STARS...","MY HEAD!","OOF!"};
    static final String[] TOWED={"LET ME GO!","I KNOW MY RIGHTS!","PUT ME DOWN!","NOT THE ISLAND!"};
    static final String[] GAS={"OUT OF GAS!","SPUTTER... SPUTTER...","NOT NOW, ENGINE!"};
    static final String[] CAUGHT={"BUSTED!","OK, OK, YOU GOT ME","NO FAIR!"};
    void yell(int i,String[] lines,boolean force){
        if(!force && (shoutTicks[i]>0 || shoutCooldown[i]>0))return;
        shout[i]=lines[random(lines.length)];shoutTicks[i]=110;shoutCooldown[i]=200+random(220);
    }
    int secondsLeft(){return Math.max(0,(limit-ticks+59)/60);}
    int stars(){return !won?0:islands!=null && islands.brawl!=null?1:ticks<limit/2?3:ticks<limit*3/4?2:1;}
    String status(Game g){return islands.status(g);}
}
