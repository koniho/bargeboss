package com.bargeboss.game;

/** Two persistent title actors in the convoy's moving frame. Never reset an actor on selection. */
final class TitleHandoff {
    static final float SIDE=112,BACK=115,AHEAD=76;
    static final int IDLE=0,RETRACT=1,CLEAR=2,ENTER=3,THROW=4;
    private static final String[] RADIO_EVENTS={"title.tug.request","title.tug.takeover","title.tug.released"};
    static final int MOTION_STEPS=10,RETRACT_TICKS=90,THROW_TICKS=150;
    int phase,phaseTicks,lineOwner=1;
    final Body[] boats={VehicleCatalog.titleTug(0),VehicleCatalog.titleTug(1)};
    int selected=1,leader=1,transfers,incomingChoice=1;
    private int outgoing=-1,replyTicks,captionTicks;
    private boolean requestPending;
    private Body speaker;
    private String caption="",heading="";
    TitleHandoff(){reset(1);}
    void reset(int choice){
        selected=leader=lineOwner=incomingChoice=choice;phase=IDLE;phaseTicks=0;outgoing=-1;replyTicks=captionTicks=0;speaker=null;requestPending=false;
        for(int i=0;i<2;i++){Body b=boats[i];float along=i==choice?0:-BACK,side=i==choice?0:side(i);
            b.x=300+RiverCamera.Q*(along-side);b.y=300+RiverCamera.Q*(along+side);
            b.vx=b.vy=TitleView.SPEED*RiverCamera.Q;b.angle=TitleView.HEADING;b.spin=0;
            b.floatingInitialized=true;}
    }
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
        incomingChoice=choice;outgoing=-1;replyTicks=captionTicks=0;speaker=null;requestPending=true;
        lineOwner=leader;phase=RETRACT;phaseTicks=0;
    }
    private float passingGap(){return boats[0].half+boats[0].radius+boats[1].half+boats[1].radius+22;}
    // Fast title-only motion; keep rope/caption beats readable at real frame cadence.
    void step(Game g){
        select(g.settings.tugChoice());
        if(captionTicks>0)captionTicks--;
        if(replyTicks>0 && --replyTicks==0 && outgoing>=0){call(g,outgoing,"title.tug.released");outgoing=-1;}
        if(requestPending){requestPending=false;call(g,incomingChoice,"title.tug.request");}
        for(int i=0;i<MOTION_STEPS;i++)stepSequence(g);
    }
    void stepSequence(Game g){
        phaseTicks++;
        if(phase==RETRACT && phaseTicks>=RETRACT_TICKS){phase=CLEAR;phaseTicks=0;g.sounds.emit(SoundEffects.BOOST_REV);}
        Body leaving=boats[1-incomingChoice];
        if(phase==CLEAR && along(leaving)>AHEAD-12 && lateral(leaving)>SIDE-12){phase=ENTER;phaseTicks=0;}
        for(int i=0;i<2;i++){
            Body b=boats[i];float targetAlong,targetSide;
            if(phase==IDLE){targetAlong=i==leader?0:-BACK;targetSide=i==leader?0:SIDE;}
            else if(phase==RETRACT){targetAlong=along(b);targetSide=lateral(b);}
            else if(i!=incomingChoice){targetAlong=AHEAD;targetSide=phase!=CLEAR || along(b)>AHEAD*.55f && along(boats[incomingChoice])<AHEAD-passingGap()?SIDE:0;}
            else if(phase==CLEAR){targetAlong=-BACK;targetSide=SIDE;}
            else {targetAlong=0;targetSide=0;}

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
            b.heave=(float)StrictMath.sin(g.visualTicks*.048+i*.3)*1.6f;
            b.wakeKickTicks=(int)(18*Math.max(0,StrictMath.sin(g.visualTicks*.048+Math.PI/2)));
        }
        Body incoming=boats[incomingChoice];
        if(phase==ENTER && Math.abs(along(incoming))<6 && Math.abs(lateral(incoming))<6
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
        speaker=boats[who];heading=(who==0?"SHORT TUG":"LONG TUG")+" / RADIO";caption=entry.body;captionTicks=90;
        g.radio.receiveAmbientCrew(speaker);
    }
    void prepareRadio(Game g,Painter p){
        if(!p.preparesLayers())return;
        Lettering.prepare(p,"SHORT TUG / RADIO",9,PilotGlass.AMBER);
        Lettering.prepare(p,"LONG TUG / RADIO",9,PilotGlass.AMBER);
        float width=Math.min(440,g.layout.width-400);
        for(String event:RADIO_EVENTS){
            DialogueBook.Entry entry=DialogueBook.find(event,g);
            if(entry!=null)RadioText.prepare(p,entry.body,width-24);
        }
    }
    boolean transmitting(){return captionTicks>0 && speaker!=null;}
    void radio(Game g,Painter p){
        if(captionTicks<=0 || speaker==null)return;
        float width=Math.min(440,g.layout.width-400),x=28,y=g.layout.height-350;
        PilotGlass.ribbon(p,x,y,width,36+RadioText.lines(caption,width-24).length*RadioText.LEADING);
        Lettering.draw(p,heading,x+12,y+10,9,PilotGlass.AMBER);
        RadioText.draw(p,caption,x+12,y+30,width-24);
    }
}
