package com.bargeboss.game;

/** The board, action tray and field guide share one pointer owner. Capture an
 * action and its site on down so a delayed release can never buy a different item. */
final class DefenseControls {
    static final int NONE=-1,BERTH=0,CREW=1,LOT=2;
    static final int LAUNCH=10,HORN=11,ASSIGN=12,MOVE=13,RECALL=14,CLOSE=15,GUIDE=16,DISMISS=17,PAUSE=19,FIRE_ORDER=20;
    static final int CHANGE_MAP=21,TOW_IN=22,CAST_OFF=23,CANCEL=24,REPAIR=25,FINISH=26;
    private static final int BOARD=18;
    private static final int[] BUILD={RiverDefense.MILL,RiverDefense.SHOP,RiverDefense.POWER,CLOSE};
    private static final int[] DEPLOY={RiverDefense.JET,RiverDefense.MORTAR,CLOSE};
    private static final int[] FIRST={ASSIGN,CLOSE},HIRE={RiverDefense.HIRE,CLOSE},TRANSFER={MOVE,CLOSE};
    private static final int[] MAX={RECALL,CLOSE},DONE={CLOSE};
    private static final int[] RESTORE={REPAIR,CLOSE},ACTIVE_REPAIR={REPAIR,MOVE,CLOSE},HELP={DISMISS};
    private static final int[] MAP={GUIDE,CHANGE_MAP,LAUNCH};
    private static final int[][] PLAN={{GUIDE,LAUNCH},{GUIDE,CANCEL,LAUNCH},{GUIDE,CAST_OFF,TOW_IN,LAUNCH}};
    private static final int[][] BATTLE={{GUIDE,FIRE_ORDER,HORN},{GUIDE,CANCEL,FIRE_ORDER,HORN},{GUIDE,CAST_OFF,TOW_IN,FIRE_ORDER,HORN}};
    private static final int[][] CLEAN={{GUIDE,FINISH},{GUIDE,CANCEL,FINISH},{GUIDE,CAST_OFF,TOW_IN,FINISH}};
    private static final int[][] REFIT={{RiverDefense.REFIT,RECALL,CLOSE},{RiverDefense.REFIT_2,RECALL,CLOSE}};
    private static final int[][] LIVE_REFIT={{RiverDefense.REFIT,CLOSE},{RiverDefense.REFIT_2,CLOSE}};

