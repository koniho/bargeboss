package com.bargeboss.game;

import static com.bargeboss.game.DefenseBasin.*;

/** Direct helming, tap-to-sail and the independently owned water monitors.
 * Touch intent is in screen space. All routes and impacts are in world space. */
final class DefensePilot {
    static final float PAD=52,REACH=251;
    static final int PRESSURE=180;
    int pressure=PRESSURE;
    boolean pumping;
    private int wheel=-1,nozzle=-1,fireCooldown;
    private float startX,startY,jetX,jetY;
    float goalX,goalY,aimX,aimY,stickX,stickY;
    int home=-1,hits;
    boolean guiding;
    static float padX(Game g,boolean cannon){
        boolean right=g.settings.joystickSide()==GameSettings.RIGHT;
        return right!=cannon?g.layout.width-78:78;
    }
    static float padY(Game g){return g.layout.height-74;}
    boolean firing(){return nozzle>=0;}
    boolean steering(){return wheel>=0;}
    boolean down(Game g,int id,float x,float y){
        if(g.defense.controls.guide || g.mode!=Game.PLAY)return false;
        float dy=y-padY(g);
        if(Physics.length(x-padX(g,false),dy)<=PAD+9){
            if(wheel<0){
                wheel=id;startX=x;startY=y;stop();g.defense.salvage.order=null;
                g.tug.awaitingPickup=false;g.joystick.begin(g,x,y);g.haptic(Game.HAPTIC_TICK);
            }
            return true;
        }
        if(Physics.length(x-padX(g,true),dy)<=PAD+9){
            if(nozzle<0){
                nozzle=id;jetX=x;jetY=y;stickX=stickY=0;
                g.haptic(Game.HAPTIC_TICK);
            }
            return true;
        }
        return false;
    }
    boolean move(Game g,int id,float x,float y){
        if(id==wheel){
            g.joystick.move(g,startX+1.6f*(x-startX),startY+1.6f*(y-startY));return true;
        }
        if(id!=nozzle)return false;
        float dx=x-jetX,dy=y-jetY,n=Math.max(40,Physics.length(dx,dy));
        stickX=dx/n;stickY=dy/n;return true;
    }
    boolean release(Game g,int id){
        boolean owned=false;
        if(id<0 || id==wheel){owned=wheel>=0;wheel=-1;g.releaseHelm();}
        if(id<0 || id==nozzle){owned|=nozzle>=0;nozzle=-1;stickX=stickY=0;g.tug.automaticAim=false;}
        return owned;
    }
    void stop(){guiding=false;home=-1;}
    void destination(Game g,float x,float y){
        g.tug.awaitingPickup=false;
        goalX=x;goalY=y;home=-1;guiding=true;
    }
    int closestDock(Game g){
        RiverDefense d=g.defense;float best=Float.MAX_VALUE;int dock=-1;
        for(int i=0;i<d.docks.length;i++)if(d.docks[i].staffed && d.craneReady(i)){
            float dist=d.basin.pick[i].distance(g.tug)+(d.docks[i].load==null?0:110);
            if(dist<best){best=dist;dock=i;}
        }
        return dock;
    }
    void bringIn(Game g,int dock){
        if(dock<0){g.defense.note("Assign a crew to a working crane");return;}
        DefenseBasin.Site a=g.defense.basin.pick[dock];
        destination(g,a.x,a.y);home=dock;
    }
    /** A centerline look-ahead keeps automatic approaches on the wet side of each bend. */
    void steer(Game g){
        RiverDefense d=g.defense;DefenseBasin basin=d.basin;Body b=g.tug;
        if(home>=0 && (!d.craneReady(home) || !d.docks[home].staffed)){
            bringIn(g,closestDock(g));
        }
        float u=along(b),v=across(b),tu=along(goalX,goalY),tv=across(goalX,goalY);
        float du=tu-u,dist=Physics.length(du,tv-v);
        if(dist<(home<0?13:6)){
            g.tug.vx*=.92f;g.tug.vy*=.92f;g.tug.spin*=.87f;
            if(home<0)guiding=false;
            return;
        }
        float a=u+Physics.clamp(du,-86,86),blend=Physics.clamp((160-Math.abs(du))/94,0,1);
        float cross=basin.center(a);
        cross+=blend*(tv-cross);
        float clearance=home>=0?39:45;
        cross=Physics.clamp(cross,basin.shore(a,-1)+clearance,basin.shore(a,1)-clearance);
        g.navigate(x(a,cross),y(a,cross),Math.min(84,dist*.72f));
    }
    private float cost(Game g,Body b,float ux,float uy,boolean manual){
        float dx=b.x-g.tug.x,dy=b.y-g.tug.y,dist=Physics.length(dx,dy);
        if(dist>REACH)return Float.MAX_VALUE;
        float dot=dx*ux+dy*uy,cross=Math.abs(dx*uy-dy*ux);
        if(manual && (dot<0 || cross>36+dist*.24f))return Float.MAX_VALUE;
        if(!Towline.clear(g,g.tug.x,g.tug.y,b.x,b.y))return Float.MAX_VALUE;
        if(manual)return 4*cross+.32f*dist;
        if(g.defense.priority==b)return -300;
        if(b==g.defense.salvage.rival)return -200;
        if(b==g.defense.structures.shooter)return -100;
        return dist;
    }
    void step(Game g){
        if(fireCooldown>0)fireCooldown--;
        if(!firing() || pumping){
            pressure=Math.min(PRESSURE,pressure+2);
            if(pressure==PRESSURE)pumping=false;
            return;
        }
        RiverDefense d=g.defense;Body b=g.tug;
        float ux=x(stickX,stickY/RiverCamera.DEPTH),uy=y(stickX,stickY/RiverCamera.DEPTH);
        float n=Physics.length(ux,uy);boolean manual=Physics.length(stickX,stickY)>.22f;
        if(manual){ux/=n;uy/=n;}else{ux=(float)StrictMath.cos(b.angle);uy=(float)StrictMath.sin(b.angle);}
        Body victim=null;float best=Float.MAX_VALUE;
        if(d.salvage.active()){
            float v=cost(g,d.salvage.rival,ux,uy,manual);
            if(v<best){victim=d.salvage.rival;best=v;}
        }
        for(RiverDefense.Shipment s:d.ships)if(s!=null && s.inbound()){
            float v=cost(g,s.hull,ux,uy,manual);
            if(v<best){best=v;victim=s.hull;}
        }
        if(victim!=null){
            aimX=victim.x+victim.vx*.58f;aimY=victim.y+victim.vy*.58f;
        }else {aimX=b.x+ux*REACH;aimY=b.y+uy*REACH;}
        if(--pressure==0){pumping=true;g.haptic(Game.HAPTIC_TICK);}
        b.automaticAim=true;b.abilityAim=(float)StrictMath.atan2(aimY-b.y,aimX-b.x);
        if(g.ticks%2==0)g.abilities.monitor(g,b,aimX,aimY);
        if(g.ticks%24==0)g.sounds.splash(.4f);
    }
    /** Test the falling droplets, not the aim cursor. A turning or escaping
     * vessel can evade the stream before it arrives. */
    boolean jetHit(Game g,float x,float y){
        RiverDefense d=g.defense;
        Body b=d.salvage.active()?d.salvage.rival:null;
        RiverDefense.Shipment target=null;
        if(b==null || !b.hit(x,y,5)){
            b=null;
            for(RiverDefense.Shipment s:d.ships)if(s!=null && s.inbound() && s.hull.hit(x,y,5)){
                target=s;b=s.hull;break;
            }
        }
        if(b==null)return false;
        if(fireCooldown==0){
            fireCooldown=18;hits++;
            int amount=d.powered(RiverDefense.POWER)?3:2;
            if(target==null)d.salvage.hit(g,amount);
            else d.damage(g,target,amount,true);
            if(hits%3==1)g.haptic(Game.HAPTIC_TICK);
        }
        return true;
    }
}
