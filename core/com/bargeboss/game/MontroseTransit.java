package com.bargeboss.game;

/** Making the run between the marina and the beach a ride, not a commute:
 *  - Open water: outside the marina's no-wake zone a free-running tug (nothing on the towline) runs
 *    30% faster, throwing bow spray.
 *  - Boost lane: a line of energy pickups from the harbor mouth, up the outer breakwater and round its
 *    head to the beach. Pass close at speed for a short boost; back-to-back markers build a combo.
 *    Markers re-arm, and they work in either direction.
 *  - Travel radio: one-shot route notices and safety warnings per harbor visit.
 *    No timer-driven idle banter during missions.
 * Fixed-step and deterministic; drawing never changes state. */
final class MontroseTransit {
    /** Boost pickups along the route, harbor mouth to beach (all open water outside the no-wake zone). */
    static final float[] BUOYS={250,860,670,876,1089,892,1507,868,1922,803,2301,666,2609,380,2822,33,2955,-365,3041,-775,
        3104,-1190,3130,-1609,3144,-2028,3142,-2448,3128,-2868,3064,-3279,2938,-3680,2621,-3893,2225,-3969,1837,-3807,1462,-3620};
    static final float OPEN_WATER=1.3f,BOOST=1.35f,TOW_BOOST=1.6f,REACH=48,MIN_SPEED=45;
    /** Travel within 35 degrees of either marked direction qualifies. */
    private static final float ALIGNMENT_COS=(float)StrictMath.cos(35*StrictMath.PI/180);
    private static final float[] AXES=axes();
    private static float[] axes(){
        float[] out=new float[BUOYS.length];
        for(int i=0;i<count();i++){int before=Math.max(0,i-1),after=Math.min(count()-1,i+1);
            float dx=BUOYS[after*2]-BUOYS[before*2],dy=BUOYS[after*2+1]-BUOYS[before*2+1],length=Physics.length(dx,dy);
            out[i*2]=dx/length;out[i*2+1]=dy/length;}return out;
    }
    static float axisX(int i){return AXES[i*2];}
    static float axisY(int i){return AXES[i*2+1];}
    static boolean aligned(int i,float vx,float vy){
        float along=vx*axisX(i)+vy*axisY(i),speedSquared=vx*vx+vy*vy;
        return speedSquared>0 && along*along>=speedSquared*ALIGNMENT_COS*ALIGNMENT_COS;
    }
    static final int BOOST_TICKS=100,COMBO_TICKS=420,REARM_TICKS=720,SHOW_TICKS=300;
    final int[] spent=new int[BUOYS.length/2];
    int boostTicks,combo,comboTicks,flash,flashBuoy=-1,flashDirection=1;
    float flashStartOffset;
    boolean open;
    private int job=-1;
    private boolean greeted,returned,rounded,lineCheered,flyingCheered,smokeWarned;
    private final InstructionPanel panel=new InstructionPanel();
    private InstructionPanel.Content content;
    private int visible,serial;
    private String[] pending;

