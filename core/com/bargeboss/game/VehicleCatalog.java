package com.bargeboss.game;

/** Shared vehicle inventory and the only production entry point to model providers. */
public final class VehicleCatalog {
    public enum Family { CONSTRUCTION, BOAT_LIFT, CRANE, PAINTED_VESSEL, MARINA_VESSEL, PARKED_SCENERY, FLOATING_EQUIPMENT }
    public static final class Entry {
        public final String id,label,provider;
        public final Family family;
        public final int variant,atlas;
        private Entry(String id,String label,Family family,int variant,int atlas,String provider){this.id=id;this.label=label;this.family=family;this.variant=variant;this.atlas=atlas;this.provider=provider;}
    }
    public static final Entry DUMP=entry("dump-truck","Dump truck",Family.CONSTRUCTION,0,-1,"ConstructionModels"),
        EXCAVATOR=entry("excavator","Tracked excavator",Family.CONSTRUCTION,1,-1,"ConstructionModels"),
        LOADER=entry("front-loader","Front loader",Family.CONSTRUCTION,2,-1,"ConstructionModels"),
        TANKER=entry("tanker-truck","Tanker truck",Family.CONSTRUCTION,3,-1,"ConstructionModels"),
        BOAT_LIFT=entry("boat-travel-lift","Mobile boat lift",Family.BOAT_LIFT,0,-1,"BoatLiftModel"),
        CARGO_CRANE=entry("cargo-crane","Harbor cargo crane",Family.CRANE,0,-1,"HarborCrane"),
        BOAT_HOIST=entry("boat-hoist","Stationary boat hoist",Family.CRANE,1,-1,"HarborCrane"),
        TUG=entry("tug","Long harbor tug",Family.PAINTED_VESSEL,0,SpriteAtlas.TUG,"TugArt"),
        SHORT_TUG=entry("short-tug","Short harbor tug",Family.PAINTED_VESSEL,2,SpriteAtlas.SHORT_TUG,"TugArt"),
        TEACHER=entry("instructor-tug","Instructor tug",Family.PAINTED_VESSEL,1,SpriteAtlas.TEACHER_TUG,"TugArt"),
        BARGE=entry("barge","Cargo barge",Family.PAINTED_VESSEL,0,SpriteAtlas.BARGE,"BargeArt"),
        YACHT=entry("yacht","Yacht",Family.PAINTED_VESSEL,0,SpriteAtlas.YACHT,"YachtArt"),
        MOTOR_LAUNCH=marina("motor-launch","Motor launch",0,"HarborBoatModel"),
        CABIN_CRUISER=marina("cabin-cruiser","Cabin cruiser",1,"HarborBoatModel"),
        FLYBRIDGE=marina("flybridge-cruiser","Flybridge cruiser",2,"HarborBoatModel"),
        SAILBOAT=marina("sailboat","Sailboat",3,"HarborBoatModel"),
        SAILBOAT_LONG=marina("sailboat-long","Long sailboat",4,"HarborBoatModel"),
        SAILBOAT_TALL=marina("sailboat-tall","Tall-mast sailboat",5,"HarborBoatModel"),
        RACER=marina("offshore-racer","Offshore racing boat",6,"RacingBoatArt"),
        POLICE=marina("police-m3","Police M3 boat",7,"PoliceBoatModel"),
        SALVAGE_BARGE=entry("salvage-barge","Powered salvage barge",Family.PAINTED_VESSEL,3,SpriteAtlas.BARGE,"BargeEquipment"),
        SALVAGE_SLED=entry("salvage-sled","Floating salvage tray",Family.FLOATING_EQUIPMENT,1,-1,"SalvageSledVehicleModel"),
        SWEEP_BOOM=entry("sweep-boom","Floating recovery boom",Family.FLOATING_EQUIPMENT,0,-1,"SweepBoomVehicleModel"),
        PARKED_TRUCK=entry("parked-shore-truck","Parked shore truck",Family.PARKED_SCENERY,0,SpriteAtlas.SHORE_TRUCKS,"CalumetArt");
    private static final Entry[] ALL={DUMP,EXCAVATOR,LOADER,TANKER,BOAT_LIFT,CARGO_CRANE,BOAT_HOIST,TUG,SHORT_TUG,TEACHER,BARGE,YACHT,MOTOR_LAUNCH,CABIN_CRUISER,FLYBRIDGE,SAILBOAT,SAILBOAT_LONG,SAILBOAT_TALL,RACER,POLICE,PARKED_TRUCK,SWEEP_BOOM,SALVAGE_BARGE,SALVAGE_SLED};
    private static Entry entry(String id,String label,Family family,int variant,int atlas,String provider){return new Entry(id,label,family,variant,atlas,provider);}
    private static Entry marina(String id,String label,int variant,String provider){return entry(id,label,Family.MARINA_VESSEL,variant,SpriteAtlas.MOORED_BOATS,provider);}
    /** Hull construction controls collision Foley; paint and cargo do not change it. */
    static ContactMaterial contactMaterial(Body body){
        if(body.hullKind==POLICE.variant)return ContactMaterial.METAL;
        if(body.hullKind>=0 || body.yacht || body.cruiser || body.racing)return ContactMaterial.FIBERGLASS;
        return ContactMaterial.METAL;
    }
    public static Entry[] entries(){return ALL.clone();}
    public static Entry get(String id){for(Entry e:ALL)if(e.id.equals(id))return e;throw new IllegalArgumentException("Unknown vehicle: "+id);}
    public static Entry construction(int kind){for(Entry e:ALL)if(e.family==Family.CONSTRUCTION && e.variant==kind)return e;throw new IllegalArgumentException("Unknown construction vehicle");}
    public static Entry marina(int kind){for(Entry e:ALL)if(e.family==Family.MARINA_VESSEL && e.variant==kind)return e;throw new IllegalArgumentException("Unknown marina vessel");}
    private static void require(Entry e,Family family){if(e==null || e.family!=family || get(e.id)!=e)throw new IllegalArgumentException("Vehicle factory/family mismatch");}
    public static EquipmentRig equipment(Entry e){return equipment(e,GroundArt.LAND_RISE);}
    public static EquipmentRig equipment(Entry e,float groundRise){require(e,Family.CONSTRUCTION);if(!Float.isFinite(groundRise))throw new IllegalArgumentException("Invalid ground height");EquipmentRig rig=ConstructionModels.rig(e.variant);rig.vehicle=e;for(EquipmentRig.Part part:rig.parts)part.groundRise=groundRise;return rig;}
    static HarborBoatModel marinaModel(int kind){Entry e=marina(kind);if(kind>=6)throw new IllegalArgumentException("Painted boat has no live marina kit");HarborBoatModel.prepare();return HarborBoatModel.get(e.variant);}
    public static int hullAtlas(Game g,Body body,boolean tug){return (body==g.teacherBoat() || body.rivalTug?TEACHER:body.yacht?YACHT:tug?(body.longTug?TUG:SHORT_TUG):BARGE).atlas;}
    static ArticulatedModel cargoCrane(float x,float y,float heading,float reach){return HarborCrane.cargo(x,y,heading,reach);}
    static ArticulatedModel boatHoist(float x,float y,float rise,float heading){return HarborCrane.build(x,y,rise,heading);}
    // Placements are prepared at level entry; eight immutable definitions bound retained geometry.
    private static final BoatLiftModel[] LIFTS=new BoatLiftModel[8];private static int nextLift;
    static synchronized BoatLiftModel boatLiftModel(float x,float y,float rise,float scale,float heading){
        for(BoatLiftModel m:LIFTS)if(m!=null && m.X==x && m.Y==y && m.rise==rise && m.SCALE==scale && m.heading==heading)return m;
        BoatLiftModel model=new BoatLiftModel(x,y,rise,scale,heading);LIFTS[nextLift]=model;nextLift=(nextLift+1)%LIFTS.length;return model;
    }
    public static BoatLiftModel.Rig boatLift(float x,float y,float rise,float scale,float heading){return boatLiftModel(x,y,rise,scale,heading).create();}
    static Body titleTug(int choice){return new Body(0,-1,300,300,TitleView.HEADING,false,false,false,choice==1);}
    public static Body playerTug(GameSettings settings,float x,float y,float angle){return new Body(0,-1,x,y,angle,false,false,false,settings.tugChoice()==1);}
    /** The standard painted cargo hull, including its existing equipment decks. */
    static Body barge(int id,int cargo,float x,float y,float angle){
        if(cargo<0 || cargo>=Game.CARGO_NAMES.length)throw new IllegalArgumentException("Unknown cargo family");
        return new Body(id,cargo,x,y,angle);
    }
    static Body salvageBarge(float x,float y,float angle){
        Body b=new Body(0,0,x,y,angle,false,false,false,false);
        b.ability=BargeAbilities.FIRE;
        return b;
    }
    static Body salvageSled(int id,int kind,float x,float y,float angle){
        return new SalvageSledVehicleModel(id,kind,x,y,angle).body;
    }
    static int tugAtlas(Body b){return b.longTug?SpriteAtlas.TUG:SpriteAtlas.SHORT_TUG;}
    /** Service actors retain the compact footprint required by their authored routes. */
    public static Body serviceTug(float x,float y,float angle){return new Body(0,-1,x,y,angle,false,false,false,false);}
    /** Barge Brawl rival: the registered instructor-tug paint on a short tug hull. */
    static Body rivalTug(int id,float x,float y,float angle){return new Body(id,-1,x,y,angle,false,false,false,false,true);}
    static SweepBoomVehicleModel sweepBoom(int id,float x,float y,float angle){return new SweepBoomVehicleModel(id,x,y,angle);}
    private VehicleCatalog(){}
}
