package com.bargeboss.game;

/** Bounded fixed-step Montrose rescue rules; shared by every native host. */
public final class MontroseRescue {
    final SwimmerModel swimmerModel=new SwimmerModel();
    final ChasRadio radio=new ChasRadio();
    final RescueBarge barge=new RescueBarge();
    boolean slipsRevealed(){return !rafted && !touring;}
    public static final int PEOPLE=6,THROW_TICKS=36;
    public static final float THROW_RANGE=135;
    static final float SEARCH_X=MontroseHarbor.mapX(1870),SEARCH_Y=MontroseHarbor.mapY(1010);
    public boolean rafted,closeCamera;
    boolean touring;private int tourLeg;private int radioPhase,replyTicks,replyChoice;
    static final float RAFT_X=MontroseHarbor.mapX(2350),RAFT_Y=MontroseHarbor.mapY(-1530);
    static String name(int slot){return slot==0?"RUMRUNNER 2":"NEVER WETTER";}
    void distress(Game g){g.weather.evening=true;g.weather.storm=true;touring=false;radioPhase=1;replyTicks=0;
        g.dialogue.showFrom(g,RadioAudio.CREW,"CHAS / NEVER WETTER","HELP! THREE KIDS ABOARD!",
            "RUMRUNNER 2 AND NEVER WETTER. WEATHER'S TURNING!",
            "WHY ARE YOU OUT THERE IN THIS WEATHER?","STAY CALM, CHAS. WHAT HAPPENED?");
    }
    void radioStep(Game g){
        radio.step(g);
        if(!g.dialogue.crewConversation() || g.dialogue.result()<0)return;
        if(replyTicks++==0)replyChoice=g.dialogue.result();
        if(replyTicks<36)return;replyTicks=0;
        if(radioPhase==1){radioPhase=2;
            g.dialogue.showFrom(g,RadioAudio.CREW,"CHAS / NEVER WETTER","BOTH BATTERIES ARE DEAD!",
                "THE MUSIC WAS TOO LOUD! THE KIDS ARE SCARED!",
                "GREAT SOUND SYSTEM. TERRIBLE LIFE PLAN.","LIFE JACKETS ON. I'M COMING TO GET YOU.");
        }else if(radioPhase==2){radioPhase=3;
            g.dialogue.showFrom(g,RadioAudio.CREW,"CHAS / NEVER WETTER",replyChoice==0?"YES! BAD PLAYLIST! PLEASE HURRY!":"JACKETS ON! PLEASE HURRY!",
                "JUST PAST THE HORN, BY THE LIGHTHOUSE. BOTH BOATS!",
                "STAY ABOARD. I'LL SPLIT THE RAFT AND TOW YOU HOME.");
        }else {g.dialogue.close(g);radioPhase=0;g.tell("RESCUE RUMRUNNER 2 AND NEVER WETTER / RETURN TO DOCK C");}
    }
    /** Explore the area: two wide crossings in plan coordinates (x1,y1,x2,y2, crossed toward the left-hand normal
     * of the segment), so any line across counts: the harbor-exit channel bank to bank, then the open lake on
     * the way to the beach, from the north shore far out into open water. The last leg points at the beach,
     * where the distress call fires. */
    static final float[][] TOUR_GATES={{440,1010,210,1010},{1750,700,1750,3200}};
    private static final float[] BEACH={2370,350};
    int tourLeg(){return tourLeg;}
    float[] tourTarget(Game g){
        // The arrow aims at the gate's nearest water rather than its midpoint far out in the lake.
        float px,py;if(tourLeg<TOUR_GATES.length){float[] gate=TOUR_GATES[tourLeg];float f=tourLeg==0?.5f:.12f;px=gate[0]+(gate[2]-gate[0])*f;py=gate[1]+(gate[3]-gate[1])*f;}else{px=BEACH[0];py=BEACH[1];}
        return new float[]{MontroseHarbor.mapX(px),MontroseHarbor.mapY(py)};
    }
    /** The active crossing on the water: a dashed DIRECTION-gold line shore to shore with chevrons pointing the way. */
    void drawTourGate(Game g,Painter world){
        if(!touring || tourLeg>=TOUR_GATES.length)return;
        float[] gate=TOUR_GATES[tourLeg];
        float ax=MontroseHarbor.mapX(gate[0]),ay=MontroseHarbor.mapY(gate[1]),bx=MontroseHarbor.mapX(gate[2]),by=MontroseHarbor.mapY(gate[3]);
        float dx=bx-ax,dy=by-ay,len=Physics.length(dx,dy),ux=dx/len,uy=dy/len,nx=uy,ny=-ux;
        int gold=EffectStyle.primary(EffectStyle.DIRECTION);float pulse=.7f+.3f*(float)StrictMath.sin(g.visualTicks*.08);
        for(float s=0;s<len;s+=26){
            float x=ax+ux*s,y=ay+uy*s,xx=ax+ux*Math.min(len,s+15),yy=ay+uy*Math.min(len,s+15);
            if(MontroseHarbor.contains(x,y) && MontroseHarbor.contains(xx,yy))world.line(x,y,xx,yy,3.2f,SoftCue.alpha(gold,.85f*pulse));
        }
        int count=Math.max(2,(int)(len/120));
        for(int i=0;i<count;i++){
            float s=len*(i+.5f)/count,x=ax+ux*s,y=ay+uy*s;if(!MontroseHarbor.contains(x,y))continue;
            float slide=((g.visualTicks+i*13)%60)/60f*16,size=44;
            WavePatch.material(g,world,x+nx*slide,y+ny*slide,nx*size,ny*size,-ny*size*1.05f,nx*size*1.05f,ArcadeFx.CHEVRON,0,1,SoftCue.alpha(gold,pulse*(1-slide/20)));
        }
    }
    /** True once the plan point lies past the gate line, anywhere along its span. */
    static boolean crossed(float[] gate,float px,float py){
        float dx=gate[2]-gate[0],dy=gate[3]-gate[1],len=Physics.length(dx,dy),ux=dx/len,uy=dy/len;
        float along=(px-gate[0])*ux+(py-gate[1])*uy,ahead=(px-gate[0])*uy-(py-gate[1])*ux;
        return along>=-20 && along<=len+20 && ahead>0 && ahead<160;
    }

