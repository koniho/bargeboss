package com.bargeboss.game;

/** Calumet blockade. The first cargo slots are moored batteries, the remainder
 * carry the convoy. All are ordinary catalog hulls in the shared motion and water passes. */
final class RiverDefense {
    static final int JET=0,MORTAR=1,MILL=2,SHOP=3,POWER=4,HIRE=5,REFIT=6,REFIT_2=7;
    static final String[] NAMES={"JET BARGE","MORTAR","STEEL MILL","WORKSHOP","POWER PLANT","HIRE CREW","UPGRADE","UPGRADE"};
    static final int[] STEEL={4,6,5,5,9,4,5,8},PARTS={0,1,2,3,6,3,2,4};
    static final int[] SCRAP={0,0,0,0,2,0,0,1};
    static final String[] LOAD_NAMES={"STEEL COILS","PARTS CONTAINER","COAL"};
    static final int[] LOAD_STEEL={2,1,1},LOAD_PARTS={1,2,1};
    static final int LIMIT=5,MAX_LEVEL=3,HORN_TICKS=240,HORN_RELOAD=1200;
    static final float CREW_RANGE=158,BLAST=123;
    static final int GUNS=DefenseBasin.GUNS;
    final DefenseBasin basin;
    final DefenseDamage structures;
    final DefenseSalvage salvage;
    final DefensePilot pilot=new DefensePilot();
    // S = steel coils, P = parts containers, C = coal. Uppercase uses the far lane.
    static final String[] WAVES={"SpCs","PcSscP","SCpcsPCs","cpCSsSPcPs","SpPCcSscpPsS"};
    static final int[] INTERVAL={236,172,125,98,78},ARMOR={0,5,12,24,42};
    static final String[] MANIFEST={"First shipment","Fast coal boats","Split convoy","Heavy freight","Armored convoy"};
    static final int COUNT=WAVES.length;

    static final class Battery {
        final int weapon;
        int level=1,cooldown;
        int flight,hit,damage;
        float sx,sy,tx,ty;
        Body target;
        Battery(int weapon){this.weapon=weapon;}
        float range(){return (weapon==JET?192:238)+(level-1)*14;}
        int travel(){return weapon==JET?12:31;}
        int upgrade(){return level==1?REFIT:REFIT_2;}
        int spent(int[] price){return price[weapon]+(level>=2?price[REFIT]:0)+(level==3?price[REFIT_2]:0);}
    }
    static final class Shipment {
        final Body hull;
        final int lane,armor;
        final float speed;
        int hp,slow,flash;
        boolean marked;
        Shipment(Body hull,int lane,int wave){
            this.hull=hull;this.lane=lane;
            armor=hp=(hull.berth==0?9:hull.berth==1?7:5)+ARMOR[wave];
            speed=(hull.berth==0?51:hull.berth==1?61:76)+wave*4;
        }
        boolean inbound(){return hp>0 && hull.active && !hull.sunk;}
    }
    static final class Dock {
        boolean staffed;
        Body load;
        int landed,kind;
        boolean bonus;
        DefenseSalvage.Wreck salvage;
    }
    static final class Plant {
        final int type;
        int ticks,pulse;
        Plant(int type){this.type=type;}
        int period(){return type==MILL?330:type==SHOP?420:0;}
    }

    final Battery[] guns=new Battery[GUNS];
    final Dock[] docks=new Dock[DefenseBasin.STATIONS];
    final Plant[] plants=new Plant[DefenseBasin.STATIONS];
    final Shipment[] ships;
    final DefenseControls controls=new DefenseControls();
    int steel=8,parts=2,scrap,wave,launched,delay,stopped,sunk,escaped,captured,cleared;
    int horn,cooldown,earnedSteel,earnedParts;
    boolean running,hold;
    Body priority;
    String message="";
    int messageTicks;

