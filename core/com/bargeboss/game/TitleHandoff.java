package com.bargeboss.game;

/** Two persistent title actors in the convoy's moving frame. Never reset an actor on selection. */
final class TitleHandoff {
    static final float SIDE=46,BACK=115;
    final Body[] boats={VehicleCatalog.titleTug(0),VehicleCatalog.titleTug(1)};
    int selected=1,leader=1,transfers;
    private int outgoing=-1,replyTicks,captionTicks;
    private Body speaker;
    private String caption="",heading="";
    TitleHandoff(){reset(1);}
    void reset(int choice){
        selected=leader=choice;outgoing=-1;replyTicks=captionTicks=0;speaker=null;
        for(int i=0;i<2;i++){Body b=boats[i];float along=i==choice?0:-BACK,side=i==choice?0:side(i);
            b.x=300+RiverCamera.Q*(along-side);b.y=300+RiverCamera.Q*(along+side);
            b.vx=b.vy=TitleView.SPEED*RiverCamera.Q;b.angle=TitleView.HEADING;b.spin=0;
            b.floatingInitialized=true;}
    }
    static float side(int i){return i==0?-SIDE:SIDE;}
    static float along(Body b){return ((b.x-300)+(b.y-300))*RiverCamera.Q;}
    static float lateral(Body b){return (b.y-b.x)*RiverCamera.Q;}
    void select(int choice){if(choice==selected)return;selected=choice;outgoing=-1;replyTicks=0;captionTicks=0;speaker=null;}
    // Two unchanged physics substeps play the title sequence at twice normal speed.
    void step(Game g){stepSequence(g);stepSequence(g);}
    private void stepSequence(Game g){
        select(g.settings.tugChoice());
        if(captionTicks>0)captionTicks--;
        if(replyTicks>0 && --replyTicks==0 && outgoing>=0){call(g,outgoing,"title.tug.released");outgoing=-1;}
        for(int i=0;i<2;i++){
            Body b=boats[i];float targetAlong=i==leader || i==selected?0:-BACK;
            float targetSide=i==leader?0:side(i);
            float forward=TitleView.SPEED+Physics.clamp((targetAlong-along(b))*.75f,-14,55);
            float sideways=Physics.clamp((targetSide-lateral(b))*.75f,-14,14);
            float vx=RiverCamera.Q*(forward-sideways),vy=RiverCamera.Q*(forward+sideways);
            float dx=vx-b.vx,dy=vy-b.vy,force=Physics.length(dx,dy);
            float limit=Physics.navigationAcceleration(i==leader?15:0)*Physics.DT;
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
        if(selected!=leader){Body b=boats[selected];
            if(Math.abs(along(b))<6 && Math.abs(lateral(b)-side(selected))<6 && Math.abs(b.speed()-TitleView.SPEED)<8){
                outgoing=leader;leader=selected;transfers++;replyTicks=195;call(g,leader,"title.tug.takeover");
            }
        }
    }
    private void call(Game g,int who,String event){
        DialogueBook.Entry entry=DialogueBook.find(event,g);if(entry==null)return;
        speaker=boats[who];heading=(who==0?"SHORT TUG":"LONG TUG")+" / RADIO";caption=entry.body;captionTicks=180;
        g.radio.receiveAmbientCrew(speaker);
    }
    boolean transmitting(){return captionTicks>0 && speaker!=null;}
    void radio(Game g,Painter p){
        if(captionTicks<=0 || speaker==null)return;
        float width=Math.min(440,g.layout.width-400),x=28,y=g.layout.height-350;
        PilotGlass.ribbon(p,x,y,width,56);
        Lettering.draw(p,heading,x+12,y+10,9,PilotGlass.AMBER);
        Lettering.draw(p,caption,x+12,y+30,Math.min(10,(width-24)/Math.max(1,Lettering.width(caption,1))),PilotGlass.TEXT);
    }
}
