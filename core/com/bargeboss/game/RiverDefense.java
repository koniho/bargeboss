package com.bargeboss.game;

/** Calumet blockade. The first cargo slots are moored batteries, the remainder
 * carry the convoy. All are ordinary catalog hulls in the shared motion and water passes. */
final class RiverDefense {
    static final int JET=0,MORTAR=1,MILL=2,SHOP=3,POWER=4,HIRE=5,REFIT=6,REFIT_2=7;
    static final String[] NAMES={"JET BARGE","MORTAR","STEEL MILL","WORKSHOP","POWER PLANT","HIRE CREW","UPGRADE","UPGRADE"};
    static final int[] STEEL={4,6,5,5,9,4,5,8},PARTS={0,1,2,3,6,3,2,4};
    static final String[] LOAD_NAMES={"STEEL COILS","PARTS CONTAINER","COAL"};
    static final int[] LOAD_STEEL={4,1,2},LOAD_PARTS={1,3,2};
    static final int LIMIT=5,MAX_LEVEL=3,HORN_TICKS=240,HORN_RELOAD=1200;
    static final float CREW_RANGE=211,BLAST=123;
    static final int GUNS=DefenseBasin.BERTH.length;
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
    }
    static final class Plant {
        final int type;
        int ticks,pulse;
        Plant(int type){this.type=type;}
        int period(){return type==MILL?330:type==SHOP?420:0;}
    }

    final Battery[] guns=new Battery[GUNS];
    final Dock[] docks=new Dock[DefenseBasin.CREW.length];
    final Plant[] plants=new Plant[DefenseBasin.LOT.length];
    final Shipment[] ships;
    final DefenseControls controls=new DefenseControls();
    int steel=8,parts=2,wave,launched,delay,stopped,sunk,escaped,captured,cleared;
    int horn,cooldown,earnedSteel,earnedParts;
    boolean running,hold;
    Body priority;
    String message="";
    int messageTicks;

    RiverDefense(Game g){
        ships=new Shipment[g.cargo.length-GUNS];
        for(int i=0;i<docks.length;i++)docks[i]=new Dock();
        Body tug=g.tug;tug.x=DefenseBasin.TUG.x;tug.y=DefenseBasin.TUG.y;
        tug.angle=DefenseBasin.HEADING+(float)StrictMath.PI;
        moor(tug);
        DefenseBasin.camera(g);
    }
    private static void moor(Body b){
        b.awaitingPickup=true;b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;
        b.vx=b.vy=b.spin=0;
    }
    int crewCount(){int n=0;for(Dock d:docks)if(d.staffed)n++;return n;}
    int gunCount(){int n=0;for(Battery a:guns)if(a!=null)n++;return n;}
    int plantCount(){int n=0;for(Plant p:plants)if(p!=null)n++;return n;}
    boolean has(int type){for(Plant p:plants)if(p!=null && p.type==type)return true;return false;}
    // The last battery may be sold between waves. Keep enough of the
    // refund to deploy a replacement even after hiring or building.
    private int reserve(int action){return action>=MILL && gunCount()==0?STEEL[JET]:0;}
    boolean afford(int action){return steel>=STEEL[action]+reserve(action) && parts>=PARTS[action];}
    boolean failed(){return escaped>=LIMIT;}
    boolean won(){return cleared==COUNT && !failed();}
    int total(){return WAVES[wave].length();}
    String status(){return "WAVE "+(wave+1)+" / "+COUNT+"    "+captured+" CAPTURED    "+sunk+" SUNK    "+escaped+" ESCAPED";}
    void note(String text){message=text;messageTicks=136;}
    private boolean pay(int action){
        if(!afford(action)){
            if(steel>=STEEL[action] && parts>=PARTS[action])note("Keep "+STEEL[JET]+" steel for your first barge");
            else note("Need "+cost(action));
            return false;
        }
        steel-=STEEL[action];parts-=PARTS[action];return true;
    }
    static String parts(int n){return n+(n==1?" part":" parts");}
    static String reward(int kind){return "+"+LOAD_STEEL[kind]+" steel   +"+parts(LOAD_PARTS[kind]);}
    static String cost(int action){return STEEL[action]+" steel"+(PARTS[action]==0?"":"  "+parts(PARTS[action]));}
    private void credit(int s,int p){steel+=s;parts+=p;earnedSteel+=s;earnedParts+=p;}
    boolean deploy(Game g,int index,int weapon){
        if(guns[index]!=null || weapon!=JET && weapon!=MORTAR || !pay(weapon))return false;
        DefenseBasin.Site at=DefenseBasin.BERTH[index];
        Body b=VehicleCatalog.barge(g.nextId++,0,at.x,at.y,DefenseBasin.HEADING);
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
        steel+=gun.spent(STEEL);parts+=gun.spent(PARTS);
        g.cargo[index].active=false;g.cargo[index]=null;guns[index]=null;return true;
    }
    boolean assign(int index,int from){
        Dock dest=docks[index];if(dest.staffed)return false;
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
        if(running || won() || failed())return false;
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
        float u=DefenseBasin.ENTER,v=DefenseBasin.lane(u,lane);
        Body b=VehicleCatalog.barge(g.nextId++,kind,DefenseBasin.x(u,v),DefenseBasin.y(u,v),DefenseBasin.HEADING);
        b.vx=b.vy=-18;
        ships[free]=new Shipment(b,lane,wave);g.cargo[GUNS+free]=b;
        launched++;delay=INTERVAL[wave]-1;
    }
    /** The autopilot commands velocity and rudder. Physics still integrates the
     * actual hull twice per tick, including drift and contacts in the channel. */
    void pilot(){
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
            float dv=DefenseBasin.lane(u-34,s.lane)-v;
            float dx=DefenseBasin.x(-34,dv),dy=DefenseBasin.y(-34,dv),scale=speed/(Game.MOTION_STEPS*Physics.length(dx,dy));
            b.vx+=(dx*scale-b.vx)*.18f;b.vy+=(dy*scale-b.vy)*.18f;
            float heading=(float)StrictMath.atan2(dy,dx);
            b.spin+=(Physics.angle(heading-b.angle)*5-b.spin)*.16f;
        }
    }
    // For the initial prompt, favour the crane covering the approach side
    // of the most upstream battery, where its first volley will land.
    int suggestedCrew(){
        for(int i=guns.length-1;i>=0;i--)if(guns[i]!=null){
            float u=DefenseBasin.BERTH[i].u+80;
            int best=0;
            for(int j=1;j<docks.length;j++)if(Math.abs(DefenseBasin.PICK[j].u-u)<Math.abs(DefenseBasin.PICK[best].u-u))best=j;
            return best;
        }
        return 1;
    }
    int crane(Body b){
        int best=-1;float distance=CREW_RANGE;
        for(int i=0;i<docks.length;i++){
            if(!docks[i].staffed || docks[i].load!=null)continue;
            float d=DefenseBasin.PICK[i].distance(b);
            if(d<=distance){best=i;distance=d;}
        }
        return best;
    }
    private void damage(Game g,Shipment s,int amount,boolean slow){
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
            sunk++;credit(1,0);g.score+=40;HullDamage.sink(g,b);
            note("Cargo sunk   +1 steel   /   No free crane in range");
        }
    }
    private void unload(Game g){
        for(int i=0;i<docks.length;i++){
            Dock dock=docks[i];if(dock.landed>0)dock.landed--;
            Body b=dock.load;if(b==null)continue;
            b.unloadingTicks++;
            if(b.unloadingTicks==CargoTransfer.LAND){
                int kind=b.berth;credit(LOAD_STEEL[kind],LOAD_PARTS[kind]);
                captured++;g.delivered=captured;g.score+=200;dock.kind=kind;dock.landed=86;
                g.bursts.goal(b.x,b.y);g.haptic(Game.HAPTIC_SUCCESS);g.sounds.complete();
            }
            if(b.unloadingTicks>=Game.UNLOAD_TICKS){
                b.deliveryRecorded=true;b.awaitingPickup=false;dock.load=null;
            }
        }
    }
    private void industry(){
        for(Plant p:plants)if(p!=null){
            if(p.pulse>0)p.pulse--;
            if(!running || stopped>=total() || p.type==POWER)continue;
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
                if(mortar){g.sounds.metalImpact(56);g.abilities.burstLight.burst(gun.tx,gun.ty,16,0xffffaa42);}
                else g.sounds.splash(.35f);
                gun.target=null;
            }
        }
        if(gun.cooldown>0 || gun.flight>0 || hold)return;
        Shipment s=target(from,gun);if(s==null)return;
        Body b=s.hull;boolean jet=gun.weapon==JET;
        gun.target=b;gun.tx=b.x;gun.ty=b.y;gun.flight=gun.travel();
        gun.cooldown=(jet?40:105)*(has(POWER)?3:4)/4;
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
        industry();unload(g);
        boolean busy=traffic(g);
        if(!running || failed())return;
        if(horn>0)horn--;if(cooldown>0)cooldown--;
        dispatch(g);
        for(int i=0;i<guns.length;i++)if(guns[i]!=null)fire(g,i);
        if(stopped==total() && !busy){
            running=hold=false;cleared++;controls.clear();horn=0;priority=null;messageTicks=0;
            for(Battery gun:guns)if(gun!=null){gun.target=null;gun.flight=gun.hit=0;}
            g.score+=300+plantCount()*100;g.haptic(Game.HAPTIC_SUCCESS);g.sounds.complete();
            if(!won())wave++;
        }
    }
}
