package com.bargeboss.game;

/** Two lighthouse barges, two launch stations, then a fixed-duration scored show. */
final class FireworksNightJob extends MontroseJob {
    static final int BARGES=2,SHOW_TICKS=60*60,SHOWTIME=240*60,POINTS=600;
    static final float PICKUP_X=MontroseHarbor.inletBeaconX(0)+65,PICKUP_Y=MontroseHarbor.inletBeaconY(0)-100;
    static final float MARK_X=1000,MARK_Y=920,MARK_REACH=85;
    final Body[] barges=new Body[BARGES];
    final boolean[] stationed=new boolean[BARGES];
    final int[] counted=new int[BARGES];
    int stations,showTicks;boolean showing;
    static float markX(int i){return MARK_X+i*210;}
    void setup(Game g){
        limit=SHOWTIME;
        for(int i=0;i<BARGES;i++){
            Body b=new Body(g.nextId++,2,PICKUP_X+i*110,PICKUP_Y,(float)Math.PI/2);b.ability=BargeAbilities.FIREWORKS;
            b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;g.cargo[i]=barges[i]=b;
        }
        g.weather.evening=true;g.weather.eveningTicks=StageWeather.EVENING_TICKS/2;
        start(g,PICKUP_X+55,PICKUP_Y+160,-(float)Math.PI/2);
    }
    private int target(Game g){
        for(int i=0;i<BARGES;i++)if(!stationed[i] && g.tow.connected(barges[i],g.tug))return i;
        for(int i=0;i<BARGES;i++)if(!stationed[i])return i;return 0;
    }
    void objective(Game g,Painter canvas){
        int i=target(g);
        if(showing){Body b=barges[0].abilityCooldown<=barges[1].abilityCooldown?barges[0]:barges[1];arrow(g,canvas,b.x,b.y,"FIREWORKS / FIRE!");}
        else if(g.tow.connected(barges[i],g.tug))arrow(g,canvas,markX(i),MARK_Y,"SHOW MARK "+(i+1));
        else arrow(g,canvas,barges[i].x,barges[i].y,"LIGHTHOUSE BARGE "+(i+1));
    }
    String status(Game g){return showing?g.delivered+" VOLLEYS / "+g.delivered*POINTS+" POINTS / TAP EITHER BARGE TO FIRE":stations+" OF 2 ANCHORED / TOW BOTH LIGHTHOUSE BARGES TO THEIR SHOW MARKS";}
    boolean canLaunch(Body b){return showing && showTicks<SHOW_TICKS && (b==barges[0] || b==barges[1]);}
    void step(Game g){
        super.step(g);if(g.conversation())return;
        if(!showing){
            for(int i=0;i<BARGES;i++)if(!stationed[i]){
                Body b=barges[i];if(Physics.length(b.x-markX(i),b.y-MARK_Y)>=MARK_REACH || b.speed()>=35)continue;
                stationed[i]=true;stations++;g.tow.detachBody(g,b);b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;b.vx=b.vy=b.spin=0;
                g.haptic(Game.HAPTIC_SUCCESS);pop(b.x,b.y,"ON STATION!");
            }
            if(stations==BARGES){showing=true;limit=ticks+SHOW_TICKS;g.weather.eveningTicks=StageWeather.EVENING_TICKS;
                for(int i=0;i<BARGES;i++)counted[i]=barges[i].abilityLaunches;
                g.tell("60 SECOND SHOW! TAP EITHER BARGE / EVERY VOLLEY SCORES 600");}
            return;
        }
        if(showTicks>=SHOW_TICKS)return;
        for(int i=0;i<BARGES;i++)while(counted[i]<barges[i].abilityLaunches){counted[i]++;g.delivered++;g.score+=POINTS;pop(barges[i].x,barges[i].y,"+600");g.sounds.complete();}
        showTicks++;
    }
    boolean done(Game g){return showing && showTicks>=SHOW_TICKS;}
    boolean failed(Game g){return !showing && ticks>=SHOWTIME;}
    int stars(Game g){return g.delivered>=20?3:g.delivered>=10?2:1;}
    boolean towable(Body b){for(int i=0;i<BARGES;i++)if(b==barges[i])return !stationed[i];return true;}
    void water(Game g,Painter p){for(int i=0;i<BARGES;i++)if(!stationed[i])ring(g,p,markX(i),MARK_Y,MARK_REACH*.7f,0xffff6fd8,g.tow.connected(barges[i],g.tug)?1:.5f);}
}
