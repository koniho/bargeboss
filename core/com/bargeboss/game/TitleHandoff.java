package com.bargeboss.game;

/** Two persistent title actors in the convoy's moving frame. Never reset an actor on selection. */
final class TitleHandoff {
    // Compact formation with checked hull and painted-silhouette clearance.
    static final float SIDE=84,BACK=115,AHEAD=76;
    static final int IDLE=0,RETRACT=1,CLEAR=2,ENTER=3,THROW=4;
    static final int MOTION_STEPS=9,RETRACT_TICKS=90,THROW_TICKS=180;
    int phase,phaseTicks,lineOwner=1;
    final Body[] boats={VehicleCatalog.titleTug(0),VehicleCatalog.titleTug(1)};
    /** The towed train; poses are fixed in the convoy frame, heave comes from the shared water. */
    final Body[] barges=new Body[TitleView.BARGES];
    private final Body[] craft=new Body[2+TitleView.BARGES];
    int selected=1,leader=1,transfers,incomingChoice=1;
    private int outgoing=-1,replyTicks,transmissionTicks;
    private boolean requestPending;
    private Body speaker;
    TitleHandoff(){
        for(int i=0;i<barges.length;i++){barges[i]=new Body(i+1,i,0,0,TitleView.HEADING);barges[i].lineAttached=true;TitleView.bargePose(barges[i],i);}
        craft[0]=boats[0];craft[1]=boats[1];System.arraycopy(barges,0,craft,2,barges.length);
        reset(1);
    }
    void reset(int choice){
        selected=leader=lineOwner=incomingChoice=choice;phase=IDLE;phaseTicks=0;outgoing=-1;replyTicks=transmissionTicks=0;speaker=null;requestPending=false;
        for(int i=0;i<2;i++){Body b=boats[i];float along=i==choice?towAlong(b):-BACK,side=i==choice?0:side(i);
            b.x=300+RiverCamera.Q*(along-side);b.y=300+RiverCamera.Q*(along+side);
            b.vx=b.vy=TitleView.SPEED*RiverCamera.Q;b.angle=TitleView.HEADING;b.spin=0;
            b.floatingInitialized=true;}
    }
    /** Preserve the original compact tug stern-to-first-barge gap. */
    static float towAlong(Body b){return b.half+b.radius-27.5f;}
    static float side(int i){return SIDE;}
    static float along(Body b){return ((b.x-300)+(b.y-300))*RiverCamera.Q;}
    static float lateral(Body b){return (b.y-b.x)*RiverCamera.Q;}
    void select(int choice){
        if(choice==selected)return;
        selected=choice;
        // Finish the current clearance beat before honoring another request.
        // Reversals during retirement still start immediately from the live pose.
        if(phase==IDLE)begin(choice);
    }
    private void begin(int choice){
        incomingChoice=choice;outgoing=-1;replyTicks=transmissionTicks=0;speaker=null;requestPending=true;
        lineOwner=leader;phase=RETRACT;phaseTicks=0;
    }
    private float passingGap(){return boats[0].half+boats[0].radius+boats[1].half+boats[1].radius+22;}
    // Fast title-only motion; keep rope/radio beats readable at real frame cadence.
    void step(Game g){
        select(g.settings.tugChoice());
        if(transmissionTicks>0)transmissionTicks--;
        if(replyTicks>0 && --replyTicks==0 && outgoing>=0){call(g,outgoing,"title.tug.released");outgoing=-1;}
        if(requestPending){requestPending=false;call(g,incomingChoice,"title.tug.request");}
        for(int i=0;i<MOTION_STEPS;i++)stepSequence(g);
        water(g);
    }
    /** The convoy frame advances through the title water at the voyage speed; every hull floats,
     * wakes and sheds foam through the same WaterSurface model as stage watercraft. */
    private void water(Game g){
        float d=TitleView.SPEED*RiverCamera.Q*Physics.DT;
        g.titleWater.advanceWakes();g.titleWater.carry(-d,-d);
        g.titleWater.floatCraft(g,craft);
    }
    void stepSequence(Game g){
        phaseTicks++;
        if(phase==RETRACT && phaseTicks>=RETRACT_TICKS){phase=CLEAR;phaseTicks=0;g.sounds.emit(SoundEffects.BOOST_REV);}
        Body leaving=boats[1-incomingChoice];
        if(phase==CLEAR && along(leaving)>AHEAD-12 && lateral(leaving)>SIDE-12){phase=ENTER;phaseTicks=0;}
        for(int i=0;i<2;i++){
            Body b=boats[i];float targetAlong,targetSide;
            if(phase==IDLE){targetAlong=i==leader?towAlong(b):-BACK;targetSide=i==leader?0:SIDE;}
            else if(phase==RETRACT){targetAlong=along(b);targetSide=lateral(b);}
            else if(i!=incomingChoice){targetAlong=AHEAD;targetSide=phase!=CLEAR || along(b)>AHEAD*.55f && along(boats[incomingChoice])<AHEAD-passingGap()?SIDE:0;}
            else if(phase==CLEAR){targetAlong=-BACK;targetSide=SIDE;}
            else {targetAlong=towAlong(b);targetSide=0;}

            float forward=TitleView.SPEED+Physics.clamp((targetAlong-along(b))*1.25f,-16,70);
            float sideways=Physics.clamp((targetSide-lateral(b))*1.25f,-24,24);
            float vx=RiverCamera.Q*(forward-sideways),vy=RiverCamera.Q*(forward+sideways);
            float dx=vx-b.vx,dy=vy-b.vy,force=Physics.length(dx,dy);
            float limit=Physics.navigationAcceleration(phase==IDLE && i==leader?15:0)*Physics.DT;
            if(force>limit){dx*=limit/force;dy*=limit/force;}
            b.vx+=dx;b.vy+=dy;
            float error=Physics.angle((float)StrictMath.atan2(vy,vx)-b.angle);
            b.spin+=Physics.clamp(error*6-b.spin*3,-7,7)*Physics.DT;
            Physics.integrate(b);
            b.x-=TitleView.SPEED*RiverCamera.Q*Physics.DT;b.y-=TitleView.SPEED*RiverCamera.Q*Physics.DT;
            b.engineLoad+=(Physics.clamp(.15f+.4f*forward/95+.45f*Math.min(1,force/limit),0,1)-b.engineLoad)*.08f;
        }
        Body incoming=boats[incomingChoice];
        if(phase==ENTER && Math.abs(along(incoming)-towAlong(incoming))<6 && Math.abs(lateral(incoming))<6
                && Math.abs(incoming.speed()-TitleView.SPEED)<8){phase=THROW;phaseTicks=0;lineOwner=incomingChoice;}
        if(phase==THROW && phaseTicks>=THROW_TICKS){
            outgoing=1-incomingChoice;leader=incomingChoice;transfers++;phase=IDLE;phaseTicks=0;
            replyTicks=98;call(g,leader,"title.tug.takeover");
            if(selected!=leader)begin(selected);
        }
    }
    void line(Painter p,Body barge){
        if(phase==CLEAR || phase==ENTER)return;
        Body owner=boats[phase==IDLE?leader:lineOwner];
        float sx=RopeAttachment.x(owner,-1),sy=RopeAttachment.y(owner,-1),h=RopeAttachment.height(owner)+owner.heave;
        float ex=RopeAttachment.x(barge,1),ey=RopeAttachment.y(barge,1),eh=RopeAttachment.height(barge)+barge.heave;
        if(phase==IDLE){
            float ax=sx+RiverCamera.riseX(h),ay=sy+RiverCamera.riseY(h),bx=ex+RiverCamera.riseX(eh),by=ey+RiverCamera.riseY(eh);
            p.ropeSegment(ax,ay,bx,by,1.35f,0,Physics.length(bx-ax,by-ay),RopeMaterial.COLOR);return;
        }
        boolean returning=phase==RETRACT;
        float t=Physics.clamp(phaseTicks/(float)(returning?RETRACT_TICKS:THROW_TICKS),0,1);
        float[] point=new float[3];float px=0,py=0,strand=0;
        for(int i=0;i<=32;i++){
            RopeFlight.sample(returning,t,i/32f,sx,sy,h,sx,sy,h,ex,ey,eh,point);
            float x=point[0]+RiverCamera.riseX(point[2]),y=point[1]+RiverCamera.riseY(point[2]);
            if(i>0){float next=strand+Physics.length(x-px,y-py);p.ropeSegment(px,py,x,y,1.35f,strand,next,RopeMaterial.COLOR);strand=next;}
            px=x;py=y;
        }
        float open=returning?(1-t)*(1-t):Physics.clamp(RopeFlight.tip(t),0,1.15f);
        MooringView.lasso(p,px,py,3+6*open,2+4*open,phaseTicks*.55f,RopeMaterial.COLOR);
        float crack=returning?0:Physics.clamp(1-Math.abs(t-.86f)/.14f,0,1);
        if(crack>0)for(int k=0;k<6;k++){
            float a=k*1.0472f+.4f,dx=(float)StrictMath.cos(a),dy=(float)StrictMath.sin(a)*.7f;
            p.line(px+dx*3,py+dy*3,px+dx*(3+8*crack),py+dy*(3+8*crack),.8f,SoftCue.alpha(0xfffff6d8,crack));
        }
    }
    private void call(Game g,int who,String event){
        DialogueBook.Entry entry=DialogueBook.find(event,g);if(entry==null)return;
        speaker=boats[who];transmissionTicks=90;
        g.radio.receiveAmbientCrew(speaker);
    }
    boolean transmitting(){return transmissionTicks>0 && speaker!=null;}
}
