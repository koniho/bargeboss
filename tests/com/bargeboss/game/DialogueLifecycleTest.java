package com.bargeboss.game;

/** Contract for future mission authors: immutable prompts, one-shot input and bounded interruptions. */
public final class DialogueLifecycleTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Game game(){Game g=new Game();g.resetPracticeYard();return g;}
    static void ready(Game g){for(int i=0;i<20;i++)g.dialogue.step();}
    static void answer(Game g,int n){ready(g);Layout.Box b=g.dialogue.choiceBox(g,n);g.dialogue.down(g,1,b.centerX(),b.centerY());g.dialogue.up(g,1,b.centerX(),b.centerY());}
    static void run(){
        for(int choices=1;choices<=4;choices++)for(int selected=0;selected<choices;selected++){
            Game g=game();String[] a=new String[choices];for(int i=0;i<choices;i++)a[i]="REPLY "+i;
            g.dialogue.show(g,"TEST","QUESTION","",a);int token=g.dialogue.promptId(),sequence=g.radio.transmission();a[selected]="MUTATED";
            for(int i=0;i<100;i++){String[] original=new String[choices];for(int j=0;j<choices;j++)original[j]="REPLY "+j;g.dialogue.show(g,"TEST","QUESTION","",original);g.dialogue.step();}
            check(g.radio.transmission()==sequence && g.dialogue.promptId()==token && g.dialogue.ready(),"Reasserting a prompt must not restart sound, identity or opening");
            Layout.Box b=g.dialogue.choiceBox(g,selected);g.dialogue.down(g,1,b.centerX(),b.centerY());g.dialogue.up(g,2,b.centerX(),b.centerY());check(g.dialogue.result()<0,"Wrong finger cannot commit");
            g.dialogue.up(g,1,b.centerX(),b.centerY());g.dialogue.up(g,1,b.centerX(),b.centerY());
            check(g.dialogue.resultFor(token)==selected && g.radio.transmission()==sequence+1,"Exactly one result and outgoing transmission");
            check(("REPLY "+selected).equals(g.radio.replyText()),"Choice array was defensively copied");
        }
        Game g=game();g.dialogue.show(g,"A","ORIGINAL","","YES");int original=g.dialogue.promptId();
        for(int i=0;i<Dialogue.MAX_INTERRUPTS;i++)g.dialogue.interject(g,RadioAudio.BRIDGE,"B","INTERRUPTION "+i,"","COPY");
        int seq=g.radio.transmission(),token=g.dialogue.promptId();
        try{g.dialogue.interject(g,RadioAudio.BRIDGE,"B","OVERFLOW","","COPY");throw new AssertionError("Overflow accepted");}catch(IllegalStateException expected){}
        check(g.dialogue.pendingCount()==Dialogue.MAX_INTERRUPTS && g.radio.transmission()==seq && g.dialogue.promptId()==token,"Overflow is atomic");
        check(!g.dialogue.showQueued(g),"Resume cannot replace a live prompt");
        for(int i=Dialogue.MAX_INTERRUPTS-2;i>=0;i--){g.dialogue.close(g);check(g.dialogue.showQueued(g) && g.dialogue.content().title.equals("INTERRUPTION "+i),"Nested interruptions resume in reverse order");}
        g.dialogue.close(g);check(g.dialogue.showQueued(g) && g.dialogue.promptId()==original,"Original conversation identity survives interruptions");
        answer(g,0);g.dialogue.interject(g,RadioAudio.BRIDGE,"B","AFTER ANSWER","","COPY");g.dialogue.close(g);check(!g.dialogue.showQueued(g),"Answered prompt is never replayed");
        for(int invalid=0;invalid<5;invalid++){
            g.dialogue.show(g,"A","VALID","","YES");seq=g.radio.transmission();token=g.dialogue.promptId();
            try{g.dialogue.interject(g,invalid==0?999:RadioAudio.BRIDGE,invalid==1?null:"B",invalid==2?null:"INVALID",invalid==3?null:"",invalid==4?new String[]{""}:new String[]{"OK"});throw new AssertionError("Invalid prompt accepted");}catch(IllegalArgumentException expected){}
            check(g.dialogue.pendingCount()==0 && g.dialogue.promptId()==token && g.radio.transmission()==seq,"Validation cannot change active prompt, queue or audio");
        }
        for(int kind:new int[]{RadioAudio.TEACHER,RadioAudio.BRIDGE,RadioAudio.CREW,RadioAudio.DOCKMASTER,RadioAudio.POLICE}){g.dialogue.showFrom(g,kind,"SPEAKER","QUESTION "+kind,"","YES");check(g.radio.transmitter()==kind,"Speaker/audio routing is explicit");}
        g.dialogue.interject(g,RadioAudio.BRIDGE,"B","INTERRUPTION","","COPY");g.resetPracticeYard();check(!g.dialogue.active && g.dialogue.result()<0 && g.dialogue.count()==0 && !g.dialogue.showQueued(g),"Scene reset clears every conversation and pending result");
        // A delayed pulse from the old question cannot answer its replacement.
        g.dialogue.show(g,"OLD","OLD QUESTION","","OLD ANSWER");ready(g);Layout.Box b=g.dialogue.choiceBox(g,0);g.pointerDown(5,b.centerX(),b.centerY());g.pointerUp(5,b.centerX(),b.centerY());check(g.menuFeedback.busy(),"Real release is delayed for feedback");
        g.dialogue.show(g,"NEW","NEW QUESTION","","NEW ANSWER");for(int i=0;i<20;i++)g.advance(1.0/60);check(g.dialogue.result()<0 && !g.menuFeedback.busy(),"Replacement cancels old delayed input");
        InstructionPanel panel=new InstructionPanel();InstructionPanel.Content c=new InstructionPanel.Content("one","TITLE","BODY","",-1,0);
        panel.step(c);for(int i=0;i<30;i++)panel.step(null);check(panel.hidden(),"Panel closes");panel.step(c);for(int i=0;i<20;i++)panel.step(c);check(!panel.hidden() && panel.open()==1,"Hidden panel safely reopens without manual reset");
        System.out.println("Dialogue lifecycle: ten choice paths, deduplication, immutable choices, nested interrupts, atomic validation, routing, stale input and reset passed");
    }
    public static void main(String[] args){run();PlayerTransmissionTest.run();CaptainTest.run();}
}
