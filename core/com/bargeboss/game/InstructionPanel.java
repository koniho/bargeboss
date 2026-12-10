package com.bargeboss.game;

/** Fixed-step CRT show/hide and two-pass left-to-right content wipe. */
final class InstructionPanel {
    static final int OPEN_TICKS=18,CLOSE_TICKS=8,WIPE_TICKS=12,DROP_TICKS=8,RETURN_TICKS=12,RISE_TICKS=8,SHIMMER_TICKS=24;
    private static final int OPEN=0,STEADY=1,CLEAR=2,REVEAL=3,CLOSE=4,HIDDEN=5,DROP=6,RETURN=7,RISE=8;
    private int phase=OPEN,ticks,shimmerTicks;
    private float closeFrom=1;
    private Content content,pending;
    static final class Content {
        final String key,title,first,second,header,badge;final int lesson;final float progress;final boolean waiting;
        /** Reply-needed pulse 0..1, set by the panel each frame while waiting. */
        float pulse;
        Content(String key,String title,String first,String second,int lesson,float progress){
            this(key,title,first,second,lesson,progress,"INSTRUCTOR / CHANNEL 08",null);
        }
        Content(String key,String title,String first,String second,int lesson,float progress,String header,String badge){
            this(key,title,first,second,lesson,progress,header,badge,false);
        }
        Content(String key,String title,String first,String second,int lesson,float progress,String header,String badge,boolean waiting){
            this.waiting=waiting;
            this.header=header;this.badge=badge;this.key=key;this.title=title;this.first=first;this.second=second;this.lesson=lesson;this.progress=progress;
        }
        void draw(Painter p){
            // A reply is needed: the badge becomes a pulsing amber REPLY plate.
            String count=waiting?"REPLY":badge!=null?badge:lesson<0?"ARRIVAL":"";
            float badgeWidth=count.isEmpty()?0:Lettering.width(count,9)+16,badgeX=414-badgeWidth;
            if(waiting){
                p.rect(badgeX-3,9,badgeWidth+6,28,SoftCue.alpha(PilotGlass.AMBER,.25f*pulse));
                p.rect(badgeX,12,badgeWidth,22,SoftCue.alpha(PilotGlass.AMBER,.55f+.45f*pulse));
                Lettering.draw(p,count,badgeX+8,18,9,PilotGlass.NAVY);
            }else{p.rect(badgeX,12,badgeWidth,22,0xff26334a);Lettering.draw(p,count,badgeX+8,18,9,PilotGlass.MUTED);}
            ArcadeIcons.draw(p,ArcadeIcons.RADIO,24,22,.65f,PilotGlass.AMBER);
            Lettering.draw(p,header,38,18,Math.min(9,(badgeX-48)/Math.max(1,Lettering.width(header,1))),PilotGlass.AMBER);
            Lettering.draw(p,title,18,43,Math.min(RadioText.SIZE,RadioText.SIZE*(waiting?382:396)/Math.max(1,Lettering.width(title,RadioText.SIZE))),PilotGlass.TEXT);
            // Body text keeps the one radio size and wraps over the free lines (three without a progress bar);
            // only text that cannot fit even wrapped shrinks, and then the whole block shrinks together.
            int rows=lesson>=0?2:3;boolean hasSecond=second!=null && !second.isEmpty();
            float size=RadioText.SIZE;String[] lines=RadioText.lines(first,396,size);
            while(size>7 && lines.length+(hasSecond?1:0)>rows){size-=.5f;lines=RadioText.lines(first,396,size);}
            float leading=18*size/RadioText.SIZE,y=68;
            for(String line:lines){Lettering.draw(p,line,18,y,size,PilotGlass.TEXT);y+=leading;}
            if(hasSecond){
                float secondSize=Math.min(size,396/Math.max(1,Lettering.width(second,1)));
                if(second.indexOf('%')>=0)Lettering.changingNumbers(p,second,18,y,secondSize,PilotGlass.MUTED);
                else Lettering.draw(p,second,18,y,secondSize,PilotGlass.MUTED);
            }
            if(lesson==Tutorial.CHANNEL){p.rect(18,112,400,4,PilotGlass.TRACK);p.rect(18,112,400*progress,4,ControlView.GREEN);}
            else if(lesson>=0){p.rect(18,112,400,3,PilotGlass.TRACK);p.rect(18,112,400f*(lesson+1)/Tutorial.DONE,3,PilotGlass.AMBER);}
        }
    }
    void reset(){phase=OPEN;ticks=shimmerTicks=0;content=pending=null;}
    void step(Content next){
        // New content after a completed hide starts a fresh opening without caller bookkeeping.
        if(next!=null && phase==HIDDEN)reset();
        pending=next;
        if(shimmerTicks>0)shimmerTicks--;
        if(next==null && phase!=CLOSE && phase!=HIDDEN){closeFrom=open();phase=CLOSE;ticks=shimmerTicks=0;}
        if(content==null && next!=null)content=next;
        if(phase==STEADY && next!=null){
            if(!next.key.equals(content.key)){phase=CLEAR;ticks=shimmerTicks=0;}
            else content=next; // Live counters don't repeatedly wipe the instructions.
        }
        if(phase==OPEN && next!=null)content=next;
        ticks++;
        if(phase==OPEN && ticks>=OPEN_TICKS){phase=STEADY;ticks=0;shimmerTicks=SHIMMER_TICKS;}
        else if(phase==CLEAR && ticks>=WIPE_TICKS){phase=DROP;ticks=0;}
        else if(phase==DROP && ticks>=DROP_TICKS){phase=RETURN;ticks=0;}
        else if(phase==RETURN && ticks>=RETURN_TICKS){phase=RISE;ticks=0;}
        else if(phase==RISE && ticks>=RISE_TICKS){content=pending;phase=REVEAL;ticks=0;}
        else if(phase==REVEAL && ticks>=WIPE_TICKS){phase=STEADY;ticks=0;shimmerTicks=SHIMMER_TICKS;}
        else if(phase==CLOSE && ticks>=CLOSE_TICKS){phase=HIDDEN;ticks=0;}
    }
    boolean hidden(){return phase==HIDDEN;}
    float open(){
        if(phase==HIDDEN)return 0;
        if(phase!=OPEN && phase!=CLOSE)return 1;
        float t=phase==CLOSE?1-ticks/(float)CLOSE_TICKS:ticks/(float)OPEN_TICKS;
        t=Physics.clamp(t,0,1);return t*t*(3-2*t)*(phase==CLOSE?closeFrom:1);
    }
    float textAlpha(){return phase==CLOSE || phase==DROP || phase==RETURN || phase==RISE?0:Physics.clamp((open()-.65f)/.35f,0,1);}
    float wipe(){return ticks/(float)WIPE_TICKS;}
    boolean clearing(){return phase==CLEAR;}
    boolean revealing(){return phase==REVEAL;}
    boolean dropping(){return phase==DROP;}
    boolean returning(){return phase==RETURN;}
    boolean rising(){return phase==RISE;}
    boolean shimmering(){return shimmerTicks>0;}
    private static float ease(float t){t=Physics.clamp(t,0,1);return t*t*(3-2*t);}
    float starX(){
        if(phase==CLEAR || phase==REVEAL)return 18+396*wipe();
        if(phase==RETURN)return 414-396*ease(ticks/(float)RETURN_TICKS);
        if(phase==RISE)return 18;
        return 414;
    }
    float starY(){
        if(phase==DROP)return 39+65*ease(ticks/(float)DROP_TICKS);
        if(phase==RETURN)return 104;
        if(phase==RISE)return 104-65*ease(ticks/(float)RISE_TICKS);
        return 39;
    }
    float lineHeight(){
        return phase==CLEAR || phase==REVEAL || phase==DROP || phase==RISE?104-starY():0;
    }
    private void wipeLine(Painter p,float x,float y){
        float height=lineHeight();if(height<=0)return;
        float xx=x+starX(),top=y+starY(),bottom=y+104;
        float pulse=.8f+.2f*(float)StrictMath.sin(ticks*.5f);
        p.line(xx,top,xx,bottom,6,SoftCue.alpha(0x18ffc52f,pulse));
        p.line(xx,top,xx,bottom,2.5f,SoftCue.alpha(0x40ffc52f,pulse));
        p.line(xx,top,xx,bottom,.8f,SoftCue.alpha(0xa0fff0ce,pulse));
        float glint=(.5f+.5f*(float)StrictMath.sin(ticks*.55f))*height;
        p.line(xx,Math.max(top,top+glint-5),xx,Math.min(bottom,top+glint+5),1,0x99fff0ce);
    }
    private void sparkle(Painter p,float x,float y,boolean waiting){
        boolean moving=phase==CLEAR || phase==DROP || phase==RETURN || phase==RISE || phase==REVEAL;
        float fade=waiting && phase==STEADY?.55f+.35f*(float)StrictMath.sin(ticks*.075f):moving?1:shimmerTicks>SHIMMER_TICKS-6?(shimmerTicks-(SHIMMER_TICKS-6))/6f:0;
        if(fade<=0)return;
        float radius=4+.65f*(float)StrictMath.sin(ticks*.65f);
        float angle=.18f*(float)StrictMath.sin(ticks*.4f),cx=x+starX(),cy=y+starY();
        p.circle(cx,cy,8,SoftCue.alpha(0x13ffc52f,fade));
        p.circle(cx,cy,4,SoftCue.alpha(0x30ffc52f,fade));
        for(int i=0;i<2;i++){
            float a=angle+i*(float)StrictMath.PI/2,dx=radius*(float)StrictMath.cos(a),dy=radius*(float)StrictMath.sin(a);
            p.line(cx-dx,cy-dy,cx+dx,cy+dy,2.8f,SoftCue.alpha(0x40ffc52f,fade));
            p.line(cx-dx,cy-dy,cx+dx,cy+dy,.8f,SoftCue.alpha(0xe0fff0ce,fade));
        }
    }
    private void shimmer(Painter p,float x,float y){
        if(shimmerTicks<=0)return;
        float t=1-shimmerTicks/(float)SHIMMER_TICKS,center=9+414*t;
        float alpha=(float)StrictMath.sin(t*StrictMath.PI);
        for(int i=2;i>=0;i--){
            float half=4+i*6;
            p.poly(new float[]{x+Physics.clamp(center-half+16,9,423),y+10,x+Physics.clamp(center+half+16,9,423),y+10,
                    x+Physics.clamp(center+half-16,9,423),y+114,x+Physics.clamp(center-half-16,9,423),y+114},SoftCue.alpha(0x07ffc52f,alpha));
        }
    }
    /** Keep bridge radio callouts below the fixed expanded instruction plate. */
    static float radioY(Game g,float x,float y){return x>=g.layout.width-590 && y>=0 && y<228?228:y;}
    void draw(Game g,Painter p){
        Content shown=content==null && g.tutorial!=null?TutorialView.instructionContent(g):content;
        float width=g.tutorial!=null || g.montroseStage() || shown!=null && SpeakerPortrait.visible(g,shown.header)?544:432;
        float x=g.layout.width-width-18,y=68;
        paint(p,x,y,width);
        if(shown==null || hidden())return;
        boolean wipe=phase==CLEAR || phase==REVEAL;
        if(wipe){
            float edge=x+18+396*wipe();
            float left=phase==CLEAR?x:edge,right=phase==CLEAR?edge:x+432;
            // Exclude only the wiped contents; frame was already drawn. Same winding, disjoint triangles.
            p.pushClipOutside(new float[]{left,y,right,y,right,y+124,left,y,right,y+124,left,y+124});
        }
        shown.pulse=shown.waiting && phase==STEADY?.5f+.5f*(float)StrictMath.sin(g.visualTicks*.12):0;
        try{if(textAlpha()>0)shown.draw(ScreenView.offset(new OpacityPainter(p,textAlpha()),x,y));}
        finally{if(wipe)p.popClip();}
        wipeLine(p,x,y);
        shimmer(p,x,y);
        sparkle(p,x,y,false);
        SpeakerPortrait.draw(g,p,x,y,open(),shown.header);
    }
    void paint(Painter p,float x,float y,float width){
        if(hidden())return;
        float amount=open(),h=Math.max(1,124*amount),cy=y+62;
        // Nearly opaque, so world labels underneath never ghost through the radio text.
        PilotGlass.panel(p,x,cy-h*.5f,width,h,0xf8101c30);
        if(amount<1){
            float light=1-amount,beamY=phase==CLOSE?cy:cy-h*.5f+h*amount;
            p.line(x+9,beamY,x+width-9,beamY,7,SoftCue.alpha(0x20ffc52f,light));
            p.line(x+9,beamY,x+width-9,beamY,3,SoftCue.alpha(0x55ffc52f,light));
            p.line(x+9,beamY,x+width-9,beamY,.8f,SoftCue.alpha(0xc0fff0ce,light));
        }
    }
}
