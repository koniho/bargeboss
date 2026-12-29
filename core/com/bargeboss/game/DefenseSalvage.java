package com.bargeboss.game;

import static com.bargeboss.game.DefenseBasin.*;

/** Stock on the riverbed has no clock. A winch raises one load onto a tray,
 * which must actually reach a crane or leave under enemy tow to change owners. */
final class DefenseSalvage {
    static final int FREE=0,PLAYER=1,ENEMY=2,HOIST=3,LANDED=4,LOST=5;
    static final float WINCH=131,SLIP=111;
    static final int RESERVED=3;
    static final class Wreck {
        final int kind;
        float x,y,angle;
        int state;
        Body tray;
        Wreck(Body b){kind=b.berth;x=b.x;y=b.y;angle=b.angle;}
        float distance(Body b){return Physics.length(x-b.x,y-b.y);}
    }
    final Wreck[] sites;
    int count,recovered,stolen,repelled,searchTicks=150;
    int escapeSign=1;
    float exit(){return escapeSign>0?ENTER:EXIT;}
    Wreck player,enemy,chase,order;
    Body rival;
    int hp,armor,flash,hook;
    private final int first;
    DefenseSalvage(Game g){
        first=g.cargo.length-RESERVED;
        int n=0;for(String wave:RiverDefense.WAVES)n+=wave.length();
        sites=new Wreck[n];
        SalvageSledVehicleModel.faces();
    }
    int free(){
        int n=0;for(int i=0;i<count;i++)if(sites[i].state==FREE)n++;
        return n;
    }
    void mark(RiverDefense d,Body hull){
        sites[count++]=new Wreck(hull);
        if(count==1)d.note("Wreck! Tap the gold hook to collect it before the rival tug");
    }
    Wreck nearest(Body actor){
        Wreck best=null;float closest=Float.MAX_VALUE;
        for(int i=0;i<count;i++){
            Wreck w=sites[i];if(w.state!=FREE)continue;
            float dist=w.distance(actor);
            if(dist<closest){best=w;closest=dist;}
        }
        return best;
    }
    boolean active(){return rival!=null && rival.active && hp>0;}
    boolean canHook(Game g,Body actor,Wreck w){
        return w!=null && w.state==FREE && w.distance(actor)<=WINCH
                && Towline.clear(g,actor.x,actor.y,w.x,w.y);
    }
    private boolean winch(Game g,Wreck w,boolean ours){
        Body actor=ours?g.tug:rival;int slot=ours?first:first+1;
        if(g.cargo[slot]!=null || !canHook(g,actor,w))return false;
        Body tray=VehicleCatalog.salvageSled(g.nextId++,w.kind,w.x,w.y,w.angle);
        if(!g.tow.attach(g,tray,actor,false))return false;
        g.cargo[slot]=w.tray=tray;w.state=ours?PLAYER:ENEMY;
        if(chase==w){chase=null;hook=0;}
        g.bursts.pickup(w.x,w.y,1);g.sounds.lassoHit();
        if(ours){
            player=w;order=null;g.defense.pilot.stop();g.haptic(Game.HAPTIC_CONTACT);
            g.defense.note("Load hooked. Steer to a gold crane ring or tap TOW IN");
        }else{
            if(order==w){order=null;g.defense.pilot.stop();}
            // Buyers are on the other side of the blockade. Even a load
            // alongside a gate must cross at least half the river under tow.
            enemy=w;escapeSign=along(w.x,w.y)>(ENTER+EXIT)*.5f?-1:1;
            g.defense.note("Enemy tow! Blast the red tug to recover the load");
        }
        return true;
    }
    private void drop(Game g,Wreck w){
        if(w==null || w.tray==null)return;
        Body b=w.tray;
        g.tow.detach(g,b);
        w.x=b.x;w.y=b.y;w.angle=b.angle;
        b.active=false;w.tray=null;w.state=FREE;
        if(w==player){g.cargo[first]=null;player=null;g.defense.pilot.stop();}
        else{g.cargo[first+1]=null;enemy=null;escapeSign=1;}
    }
    void release(Game g){
        if(player!=null){drop(g,player);g.defense.note("Line released. The wreck is still recoverable");}
        else {order=null;g.defense.pilot.stop();}
    }
    void seek(Game g,Wreck w){
        if(w==null || w.state!=FREE)return;
        if(player!=null){g.defense.note("Land your tow or cast off first");return;}
        order=w;g.defense.pilot.destination(g,w.x,w.y);
        if(!winch(g,w,true))g.defense.note("Heading for "+RiverDefense.LOAD_NAMES[w.kind]+" / steer to take over");
    }
    private void launch(Game g){
        RiverDefense d=g.defense;
        float u=ENTER+2,v=d.basin.center(u);
        rival=VehicleCatalog.rivalTug(g.nextId++,x(u,v),y(u,v),d.basin.heading(u,-1));
        g.cargo[first+2]=rival;
        hp=armor=9+d.wave*3;flash=hook=0;escapeSign=1;
        chase=nearest(rival);
        d.note("Rival tug inbound. Hold JET to break its tow");
    }
    void hit(Game g,int damage){
        if(!active())return;
        hp=Math.max(0,hp-damage);flash=9;
        if(hp>0)return;
        RiverDefense d=g.defense;
        if(d.priority==rival)d.priority=null;
        boolean carrying=enemy!=null;
        drop(g,enemy);chase=null;hook=0;repelled++;searchTicks=390;
        HullDamage.sink(g,rival);
        g.sounds.metalImpact(58);d.note(carrying?"Salvager sunk! The load is back in the river":"Salvager sunk! The wrecks are yours to claim");
    }
    // Follow the navigable channel around the bends. The real hull, towline
    // tension, contacts and shore collision all run in the normal motion pass.
    void steer(Game g){
        if(!active())return;
        DefenseBasin basin=g.defense.basin;
        boolean leaving=enemy!=null || chase==null;
        float u=along(rival),goal=leaving?exit()+escapeSign*160:along(chase.x,chase.y);
        float du=Physics.clamp(goal-u,-64,64);
        float desired=basin.center(u+du);
        if(!leaving && Math.abs(goal-u)<75){
            float cross=across(chase.x,chase.y);
            desired=Physics.clamp(cross,basin.shore(u+du,-1)+57,basin.shore(u+du,1)-57);
        }
        float dv=desired-across(rival);
        float dx=x(du,dv),dy=y(du,dv),len=Physics.length(dx,dy);
        float speed=(enemy!=null?61:80)*(g.defense.horn>0?.35f:1);
        if(!leaving && canHook(g,rival,chase))speed=0;
        float scale=speed/(Game.MOTION_STEPS*Math.max(24,len));
        rival.vx+=(dx*scale-rival.vx)*.13f;rival.vy+=(dy*scale-rival.vy)*.13f;
        if(speed>0){
            float heading=(float)StrictMath.atan2(dy,dx);
            rival.spin+=(Physics.angle(heading-rival.angle)*5-rival.spin)*.14f;
        }else rival.spin*=.85f;
        rival.engineLoad=speed/90;
    }
    private void dock(Game g,int index){
        RiverDefense d=g.defense;RiverDefense.Dock dock=d.docks[index];
        Wreck w=player;Body b=w.tray;
        g.tow.detach(g,b);
        RiverDefense.moor(b);b.destination=index;b.unloadingTicks=1;
        dock.load=b;dock.salvage=w;w.state=HOIST;
        player=null;order=null;d.pilot.stop();
        g.sounds.emit(SoundEffects.MOORING_THUD);g.haptic(Game.HAPTIC_CONTACT);
        d.note("Salvage secured / crew lifting the load");
    }
    void lift(Game g,Body b){
        if(g.cargo[first]==b){b.active=false;g.cargo[first]=null;}
    }
    // Reel in slack progressively. Towline applies tension and tests the
    // actual endpoints, even while the helm is steering automatically.
    private void reel(Game g,Wreck w){
        if(w==null)return;
        Towline line=g.tow.incoming(w.tray);
        if(line!=null && line.length>26)line.length=Math.max(26,line.length-.56f);
    }
    void step(Game g){
        RiverDefense d=g.defense;g.tow.tick(g);
        if(flash>0)flash--;
        reel(g,player);reel(g,enemy);
        if(player!=null && g.tow.incoming(player.tray)==null){
            drop(g,player);d.note("Line broke. Tap the hook to try again");
        }
        if(enemy!=null && g.tow.incoming(enemy.tray)==null)drop(g,enemy);
        if(order!=null){
            if(order.state!=FREE){order=null;d.pilot.stop();}
            else winch(g,order,true);
        }
        if(player!=null){
            int dock=d.crane(player.tray);
            if(dock>=0)dock(g,dock);
        }
        if(!active()){
            if(rival!=null && !rival.active){g.cargo[first+2]=null;rival=null;}
            // A new sortie may start as long as unclaimed cargo remains.
            // Starting a wave never resets or postpones a salvage attempt.
            if(rival==null && free()>0 && --searchTicks<=0)launch(g);
            return;
        }
        if(enemy==null){
            if(chase==null || chase.state!=FREE){chase=nearest(rival);hook=0;}
            if(chase!=null){
                if(canHook(g,rival,chase)){
                    if(++hook>=144)winch(g,chase,false);
                }else hook=0;
            }
        }
        if((along(rival)-exit())*escapeSign>=20 && (enemy!=null || chase==null)){
            if(enemy!=null){
                Wreck w=enemy;
                // Winch the last length in the enemy slip. A broken line
                // before arrival leaves the load available to either side.
                if((along(w.tray)-exit())*escapeSign< -35)return;
                g.tow.detach(g,w.tray);g.cargo[first+1]=null;w.tray.active=false;
                w.state=LOST;w.tray=null;enemy=null;stolen++;
                d.structures.counterfire(d,rival.x,rival.y);
                d.note("Enemy salvaged "+RiverDefense.LOAD_NAMES[w.kind]+" / heavy shot inbound");
            }
            if(d.priority==rival)d.priority=null;
            rival.active=false;g.cargo[first+2]=null;rival=null;searchTicks=150;
        }
    }
}
