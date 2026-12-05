package com.bargeboss.game;
final class TitleHandoffTest {
    static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    static void tap(Game g,int choice,int finger){Layout.Box b=g.controlBox(choice==0?Layout.SHORT_TUG:Layout.LONG_TUG);g.pointerDown(finger,b.centerX(),b.centerY());g.pointerUp(finger,b.centerX(),b.centerY());ReplayInput.finishMenu(g);}
    static void tick(Game g){
        float[] vx={g.titleHandoff.boats[0].vx,g.titleHandoff.boats[1].vx},vy={g.titleHandoff.boats[0].vy,g.titleHandoff.boats[1].vy};
        float[] x={g.titleHandoff.boats[0].x,g.titleHandoff.boats[1].x},y={g.titleHandoff.boats[0].y,g.titleHandoff.boats[1].y};
        g.advance(1.0/60);
        for(int i=0;i<2;i++){Body b=g.titleHandoff.boats[i];check(Physics.length(b.vx-vx[i],b.vy-vy[i])<200*Physics.DT,"two gameplay acceleration substeps, including drag");check(Physics.length(b.x-x[i],b.y-y[i])<4,"no teleporting actor");}
    }
    static void run(){
        Game g=new Game();g.configureCanvas(960,600);
        for(int i=0;i<8;i++){int choice=i%2;tap(g,choice,i+1);check(g.settings.tugChoice()==choice && !g.pointer,"repeated alternating selection releases pointer");}
        tap(g,0,20);check(g.titleHandoff.leader==1,"old leader identity retained until replacement line connects");
        for(int i=0;i<1200 && g.titleHandoff.leader!=0;i++)tick(g);
        check(g.titleHandoff.leader==0 && g.titleHandoff.transfers==1,"incoming tug takes over alongside");
        check(SoundEffects.audible(g) && SoundEffects.titleRadioActive(g) && !EngineAudio.audible(g),"title transmits radio without gameplay engines");
        check(g.radio.transmitting(g,g.titleHandoff.boats[0]),"incoming transmission is anchored to incoming tug");
        float releasedAlong=TitleHandoff.along(g.titleHandoff.boats[1]);
        for(int i=0;i<100;i++)tick(g);
        check(g.radio.transmitting(g,g.titleHandoff.boats[1]),"outgoing tug acknowledges from its own position");
        Body falling=g.titleHandoff.boats[1];check(TitleHandoff.along(falling)<releasedAlong-5,"old tug drops astern");
        float x=falling.x,y=falling.y,vx=falling.vx,vy=falling.vy;
        g.settings.setTugChoice(1);g.titleHandoff.select(1);
        check(falling.x==x && falling.y==y && falling.vx==vx && falling.vy==vy,"reselect preserves falling-back state");
        for(int i=0;i<1200 && g.titleHandoff.leader!=1;i++)tick(g);
        check(g.titleHandoff.leader==1,"reselected tug accelerates back into lead");
        x=falling.x;y=falling.y;g.mode=Game.SETTINGS;g.advance(.1);check(falling.x==x && falling.y==y,"handoff freezes outside title");
        g.mode=Game.TITLE;int transfers=g.titleHandoff.transfers;g.titleHandoff.select(1);for(int i=0;i<20;i++)tick(g);check(g.titleHandoff.transfers==transfers,"same selection does not retrigger");
        float beforeX=falling.x,beforeY=falling.y;int before=g.radio.transmission();Renderer.draw(g,new Parity());Renderer.draw(g,new Parity());
        check(falling.x==beforeX && falling.y==beforeY && g.radio.transmission()==before,"rendering cannot move actors or transmit radio");
        for(int reversePhase=TitleHandoff.RETRACT;reversePhase<=TitleHandoff.THROW;reversePhase++){
            Game r=new Game();r.settings.setTugChoice(0);r.titleHandoff.select(0);
            for(int n=0;n<1800 && r.titleHandoff.phase!=reversePhase;n++)tick(r);
            check(r.titleHandoff.phase==reversePhase,"each handoff phase is reachable");
            Body old=r.titleHandoff.boats[1];float ox=old.x,oy=old.y,ovx=old.vx,ovy=old.vy;
            r.settings.setTugChoice(1);r.titleHandoff.select(1);
            check(old.x==ox && old.y==oy && old.vx==ovx && old.vy==ovy,"mid-stage reversal preserves motion");
            for(int n=0;n<1800 && r.titleHandoff.phase!=TitleHandoff.IDLE;n++)tick(r);
            check(r.titleHandoff.phase==TitleHandoff.IDLE && r.titleHandoff.leader==1,"mid-stage reversal reconnects selected tug");
        }
        Game staged=new Game();staged.settings.setTugChoice(0);staged.titleHandoff.select(0);int stages=0;
        for(int n=0;n<1800 && staged.titleHandoff.transfers==0;n++){
            TitleHandoff h=staged.titleHandoff;stages|=1<<h.phase;
            if(h.phase==TitleHandoff.ENTER || h.phase==TitleHandoff.THROW){
                check(TitleHandoff.along(h.boats[1])>TitleHandoff.AHEAD-15 && TitleHandoff.lateral(h.boats[1])>TitleHandoff.SIDE-15,"outgoing holds ahead and starboard until new line connects");
            }
            tick(staged);
        }
        check((stages&30)==30 && staged.titleHandoff.transfers==1,"retract, clear, enter, throw before handoff");
        check(Math.abs(TitleHandoff.along(staged.titleHandoff.boats[0]))<8 && Math.abs(TitleHandoff.lateral(staged.titleHandoff.boats[0]))<8,"replacement occupies original towing position");
        Game a=new Game(),b=new Game();a.settings.setTugChoice(0);b.settings.setTugChoice(0);
        for(int i=0;i<120;i++)a.advance(1.0/60);for(int i=0;i<60;i++)b.advance(1.0/30);
        check(a.titleHandoff.boats[0].x==b.titleHandoff.boats[0].x && a.titleHandoff.boats[0].vx==b.titleHandoff.boats[0].vx,"fixed-step cadence independent of frame rate");
        System.out.println("Repeated title selection, acceleration, handoff/reversal, radio ownership and pure drawing passed");
    }
    public static void main(String[] args){run();}
}
