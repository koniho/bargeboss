package com.bargeboss.game;

/** Flingable rings and swimmer return/boarding, independent of renderer/platform. */
final class RescueBarge {
    static final int RINGS=32,FLIGHT=48,CLIMB=150,CHEER=90,HURT=90,VANISH=30;
    // Outer end of Dock N's enlarged loading bay; dock crew stow the delivered yacht inside.
    static final float DOCK_X=MontroseHarbor.mapX(1017),DOCK_Y=MontroseHarbor.mapY(440),DOCK_ANGLE=MontroseHarbor.SLIP_ANGLE;
    static final float BOLLARD_X=MontroseHarbor.mapX(988)+RiverCamera.riseX(MontroseHarbor.DOCK_RISE),BOLLARD_Y=MontroseHarbor.mapY(440)+RiverCamera.riseY(MontroseHarbor.DOCK_RISE);
    static final float RANGE=240,CATCH_RADIUS=38;
    static final int RING_LIFE=300,RING_FADE=60;
    static final float SWIM_SPEED=24,RETURN_SPEED=20,RUN_OVER_SPEED=14;
    final boolean[] swimming=new boolean[MontroseRescue.PEOPLE];
    final float[] x=new float[RINGS],y=new float[RINGS],z=new float[RINGS],sx=new float[RINGS],sy=new float[RINGS],tx=new float[RINGS],ty=new float[RINGS];
    final int[] age=new int[RINGS],phase=new int[RINGS],person=new int[RINGS];
    final int[] ring=new int[MontroseRescue.PEOPLE],timer=new int[MontroseRescue.PEOPLE];
    final float[] heading=new float[MontroseRescue.PEOPLE];
    Body boat;boolean towed,returned;int cooldown,throwsMade;
    RescueBarge(){java.util.Arrays.fill(ring,-1);java.util.Arrays.fill(person,-1);}
    void setup(Game g){
        // Mission handoff: preserve the delivered yacht, secured farther inside this same loading bay.
        for(Body b:g.cargo)if(b!=null && b.yacht && !b.cruiser && b.deliveryRecorded){
            b.x=b.tiedX=MontroseHarbor.mapX(1005);b.y=b.tiedY=MontroseHarbor.mapY(360);b.angle=b.tiedAngle=DOCK_ANGLE;
            b.vx=b.vy=b.spin=0;b.awaitingPickup=true;
        }
        RescueDeck.prepare();boat=new Body(g.nextId++,2,DOCK_X,DOCK_Y,DOCK_ANGLE);boat.ability=BargeAbilities.RESCUE;boat.awaitingPickup=true;boat.tiedX=boat.x;boat.tiedY=boat.y;boat.tiedAngle=boat.angle;g.cargo[0]=boat;}
    boolean returning(Game g){return g.quota()>0 && g.delivered>=g.quota();}
    /** Secured: the hull lies in its alongside pose at the Dock N loading bay with full water clearance. */
    boolean fits(){return inBay(29,52);}
    /** Tie window: anywhere near the alongside pose in clear water. The alongside box alone (fits) left
     * under ten units of slack either way, so the line was almost never offered; the winch now draws the
     * hull from here into the alongside pose (moor). */
    boolean near(){return inBay(TIE_HALF_WIDTH,TIE_HALF_LENGTH);}
    static final float TIE_HALF_WIDTH=58,TIE_HALF_LENGTH=95;
    private boolean inBay(float halfWidth,float halfLength){
        float nx=-(float)StrictMath.sin(DOCK_ANGLE),ny=(float)StrictMath.cos(DOCK_ANGLE);
        if(boat==null || !Mooring.orientedFits(boat,DOCK_X,DOCK_Y,nx,ny,halfWidth,halfLength))return false;
        return clearWater();
    }
    private boolean clearWater(){
        for(int k=0;k<3;k++)for(int n=0;n<12;n++){double a=n*StrictMath.PI/6;
            if(!MontroseHarbor.contains(boat.discX(k)+(boat.radius+1)*(float)StrictMath.cos(a),boat.discY(k)+(boat.radius+1)*(float)StrictMath.sin(a)))return false;}
        return true;
    }
    Body blocker(Game g){
        for(Body other:g.cargo)if(other!=null && other!=boat && other.active)for(int i=0;i<3;i++)for(int j=0;j<3;j++)
            if(Physics.length(boat.discX(i)-other.discX(j),boat.discY(i)-other.discY(j))<boat.radius+other.radius+2)return other;
        return null;
    }
    boolean tieable(Game g){return boat!=null && boat.active && !boat.lineAttached && !boat.awaitingPickup && towed && returning(g) && boat.speed()<8 && near() && blocker(g)==null;}
    void moor(Game g){
        // Winch toward the alongside pose (bow either way), one clear step per tick so the hull arrives as the
        // align count completes; never winch through the neighbouring yacht or quay.
        if(!returning(g) || !near())return;
        boat.vx=boat.vy=boat.spin=0;boat.dockTime=1.2f;
        float target=DOCK_ANGLE;if(Math.abs(Physics.angle(boat.angle-target))>Math.PI/2)target+=(float)Math.PI;
        float k=1f/Math.max(1,Mooring.ALIGN_TICKS-boat.mooringTicks);
        float x=boat.x,y=boat.y,angle=boat.angle;
        boat.x+=(DOCK_X-boat.x)*k;boat.y+=(DOCK_Y-boat.y)*k;boat.angle+=Physics.angle(target-boat.angle)*k;
        if(!clearWater() || blocker(g)!=null){boat.x=x;boat.y=y;boat.angle=angle;}
        boat.tiedX=boat.x;boat.tiedY=boat.y;boat.tiedAngle=boat.angle;
        if(boat.mooringTicks<Mooring.ALIGN_TICKS)boat.mooringTicks++;
        if(boat.mooringTicks>=Mooring.ALIGN_TICKS && fits() && !returned){returned=true;g.haptic(Game.HAPTIC_SUCCESS);g.tell("RESCUE BARGE SECURE / SURVIVORS HOME");}
    }
    boolean complete(Game g){return returned && boat.lineAttached && fits() && returning(g) && !celebrating(g.rescue);}
    static float localX(Body b,float x,float y){return b.x+x*(float)StrictMath.cos(b.angle)-y*(float)StrictMath.sin(b.angle);}
    static float localY(Body b,float x,float y){return b.y+x*(float)StrictMath.sin(b.angle)+y*(float)StrictMath.cos(b.angle);}
    float boardX(){return localX(boat,-12,boat.radius+5);}
    float boardY(){return localY(boat,-12,boat.radius+5);}
    boolean launch(Game g,float targetX,float targetY){
        if(boat==null || !boat.active || !towed || cooldown>0 || boat.speed()>24)return false;
        float dx=targetX-boat.x,dy=targetY-boat.y,d=Physics.length(dx,dy),scale=Math.min(1,RANGE/Math.max(1,d));
        targetX=boat.x+dx*scale;targetY=boat.y+dy*scale;
        if(d<18 || boat.hit(targetX,targetY,2) || !MontroseHarbor.contains(targetX,targetY) || !Towline.clear(g,boat.x,boat.y,targetX,targetY))return false;
        int at=-1;for(int i=0;i<RINGS;i++)if(phase[i]==0){at=i;break;}if(at<0)return false;
        sx[at]=x[at]=boat.x;sy[at]=y[at]=boat.y;tx[at]=targetX;ty[at]=targetY;z[at]=10;age[at]=0;phase[at]=1;person[at]=-1;cooldown=24;throwsMade++;g.haptic(Game.HAPTIC_TICK);return true;
    }
    void step(Game g){
        if(boat==null)return;MontroseRescue r=g.rescue;if(g.tow.connected(boat,g.tug))towed=true;if(cooldown>0)cooldown--;
        java.util.Arrays.fill(swimming,false);
        for(int i=0;i<RINGS;i++)if(phase[i]>0){age[i]++;
            if(phase[i]==2 && unreached(r,i) && age[i]>=RING_LIFE){
                int swimmer=person[i];if(swimmer>=0 && r.state[swimmer]==1){r.state[swimmer]=0;ring[swimmer]=-1;}
                phase[i]=0;person[i]=-1;continue;
            }
            if(phase[i]==1){float t=Math.min(1,age[i]/(float)FLIGHT);x[i]=sx[i]+(tx[i]-sx[i])*t;y[i]=sy[i]+(ty[i]-sy[i])*t;z[i]=10*(1-t)+4*42*t*(1-t);
                if(age[i]>=FLIGHT){phase[i]=2;age[i]=0;z[i]=.6f;}}
            else if(person[i]<0){
                int best=-1;float distance=CATCH_RADIUS;
                for(int j=0;j<MontroseRescue.PEOPLE;j++)if(r.state[j]==0){float d=Physics.length(x[i]-r.x[j],y[i]-r.y[j]);if(d<distance){best=j;distance=d;}}
                if(best>=0){person[i]=best;ring[best]=i;r.state[best]=1;r.found[best]=true;r.flash[best]=45;}
            }
        }
        for(int i=0;i<MontroseRescue.PEOPLE;i++){
            if(r.state[i]==4){if(timer[i]<CLIMB+CHEER)timer[i]++;seat(r,i);continue;}
            // A struck swimmer thrashes, then blinks out; the rescue carries on without them.
            if(r.state[i]==5){if(++timer[i]>=HURT){r.state[i]=6;g.tell("SWIMMER LOST / "+(g.quota()-g.delivered)+" STILL IN THE WATER");}continue;}
            if(r.state[i]==6){if(timer[i]<HURT+VANISH)timer[i]++;continue;}
            // Slow, deliberate boarding is exempt; treading/swimming casualties are not.
            if(runOver(g.tug,r.x[i],r.y[i]) || (r.state[i]<3 && runOver(boat,r.x[i],r.y[i]))){
                r.state[i]=5;r.found[i]=true;timer[i]=0;r.flash[i]=HURT;if(ring[i]>=0)phase[ring[i]]=0;g.lost++;g.haptic(Game.HAPTIC_IMPACT);g.sounds.yell();
                RiverCamera cam=g.layout.camera;g.splashes.shake.hit(.6f,cam.screenX(g.tug.vx,g.tug.vy)-cam.screenX(0,0),cam.screenY(g.tug.vx,g.tug.vy)-cam.screenY(0,0),true);
                PlayerPortrait.wince(g);g.tell("SWIMMER HIT! SLOW DOWN NEAR PEOPLE");continue;
            }
            if(r.state[i]==0 && clearance(g.tug,r.x[i],r.y[i])<14){
                float dx=r.x[i]-g.tug.x,dy=r.y[i]-g.tug.y;
                if(dx==0 && dy==0){dx=-(float)StrictMath.sin(g.tug.angle);dy=(float)StrictMath.cos(g.tug.angle);}
                move(g,r,i,r.x[i]+dx,r.y[i]+dy,RETURN_SPEED);
            }
            if(r.state[i]==1){int k=ring[i];if(move(g,r,i,x[k],y[k],SWIM_SPEED)<2){r.state[i]=2;r.flash[i]=60;}}
            if(r.state[i]==2){int k=ring[i];float d=move(g,r,i,boardX(),boardY(),RETURN_SPEED);x[k]=r.x[i];y[k]=r.y[i];
                if(d<6 && boat.speed()<8){r.state[i]=3;timer[i]=0;}}
            if(r.state[i]==3){float t=Math.min(1,++timer[i]/(float)CLIMB),ladder=Math.min(1,t/.8f),walk=Physics.clamp((t-.8f)/.2f,0,1);
                float lx=-12+(seatX(i)+12)*walk,ly=(boat.radius+5)*(1-ladder)+11*ladder+(seatY(i)-11)*walk;
                r.x[i]=localX(boat,lx,ly);r.y[i]=localY(boat,lx,ly);
                if(ring[i]>=0){x[ring[i]]=r.x[i];y[ring[i]]=r.y[i];}
                if(timer[i]>=CLIMB){r.state[i]=4;if(ring[i]>=0)phase[ring[i]]=0;g.delivered++;g.score+=100;g.haptic(Game.HAPTIC_SUCCESS);g.bursts.goal(r.x[i],r.y[i]);g.tell("SURVIVOR ABOARD / "+g.delivered+" OF "+g.quota());seat(r,i);}
            }
        }
    }
    private boolean unreached(MontroseRescue r,int i){return person[i]<0 || r.state[person[i]]<2;}
    float ringAlpha(MontroseRescue r,int i){return phase[i]!=2 || !unreached(r,i)?1:Physics.clamp((RING_LIFE-age[i])/(float)RING_FADE,0,1);}
    static boolean runOver(Body b,float x,float y){
        float speed=b.speed();
        return speed>=RUN_OVER_SPEED && b.hit(x,y,-3) && (x-b.x)*b.vx+(y-b.y)*b.vy>=-speed*2;
    }
    /** Signed distance from the tug's conservative capsule, including swimmer breathing room. */
    static float clearance(Body b,float x,float y){
        float c=(float)StrictMath.cos(b.angle),s=(float)StrictMath.sin(b.angle),dx=x-b.x,dy=y-b.y;
        float along=dx*c+dy*s,across=-dx*s+dy*c;
        return Physics.length(along-Physics.clamp(along,-b.half,b.half),across)-b.radius-7;
    }
    private float move(Game g,MontroseRescue r,int i,float targetX,float targetY,float speed){
        float dx=targetX-r.x[i],dy=targetY-r.y[i],d=Physics.length(dx,dy);
        if(d==0)return 0;
        float base=(float)StrictMath.atan2(dy,dx),best=-Float.MAX_VALUE,bx=0,by=0;
        float current=clearance(g.tug,r.x[i],r.y[i]),step=Math.min(d,speed*Physics.DT);
        // A small deterministic steering fan follows the hull around either bow or stern.
        for(int n=0;n<17;n++){
            int turn=n==0?0:((n+1)/2)*(n%2==1?1:-1);if((i&1)!=0)turn=-turn;
            float a=base+turn*(float)Math.PI/8,c=(float)StrictMath.cos(a),s=(float)StrictMath.sin(a);
            float near=clearance(g.tug,r.x[i]+c*step,r.y[i]+s*step),ahead=clearance(g.tug,r.x[i]+c*14,r.y[i]+s*14);
            if(current>=0 && (near<0 || ahead<0) || current<0 && near<=current)continue;
            float score=current<0?ahead:2*(c*dx+s*dy)/d+.25f*(float)StrictMath.cos(a-heading[i]);
            if(score>best){best=score;bx=c;by=s;}
        }
        float nx=r.x[i]+bx*step,ny=r.y[i]+by*step;
        if(best!=-Float.MAX_VALUE && MontroseHarbor.contains(nx,ny)){
            heading[i]=(float)StrictMath.atan2(by,bx);r.x[i]=nx;r.y[i]=ny;swimming[i]=true;
        }
        return d;
    }
    boolean celebrating(MontroseRescue r){for(int i=0;i<MontroseRescue.PEOPLE;i++)if(r.state[i]==4 && timer[i]<CLIMB+CHEER)return true;return false;}
    float cheer(MontroseRescue r,int i){return r.state[i]==4?Physics.clamp((timer[i]-CLIMB)/(float)CHEER,0,1):1;}
    void boardingEffect(Game g,Painter p,int i){
        float t=cheer(g.rescue,i)*2;if(t>=1)return;
        RiverCamera c=g.layout.camera;float xx=c.screenX(g.rescue.x[i],g.rescue.y[i]),yy=c.screenY(g.rescue.x[i],g.rescue.y[i])-(17+WaterSurface.lift(g,boat))*c.scale;
        SoftCue.burst(p,xx,yy,4*c.scale,t,0xff9de3bd);
    }
    boolean onDeck(MontroseRescue r,int i){return r.state[i]==4 || r.state[i]==3 && timer[i]>=CLIMB*.8f;}
    private static float seatX(int i){return -7+i%3*8;}
    private static float seatY(int i){return -3+i/3*6;}
    private void seat(MontroseRescue r,int i){r.x[i]=localX(boat,seatX(i),seatY(i));r.y[i]=localY(boat,seatX(i),seatY(i));}
    float rise(MontroseRescue r,int i){return r.state[i]==4?12.5f:r.state[i]==3?12.5f*Math.min(1,timer[i]/(CLIMB*.8f)):0;}
    float ringYaw(int i){return phase[i]==1?age[i]*.018f:FLIGHT*.018f+age[i]*.006f;}
    /** Landing residue stays at splashdown even after a swimmer carries the ring away. */
    void landingWater(Painter p){
        for(int i=0;i<RINGS;i++)if(phase[i]==2 && age[i]<36){
            float t=age[i]/36f,fade=(1-t)*(1-t),size=9+18*t;
            p.spriteAffine(SpriteAtlas.RIPPLES,i%4,tx[i],ty[i],size,0,0,size,.65f*fade);
            p.waterFoam(tx[i],ty[i],9+8*t,0,0,9+8*t,t,9,.8f*fade);
        }
    }
    void drawRing(Game g,Painter p,int i){float time=age[i],yaw=ringYaw(i);
        float pitch=phase[i]==1?.25f*(float)StrictMath.sin(time*.035f):.08f*(float)StrictMath.sin(g.visualTicks*.018+i);
        float roll=phase[i]==1?.18f*(float)StrictMath.cos(time*.028f):.06f*(float)StrictMath.cos(g.visualTicks*.022+i);
        RescueRingModel.draw(g,new OpacityPainter(p,ringAlpha(g.rescue,i)),x[i],y[i],z[i],yaw,pitch,roll);
    }
}
