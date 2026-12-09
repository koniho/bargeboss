package com.bargeboss.game;

/** Bounded moving debris, mouth crossings, soft containment and recoverable spills. */
final class FlotsamSweep {
    static final int PIECES=30,CAPACITY=8,QUOTA=20,FREE=0,HELD=1,BANKED=2;
    static final float DEPOT_X=520,DEPOT_Y=330;
    final SweepBoomVehicleModel boom;
    final float[] x=new float[PIECES],y=new float[PIECES],vx=new float[PIECES],vy=new float[PIECES],angle=new float[PIECES];
    final int[] state=new int[PIECES],cooldown=new int[PIECES],kind=new int[PIECES];
    final float[] flow=new float[4];
    final FloatingPose[] poses=new FloatingPose[PIECES];
    int load,banked,unload,spillCooldown,spills,batches;float previousX,previousY,previousAngle;
    private static final int[] PATCHES={1,4,7};
    FlotsamSweep(Game g){
        boom=VehicleCatalog.sweepBoom(g.nextId++,g.tug.x-105,g.tug.y,0);
        g.cargo[3]=boom.body;
        for(int i=0;i<PIECES;i++){
            int k=PATCHES[i/10];float px=IslandMissions.X[k]+(i%5-2)*24,py=IslandMissions.Y[k]+(i%10/5*2-1)*28;
            x[i]=px;y[i]=py;kind[i]=i%3;angle[i]=(i%7)*.43f;
            poses[i]=new FloatingPose(kind[i]==1?12:7,kind[i]==1?3:7);
            poses[i].sample(g,x[i],y[i],angle[i],null);
        }
        boom.body.floatingPose.sample(g,boom.body.x,boom.body.y,boom.body.angle,boom.body);
        previousX=boom.body.x;previousY=boom.body.y;previousAngle=boom.body.angle;
    }
    void attach(Game g){g.tow.attach(g,boom.body,g.tug);}
    void step(Game g){
        Body b=boom.body;boolean attached=g.tow.connected(b,g.tug);
        if(spillCooldown>0)spillCooldown--;
        if(attached){
            float target=(float)StrictMath.atan2(g.tug.y-b.y,g.tug.x-b.x),turn=Physics.angle(target-b.angle);
            b.angle+=Physics.clamp(turn,-.025f,.025f);b.spin*=.8f;
        }
        // The entire rigid boom clears land, not just its tow-point proxy.
        for(int i=0;i<SweepBoomVehicleModel.X.length;i++)g.arena.course.walls(b,null,boom.x(SweepBoomVehicleModel.X[i],SweepBoomVehicleModel.Y[i]),boom.y(SweepBoomVehicleModel.X[i],SweepBoomVehicleModel.Y[i]),7);
        float bend=Math.abs(Physics.angle(g.tug.angle-b.angle));
        if(attached && load>0 && spillCooldown==0 && g.tug.speed()>45 && bend>.75f)spill(g);
        int slot=0;
        for(int i=0;i<PIECES;i++){
            if(state[i]==BANKED)continue;
            if(cooldown[i]>0)cooldown[i]--;
            if(state[i]==HELD){
                float along=-25-(slot/3)*20,across=(slot%3-1)*18;slot++;
                float tx=boom.x(along,across),ty=boom.y(along,across);
                x[i]+=(tx-x[i])*.18f;y[i]+=(ty-y[i])*.18f;angle[i]=b.angle;vx[i]=b.vx;vy[i]=b.vy;
                continue;
            }
            float oldX=x[i],oldY=y[i];g.water.flow(g,x[i],y[i],g.visualTicks,null,flow);
            vx[i]+=(flow[0]*.35f-vx[i])*.03f;vy[i]+=(flow[1]*.35f-vy[i])*.03f;
            float xx=x[i]+vx[i]/60,yy=y[i]+vy[i]/60;
            if(((ArenaCourse.Islands)g.arena.course).clearance(xx,yy)>12){x[i]=xx;y[i]=yy;}else{vx[i]*=-.5f;vy[i]*=-.5f;}
            poses[i].sample(g,x[i],y[i],angle[i],null);
            float before=(oldX-previousX)*(float)StrictMath.cos(previousAngle)+(oldY-previousY)*(float)StrictMath.sin(previousAngle);
            float after=boom.along(x[i],y[i]),side=boom.across(x[i],y[i]);
            if(attached && cooldown[i]==0 && load<CAPACITY && before>=0 && after<0 && after>-30 && Math.abs(side)<42){
                state[i]=HELD;load++;g.haptic(Game.HAPTIC_TICK);g.tell("SCOOP! "+load+" / "+CAPACITY+" IN THE BOOM");
            }
        }
        if(attached && load>0 && Physics.length(b.x-DEPOT_X,b.y-DEPOT_Y)<95 && b.speed()<18 && g.tug.speed()<18){
            if(++unload>=90)bank(g);
        }else unload=0;
        previousX=b.x;previousY=b.y;previousAngle=b.angle;
        if(banked>=QUOTA)g.arena.islands.win(g,"CLEAN WATER! TWENTY PIECES RECOVERED.");
    }
    void spill(Game g){
        if(load==0 || spillCooldown>0)return;
        int left=Math.min(2,load);
        for(int i=PIECES-1;i>=0 && left>0;i--)if(state[i]==HELD){
            state[i]=FREE;cooldown[i]=120;float side=(i%2==0?1:-1)*56;
            x[i]=boom.x(-12,side);y[i]=boom.y(-12,side);vx[i]=boom.body.vx*.2f;vy[i]=boom.body.vy*.2f;load--;left--;spills++;
            if(!g.arena.course.contains(x[i],y[i])){x[i]=boom.x(12,0);y[i]=boom.y(12,0);}
        }
        spillCooldown=120;unload=0;g.tell("SPILL! WIDEN THE TURN / DEBRIS CAN BE RECOVERED");g.haptic(Game.HAPTIC_IMPACT);
    }
    void bank(Game g){
        int batch=0,value=0;
        for(int i=0;i<PIECES;i++)if(state[i]==HELD){state[i]=BANKED;batch++;value+=kind[i]==2?250:100;}
        banked+=batch;batches++;g.delivered=banked;g.score+=value+batch*batch*25;g.arena.limit+=20*60;
        load=unload=0;g.haptic(Game.HAPTIC_SUCCESS);g.tell("BANKED "+batch+" / +20 SEC / "+banked+" OF "+QUOTA);
    }
    int nearestFree(Game g){int best=-1;float near=Float.MAX_VALUE;for(int i=0;i<PIECES;i++)if(state[i]==FREE){float d=Physics.length(x[i]-g.tug.x,y[i]-g.tug.y);if(d<near){near=d;best=i;}}return best;}
    String status(Game g){
        if(!g.tow.connected(boom.body,g.tug))return "LASSO THE BOOM TO RECONNECT / RECOVERED "+banked+" OF "+QUOTA;
        return "RECOVERED "+banked+" / "+QUOTA+" / BOOM "+load+" / "+CAPACITY+" / "+(load==CAPACITY?"RETURN TO GOLD":"SWEEP / WIDE TURNS / SLOW TO UNLOAD");
    }
}
