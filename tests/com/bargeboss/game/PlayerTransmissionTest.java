package com.bargeboss.game;

/** Transmissions own their text; opening/closing a panel must not replay unrelated captions. */
public final class PlayerTransmissionTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static Game scene(){Game g=new Game();g.resetPracticeYard();return g;}
    private static void tick(Game g,int n){for(int i=0;i<n;i++){g.radio.step();g.portrait.step(g);g.visualTicks++;}}
    private static void answer(Game g,String text){
        g.dialogue.show(g,"INSTRUCTOR","READY?","",text);
        for(int i=0;i<30;i++)g.dialogue.step();
        Layout.Box b=g.dialogue.choiceBox(g,0);g.dialogue.down(g,11,b.centerX(),b.centerY());g.dialogue.up(g,11,b.centerX(),b.centerY());
        check(text.equals(g.radio.replyText()),"Chosen answer is captured at transmission, not read from a later dialogue");
        g.dialogue.close(g);tick(g,1);
    }
    static void run(){
        Game ambient=scene();
        for(int source=0;source<2;source++){
            if(source==0)ambient.radio.receiveAmbientDockmaster();else ambient.radio.receiveAmbientCrew(null);
            tick(ambient,600);
            check(ambient.portrait.openTicks==0 && ambient.portrait.text(ambient)==null && ambient.portrait.ackCount==0,
                    "Ambient harbor and crew calls never open a player response, even after cooldown");
        }
        ambient.radio.receiveBridge();tick(ambient,1);
        ambient.radio.receiveAmbientDockmaster();tick(ambient,600);
        check(ambient.portrait.ackCount==0,"Ambient replacement cancels an older pending acknowledgement");
        ambient.radio.receiveBridge();tick(ambient,60);
        check(ambient.portrait.ackTicks>0,"Ambient classification does not leak into mission radio");
        answer(ambient,"MY CHOSEN RESPONSE.");
        check("MY CHOSEN RESPONSE.".equals(ambient.portrait.text(ambient)),"Deliberate player replies still transmit");
        Game g=scene();answer(g,"I WILL FETCH THE FIRE BARGE.");
        check("I WILL FETCH THE FIRE BARGE.".equals(g.portrait.text(g)),"Selected reply appears");
        // A bare CB cue must not inherit the previous dialogue answer.
        g.radio.transmit(RadioAudio.REPLY);tick(g,1);
        check(g.portrait.text(g)==null && g.radio.replyText()==null,"Uncaptioned transmission cannot resurrect an old choice");
        g.radio.reply("BRIDGE CONTROL, REQUESTING PASSAGE.");tick(g,1);
        check("BRIDGE CONTROL, REQUESTING PASSAGE.".equals(g.portrait.text(g)),"A bridge request owns its actual text");
        tick(g,20);String held=g.portrait.text(g);
        // An incoming call finishing behind a held reply cannot queue an unrelated auto-ack.
        g.radio.receiveBridge();tick(g,60);
        check(g.portrait.ackTicks==0,"Busy reply suppresses optional acknowledgement");
        while(g.portrait.replyTicks>1)tick(g,1);
        tick(g,1);
        check(g.portrait.openTicks>0 && held.equals(g.portrait.text(g)),"Closing retains the same caption");
        for(int i=0;i<PlayerPortrait.OPEN_TICKS;i++){
            tick(g,1);
            check(g.portrait.openTicks==0 || held.equals(g.portrait.text(g)),"No stale caption carousel during close");
        }
        check(g.portrait.openTicks==0 && g.portrait.text(g)==null && g.portrait.ackTicks==0,"Fully hidden clears text without a delayed acknowledgement");
        g=scene();g.dialogue.show(g,"INSTRUCTOR","WAIT?","","YES");tick(g,70);g.dialogue.close(g);tick(g,20);
        check(g.portrait.ackTicks==0 && g.portrait.openTicks==0,"Closing a modal prompt is not a player transmission");
        g=scene();g.portrait.mad();String reaction=g.portrait.text(g);
        for(int i=0;i<50;i++){g.portrait.mad();PlayerPortrait.wince(g);tick(g,1);check(reaction.equals(g.portrait.text(g)),"Repeated contacts hold one reaction caption");}
        check(g.portrait.reactCount==1,"Contact burst does not cycle every reaction line");
        answer(g,"A FRESH REPLY.");check("A FRESH REPLY.".equals(g.portrait.text(g)),"New reply replaces an old impact caption");
        g.resetPracticeYard();tick(g,1);
        check(g.portrait.text(g)==null && g.portrait.replyTicks==0 && g.portrait.openTicks==0 && !g.portrait.talking(g),"Reset discards old radio sequence and every message timer");
        g.radio.reply("NEW VOYAGE.");tick(g,1);check("NEW VOYAGE.".equals(g.portrait.text(g)),"Reset still accepts genuinely new events");
        System.out.println("Player transmission ownership, stale-choice rejection, stable close, contact coalescing and reset passed");
    }
    public static void main(String[] args){run();CaptainTest.run();}
}
