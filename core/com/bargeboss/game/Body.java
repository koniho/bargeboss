package com.bargeboss.game;

/** Three overlapping collision discs approximate an oriented hull and transfer torque. */
public final class Body implements Watercraft {
    public final int id, berth;
    /** Stable stage berth and job assignment; cargo family stays in berth. */
    public int destination=-1,voyageJob=-1;
    public final boolean yacht,cruiser,racing,longTug;
    /** Barge Brawl rival: a short tug hull with its own id, so it can lead towlines. */
    public final boolean rivalTug;
    public final float mass, half, radius, inertia;
    public float x, y, vx, vy, angle, spin, age, dockTime;
    public int ability,abilityTicks,abilityCooldown,abilityLaunches;
    public float abilityAim;
    boolean automaticAim;
    SalvageSledVehicleModel sled;
    public int unloadingTicks,lineSnapTicks,tieBurstTicks;
    public int mooringTicks;
    public float mooringX,mooringY,mooringAngle;
    public float engineLoad;
    float smokeCredit;
    public float heave,heaveVelocity;
    /** Full-ahead speed this hull is commanded to right now, boosts included. Visual effects only (boost chevrons). */
    public float cruise;
    FloatingPose floatingPose;
    float wakeHeave;
    public int wakeKickTicks,wakeCooldown,wakeTrailTicks;
    /** Mission-authored displacement multiplier; ordinary vessels retain their existing wake. */
    public float wakeScale=1;
    public boolean floatingInitialized;
    public float tiedX,tiedY,tiedAngle;
    public boolean active = true, lineAttached, awaitingPickup, deliveryRecorded;
    /** Non-player hull health (0..100) and sinking state; see HullDamage. The tug uses Game.hull. */
    public int health=100,healthBefore=100,damagedTick=-1000,sinkTicks;
    public boolean sunk;
    /** Live harbor traffic (not mission cargo) and the moored-boat hull kind it is drawn as (-1: by role). */
    public boolean traffic;public int hullKind=-1;
    /** Height a travel-lift job is hoisting this hull to (0: afloat); see MontroseHaulout.vesselRise. */
    public float liftRise;
    /** Loud custom paint (ARGB, 0 = factory finish): CruiserView floods the hull with this colour. */
    public int neon;
    public Body(int id, int berth, float x, float y, float angle) {
        this(id,berth,x,y,angle,false);
    }
    public Body(int id,int berth,float x,float y,float angle,boolean yacht) {
        this(id,berth,x,y,angle,yacht,false);
    }
    public Body(int id,int berth,float x,float y,float angle,boolean yacht,boolean cruiser) {
        this(id,berth,x,y,angle,yacht,cruiser,false);
    }
    public Body(int id,int berth,float x,float y,float angle,boolean yacht,boolean cruiser,boolean racing) {
        this(id,berth,x,y,angle,yacht,cruiser,racing,true);
    }
    Body(int id,int berth,float x,float y,float angle,boolean yacht,boolean cruiser,boolean racing,boolean longTug) {
        this(id,berth,x,y,angle,yacht,cruiser,racing,longTug,false);
    }
    Body(int id,int berth,float x,float y,float angle,boolean yacht,boolean cruiser,boolean racing,boolean longTug,boolean rivalTug) {
        this.longTug=longTug;this.yacht=yacht;this.cruiser=cruiser;this.racing=racing;this.rivalTug=rivalTug;
        boolean tugHull=id==0 && berth<0 || rivalTug;
        this.id = id; this.berth = berth; this.x = x; this.y = y; this.angle = angle;
        mass = racing?3.8f:cruiser?2.5f:yacht?6.5f:berth>=0?5f:tugHull?2f:4f;
        half = racing?18:cruiser?11:yacht?40:tugHull ? (longTug?TugArt.PLAYER_LENGTH*.5f-15:12.5f) : 21.25f;
        radius = racing?7:cruiser?8:yacht?15:tugHull ? 15f : 17.5f;
        inertia = mass * (half * half + radius * radius) * .8f;
    }
    public float speed() { return (float) StrictMath.sqrt(vx * vx + vy * vy); }
    public float waterX(){return x;}
    public float waterY(){return y;}
    public float discX(int i) { return x + (i - 1) * half * (float) StrictMath.cos(angle); }
    public float discY(int i) { return y + (i - 1) * half * (float) StrictMath.sin(angle); }
    public boolean hit(float px, float py, float padding) {
        for (int i = 0; i < 3; i++) {
            float dx = px - discX(i), dy = py - discY(i);
            if (dx * dx + dy * dy < (radius + padding) * (radius + padding)) return true;
        }
        return false;
    }
}
