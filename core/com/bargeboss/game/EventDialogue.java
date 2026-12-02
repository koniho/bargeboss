package com.bargeboss.game;

/** Bounded event-to-dialogue scheduler. Mission progression stays in mission code. */
final class EventDialogue {
    static final String TOW_CONNECTED="tow.connected",CARGO_DELIVERED="cargo.delivered",TUG_DAMAGED="tug.damaged";
    static final int CAPACITY=8;
    private final DialogueBook.Entry[] entries;
    private final int[] queue=new int[CAPACITY],queuedAt=new int[CAPACITY],jobs=new int[CAPACITY],last;
    private final boolean[] shown;
    private int head,size,current=-1,token,replyTicks,branch=-1,followup=-1,followupJob,followupAt;
    int dropped,observed;
    EventDialogue(){this(DialogueScript.ENTRIES);}
    EventDialogue(DialogueBook.Entry[] entries){this.entries=entries;last=new int[entries.length];shown=new boolean[entries.length];reset();}
    void reset(){head=size=replyTicks=dropped=observed=0;current=branch=followup=-1;token=0;java.util.Arrays.fill(last,-1000000);java.util.Arrays.fill(shown,false);}
    boolean ownsPrompt(Game g){return current>=0 && g.dialogue.owns(token);}
    int pending(){return size+(followup>=0?1:0);}
    /** Called only at an actual game transition, not from a draw or a continuously true condition. */
    void emit(Game g,String event){
        observed++;
        if(g.tutorial!=null || g.mode!=Game.PLAY)return;
        for(int i=0;i<entries.length;i++){DialogueBook.Entry e=entries[i];if(e.enabled && e.event.equals(event) && e.matches(g) && !(e.once && shown[i]) && g.visualTicks-last[i]>=e.cooldown)enqueue(g,i);}
    }
    private void enqueue(Game g,int index){
        if(current==index || followup==index)return;for(int i=0;i<size;i++)if(queue[(head+i)%CAPACITY]==index)return;
        if(size==CAPACITY){dropped++;return;}
        int at=(head+size++)%CAPACITY;queue[at]=index;queuedAt[at]=g.visualTicks;jobs[at]=g.challengeId;
    }
    private int index(String id){if(id.isEmpty())return -1;for(int i=0;i<entries.length;i++)if(entries[i].id.equals(id))return i;return -1;}
    void step(Game g){
        if(g.mode!=Game.PLAY || g.tutorial!=null)return;
        if(current>=0){
            int answer=g.dialogue.resultFor(token);
            if(answer>=0){
                if(replyTicks++==0)branch=index(entries[current].next[answer]);
                if(replyTicks<30)return;
                if(g.dialogue.owns(token))g.dialogue.close(g);
                current=-1;replyTicks=0;
                if(branch>=0 && entries[branch].enabled && entries[branch].matches(g)){followup=branch;followupJob=g.challengeId;followupAt=g.visualTicks;}
                branch=-1;
            }else if(!g.dialogue.contains(token)){current=-1;replyTicks=0;branch=-1;}
            else return;
        }
        while(size>0){DialogueBook.Entry e=entries[queue[head]];
            if(jobs[head]!=g.challengeId || g.visualTicks-queuedAt[head]>e.expiry || !e.matches(g)){head=(head+1)%CAPACITY;size--;dropped++;}else break;}
        if(followup>=0 && (followupJob!=g.challengeId || g.visualTicks-followupAt>entries[followup].expiry))followup=-1;
        if(size==0 && followup<0 || g.dying() || g.conversation() || g.pointer || g.joystick.active || g.ropePhase!=0 || g.ropeDragging || g.towAiming || g.radio.progress()<1 || g.portrait.openTicks>0 || g.harborMasters.visible())return;
        if(followup>=0){current=followup;followup=-1;}else{current=queue[head];head=(head+1)%CAPACITY;size--;}DialogueBook.Entry e=entries[current];shown[current]=true;last[current]=g.visualTicks;
        DialogueBook.Speaker s=DialogueBook.speaker(e,g);
        g.dialogue.showPortrait(g,s.kind,s.atlas,s.name+" / RADIO",DialogueBook.text(e.title,g),DialogueBook.text(e.body,g),DialogueBook.choices(e,g));
        token=g.dialogue.promptId();replyTicks=0;
    }
}
