package com.bargeboss.game;

/** Daytime wake patrol: stop six roaming speeders, then tow them to the shoreline police pen. */
final class WakePatrolJob extends MontroseJob {
    static final int SPEEDERS=6;
    static final float CRUISE=78,FLEE=92,ALERT=170;
    static final float[] SPOTS=WakePatrolRoutes.POINTS;
    static final boolean[][] LINKS=WakePatrolRoutes.LINKS;
    static boolean clear(float ax,float ay,float bx,float by){return clearBut(ax,ay,bx,by,null);}
    /** No dock walkway or finger along the line: a hull-sized probe is never pushed by the harbor walls. */
    static boolean clearOfDocks(float ax,float ay,float bx,float by){
        float len=Physics.length(bx-ax,by-ay),angle=(float)StrictMath.atan2(by-ay,bx-ax);
        for(float t=0;t<=len;t+=10){Body probe=new Body(-1,-1,ax+(bx-ax)*t/len,ay+(by-ay)*t/len,angle);float px=probe.x,py=probe.y;
            MontroseHarbor.collide(probe,null);if(Physics.length(probe.x-px,probe.y-py)>.01f)return false;}
        return true;
    }
    /** As clear(), ignoring one berth (an empty slip being the destination). */
    static boolean clearBut(float ax,float ay,float bx,float by,MooredBoats.Berth skip){
        float len=Physics.length(bx-ax,by-ay);
        for(float t=0;t<=len;t+=8){float x=ax+(bx-ax)*t/len,y=ay+(by-ay)*t/len;
            if(!MontroseHarbor.contains(x,y))return false;
            for(MooredBoats.Berth b:MooredBoats.BERTHS)if(b!=skip && !MooredFleet.away(b) && Math.abs(x-b.x)<70 && Math.abs(y-b.y)<70 && Physics.length(x-b.x,y-b.y)<b.length*.5f+20)return false;}
        return true;
    }
    /** Northwest shoreline compound; the southern opening faces the clear marina approach. */
    static final float POLICE_X=-270,POLICE_Y=-260,RING_X=-330,RING_Y=-220,RING_REACH=50,SLOT_ANGLE=0;
    static final float[] SLOT_X={-335,-335,-335,-335,-335,-335};
    static final float[] SLOT_Y={-580,-532,-484,-436,-388,-340};
    static final int WARP=70;
    static final float[] PEN={-390,-290,-390,-375,-390,-460,-390,-545,-390,-630,-335,-630,-280,-630,-280,-545,-280,-460,-280,-375,-280,-290};
    static final float[] BEACHGOERS={450,-1230,800,-980,1100,-800,1500,-610,1800,-530};
    final PoliceRadio radio=new PoliceRadio();
    Body police;final boolean[] impounded=new boolean[SPEEDERS];final int[] warp=new int[SPEEDERS];
    final float[] fromX=new float[SPEEDERS],fromY=new float[SPEEDERS],fromAngle=new float[SPEEDERS];int slotsUsed;final int[] slot=new int[SPEEDERS];
    /** Abrasive custom paint jobs, one per speeder: hot pink, lime, blaze orange, cyan, acid yellow, violet. */
    static final int[] NEON={0xffff2bd6,0xff9dff00,0xffff6a00,0xff00f0ff,0xfff2ff00,0xffa040ff};
    /** Hooligan chatter: idle taunts, being chased, ticketed, towed and impounded. */
    static final String[] TAUNTS={"WOOOO!","CAN'T CATCH ME!","NO WAKE? NO WAY!","FULL SEND!","YEEHAW!","TOO SLOW, GRANDPA!","NICE TUGBOAT, LOL","CATCH ME IF YOU CAN!","SPEED LIMIT? NEVER HEARD OF IT","WATCH THIS!"};
    static final String[] CHASED={"UH OH!","FLOOR IT!","SCATTER!","NOT TODAY, TUGGY!","LOSE HIM!"};
    static final String[] BUSTED={"AW, COME ON!","THIS IS A WARNING, RIGHT?","I WAS GOING 5 KNOTS!","MY DAD OWNS THIS MARINA!"};
    static final String[] TOWED={"I KNOW MY RIGHTS!","THIS IS SO EMBARRASSING","CAN WE TALK ABOUT THIS?"};
    static final String[] JAILED={"I WANT MY LAWYER!","THIS ISN'T OVER!","TOTALLY WORTH IT"};
    final String[] shout=new String[SPEEDERS];final int[] shoutTicks=new int[SPEEDERS],shoutCooldown=new int[SPEEDERS];
    final int[] at=new int[SPEEDERS];
    final Body[] speeders=new Body[SPEEDERS];
    final int[] spot=new int[SPEEDERS],goal=new int[SPEEDERS],progressTicks=new int[SPEEDERS],recoveries=new int[SPEEDERS],arrivals=new int[SPEEDERS],reverse=new int[SPEEDERS];
    final float[] progressDistance=new float[SPEEDERS];
    final boolean[] ticketed=new boolean[SPEEDERS];
    private int seed=17;

