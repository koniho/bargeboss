package com.bargeboss.game;

/** Event authoring must never steal a held gesture, a mission reply or a different job's context. */
public final class EventDialogueTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Game game(){Game g=new Game();g.resetPracticeYard();g.challengeId=Challenges.TWO_BANKS;return g;}
    static DialogueBook.Entry entry(String id,String event,String next){return new DialogueBook.Entry(id,event,true,new String[]{"calumet"},"host",id,"HELLO {captain}","",new String[]{"COPY"},new String[]{next},true,60,1200);}
    static void tick(Game g,EventDialogue d,int ticks){for(int i=0;i<ticks;i++){g.visualTicks++;g.radio.step();g.dialogue.step();g.portrait.step(g);d.step(g);}}
    static void answer(Game g){for(int i=0;i<20;i++)g.dialogue.step();Layout.Box b=g.dialogue.choiceBox(g,0);g.dialogue.down(g,8,b.centerX(),b.centerY());g.dialogue.up(g,8,b.centerX(),b.centerY());}
    static void run(){
        Game g=game();EventDialogue d=new EventDialogue(new DialogueBook.Entry[]{entry("first",EventDialogue.TOW_CONNECTED,"follow"),entry("follow","",""),entry("other",EventDialogue.TUG_DAMAGED,"")});
        for(int i=0;i<30;i++)d.emit(g,EventDialogue.TOW_CONNECTED);check(d.pending()==1,"Repeated events coalesce");
        g.pointer=true;tick(g,d,10);check(!g.dialogue.active,"Held input is never stolen");g.pointer=false;
        g.dialogue.show(g,"MISSION","MISSION QUESTION","","YES");tick(g,d,30);check(g.dialogue.content().title.equals("MISSION QUESTION"),"Mission conversation owns the channel");g.dialogue.close(g);
        tick(g,d,150);check(d.ownsPrompt(g) && g.dialogue.content().title.equals("first"),"Event starts only once safe");
        int token=g.dialogue.promptId();g.dialogue.interject(g,RadioAudio.BRIDGE,"BRIDGE","INTERRUPTION","","COPY");tick(g,d,10);check(!d.ownsPrompt(g),"Interruption keeps ownership separate");g.dialogue.close(g);check(g.dialogue.showQueued(g) && g.dialogue.promptId()==token,"Authored prompt resumes with same token");
        d.emit(g,EventDialogue.TUG_DAMAGED);answer(g);tick(g,d,160);
        check(d.ownsPrompt(g) && g.dialogue.content().title.equals("follow"),"Chosen follow-up runs before unrelated queued events");answer(g);tick(g,d,160);check(g.dialogue.content().title.equals("other"),"Queued event follows completed branch");
        d.emit(g,EventDialogue.TOW_CONNECTED);check(d.pending()==0,"Once-per-visit event does not repeat");
        g=game();DialogueBook.Entry[] many=new DialogueBook.Entry[10];for(int i=0;i<many.length;i++)many[i]=entry("event"+i,EventDialogue.TOW_CONNECTED,"");d=new EventDialogue(many);d.emit(g,EventDialogue.TOW_CONNECTED);check(d.pending()==8 && d.dropped==2,"Queue is bounded under event storms");g.challengeId=Challenges.INDIANA;tick(g,d,1);check(d.pending()==0 && !g.dialogue.active,"Old job events never surface in a new job");
        g=game();d=new EventDialogue(new DialogueBook.Entry[]{entry("expires",EventDialogue.TOW_CONNECTED,"")});g.pointer=true;d.emit(g,EventDialogue.TOW_CONNECTED);tick(g,d,1201);g.pointer=false;tick(g,d,1);check(d.pending()==0 && !g.dialogue.active,"Expired events do not become stale transmissions");
        d.reset();check(d.pending()==0 && d.observed==0,"Reset clears queue, cooldown and visit state");
        g=new Game();g.resetPracticeYard();g.addCargo(0,300,500);Body b=g.cargo[0];b.active=true;b.lineAttached=false;int before=g.eventDialogue.observed;check(g.tow.attach(g,b,g.tug),"Real tow attaches");check(g.eventDialogue.observed==before+1,"Real tow connection emits the registered game event");check(!g.tow.attach(g,b,g.tug) && g.eventDialogue.observed==before+1,"Failed duplicate attachment emits no event");
        g=new Game();ReplayInput.controlFixture(g);g.tug.x=415;g.tug.y=500;g.tug.vx=100;before=g.eventDialogue.observed;g.step();check(g.hull<100 && g.eventDialogue.observed>before,"Real hull damage emits a game event");
        g=new Game();g.resetPracticeYard();for(Feeder f:g.feeders){f.phase=Feeder.IDLE;f.load=null;}b=new Body(1,2,g.dockX(2),g.dockY(2),0);g.cargo[0]=b;Mooring.attach(b);before=g.eventDialogue.observed;for(int i=0;i<Mooring.ALIGN_TICKS+Game.UNLOAD_TICKS;i++)g.step();check(b.deliveryRecorded && g.eventDialogue.observed>before,"Actual unloading completion emits a game event");before=g.eventDialogue.observed;g.step();check(g.eventDialogue.observed==before,"A delivered load never repeats its completion event");
        System.out.println("Authored event dialogue: coalescing, gesture safety, mission priority, nested ownership, branch order, once, expiry, bounds and real tow hook passed");
    }
    public static void main(String[] args){run();DialogueLifecycleTest.run();PlayerTransmissionTest.run();}
}