    public final boolean[] towed=new boolean[2],warping=new boolean[2];
    public final int[] settled=new int[2];
    public final float[] x=new float[PEOPLE],y=new float[PEOPLE];
    public final boolean[] found=new boolean[PEOPLE];
    public final int[] state=new int[PEOPLE],flash=new int[PEOPLE]; // 0 waiting, 1 buoy secured
    public int aiming=-1,flying=-1,flightTicks,cooldown;
    public float fromX,fromY,toX,toY;
    public boolean failed;
    /** Swimmers struck by a hull: out of the rescue, so they leave the quota. */
    public int struck(){int n=0;for(int s:state)if(s>=5)n++;return n;}
    public static boolean cruisers(Game g){return g.tutorial==null && g.challengeId==Challenges.RAFT_RESCUE;}
    public static boolean swimmers(Game g){return g.tutorial==null && g.challengeId==Challenges.SWIMMER_RESCUE;}
    public static boolean active(Game g){return cruisers(g)||swimmers(g);}
    public static boolean reserved(Game g,MooredBoats.Berth b){return g.montroseStage()&&isTarget(b);}
    private static boolean isTarget(MooredBoats.Berth b){return b.row==8 && (b.station==345 && b.side==1 || b.station==405 && b.side==-1);}
    public static MooredBoats.Berth berth(int slot){for(MooredBoats.Berth b:MooredBoats.BERTHS)if(b.row==8 && b.station==(slot==0?345:405) && b.side==(slot==0?1:-1))return b;throw new IllegalStateException("Missing Dock C rescue berth");}
    public static String slip(int slot){return slot==0?"C-38":"C-22";}
    public void setup(Game g){setup(g,true);}
    public void setupContinuation(Game g){setup(g,false);}
    private void setup(Game g,boolean reposition){
        if(cruisers(g)){
            rafted=true;
            for(int i=0;i<2;i++){Body b=new Body(g.nextId++,i,RAFT_X+i*22,RAFT_Y,-(float)Math.PI/2,true,true);
                b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;g.cargo[i]=b;}
            if(reposition){g.tug.x=RAFT_X;g.tug.y=RAFT_Y-90;g.tug.angle=-(float)Math.PI/2;}
        }else{
            // Lake side of the southeast harbor seawall, clear of the navigation channel.
            float[][] scatter={{1830,860},{1900,900},{1850,990},{1940,1035},{1785,1080},{1880,1160}};
            for(int i=0;i<PEOPLE;i++){x[i]=MontroseHarbor.mapX(scatter[i][0]);y[i]=MontroseHarbor.mapY(scatter[i][1]);}
            barge.setup(g);g.weather.waveFloor=3;g.weather.manualLighting=g.weather.manualWeather=false;g.weather.eveningTicks=StageWeather.EVENING_TICKS;g.weather.evening=g.weather.storm=true;g.weather.stormTicks=StageWeather.STORM_TICKS;g.weather.towTicks=StageWeather.TOW_TICKS;
            if(reposition){g.tug.x=barge.boat.x;g.tug.y=barge.boat.y+85;g.tug.angle=-(float)Math.PI/2;}

        }
        if(reposition)g.layout=Layout.focused(g.layout.width,g.layout.height,g.tug.x,g.tug.y,Game.TRANSIT_ZOOM*MontroseHarbor.ZOOM_MULTIPLIER,g.layout.width*.5f,g.layout.height*.52f);
    }
    public String status(Game g){
        if(touring)return "GET TO KNOW THE AREA / HEAD OUT TOWARD THE BEACH";
        if(cruisers(g))return rafted?"APPROACH / TAP THE RAFT LINE TO SEPARATE":"TOW EACH CRUISER TO DOCK C / RELEASE IN ITS SLIP";
        if(barge.returning(g))return barge.boat.lineAttached?"SECURING RESCUE BARGE / SURVIVORS ABOARD":"SURVIVORS ABOARD / RETURN TO DOCK N / TIE OFF";
        if(failed)return "SWIMMER STRUCK / RESTART THE RESCUE";
        if(flying>=0)return "BUOY AWAY / KEEP CLEAR OF SWIMMERS";
        return !barge.towed?"PICK UP RESCUE BARGE AT DOCK N / TAP TUG FOR SEARCHLIGHT":"SELECT RESCUE BARGE / FLING RINGS / HOLD STILL FOR BOARDING";
    }
    public boolean tapRaft(Game g,float px,float py){
        if(!cruisers(g)||!rafted)return false;
        Body a=g.cargo[0],b=g.cargo[1];float mx=(a.x+b.x)*.5f,my=(a.y+b.y)*.5f;
        if(Physics.length(px-mx,py-my)>35)return false;
        if(Physics.length(g.tug.x-mx,g.tug.y-my)>125){g.tell("GET CLOSER TO RELEASE THE RAFT LINE");return true;}
        rafted=false;radio.cutLoose();g.haptic(Game.HAPTIC_SUCCESS);g.tell("RAFT LINE RELEASED / TOW EACH CRUISER HOME");return true;
    }
    public int swimmerAt(Game g,float px,float py){if(!swimmers(g)||failed||barge.boat!=null||flying>=0)return -1;
        int best=-1;float distance=18;
        for(int i=0;i<PEOPLE;i++)if(state[i]==0 && found[i]){float d=Physics.length(px-x[i],py-y[i]);if(d<distance){distance=d;best=i;}}
        return best;
    }
    public void release(Game g,float px,float py){int target=aiming;aiming=-1;if(target<0)return;
        if(Physics.length(px-x[target],py-y[target])>24){g.tell("AIM AT A SWIMMER / RELEASE TO THROW");return;}
        float distance=Physics.length(g.tug.x-x[target],g.tug.y-y[target]);
        if(distance>THROW_RANGE || !MontroseHarbor.clear(g.tug.x,g.tug.y,x[target],y[target])){g.tell("GET WITHIN BUOY RANGE / KEEP WATER CLEAR");return;}
        if(g.tug.speed()>24){g.tell("SLOW DOWN BEFORE THROWING A BUOY");return;}
        if(cooldown>0)return;
        fromX=g.tug.x;fromY=g.tug.y;toX=x[target];toY=y[target];flightTicks=0;flying=target;g.haptic(Game.HAPTIC_TICK);
    }
    public boolean fits(Body b){MooredBoats.Berth target=berth(b.berth);float dx=b.x-target.x,dy=b.y-target.y,c=(float)StrictMath.cos(target.angle),s=(float)StrictMath.sin(target.angle);
        return Math.abs(dx*c+dy*s)<8 && Math.abs(-dx*s+dy*c)<9 && Math.abs(StrictMath.sin(b.angle-target.angle))<.18f;
    }
    public void step(Game g){
        if(touring){
            if(tourLeg<TOUR_GATES.length && crossed(TOUR_GATES[tourLeg],MontroseHarbor.planX(g.tug.x),MontroseHarbor.planY(g.tug.y))){
                g.bursts.goal(g.tug.x,g.tug.y);g.haptic(Game.HAPTIC_TICK);tourLeg++;
            }
            if(MontroseHarbor.planX(g.tug.x)>2250 && MontroseHarbor.planY(g.tug.y)<550)distress(g);
            return;
        }
        if(cruisers(g)){
            for(int i=0;i<2;i++){Body b=g.cargo[i];if(b==null||b.deliveryRecorded)continue;
                if(g.tow.connected(b,g.tug))towed[i]=true;
                MooredBoats.Berth target=berth(i);
                float distance=Physics.length(b.x-target.x,b.y-target.y);
                if(!rafted && towed[i] && !warping[i] && g.tow.incoming(b)==null && distance<115 && b.speed()<8
                        && MontroseHarbor.clear(b.x,b.y,target.x,target.y)){
                    warping[i]=true;g.tell("DOCK CREW WARPING CRUISER INTO "+slip(i));
                }
                if(warping[i]){
                    if(g.tow.incoming(b)!=null)warping[i]=false;
                    else {float speed=Math.min(10,distance*.7f),denom=Math.max(1,distance);
                        b.vx=(target.x-b.x)/denom*speed;b.vy=(target.y-b.y)/denom*speed;
                        float angle=target.angle;if(Math.abs(Physics.angle(angle-b.angle))>Math.PI/2)angle+=(float)Math.PI;
                        b.spin=Physics.clamp(Physics.angle(angle-b.angle)*.8f,-.3f,.3f);
                    }
                }
                if(!rafted && towed[i] && fits(b) && b.speed()<5 && Math.abs(b.spin)<.12f && g.tow.incoming(b)==null)settled[i]++;else settled[i]=0;
                if(settled[i]==60){b.deliveryRecorded=true;b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;
                    radio.delivered(i);g.delivered++;g.score+=1200;g.haptic(Game.HAPTIC_SUCCESS);g.bursts.goal(b.x,b.y);g.tell("CRUISER SAFE / DOCK "+slip(i));}
            }return;
        }
        for(int i=0;i<PEOPLE;i++)if(!found[i] && (g.spotlight.illuminates(g,x[i],y[i]) || Physics.length(g.tug.x-x[i],g.tug.y-y[i])<65)){
            found[i]=true;flash[i]=60;g.haptic(Game.HAPTIC_TICK);g.tell("SWIMMER SPOTTED / APPROACH SLOWLY AND THROW A BUOY");
        }
        float nearest=Float.MAX_VALUE;
        for(int i=0;i<PEOPLE;i++){if(flash[i]>0)flash[i]--;if(state[i]==0 && found[i])nearest=Math.min(nearest,Physics.length(g.tug.x-x[i],g.tug.y-y[i]));}
        if(nearest<240)closeCamera=true;else if(nearest>330)closeCamera=false;
        if(cooldown>0)cooldown--;
        if(failed)return;
        barge.step(g);
    }
}