    int kind=NONE,site=-1,transfer=-1;
    boolean guide;
    private int owner=-1,pressed=NONE;
    private float startX,startY;
    boolean held(){return owner>=0;}
    void cancel(int id){if(id<0 || id==owner)owner=pressed=-1;}
    void clear(){cancel(-1);kind=NONE;site=transfer=-1;guide=false;}
    int structure(RiverDefense d){return (kind==CREW?d.basin.yard.towers:d.basin.yard.pads)+site;}
    int[] actions(RiverDefense d){
        if(guide)return HELP;
        if(transfer>=0)return DONE;
        if(kind==BERTH){
            RiverDefense.Battery gun=d.guns[site];
            if(gun==null)return DEPLOY;
            if(gun.level==RiverDefense.MAX_LEVEL)return d.running?DONE:MAX;
            return (d.running?LIVE_REFIT:REFIT)[gun.level-1];
        }
        if(kind==CREW){
            if(d.structures.hp[structure(d)]<DefenseDamage.FULL){
                if(d.docks[site].staffed && d.crewCount()<d.docks.length)return ACTIVE_REPAIR;
                if(!d.craneReady(site) || d.docks[site].staffed)return RESTORE;
            }
            if(!d.docks[site].staffed)return d.crewCount()==0?FIRST:HIRE;
            return d.crewCount()<d.docks.length?TRANSFER:DONE;
        }
        if(kind==LOT)return d.plants[site]==null?BUILD:d.structures.hp[structure(d)]<DefenseDamage.FULL?RESTORE:DONE;
        if(d.pristine())return MAP;
        int tow=d.salvage.player!=null?2:d.salvage.order!=null?1:0;
        return (d.cleanup()?CLEAN:d.running?BATTLE:PLAN)[tow];
    }
    static float width(Game g){return Math.min(g.layout.width-32,1120);}
    static float top(Game g){return g.layout.height-94;}
    static float trayWidth(Game g){return Math.min(width(g),g.layout.width-288);}
    private static float buttonWidth(Game g,int action){
        float span=trayWidth(g);
        float width=action==CLOSE || action==GUIDE?68:
                action==CAST_OFF || action==CANCEL?78:action==TOW_IN || action==FIRE_ORDER?94:
                action==HORN?110:action==CHANGE_MAP?116:action==LAUNCH || action==FINISH?142:128;
        return width*Math.min(1.2f,span/672);
    }
    static float right(Game g){return (g.layout.width+trayWidth(g))*.5f-11;}
    Layout.Box box(Game g,int action){
        if(action==PAUSE)return new Layout.Box((g.layout.width+width(g))*.5f-56,10,56,54);
        int[] actions=actions(g.defense);
        float x=right(g);
        for(int i=actions.length-1;i>=0;i--){
            int a=actions[i];float w=buttonWidth(g,a);x-=w;
            if(a==action)return guide?new Layout.Box(g.layout.width*.5f-138,g.layout.height*.5f+140,276,60)
                    :new Layout.Box(x,top(g)+11,w,60);
            x-=6;
        }
        return null;
    }
    Layout.Box feedbackBox(Game g,float x,float y){
        if(!guide && box(g,PAUSE).contains(x,y))return box(g,PAUSE);
        for(int a:actions(g.defense)){Layout.Box b=box(g,a);if(b.contains(x,y))return b;}
        return null;
    }
    boolean primary(Game g,float x,float y){return primary(g.defense,hit(g,x,y));}
    static boolean primary(RiverDefense d,int a){
        if(a==LAUNCH)return d.gunCount()>0 && d.crewCount()>0;
        if(a==FIRE_ORDER)return d.hold;
        if(a==REPAIR)return d.canRepair(d.controls.structure(d));
        if(a==TOW_IN)return true;
        if(a==FINISH)return !d.lifting() && !d.structures.busy();
        if(a==HORN)return d.cooldown==0 && d.stopped<d.total();
        if(a==CLOSE || a==GUIDE || a==RECALL)return false;
        if(a==MOVE)return d.docks[d.controls.site].load==null;
        if(a>=0 && a<=RiverDefense.REFIT_2){
            if(a==RiverDefense.MORTAR || a>=RiverDefense.MILL && a<=RiverDefense.POWER)return false;
            return d.afford(a);
        }
        return a==DISMISS || a==ASSIGN;
    }
    private int hit(Game g,float x,float y){
        if(x<0 || x>g.layout.width || y<0 || y>g.layout.height)return NONE;
        if(!guide && box(g,PAUSE).contains(x,y))return PAUSE;
        for(int action:actions(g.defense))if(box(g,action).contains(x,y))return action;
        return guide || y>=top(g) || y<64?NONE:BOARD;
    }
    void down(Game g,int id,float x,float y){
        if(held())return;
        pressed=hit(g,x,y);
        if(pressed==NONE)return;
        owner=id;startX=x;startY=y;
    }
    void move(int id,float x,float y){
        if(owner==id && Physics.length(x-startX,y-startY)>24)cancel(id);
    }
    void up(Game g,int id,float x,float y){
        if(id!=owner)return;
        int a=pressed;cancel(id);
        if(a!=hit(g,x,y) || Physics.length(x-startX,y-startY)>24)return;
        RiverDefense d=g.defense;d.messageTicks=0;
        if(a==PAUSE){g.pause();return;}
        if(a==BOARD){select(g,x,y);return;}
        if(a==GUIDE){d.pilot.release(g,-1);guide=true;return;}
        if(a==CHANGE_MAP){g.changeDefenseMap();return;}
        if(a==FINISH){d.finish();return;}
        if(a==CAST_OFF || a==CANCEL){d.salvage.release(g);return;}
        if(a==TOW_IN){d.pilot.bringIn(g,d.pilot.closestDock(g));return;}
        if(a==CLOSE || a==DISMISS){clear();return;}
        boolean ok;
        if(a==LAUNCH)ok=d.launch(g);
        else if(a==FIRE_ORDER){
            d.hold=!d.hold;g.haptic(Game.HAPTIC_TICK);
            return;
        }else if(a==HORN){
            ok=d.soundHorn(g);
            if(!ok && d.cooldown>0)d.note("The horn is recharging");
        }else if(a==MOVE){
            if(d.docks[site].load!=null){d.note("Wait for this lift to finish");return;}
            transfer=site;return;
        }else if(a==ASSIGN || a==RiverDefense.HIRE)ok=d.assign(site,-1);
        else if(a==REPAIR)ok=d.repair(g,structure(d));
        else if(a==RECALL)ok=d.recall(g,site);
        else if(a==RiverDefense.REFIT || a==RiverDefense.REFIT_2)ok=d.upgrade(site);
        else if(a==RiverDefense.JET || a==RiverDefense.MORTAR)ok=d.deploy(g,site,a);
        else {
            if(d.has(a)){d.note("That factory is already running");return;}
            ok=d.build(site,a);
            if(ok)g.sounds.metalImpact(70);
        }
        if(ok){clear();g.haptic(Game.HAPTIC_TICK);}
    }
    static DefenseBasin.Site[] sites(Game g,int kind){
        DefenseBasin basin=g.defense.basin;
        return kind==BERTH?basin.berths:kind==CREW?basin.crew:basin.lots;
    }
    static float markerY(Game g,int kind,int index){
        DefenseBasin.Site at=sites(g,kind)[index];RiverCamera c=g.layout.camera;
        float z=kind==BERTH?(g.defense.guns[index]==null?0:9):g.landRise(at.x,at.y)+(kind==LOT && g.defense.plants[index]!=null?24:8);
        return at.screenY(c)-z*c.scale;
    }
    static float hookY(RiverCamera c,DefenseSalvage.Wreck w){return c.screenY(w.x,w.y)-7*c.scale;}
    private void select(Game g,float x,float y){
        RiverDefense d=g.defense;RiverCamera c=g.layout.camera;
        int selected=NONE,index=-1;float best=1;
        for(int k=BERTH;k<=LOT;k++){
            if(transfer>=0 && k!=CREW)continue;
            DefenseBasin.Site[] sites=sites(g,k);
            for(int i=0;i<sites.length;i++){
                float dx=(x-sites[i].screenX(c))/(k==CREW?36:48);
                float dy=(y-markerY(g,k,i))/(k==LOT?38:29);
                float delta=dx*dx+dy*dy;
                if(delta<best){best=delta;selected=k;index=i;}
            }
        }
        if(transfer>=0){
            if(selected==CREW && index!=transfer && d.assign(index,transfer)){
                g.haptic(Game.HAPTIC_TICK);clear();
            }else if(selected==CREW && index==transfer)clear();
            else d.note("Tap an empty, working crew post");
            return;
        }
        DefenseSalvage salv=d.salvage;
        DefenseSalvage.Wreck hook=null;
        for(int i=0;i<salv.count;i++){
            DefenseSalvage.Wreck w=salv.sites[i];
            if(w.state!=DefenseSalvage.FREE)continue;
            float dx=x-c.screenX(w.x,w.y),dy=y-hookY(c,w);
            float delta=(dx*dx+dy*dy)/(25*25);
            if(delta<best){hook=w;best=delta;}
        }
        Body focus=null;
        for(int i=-1;i<d.ships.length;i++){
            if(i<0?!salv.active():d.ships[i]==null || !d.ships[i].inbound())continue;
            Body b=i<0?salv.rival:d.ships[i].hull;
            float dx=(x-c.screenX(b.x,b.y))/(47*c.scale);
            float dy=(y-c.screenY(b.x,b.y)+10*c.scale)/(26*c.scale);
            float delta=dx*dx+dy*dy;
            if(delta<best){focus=b;best=delta;}
        }
        if(focus!=null){
            d.priority=focus==d.priority?null:focus;clear();g.haptic(Game.HAPTIC_TICK);return;
        }
        if(hook!=null){
            clear();salv.seek(g,hook);g.haptic(Game.HAPTIC_TICK);return;
        }
        if(selected==CREW && salv.player!=null && d.docks[index].staffed && d.craneReady(index)){
            d.pilot.bringIn(g,index);clear();return;
        }
        if(selected==NONE){
            float wx=c.worldX(x,y),wy=c.worldY(x,y),u=DefenseBasin.along(wx,wy);
            if(kind==NONE && !d.pilot.steering() && u>=DefenseBasin.EXIT && u<=DefenseBasin.ENTER && g.inWater(wx,wy)){
                salv.order=null;d.pilot.destination(g,wx,wy);g.haptic(Game.HAPTIC_TICK);
            }
            clear();d.priority=null;return;
        }
        if(kind==selected && site==index){clear();return;}
        kind=selected;site=index;g.haptic(Game.HAPTIC_TICK);
    }
}
