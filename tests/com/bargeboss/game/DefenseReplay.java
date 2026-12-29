package com.bargeboss.game;

import static com.bargeboss.game.DefenseControls.*;
import static com.bargeboss.game.RiverDefense.*;

/** Exercises the public pointer router and the same sites/action tray as the player.
 * Used by the rules tests and the shared-renderer review. */
final class DefenseReplay {
    final Game root=new Game();
    final Game g;
    final RiverDefense d;
    final String save;
    DefenseReplay(float width,float height,int tug){this(width,height,tug,0);}
    DefenseReplay(float width,float height,int tug,int map){
        root.configureCanvas(width,height);
        root.settings.setTugChoice(tug);
        save=root.saveProgress();
        ReplayInput.tap(root,Layout.DEFENSE);
        g=root.activeGame();
        if(g==root || g.defense==null || g.mode!=Game.PLAY)throw new AssertionError("Title did not start River Defense");
        if(map==DefenseBasin.CUT){
            Layout.Box b=g.defense.controls.box(g,CHANGE_MAP);
            ReplayInput.tap(root,b.centerX(),b.centerY());
        }
        d=g.defense;
        if(d.basin.variant!=map)throw new AssertionError("Wrong reach");
    }
    void action(int a){
        Layout.Box b=d.controls.box(g,a);
        if(b==null)throw new AssertionError("Unavailable action "+a+" on "+d.controls.kind+"/"+d.controls.site);
        ReplayInput.tap(root,b.centerX(),b.centerY());
    }
    void site(int kind,int index){
        ReplayInput.tap(root,sites(g,kind)[index].screenX(g.layout.camera),markerY(g,kind,index));
    }
    void order(int kind,int index,int action){
        site(kind,index);
        if(d.controls.kind!=kind || d.controls.site!=index)throw new AssertionError("Missed site "+kind+"/"+index);
        action(action);
    }
    void jet(boolean held){
        float x=DefensePilot.padX(g,true),y=DefensePilot.padY(g);
        if(held && !d.pilot.firing())root.pointerDown(7,x,y);
        if(!held && d.pilot.firing())root.pointerUp(7,x,y);
    }
    void hook(DefenseSalvage.Wreck w){
        RiverCamera c=g.layout.camera;
        ReplayInput.tap(root,c.screenX(w.x,w.y),hookY(c,w));
        if(d.salvage.order!=w && d.salvage.player!=w)throw new AssertionError("Hook missed");
    }
    /** A simple active strategy using only the same public pointer path as the player. */
    void patrol(){
        jet(true);
        if(g.ticks%36!=0)return;
        DefenseSalvage s=d.salvage;
        if(s.player==null && s.order==null && s.free()>0)hook(s.nearest(g.tug));
        else if(s.player!=null && !d.pilot.guiding)action(TOW_IN);
    }
    void plan(){
        if(d.wave==0){
            order(BERTH,2,JET);order(CREW,1,ASSIGN);return;
        }
        // Afford all purchases from this run's real unloads and production.
        if(!d.has(SHOP) && d.afford(SHOP))order(LOT,1,SHOP);
        if(d.guns[3]==null && d.afford(MORTAR))order(BERTH,3,MORTAR);
        if(!d.docks[2].staffed && d.afford(HIRE))order(CREW,2,HIRE);
        if(!d.has(MILL) && d.afford(MILL))order(LOT,0,MILL);
        if(!d.has(POWER) && d.afford(POWER))order(LOT,2,POWER);
        for(int i:new int[]{1,4,0,5}){
            int weapon=i%2==0?JET:MORTAR;
            if(d.guns[i]==null && d.afford(weapon))order(BERTH,i,weapon);
        }
        if(!d.docks[0].staffed && d.afford(HIRE))order(CREW,0,HIRE);
        for(int i:new int[]{2,3,1,4,0,5}){
            Battery gun=d.guns[i];
            if(gun!=null && gun.level<MAX_LEVEL && d.afford(gun.upgrade()))order(BERTH,i,gun.upgrade());
        }
    }
}
