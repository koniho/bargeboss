package com.bargeboss.game;

/** Shared modal radio conversation. Choices commit on release; no world input leaks through. */
public final class Dialogue {
    private final InstructionPanel panel=new InstructionPanel();
    private String speaker,title,first,second;
    private String[] choices=new String[0];
    private int speakerKind=RadioAudio.TEACHER;
    boolean crewConversation(){return active && speakerKind==RadioAudio.CREW;}
    boolean bridgeConversation(){return active && speakerKind==RadioAudio.BRIDGE;}
    boolean dockmasterConversation(){return active && speakerKind==RadioAudio.DOCKMASTER;}
    boolean policeConversation(){return active && speakerKind==RadioAudio.POLICE;}
    boolean instructorConversation(){return active && speakerKind==RadioAudio.TEACHER;}
    private int pointer=-1,pressed=-1,result=-1,revision,ticks;
    public boolean active;
    public void show(Game g,String speaker,String prompt,String detail,String... answers){
        showFrom(g,RadioAudio.TEACHER,speaker,prompt,detail,answers);
    }
    /** A stable immutable prompt. Validation happens before any input, queue or audio changes. */
    private static final class Message {
        final int id,kind,portrait;final Body source;final String speaker,title,detail;final String[] answers;
        Message(Game g,int id,int kind,int portrait,Body source,String speaker,String title,String detail,String[] answers){
            if(kind!=RadioAudio.TEACHER && kind!=RadioAudio.BRIDGE && kind!=RadioAudio.DOCKMASTER && kind!=RadioAudio.CREW && kind!=RadioAudio.POLICE)
                throw new IllegalArgumentException("Unknown incoming radio speaker");
            if(speaker==null || speaker.trim().isEmpty() || title==null || title.trim().isEmpty() || detail==null)
                throw new IllegalArgumentException("Dialogue requires a speaker, prompt and non-null detail");
            if(answers==null || answers.length<1 || answers.length>4)throw new IllegalArgumentException("Dialogue needs 1 to 4 choices");
            for(String answer:answers)if(answer==null || answer.trim().isEmpty())throw new IllegalArgumentException("Empty choice");
            if(portrait>=0 && !PortraitRegistration.atlas(portrait))throw new IllegalArgumentException("Unknown portrait");
            this.id=id;this.kind=kind;this.portrait=portrait;this.source=source;this.speaker=speaker;this.title=title;this.detail=detail;this.answers=answers.clone();
        }
        boolean same(Message other){return other!=null && kind==other.kind && portrait==other.portrait && source==other.source && speaker.equals(other.speaker)
                && title.equals(other.title) && detail.equals(other.detail) && java.util.Arrays.equals(answers,other.answers);}
    }
    static final int MAX_INTERRUPTS=8;
    private final Message[] interrupted=new Message[MAX_INTERRUPTS];
    private int interruptedCount,nextId;
    private Message current;
    private InstructionPanel.Content cachedContent;
    /** Replace the conversation. Reasserting an identical active prompt is idempotent. */
    public void showFrom(Game g,int transmitter,String speaker,String prompt,String detail,String... answers){
        Message next=new Message(g,nextId+1,transmitter,-1,transmitter==RadioAudio.CREW?g.cargo[1]:null,speaker,prompt,detail,answers);
        if(active && next.same(current))return;
        clearQueue();install(g,next);
    }
    /** Authored radio may bind an explicit portrait independently of its display name. */
    void showPortrait(Game g,int transmitter,int portrait,String speaker,String prompt,String detail,String... answers){
        Message next=new Message(g,nextId+1,transmitter,portrait,null,speaker,prompt,detail,answers);
        if(active && next.same(current))return;
        clearQueue();install(g,next);
    }
    public int promptId(){return current==null?0:current.id;}
    public int resultFor(int id){return id>0 && promptId()==id?result:-1;}
    public boolean owns(int id){return active && id>0 && promptId()==id;}
    boolean contains(int id){if(owns(id))return true;for(int i=0;i<interruptedCount;i++)if(interrupted[i].id==id)return true;return false;}
    int portrait(){return active && current!=null?current.portrait:-1;}
    private void install(Game g,Message message){
        nextId=Math.max(nextId,message.id);
        g.cancelInputs();current=message;active=true;speakerKind=message.kind;speaker=message.speaker;title=message.title;first=message.detail;second="";
        choices=message.answers;result=-1;ticks=0;revision++;cachedContent=null;cancel();panel.reset();panel.step(content());
        switch(speakerKind){
            case RadioAudio.CREW:g.radio.receiveCrew(message.source);break;
            case RadioAudio.DOCKMASTER:g.radio.receiveDockmaster();break;
            case RadioAudio.BRIDGE:g.radio.receiveBridge();break;
            case RadioAudio.POLICE:g.radio.receivePolice();break;
            default:g.radio.transmit(RadioAudio.TEACHER);
        }
    }
    /** Dismiss this prompt, retaining its result for the owning mission to consume. */
    public void close(Game g){active=false;cancel();g.cancelInputs();}
    /** Scene/restart boundary: discard results, interrupted prompts and delayed input. */
    void reset(Game g){close(g);clearQueue();current=null;cachedContent=null;choices=new String[0];result=-1;ticks=0;speaker=title=first=second="";panel.reset();}
    /** Interrupt unanswered prompts in LIFO order. Never replay an already-answered question. */
    void interject(Game g,int transmitter,String speaker,String prompt,String detail,String... answers){
        Message next=new Message(g,nextId+1,transmitter,-1,transmitter==RadioAudio.CREW?g.cargo[1]:null,speaker,prompt,detail,answers);
        if(active && next.same(current))return;
        if(active && result<0){
            if(interruptedCount==MAX_INTERRUPTS)throw new IllegalStateException("Too many nested radio interruptions");
            interrupted[interruptedCount++]=current;
        }
        install(g,next);
    }
    /** Resume only after the current prompt has been dismissed. */
    boolean showQueued(Game g){
        if(active || interruptedCount==0)return false;
        Message next=interrupted[--interruptedCount];interrupted[interruptedCount]=null;install(g,next);return true;
    }
    void clearQueue(){java.util.Arrays.fill(interrupted,null);interruptedCount=0;}
    int pendingCount(){return interruptedCount;}
    public void cancel(){pointer=pressed=-1;}
    public int count(){return choices.length;}
    public int result(){return result;}
    /** The reply the player picked (kept after close until the next conversation), or null. */
    String chosen(){return result>=0 && result<choices.length?choices[result]:null;}
    public boolean ready(){return active && result<0 && ticks>=InstructionPanel.OPEN_TICKS;}
    InstructionPanel.Content content(){boolean waiting=active && result<0;if(cachedContent==null || cachedContent.waiting!=waiting)cachedContent=new InstructionPanel.Content("radio-"+revision,title,first,second,-1,0,speaker,"RADIO / RX",waiting);return cachedContent;}
    public void step(){if(!active)return;ticks++;panel.step(content());}
    public Layout.Box choiceBox(Game g,int i){
        float width=(g.layout.width-52)*.5f,left=18;
        int rows=(count()+1)/2;
        return new Layout.Box(left+(i%2)*(width+16),g.layout.height-32-rows*62+(i/2)*62,width,50);
    }
    int hit(Game g,float x,float y){
        for(int i=0;i<count();i++){
            Layout.Box b=choiceBox(g,i);
            if(b.contains(x,y)){
                float edge=14*Math.abs((y-b.y-b.h/2)/(b.h/2));
                if(i%2==0?x<=b.x+b.w-edge:x>=b.x+edge)return i;
            }
        }return -1;
    }
    public void down(Game g,int id,float x,float y){if(!ready() || pointer!=-1)return;pointer=id;pressed=hit(g,x,y);}
    public void move(Game g,int id,float x,float y){if(id==pointer && hit(g,x,y)!=pressed)pressed=-1;}
    public void up(Game g,int id,float x,float y){
        if(id!=pointer)return;
        if(ready() && pressed>=0 && hit(g,x,y)==pressed){result=pressed;g.radio.reply(choices[result]);g.haptic(Game.HAPTIC_TICK);}
        cancel();
    }
    public void cancel(int id){if(id==pointer)cancel();}
    public void draw(Game g,Painter p){
        if(!active)return;panel.draw(g,p);
        float alpha=Physics.clamp(ticks/18f,0,1);
        for(int i=0;i<count();i++){
            Layout.Box b=choiceBox(g,i);boolean selected=result==i || pressed==i;
            Painter glass=new OpacityPainter(p,alpha*(result>=0 && result!=i?.35f:1));
            boolean left=i%2==0;
            float[] q=PilotGlass.replyShape(b,left);
            PilotGlass.plate(glass,q,selected?PilotGlass.AMBER:PilotGlass.FILL,selected?0xffad7730:PilotGlass.LINE,1.5f);
            if(ready() && !selected){
                // Reply needed: each choice pulses an amber outline in step with the panel's REPLY badge.
                float pulse=.5f+.5f*(float)StrictMath.sin(g.visualTicks*.12);
                for(int k=0;k<q.length;k+=2){int n=(k+2)%q.length;
                    glass.line(q[k],q[k+1],q[n],q[n+1],5,SoftCue.alpha(PilotGlass.AMBER,.18f*pulse));
                    glass.line(q[k],q[k+1],q[n],q[n+1],1.8f,SoftCue.alpha(PilotGlass.AMBER,.35f+.6f*pulse));}
            }
            int ink=PilotGlass.buttonText(selected);
            glass.circle(b.x+32,b.y+25,14,selected?PilotGlass.NAVY:0xff26334a);
            Lettering.draw(glass,"0"+(i+1),b.x+26,b.y+18,11,PilotGlass.AMBER);
            float size=Math.min(RadioText.SIZE,RadioText.SIZE*(b.w-92)/Math.max(1,Lettering.width(choices[i],RadioText.SIZE)));
            Lettering.draw(glass,choices[i],b.x+61,b.y+17,size,ink);
        }
    }
}