    RiverDefense(Game g,int map){
        basin=DefenseBasin.get(map);
        structures=new DefenseDamage(basin.yard);
        salvage=new DefenseSalvage(g);
        ships=new Shipment[g.cargo.length-GUNS-DefenseSalvage.RESERVED];
        for(int i=0;i<docks.length;i++)docks[i]=new Dock();
        g.tug=VehicleCatalog.salvageBarge(basin.home.x,basin.home.y,basin.heading(basin.home.u,1));
        DefenseBasin.camera(g);
    }
    static void moor(Body b){
        b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;
        b.vx=b.vy=b.spin=0;
    }
    boolean pristine(){return !running && wave==0 && gunCount()==0 && crewCount()==0 && plantCount()==0;}
    boolean craneReady(int i){return structures.hp[basin.yard.towers+i]>0;}
    boolean inbound(Body b){for(Shipment s:ships)if(s!=null && s.hull==b)return s.inbound();return false;}
    int crewCount(){int n=0;for(Dock d:docks)if(d.staffed)n++;return n;}
    int gunCount(){int n=0;for(Battery a:guns)if(a!=null)n++;return n;}
    int plantCount(){int n=0;for(Plant p:plants)if(p!=null)n++;return n;}
    boolean powered(int type){
        for(int i=0;i<plants.length;i++)if(plants[i]!=null && plants[i].type==type && structures.hp[basin.yard.pads+i]>0)return true;
        return false;
    }
    boolean has(int type){for(Plant p:plants)if(p!=null && p.type==type)return true;return false;}
    // The last battery may be sold between waves. Keep enough of the
    // refund to deploy a replacement even after hiring or building.
    private int reserve(int action){return action>=MILL && gunCount()==0?STEEL[JET]:0;}
    boolean afford(int action){return steel>=STEEL[action]+reserve(action) && parts>=PARTS[action] && scrap>=SCRAP[action];}
    boolean failed(){return escaped>=LIMIT;}
    boolean ended;
    boolean won(){return cleared==COUNT && !failed() && ended;}
    boolean cleanup(){return cleared==COUNT && !failed() && !ended;}
    boolean lifting(){for(Dock dock:docks)if(dock.load!=null)return true;return false;}
    void finish(){
        if(!cleanup())return;
        if(lifting() || structures.busy()){note("Wait for the crane or incoming shot to finish");return;}
        ended=true;
    }
    int total(){return WAVES[wave].length();}
    String status(){
        return "WAVE "+(wave+1)+" / "+COUNT+"    "+captured+" CAPTURED    "+sunk+" SUNK    "
                +salvage.recovered+" SALVAGED    "+salvage.stolen+" STOLEN    "+escaped+" ESCAPED";
    }
    void note(String text){message=text;messageTicks=136;}
    private boolean pay(int action){
        if(!afford(action)){
            if(scrap<SCRAP[action])note("Tow in "+(SCRAP[action]-scrap)+" more wreck"+(SCRAP[action]-scrap==1?"":"s")+" for hull scrap");
            else if(steel>=STEEL[action] && parts>=PARTS[action])note("Keep "+STEEL[JET]+" steel for your first barge");
            else note("Need "+cost(action));
            return false;
        }
        steel-=STEEL[action];parts-=PARTS[action];scrap-=SCRAP[action];return true;
    }
    static String parts(int n){return n+(n==1?" part":" parts");}
    static String reward(int kind,boolean salvage){
        return "+"+(LOAD_STEEL[kind]+(salvage?2:0))+" steel   +"+parts(LOAD_PARTS[kind]+(salvage?1:0));
    }
    int repairCost(int i){return structures.hp[i]==0?2:1;}
    boolean canRepair(int i){
        int p=repairCost(i);
        return structures.hp[i]<DefenseDamage.FULL && steel>=2*p+reserve(MILL) && parts>=p;
    }
    boolean repair(Game g,int i){
        if(i<basin.yard.pads || structures.hp[i]>=DefenseDamage.FULL)return false;
        if(!canRepair(i)){
            int n=repairCost(i);
            note(steel>=n*2 && parts>=n?"Keep 4 steel for a barge":"Need "+(n*2)+" steel and "+parts(n));
            return false;
        }
        int p=repairCost(i);
        steel-=2*p;parts-=p;
        structures.hp[i]=DefenseDamage.FULL;structures.flash[i]=0;
        DefenseBasin.Site site=basin.yard.site(i);
        g.bursts.goal(site.x,site.y);g.sounds.metalImpact(70);
        return true;
    }
    static String cost(int action){
        return STEEL[action]+" steel"+(PARTS[action]==0?"":"  "+parts(PARTS[action]))+(SCRAP[action]==0?"":"  "+SCRAP[action]+" scrap");
    }
    private void credit(int s,int p){steel+=s;parts+=p;earnedSteel+=s;earnedParts+=p;}
    boolean deploy(Game g,int index,int weapon){
        if(guns[index]!=null || weapon!=JET && weapon!=MORTAR || !pay(weapon))return false;
        DefenseBasin.Site at=basin.berths[index];
        Body b=VehicleCatalog.barge(g.nextId++,0,at.x,at.y,basin.heading(at.u,-1));
        b.ability=weapon==JET?BargeAbilities.FIRE:BargeAbilities.FIREWORKS;
        moor(b);g.cargo[index]=b;guns[index]=new Battery(weapon);
        g.bursts.pickup(b.x,b.y,1);g.sounds.emit(SoundEffects.MOORING_THUD);
        return true;
    }
    boolean upgrade(int index){
        Battery gun=guns[index];
        if(gun==null || gun.level>=MAX_LEVEL || !pay(gun.upgrade()))return false;
        gun.level++;return true;
    }
    boolean recall(Game g,int index){
        Battery gun=guns[index];if(running || gun==null)return false;
        steel+=gun.spent(STEEL);parts+=gun.spent(PARTS);scrap+=gun.spent(SCRAP);
        g.cargo[index].active=false;g.cargo[index]=null;guns[index]=null;return true;
    }
    boolean assign(int index,int from){
        Dock dest=docks[index];if(dest.staffed)return false;
        if(!craneReady(index)){note("Rebuild this crane before posting a crew");return false;}
        if(from>=0){
            if(!docks[from].staffed || docks[from].load!=null)return false;
            docks[from].staffed=false;
        }else if(crewCount()>0 && !pay(HIRE))return false;
        dest.staffed=true;return true;
    }
    boolean build(int index,int type){
        if(type<MILL || type>POWER || plants[index]!=null || has(type) || !pay(type))return false;
        plants[index]=new Plant(type);plants[index].pulse=48;return true;
    }
    boolean launch(Game g){
        if(running || cleared==COUNT || failed())return false;
        if(gunCount()==0){note("Deploy a barge at a blue berth first");return false;}
        if(crewCount()==0){note("Assign your free crew to a crane first");return false;}
        running=true;hold=false;delay=launched=stopped=horn=cooldown=messageTicks=0;
        for(Battery gun:guns)if(gun!=null)gun.hit=gun.cooldown=gun.flight=0;
        controls.clear();g.sounds.horn(SoundEffects.LOCK_HORN);return true;
    }
    boolean soundHorn(Game g){
        if(!running || cooldown>0 || stopped==total())return false;
        horn=HORN_TICKS;cooldown=HORN_RELOAD;
        g.sounds.horn(SoundEffects.LOCK_HORN);g.bursts.pickup(g.tug.x,g.tug.y,2);return true;
    }
    private void dispatch(Game g){
        if(launched==total())return;
        if(delay>0){delay--;return;}
        char c=WAVES[wave].charAt(launched);
        int lane=c>='a'?1:0,kind=c=='S'||c=='s'?0:c=='P'||c=='p'?1:2;
        int free=-1;
        for(int i=0;i<ships.length;i++){
            Shipment s=ships[i];
            if(s==null || !s.hull.active){if(free<0)free=i;continue;}
            if(s.lane==lane && DefenseBasin.along(s.hull)>DefenseBasin.ENTER-120)return;
        }
        if(free<0)return;
        float u=DefenseBasin.ENTER,v=basin.lane(u,lane);
        Body b=VehicleCatalog.barge(g.nextId++,kind,DefenseBasin.x(u,v),DefenseBasin.y(u,v),basin.heading(u,-1));
        b.vx=b.vy=-18;b.wakeScale=.64f;
        ships[free]=new Shipment(b,lane,wave);g.cargo[GUNS+free]=b;
        if(launched==1 || wave>=2 && launched%4==1)structures.target(this,b);
        launched++;delay=INTERVAL[wave]-1;
    }
    /** The autopilot commands velocity and rudder. Physics still integrates the
     * actual hull twice per tick, including drift and contacts in the channel. */
    void pilot(Game g){
        salvage.steer(g);
        for(Shipment s:ships){
            if(s==null || !s.hull.active || s.hull.awaitingPickup || s.hull.sinkTicks>0)continue;
            Body b=s.hull;float u=DefenseBasin.along(b),v=DefenseBasin.across(b);
            float speed=s.inbound()?s.speed*(horn>0?.18f:1)*(s.slow>0?.75f:1):110;
            // Queue behind a stopped load or a slower boat. A wreck occupies
            // its lane until the hull disappears under the surface.
            for(Shipment other:ships)if(other!=null && other!=s && other.lane==s.lane && other.hull.active){
                float gap=u-DefenseBasin.along(other.hull);
                if(gap>0)speed=Math.min(speed,Math.max(0,(gap-92)*2.4f));
            }
            float dv=basin.lane(u-29,s.lane)-v;
            float dx=DefenseBasin.x(-29,dv),dy=DefenseBasin.y(-29,dv),scale=speed/(Game.MOTION_STEPS*Physics.length(dx,dy));
            b.vx+=(dx*scale-b.vx)*.18f;b.vy+=(dy*scale-b.vy)*.18f;
            float heading=(float)StrictMath.atan2(dy,dx);
            b.spin+=(Physics.angle(heading-b.angle)*5-b.spin)*.16f;
        }
    }
    // For the initial prompt, favour the crane covering the approach side
    // of the most upstream battery, where its first volley will land.
    int suggestedCrew(){
        for(int i=guns.length-1;i>=0;i--)if(guns[i]!=null){
            float u=basin.berths[i].u+80;
            int best=0;
            for(int j=1;j<docks.length;j++)if(Math.abs(basin.pick[j].u-u)<Math.abs(basin.pick[best].u-u))best=j;
            return best;
        }
        return 1;
    }
    int crane(Body b){
        // A seized freighter still has propulsion. A salvaged load must
        // physically come alongside before a crew can take its weight.
        int best=-1;float distance=b.sled==null?CREW_RANGE:DefenseSalvage.SLIP;
        for(int i=0;i<docks.length;i++){
            if(!docks[i].staffed || docks[i].load!=null || !craneReady(i))continue;
            float d=basin.pick[i].distance(b);
            if(d<=distance){best=i;distance=d;}
        }
        return best;
    }
    void damage(Game g,Shipment s,int amount,boolean slow){
        if(!s.inbound())return;
        Body b=s.hull;s.hp=Math.max(0,s.hp-amount);s.flash=10;
        b.healthBefore=b.health;b.health=(s.hp*100+s.armor-1)/s.armor;b.damagedTick=g.ticks;
        if(slow)s.slow=54;
        if(s.hp>0)return;
        if(priority==b)priority=null;
        stopped++;
        int dock=crane(b);
        if(dock>=0){
            // A seized ship holds position while the existing crane takes the
            // whole load off its deck. No material is spendable until landed.
            moor(b);b.destination=dock;b.damagedTick=-1000;b.health=b.healthBefore=100;
            docks[dock].load=b;b.unloadingTicks=1;
            g.bursts.pickup(b.x,b.y,1);g.sounds.lassoHit();
        }else{
            sunk++;g.score+=40;HullDamage.sink(g,b);
        }
    }
    private void unload(Game g){
        for(int i=0;i<docks.length;i++){
            Dock dock=docks[i];if(dock.landed>0)dock.landed--;
            Body b=dock.load;if(b==null)continue;
            b.unloadingTicks++;
            if(dock.salvage!=null && b.unloadingTicks==CargoTransfer.PICK)salvage.lift(g,b);
            if(b.unloadingTicks==CargoTransfer.LAND){
                int kind=b.berth;dock.bonus=dock.salvage!=null;
                if(dock.bonus){
                    salvage.recovered++;scrap++;g.score+=300;credit(LOAD_STEEL[kind]+2,LOAD_PARTS[kind]+1);
                    dock.salvage.state=DefenseSalvage.LANDED;dock.salvage.tray=null;
                }else{captured++;g.score+=200;credit(LOAD_STEEL[kind],LOAD_PARTS[kind]);}
                g.delivered=captured+salvage.recovered;dock.kind=kind;dock.landed=86;
                g.bursts.goal(b.x,b.y);g.haptic(Game.HAPTIC_SUCCESS);g.sounds.complete();
            }
            if(b.unloadingTicks>=Game.UNLOAD_TICKS){
                b.deliveryRecorded=true;b.awaitingPickup=false;dock.load=null;dock.salvage=null;
            }
        }
    }
    private void industry(){
        for(Plant p:plants)if(p!=null){
            if(p.pulse>0)p.pulse--;
            if(!running || stopped>=total() || p.type==POWER || !powered(p.type))continue;
            if(++p.ticks>=p.period()){
                p.ticks=0;p.pulse=44;
                if(p.type==MILL)credit(1,0);else credit(0,1);
            }
        }
    }
    private Shipment target(Body from,Battery gun){
        Shipment best=null;float min=Float.MAX_VALUE;
        for(Shipment s:ships)if(s!=null && s.inbound()){
            Body b=s.hull;
            if(Physics.length(b.x-from.x,b.y-from.y)>gun.range())continue;
            if(b==priority)return s;
            float along=DefenseBasin.along(b);
            if(along<min){min=along;best=s;}
        }
        return best;
    }
    private void fire(Game g,int index){
        Battery gun=guns[index];Body from=g.cargo[index];
        if(gun.hit>0)gun.hit--;
        if(gun.cooldown>0)gun.cooldown--;
        if(gun.flight>0){
            Body victim=gun.target;
            if(victim.active){gun.tx=victim.x;gun.ty=victim.y;}
            if(--gun.flight==0){
                gun.hit=12;boolean mortar=gun.weapon==MORTAR;
                for(Shipment s:ships)if(s!=null && s.inbound()){
                    if(s.hull==victim)damage(g,s,gun.damage,!mortar);
                    else if(mortar && Physics.length(s.hull.x-gun.tx,s.hull.y-gun.ty)<=BLAST)
                        damage(g,s,(gun.damage+1)/2,false);
                }
                if(salvage.active() && salvage.rival==victim)salvage.hit(g,gun.damage);
                if(mortar){g.sounds.metalImpact(56);g.abilities.burstLight.burst(gun.tx,gun.ty,16,0xffffaa42);}
                else g.sounds.splash(.35f);
                gun.target=null;
            }
        }
        if(gun.cooldown>0 || gun.flight>0 || hold)return;
        Body b;
        if(salvage.active() && priority==salvage.rival && Physics.length(from.x-priority.x,from.y-priority.y)<=gun.range())b=priority;
        else {Shipment s=target(from,gun);if(s==null)return;b=s.hull;}
        boolean jet=gun.weapon==JET;
        gun.target=b;gun.tx=b.x;gun.ty=b.y;gun.flight=gun.travel();
        gun.cooldown=(jet?40:105)*(powered(POWER)?3:4)/4;
        gun.damage=jet?gun.level+1:3+3*gun.level;
        gun.sx=jet?BargeEquipment.anchorX(from,1):from.x;
        gun.sy=jet?BargeEquipment.anchorY(from,1):from.y;
        if(jet){
            from.automaticAim=true;
            from.abilityAim=(float)StrictMath.atan2(gun.ty-gun.sy,gun.tx-gun.sx);
            gun.sx+=9*(float)StrictMath.cos(from.abilityAim);
            gun.sy+=9*(float)StrictMath.sin(from.abilityAim);
        }else{g.smoke.equipment(g,from,0,0,15);g.sounds.firework();}
    }
    private boolean traffic(Game g){
        boolean afloat=false;
        for(int i=0;i<ships.length;i++){
            Shipment s=ships[i];if(s==null)continue;
            Body b=s.hull;
            if(s.slow>0)s.slow--;if(s.flash>0)s.flash--;
            if(b.sinkTicks>=HullDamage.PLUNGE && !s.marked){s.marked=true;salvage.mark(this,b);}
            if(!b.active)continue;
            float u=DefenseBasin.along(b);
            if(s.inbound() && u<=DefenseBasin.EXIT){
                if(priority==b)priority=null;
                s.hp=0;escaped++;g.lost=escaped;stopped++;g.haptic(Game.HAPTIC_IMPACT);
                g.sounds.emit(SoundEffects.CRUNCH);
                note(escaped+1==LIMIT?"Last chance! Stop every loaded ship":"Blockade breached   /   "+escaped+" of "+LIMIT+" escaped");
                if(failed())return false;
            }
            if(u<=DefenseBasin.OUT && b.sinkTicks==0 && !b.awaitingPickup){
                b.active=false;ships[i]=null;g.cargo[GUNS+i]=null;
            }else if(s.inbound() || b.awaitingPickup || b.sinkTicks>0)afloat=true;
        }
        return afloat;
    }
    void step(Game g){
        if(messageTicks>0)messageTicks--;
        structures.step(g);industry();unload(g);
        boolean busy=traffic(g);
        if(failed())return;
        pilot.step(g);salvage.step(g);
        if(!running){
            if(salvage.active() || priority!=null)
                for(int i=0;i<guns.length;i++)if(guns[i]!=null)fire(g,i);
            if(cleanup() && salvage.free()==0 && salvage.player==null && salvage.enemy==null && !lifting() && !structures.busy())ended=true;
            return;
        }
        if(horn>0)horn--;if(cooldown>0)cooldown--;
        dispatch(g);
        for(int i=0;i<guns.length;i++)if(guns[i]!=null)fire(g,i);
        if(stopped==total() && !busy && !lifting() && !structures.busy()){
            running=hold=false;cleared++;controls.clear();horn=0;messageTicks=0;
            if(priority!=salvage.rival)priority=null;
            for(Battery gun:guns)if(gun!=null){gun.target=null;gun.flight=gun.hit=0;}
            g.score+=300;
            for(Plant plant:plants)if(plant!=null && powered(plant.type))g.score+=100;g.haptic(Game.HAPTIC_SUCCESS);g.sounds.complete();
            if(cleared<COUNT)wave++;
            else if(salvage.free()==0 && salvage.player==null && salvage.enemy==null)ended=true;
            else note("Blockade held! Keep salvaging or finish the run");
        }
    }
}