    private static int spawn(int boat){
        float[] starts={-140,-700,400,-840,900,-610,1700,-730,1050,-2750,1900,-2800};
        int best=0;float distance=Float.POSITIVE_INFINITY;
        for(int i=0;i<WakePatrolRoutes.COUNT;i++){float d=Physics.length(SPOTS[i*2]-starts[boat*2],SPOTS[i*2+1]-starts[boat*2+1]);if(d<distance){distance=d;best=i;}}
        return best;
    }
    void setup(Game g){
        g.weather.reset();g.changeLighting(LightingProfile.DAYLIGHT.id);
        for(int i=0;i<SPEEDERS;i++){
            int s=spawn(i);at[i]=s;goal[i]=(s+37)%WakePatrolRoutes.COUNT;spot[i]=WakePatrolRoutes.NEXT[s][goal[i]];
            Body b=new Body(g.nextId++,-1,SPOTS[s*2],SPOTS[s*2+1],(float)StrictMath.atan2(SPOTS[spot[i]*2+1]-SPOTS[s*2+1],SPOTS[spot[i]*2]-SPOTS[s*2]),false,true,i%3==0);
            b.traffic=true;b.hullKind=i%3==0?HarborTraffic.RACER:i%6;b.neon=NEON[i];b.wakeScale=3;speeders[i]=b;shoutCooldown[i]=40+i*70;
        }
        police=new Body(g.nextId++,-1,POLICE_X,POLICE_Y,(float)Math.PI,false,true);police.traffic=true;police.hullKind=PoliceBoatModel.KIND;
        police.awaitingPickup=true;police.tiedX=police.x;police.tiedY=police.y;police.tiedAngle=police.angle;
        start(g,-80,120,-(float)Math.PI/2);
    }
    private final Body[] live=new Body[SPEEDERS+1];
    /** Free-running hulls: speeders still loose, plus the police boat. Ticketed ones move to the cargo slots. */
    Body[] bodies(){int n=0;for(int i=0;i<SPEEDERS;i++)live[n++]=ticketed[i]?null:speeders[i];live[n]=police;return live;}
    boolean towable(Body b){for(int i=0;i<SPEEDERS;i++)if(speeders[i]==b)return ticketed[i] && !impounded[i] && warp[i]==0;return b!=police && !b.deliveryRecorded;}
    void objective(Game g,Painter canvas){
        for(int i=0;i<SPEEDERS;i++)if(ticketed[i] && !impounded[i] && warp[i]==0 && g.tow.connected(speeders[i],g.tug)){arrow(g,canvas,RING_X,RING_Y,"SHORELINE POLICE PEN");return;}
        Body waiting=null;float wait=Float.MAX_VALUE;
        for(int i=0;i<SPEEDERS;i++)if(ticketed[i] && !impounded[i] && warp[i]==0){float d=Physics.length(speeders[i].x-g.tug.x,speeders[i].y-g.tug.y);if(d<wait){wait=d;waiting=speeders[i];}}
        Body near=null;float best=Float.MAX_VALUE;
        for(int i=0;i<SPEEDERS;i++){Body b=speeders[i];if(!b.active || ticketed[i])continue;float d=Physics.length(b.x-g.tug.x,b.y-g.tug.y);if(d<best){best=d;near=b;}}
        if(waiting!=null && (near==null || wait<best))arrow(g,canvas,waiting.x,waiting.y,"TOW TO SHORELINE POLICE PEN");
        else if(near!=null)arrow(g,canvas,near.x,near.y,"SPEEDER");
    }
    String status(Game g){
        for(int i=0;i<SPEEDERS;i++)if(ticketed[i] && !impounded[i] && g.tow.connected(speeders[i],g.tug))return "TOW TO THE SHORELINE POLICE PEN / SLOW DOWN INSIDE THE BLUE RING";
        for(int i=0;i<SPEEDERS;i++)if(ticketed[i] && !impounded[i] && warp[i]==0)return "TICKETED SPEEDER DEAD IN THE WATER / LASSO IT AND TOW TO SHORELINE POLICE PEN";
        return "BUMP THE SPEEDERS TO TICKET THEM / "+g.delivered+" OF "+SPEEDERS+" IMPOUNDED";
    }
    private int random(int n){seed=seed*1103515245+12345;return Math.floorMod(seed>>>8,n);}
    private void yell(int i,String[] lines,boolean force){
        if(!force && (shoutTicks[i]>0 || shoutCooldown[i]>0))return;
        shout[i]=lines[random(lines.length)];shoutTicks[i]=120;shoutCooldown[i]=180+random(200);
    }
    void step(Game g){
        super.step(g);radio.step(g);
        for(int i=0;i<SPEEDERS;i++){
            if(shoutTicks[i]>0)shoutTicks[i]--;if(shoutCooldown[i]>0)shoutCooldown[i]--;
            Body b=speeders[i];if(!b.active)continue;
            // Hooligan chatter: taunts while loose, panic when the tug closes in.
            if(!ticketed[i]){float d=Physics.length(b.x-g.tug.x,b.y-g.tug.y);yell(i,d<ALERT?CHASED:TAUNTS,false);}
            else if(!impounded[i] && warp[i]==0 && g.tow.connected(b,g.tug)){radio.lassoed(i);yell(i,TOWED,false);}
            if(!ticketed[i]){
                if(!Physics.touching(g.tug,b,4))continue;
                // Ticket: engine cut, the speeder sits dead in the water (a cargo slot, so it can be lassoed).
                ticketed[i]=true;b.wakeScale=1;b.vx*=.3f;b.vy*=.3f;b.spin*=.3f;
                b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;g.cargo[i]=b;
                RiverCamera c=g.layout.camera;g.splashes.shake.hit(.45f,c.screenX(b.x-g.tug.x,b.y-g.tug.y)-c.screenX(0,0),c.screenY(b.x-g.tug.x,b.y-g.tug.y)-c.screenY(0,0),true);
                int bonus=Math.round(g.tug.speed()*2);g.score+=150+bonus;g.haptic(Game.HAPTIC_SUCCESS);
                pop(b.x,b.y,"TICKETED! +"+(150+bonus));yell(i,BUSTED,true);g.tell("TICKETED! NOW TOW IT TO THE SHORELINE POLICE PEN");
                continue;
            }
            if(impounded[i])continue;
            if(warp[i]>0){
                // Police crew walks it into its holding slot.
                float t=Math.min(1,++warp[i]/(float)WARP),e=t*t*(3-2*t),sx=SLOT_X[slot[i]],sy=SLOT_Y[slot[i]];
                float px,py;
                if(e<.25f){float u=e*4;px=fromX[i]+(-275-fromX[i])*u;py=fromY[i]+(-250-fromY[i])*u;}
                else if(e<.8f){float u=(e-.25f)/.55f;px=-275;py=-250+(sy+250)*u;}
                else {float u=(e-.8f)/.2f;px=-275+(sx+275)*u;py=sy;}
                b.x=b.tiedX=px;b.y=b.tiedY=py;b.angle=b.tiedAngle=fromAngle[i]+Physics.angle(SLOT_ANGLE-fromAngle[i])*e;
                b.vx=b.vy=b.spin=0;b.awaitingPickup=true;
                if(t>=1){impounded[i]=true;secure(b,sx,sy,SLOT_ANGLE);yell(i,JAILED,true);
                    score(g,sx,sy,400,g.delivered+1==SPEEDERS?"LAST ONE IMPOUNDED! BEACH CLEAR":"IMPOUNDED!");}
                continue;
            }
            if(!b.awaitingPickup && Physics.length(b.x-RING_X,b.y-RING_Y)<RING_REACH && b.speed()<35){
                warp[i]=1;slot[i]=slotsUsed++;fromX[i]=b.x;fromY[i]=b.y;fromAngle[i]=b.angle;g.tow.detachBody(g,b);
                radio.delivered(i);
            }
        }
    }
    void motion(Game g){
        for(int i=0;i<SPEEDERS;i++){
            Body b=speeders[i];if(!b.active || ticketed[i])continue;
            pilot(g,i,b);
            Physics.integrate(b);MontroseHarbor.collide(g,b,g.splashes);
        }
        if(police!=null){police.x=police.tiedX;police.y=police.tiedY;police.angle=police.tiedAngle;police.vx=police.vy=police.spin=0;}
        collide(g,bodies(),g.splashes);
    }
    private void pilot(Game g,int i,Body b){
        float tx=SPOTS[spot[i]*2],ty=SPOTS[spot[i]*2+1],distance=Physics.length(tx-b.x,ty-b.y);
        if(distance<10){
            at[i]=spot[i];arrivals[i]++;
            if(at[i]==goal[i])goal[i]=(goal[i]+37)%WakePatrolRoutes.COUNT;
            spot[i]=WakePatrolRoutes.NEXT[at[i]][goal[i]];
            // Flee only at a verified junction. Never cut across a dock from the middle of a leg.
            if(Physics.length(b.x-g.tug.x,b.y-g.tug.y)<ALERT){
                float best=-Float.MAX_VALUE;
                for(int k=0;k<WakePatrolRoutes.COUNT;k++)if(LINKS[at[i]][k]){
                    float away=Physics.length(SPOTS[k*2]-g.tug.x,SPOTS[k*2+1]-g.tug.y);
                    if(away>best){best=away;spot[i]=k;}
                }
            }
            tx=SPOTS[spot[i]*2];ty=SPOTS[spot[i]*2+1];distance=Physics.length(tx-b.x,ty-b.y);
            progressTicks[i]=0;progressDistance[i]=distance;
        }
        if(progressTicks[i]++==0)progressDistance[i]=distance;
        if(progressTicks[i]>=150){
            if(progressDistance[i]-distance<8){
                int safe=WakePatrolRoutes.reachable(b.x,b.y,spot[i]);
                if(safe>=0){spot[i]=safe;tx=SPOTS[safe*2];ty=SPOTS[safe*2+1];}
                else reverse[i]=60;
                recoveries[i]++;
            }
            progressTicks[i]=0;
        }
        float desired=(float)StrictMath.atan2(ty-b.y,tx-b.x),error=Physics.angle(desired-b.angle);
        b.spin=Physics.clamp(error*4,-2.6f,2.6f);
        float speed=Physics.length(b.x-g.tug.x,b.y-g.tug.y)<ALERT?FLEE:CRUISE;
        // Brake before a waypoint; turn in the clear pocket instead of overshooting into a finger pier.
        float go=Math.min(speed,(float)StrictMath.sqrt(Math.max(0,distance-5)*100));
        go*=Math.max(0,1-Math.abs(error)*1.4f);
        if(reverse[i]>0){reverse[i]--;go=-24;}
        float c=(float)StrictMath.cos(b.angle),s=(float)StrictMath.sin(b.angle);
        float dvx=c*go-b.vx,dvy=s*go-b.vy,f=Physics.length(dvx,dvy),max=180*Physics.DT;
        if(f>max){dvx*=max/f;dvy*=max/f;}b.vx+=dvx;b.vy+=dvy;
    }
    void water(Game g,Painter p){
        // A floating boundary, open on the approach side. All anchors are on clear water.
        RiverCamera camera=g.layout.camera;
        for(int i=0;i<PEN.length;i+=2){
            float sx=camera.screenX(PEN[i],PEN[i+1]),sy=camera.screenY(PEN[i],PEN[i+1]);
            if(i>0)p.line(camera.screenX(PEN[i-2],PEN[i-1]),camera.screenY(PEN[i-2],PEN[i-1]),sx,sy,1.2f*camera.scale,0xaae8c47c);
            p.material(sx,sy,10*camera.scale,0,0,5*camera.scale,EffectMaterial.RING,.1f,1,0xffdeb74b);
            p.line(sx,sy,sx,sy-5*camera.scale,3*camera.scale,0xffffce52);
            p.circle(sx,sy-5*camera.scale,2*camera.scale,0xffffefb2);
        }
        PoliceBoatArt.water(g,p,police);
        boolean towing=false;
        for(int i=0;i<SPEEDERS;i++){
            Body b=speeders[i];if(!b.active)continue;
            if(!ticketed[i])continue; // Loose speeders glow from their own ripple layer (CruiserView.underglow).
            else if(!impounded[i] && warp[i]==0){if(g.tow.connected(b,g.tug))towing=true;else ring(g,p,b.x,b.y,30,0xffffd166,.7f);}
        }
        ring(g,p,RING_X,RING_Y,RING_REACH*.7f,0xff5aa8ff,towing?1:.45f);
    }
    /** Comic speech bubble over a speeder: black-outlined white box, tail to the boat, pops in and fades. */
    private static void bubble(Game g,Painter p,Body b,String text,int age,int left){
        RiverCamera c=g.layout.camera;float bx=c.screenX(b.x,b.y),by=c.screenY(b.x,b.y)-(26*ArticulatedModel.Z_SCALE+WaterSurface.lift(g,b))*c.scale-22;
        if(bx<-150 || bx>g.layout.width+150 || by<-40 || by>g.layout.height+40)return;
        float pop=age<5?.6f+age*.08f:age<9?1.15f-(age-5)*.0375f:1,size=12*pop,w=Lettering.width(text,size)+16,h=size+12,x=bx-w*.5f,y=by-h;
        float a=Physics.clamp(left/12f,0,1);int ink=SoftCue.alpha(0xff101014,a),paper=SoftCue.alpha(0xfffffbf0,a);
        p.poly(new float[]{bx-7,y+h-1,bx+7,y+h-1,bx+2,y+h+10},ink);
        p.rect(x-2,y-2,w+4,h+4,ink);p.rect(x,y,w,h,paper);
        p.poly(new float[]{bx-5,y+h-1,bx+5,y+h-1,bx+2,y+h+7},paper);
        Lettering.center(p,text,bx,y+5,size,SoftCue.alpha(b.neon!=0?darken(b.neon):0xff101014,a));
    }
    private static int darken(int c){int r=((c>>16)&255)*55/100,gg=((c>>8)&255)*55/100,bb=(c&255)*55/100;return 0xff000000|(r<<16)|(gg<<8)|bb;}
    boolean done(Game g){return super.done(g) && !radio.busy();}
    void hud(Game g,Painter p){super.hud(g,p);radio.draw(g,p);}
    void overlay(Game g,Painter p){
        for(int i=0;i<BEACHGOERS.length;i+=2){
            float x=MontroseHarbor.mapX(BEACHGOERS[i]),y=MontroseHarbor.mapY(BEACHGOERS[i+1]);
            RiverCamera c=g.layout.camera;float sx=c.screenX(x,y),sy=c.screenY(x,y);
            if(sx<-30 || sx>g.layout.width+30 || sy<-40 || sy>g.layout.height+40)continue;
            for(int k=0;k<2;k++)DockWorkers.dockhand(g,p,x+k*14,y,MontroseHarbor.LAND_RISE,
                    g.delivered<SPEEDERS?1.3f+.3f*(float)StrictMath.sin(g.visualTicks*.12f+i+k):.2f,0);
        }
        for(int i=0;i<SPEEDERS;i++)if(shoutTicks[i]>0 && speeders[i].active)bubble(g,p,speeders[i],shout[i],120-shoutTicks[i],shoutTicks[i]);
        super.overlay(g,p);
    }
}