    void reset(){java.util.Arrays.fill(spent,0);boostTicks=combo=comboTicks=flash=0;flashBuoy=-1;flashDirection=1;flashStartOffset=0;open=false;job=-1;greeted=returned=rounded=lineCheered=flyingCheered=smokeWarned=false;content=null;visible=0;pending=null;}
    static int count(){return BUOYS.length/2;}
    private static boolean active(Game g){return g.montroseStage() && g.tutorial==null && g.mode==Game.PLAY && !g.dying() && !g.montroseArrival.active();}
    /** Drive multiplier for the tug right now. */
    float speedFactor(Game g){
        if(!active(g))return 1;
        boolean loaded=g.tow.loadCount(g.tug)>0;
        return (open && !loaded?OPEN_WATER:1)*(boostTicks>0?(loaded?TOW_BOOST:BOOST):1);
    }
    void step(Game g){
        if(!active(g)){open=false;return;}
        if(g.challengeId!=job){
            // New jobs must not replay travel notices or inherit stale queued advice.
            job=g.challengeId;pending=null;content=null;visible=0;panel.reset();
        }
        boolean was=open;open=!HarborTraffic.noWake(g.tug.x,g.tug.y);
        if(open && !was && g.tug.speed()>20){g.tell("OPEN WATER! FULL THROTTLE");if(!greeted){greeted=true;say(g,greeting(g));}}
        if(!open && was && !returned){returned=true;say(g,new String[]{"WELCOME BACK INSIDE","NO-WAKE ZONE. EASE OFF THE THROTTLE, CAPTAIN.","MONTROSE HARBOR / DOCKMASTER"});}
        if(boostTicks>0)boostTicks--;if(flash>0)flash--;
        if(comboTicks>0 && --comboTicks==0){combo=0;}
        for(int i=0;i<spent.length;i++)if(spent[i]>0)spent[i]--;
        // Markers follow actual travel, including reverse, rather than the hull heading.
        // Connected-hull drag compounds with the loaded throttle cap. Heavy trains must
        // qualify at their attainable cruise speed, without allowing stationary pickup.
        float loadFactor=g.tow.speedFactor(g.tug);
        if(g.tug.speed()>=MIN_SPEED*loadFactor*loadFactor)for(int i=0;i<spent.length;i++){
            if(spent[i]>0 || !aligned(i,g.tug.vx,g.tug.vy) || Physics.length(g.tug.x-BUOYS[i*2],g.tug.y-BUOYS[i*2+1])>REACH)continue;
            spent[i]=REARM_TICKS;boostTicks=BOOST_TICKS;combo=comboTicks>0?combo+1:1;comboTicks=COMBO_TICKS;
            int points=25*combo;g.score+=points;flash=40;flashBuoy=i;g.bursts.pickup(g.tug.x,g.tug.y,combo);
            flashDirection=g.tug.vx*axisX(i)+g.tug.vy*axisY(i)>=0?1:-1;
            flashStartOffset=BoostPickupArt.idleOffset(g.visualTicks);
            g.haptic(Game.HAPTIC_TICK);g.sounds.boost();
            g.tell(combo>1?"BOOST! x"+combo+" +"+points:"BOOST! +"+points);
            if(combo>=4 && !lineCheered){lineCheered=true;say(g,new String[]{"NICE LINE ON THOSE MARKERS!","YOU'RE THREADING THEM LIKE A REGATTA PRO.","MONTROSE HARBOR / DOCKMASTER"});}
            else if(combo>=8 && !flyingCheered){flyingCheered=true;say(g,new String[]{"YOU'RE FLYING, CAPTAIN!","I CAN SEE YOUR ROOSTER TAIL FROM THE OFFICE.","MONTROSE HARBOR / DOCKMASTER"});}
        }
        // Landmarks.
        if(!rounded && g.tug.y<-3450 && g.tug.x>2300){rounded=true;say(g,new String[]{"ROUNDING THE BREAKWATER HEAD","THAT'S MONTROSE BEACH OFF YOUR BOW. MIND THE SWIMMERS INSIDE.","MONTROSE HARBOR / DOCKMASTER"});}
        if(!smokeWarned && open && g.hull<40){smokeWarned=true;say(g,new String[]{"YOU'RE TRAILING SMOKE","TAKE IT EASY OUT THERE. THAT HULL HAS HAD A DAY.","MONTROSE HARBOR / DOCKMASTER"});}
        radio(g);
    }
    private void say(Game g,String[] line){if(line!=null && pending==null)pending=line;}
    private void radio(Game g){
        if(g.dialogue.active)return;
        if(visible>0 && --visible==0)content=null;
        if(visible==0 && pending!=null && g.radio.progress()>=1){
            panel.reset();content=new InstructionPanel.Content("transit-"+(++serial),pending[0],pending[1],"",-1,0,"GAVIN / "+pending[2],"RADIO / RX");
            pending=null;visible=SHOW_TICKS;g.radio.receiveAmbientDockmaster();
        }
        panel.step(content);
    }
    private String[] greeting(Game g){
        String who="MONTROSE HARBOR / DOCKMASTER";
        switch(g.challengeId){
            case Challenges.WATER_TAXI:return new String[]{"OPEN WATER. OPEN HER UP","FOLLOW THE MARKERS UP THE BREAKWATER. THE BEACH CROWD IS WAITING.",who};
            case Challenges.SANDBAR:return new String[]{"THE YACHT ISN'T GOING ANYWHERE","BUT THE OWNER IS PACING THE BEACH. HIT THE MARKERS FOR A BOOST.",who};
            case Challenges.REGATTA:return new String[]{"GATES FIRST, SIGHTSEEING LATER","THE COMMITTEE IS WATCHING THE CLOCK. SO AM I.",who};
            case Challenges.FIREWORKS_NIGHT:return new String[]{"THE LAKEFRONT IS FILLING UP","EVERYONE'S WAITING ON THAT BARGE. NO PRESSURE.",who};
            case Challenges.DEEP_FREEZE:return new String[]{"YOU SHOULDN'T BE OUT HERE","THE ICE IS COMING. GET THOSE BOATS TO THE LIFT.",who};
            default:return new String[]{"OPEN WATER. NO-WAKE RULES DON'T APPLY","OPEN HER UP. CROSS THE WATER CHEVRONS FOR A BURST OF SPEED.",who};
        }
    }
    private boolean markVisible(Game g,int i){
        RiverCamera c=g.layout.camera;float sx=c.screenX(BUOYS[i*2],BUOYS[i*2+1]),sy=c.screenY(BUOYS[i*2],BUOYS[i*2+1]),pad=80*c.scale;
        return sx>=-pad && sx<=g.layout.width+pad && sy>=-pad && sy<=g.layout.height+pad;
    }
    /** Water layer: boost chevrons and bow spray. */
    void water(Game g,Painter p){
        if(!g.montroseStage() || g.tutorial!=null)return;
        RiverCamera c=g.layout.camera;
        for(int i=0;i<spent.length;i++){
            float x=BUOYS[i*2],y=BUOYS[i*2+1];
            if(!markVisible(g,i))continue;
            p.pushClipOutside(ShoreOcclusion.region(g,c,x-140,y-140,x+140,y+140,Float.NEGATIVE_INFINITY,p.supportsUnionClips()));
            try{BoostPickupArt.water(g,p,i);
            }finally{p.popClip();}
        }
        if(open)TransitEffects.bow(g,p,boostTicks);
    }

    /** Screen layer: boost bar and combo, and the travel radio. */
    void hud(Game g,Painter p){
        if(!active(g))return;
        if(boostTicks>0 || combo>1){
            float x=g.layout.width*.5f,y=g.layout.height-70,w=160,f=boostTicks/(float)BOOST_TICKS;
            PilotGlass.panel(p,x-w*.5f-14,y-29,w+28,44,PilotGlass.FILL);
            Lettering.centerHeading(p,combo>1?"BOOST x"+combo:"BOOST",x,y-24,16,PilotGlass.TEXT);
            p.rect(x-w*.5f,y,w,5,PilotGlass.TRACK);
            if(f>0){p.rect(x-w*.5f,y,w*f,5,SoftCue.CYAN);
                p.rect(x-w*.5f,y,w*f,1,0xdffff0ce);
                p.material(x-w*.5f+w*f,y+2,16,0,0,10,EffectMaterial.GLOW,0,1,0x802fe6ff);}
        }
        if(serial>0 && !g.dialogue.active)panel.draw(g,p);
    }
}
