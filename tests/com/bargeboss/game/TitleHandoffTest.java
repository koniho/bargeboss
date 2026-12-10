package com.bargeboss.game;
final class TitleHandoffTest {
    static void check(boolean v,String why){if(!v)throw new AssertionError(why);}
    static void tap(Game g,int choice,int finger){Layout.Box b=g.controlBox(choice==0?Layout.SHORT_TUG:Layout.LONG_TUG);g.pointerDown(finger,b.centerX(),b.centerY());g.pointerUp(finger,b.centerX(),b.centerY());ReplayInput.finishMenu(g);}
    static void tick(Game g){
        float[] vx={g.titleHandoff.boats[0].vx,g.titleHandoff.boats[1].vx},vy={g.titleHandoff.boats[0].vy,g.titleHandoff.boats[1].vy};
        float[] x={g.titleHandoff.boats[0].x,g.titleHandoff.boats[1].x},y={g.titleHandoff.boats[0].y,g.titleHandoff.boats[1].y};
        g.advance(1.0/60);
        for(int i=0;i<2;i++){Body b=g.titleHandoff.boats[i];check(Physics.length(b.vx-vx[i],b.vy-vy[i])<1000*Physics.DT,"bounded gameplay acceleration substeps, including drag");check(Physics.length(b.x-x[i],b.y-y[i])<16,"no teleporting actor");}
    }
    private static void towGap(Game g){
        Body tug=g.titleHandoff.boats[g.titleHandoff.leader],barge=new Body(1,0,0,0,0);
        TitleView.bargePose(barge,0);
        float gap=TitleHandoff.along(tug)-tug.half-tug.radius-(TitleHandoff.along(barge)+barge.half+barge.radius);
        check(Math.abs(gap-TitleView.GAP)<.1f,"both selected hulls retain original stern-to-barge gap");
    }
    static void run(){
        Game voyage=new Game();voyage.configureCanvas(1440,900);for(int i=0;i<300;i++)voyage.advance(1/60.0);
        check(voyage.titleWater.emitted>0 && voyage.titleWater.foam.emitted>0,"title hulls lay shared wakes and foam");
        check(voyage.titleHandoff.boats[voyage.titleHandoff.leader].heave!=0 && voyage.titleHandoff.barges[0].heave!=0,"title hulls heave on the shared water");
        for(int choice=0;choice<2;choice++){
            Game spacing=new Game();spacing.settings.setTugChoice(choice);spacing.titleHandoff.reset(choice);towGap(spacing);
            spacing.settings.setTugChoice(1-choice);spacing.titleHandoff.select(1-choice);
            RiverCamera fixed=TitleView.camera(spacing);
            for(int n=0;n<600;n++){
                spacing.advance(1.0/60);RiverCamera camera=TitleView.camera(spacing);
                check(camera.screenX(300,300)==fixed.screenX(300,300) && camera.screenY(300,300)==fixed.screenY(300,300),"convoy camera remains fixed throughout either handoff");
            }
            check(spacing.titleHandoff.leader==1-choice,"spacing checked after either handoff");towGap(spacing);
        }
        Game warm=new Game();warm.configureCanvas(960,600);
        warm.settings.setTugChoice(0);warm.titleHandoff.select(0);tick(warm);
        check(warm.radio.transmitting(warm,warm.titleHandoff.boats[0]) && warm.titleHandoff.phase==TitleHandoff.RETRACT,"incoming tug calls before releasing tow");
        for(int n=0;n<300;n++){tick(warm);}
        warm.settings.setTugChoice(1);warm.titleHandoff.select(1);
        for(int n=0;n<300;n++){tick(warm);}
        Game selection=new Game();selection.configureCanvas(960,600);
        Layout.Box card=selection.controlBox(Layout.SHORT_TUG);
        selection.pointerDown(99,card.centerX(),card.centerY());selection.pointerUp(99,card.centerX(),card.centerY());
        check(SoundEffects.cue(selection)==SoundEffects.TUG_SELECT && SoundEffects.audible(selection),"selection emits immediate chime before menu acknowledgement");
        ReplayInput.finishMenu(selection);
        for(int i=0;i<30 && selection.titleHandoff.phase!=TitleHandoff.CLEAR;i++)tick(selection);
        check(SoundEffects.cue(selection)==SoundEffects.BOOST_REV && SoundEffects.audible(selection) && !EngineAudio.audible(selection),"clearing tug emits existing rev without idle engine loops");
        check(!SoundEffects.interrupts(selection,SoundEffects.BOOST_REV,0) && !SoundEffects.interrupts(selection,0,SoundEffects.TUG_SELECT),"title chime, radio and rev may overlap");
        int revSequence=SoundEffects.sequence(selection);for(int i=0;i<3;i++)tick(selection);
        check(SoundEffects.sequence(selection)==revSequence,"acceleration rev emitted once per departure");
        for(int width:new int[]{960,1300}){
            selection.configureCanvas(width,600);Layout.Box shortBox=selection.controlBox(Layout.SHORT_TUG),longBox=selection.controlBox(Layout.LONG_TUG),captain=selection.controlBox(Layout.CAPTAIN);
            check(shortBox.y==longBox.y && longBox.y==captain.y && shortBox.x>=0 && shortBox.x+shortBox.w<longBox.x && longBox.x+longBox.w<captain.x && captain.x+captain.w<=width,"compact bottom selectors remain separate and on screen");
        }
        Game g=new Game();g.configureCanvas(960,600);
        for(int i=0;i<8;i++){int choice=i%2;tap(g,choice,i+1);check(g.settings.tugChoice()==choice && !g.pointer,"repeated alternating selection releases pointer");}
        tap(g,0,20);check(g.titleHandoff.leader==1,"old leader identity retained until replacement line connects");
        for(int i=0;i<1200 && g.titleHandoff.leader!=0;i++)tick(g);
        check(g.titleHandoff.leader==0 && g.titleHandoff.transfers==1,"incoming tug takes over alongside");
        check(SoundEffects.audible(g) && SoundEffects.titleRadioActive(g) && !EngineAudio.audible(g),"title transmits radio without gameplay engines");
        check(g.radio.transmitting(g,g.titleHandoff.boats[0]),"incoming transmission is anchored to incoming tug");
        float releasedAlong=TitleHandoff.along(g.titleHandoff.boats[1]);
        for(int i=0;i<100;i++){tick(g);Body departing=g.titleHandoff.boats[1];check(departing.vx+departing.vy>0,"retreat decelerates without reversing forward travel");}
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
        Game staged=new Game();staged.settings.setTugChoice(0);staged.titleHandoff.select(0);int stages=0,elapsed=0;
        for(int n=0;n<1800 && staged.titleHandoff.transfers==0;n++){
            TitleHandoff h=staged.titleHandoff;stages|=1<<h.phase;
            if(h.phase==TitleHandoff.ENTER || h.phase==TitleHandoff.THROW){
                check(TitleHandoff.along(h.boats[1])>TitleHandoff.AHEAD-15 && TitleHandoff.lateral(h.boats[1])>TitleHandoff.SIDE-15,"outgoing holds ahead and starboard until new line connects");
            }
            tick(staged);elapsed++;
        }
        System.out.println("Title handoff completes in "+elapsed+" ticks");
        check(elapsed>=85 && elapsed<=90,"handoff targets 1.5 seconds");
        check((stages&30)==30 && staged.titleHandoff.transfers==1,"retract, clear, enter, throw before handoff");
        check(Math.abs(TitleHandoff.along(staged.titleHandoff.boats[0]))<8 && Math.abs(TitleHandoff.lateral(staged.titleHandoff.boats[0]))<8,"replacement occupies original towing position");
        int clearanceChecks=0;
        for(int start=0;start<2;start++)for(int reverse=-1;reverse<180;reverse++){
            Game sweep=new Game();sweep.titleHandoff.reset(start);sweep.titleHandoff.select(1-start);
            for(int frame=0;frame<360;frame++){
                if(frame==reverse)sweep.titleHandoff.select(start);
                for(int sub=0;sub<TitleHandoff.MOTION_STEPS;sub++){
                    sweep.titleHandoff.stepSequence(sweep);
                    check(!Physics.touching(sweep.titleHandoff.boats[0],sweep.titleHandoff.boats[1],20),"hull clearance at every substep and reversal beat");clearanceChecks++;
                }
            }
        }
        for(int interval=1;interval<=20;interval++){
            Game rapid=new Game();
            for(int frame=0;frame<600;frame++){
                if(frame%interval==0)rapid.titleHandoff.select(1-rapid.titleHandoff.selected);
                for(int sub=0;sub<TitleHandoff.MOTION_STEPS;sub++){
                    rapid.titleHandoff.stepSequence(rapid);
                    check(!Physics.touching(rapid.titleHandoff.boats[0],rapid.titleHandoff.boats[1],20),"rapid reselection keeps hull clearance");clearanceChecks++;
                }
            }
        }
        System.out.println(clearanceChecks+" substep hull-clearance checks passed");
        Game a=new Game(),b=new Game();a.settings.setTugChoice(0);b.settings.setTugChoice(0);
        for(int i=0;i<120;i++)a.advance(1.0/60);for(int i=0;i<60;i++)b.advance(1.0/30);
        check(a.titleHandoff.boats[0].x==b.titleHandoff.boats[0].x && a.titleHandoff.boats[0].vx==b.titleHandoff.boats[0].vx,"fixed-step cadence independent of frame rate");
        System.out.println("Repeated title selection, acceleration, handoff/reversal, radio ownership and pure drawing passed");
    }
    public static void main(String[] args){run();}
}
