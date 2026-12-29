package com.bargeboss.game;

/** Bank structures are per-run game objects. A raider has to survive its
 * visible wind-up before the shell can leave the deck. Lost salvage also
 * funds a heavy round from the enemy depot. */
final class DefenseDamage {
    static final int FULL=2,FALL=60,AIR=61,AIM=308;
    final int[] hp,flash;
    final DefenseYard yard;
    int target=-1,ticks,power,raids,destroyed;
    float fromX,fromY;
    Body shooter;

    DefenseDamage(DefenseYard yard){
        this.yard=yard;hp=new int[yard.hands];flash=new int[hp.length];
        java.util.Arrays.fill(hp,FULL);
    }
    private boolean valid(RiverDefense d,int i){
        if(i<0 || hp[i]==0)return false;
        if(i<yard.pads)return true;
        if(i<yard.towers)return d.plants[i-yard.pads]!=null;
        // A working lift finishes safely. Keep one recovery rig available.
        RiverDefense.Dock dock=d.docks[i-yard.towers];
        if(!dock.staffed || dock.load!=null)return false;
        for(int k=0;k<d.docks.length;k++)if(d.docks[k]!=dock && d.docks[k].staffed && d.craneReady(k))return true;
        return false;
    }
    private int nearest(RiverDefense d,int lo,int hi,float x,float y){
        int best=-1;float min=Float.MAX_VALUE;
        for(int i=lo;i<hi;i++)if(valid(d,i)){
            DefenseBasin.Site at=yard.site(i);
            // Raid scenery within the patrol, away from the off-board extension.
            // These world bounds keep the same targets on tablets and phones.
            if(i<yard.pads && (at.u<0 || at.u>1000 || at.v< -325 || at.v>340))continue;
            float dist=Physics.length(x-at.x,y-at.y);
            if(dist<min){min=dist;best=i;}
        }
        return best;
    }
    private int choose(RiverDefense d,boolean industrial,float x,float y){
        int choice=industrial?nearest(d,yard.pads,hp.length,x,y):-1;
        return choice>=0?choice:nearest(d,0,yard.pads,x,y);
    }
    void target(RiverDefense d,Body b){
        if(target>=0)return;
        float u=780-(raids/2%3)*281,v=d.basin.center(u);
        int i=choose(d,d.wave>0 && raids%3!=0,DefenseBasin.x(u,v),DefenseBasin.y(u,v));
        if(i<0)return;
        raids++;target=i;shooter=b;power=1;ticks=AIM+AIR;
        d.note("Red sights! Sink the marked ship to stop its shot");
    }
    void counterfire(RiverDefense d,float x,float y){
        int i=choose(d,true,x,y);
        if(i<0)return;
        // A stolen load buys a heavy shell, even if the gunboat was intercepted.
        if(target>=0){queued++;return;}
        target=i;power=2;fromX=x;fromY=y;ticks=AIR;
    }
    private int queued;
    void step(Game g){
        RiverDefense d=g.defense;
        for(int i=0;i<flash.length;i++)if(flash[i]>0)flash[i]--;
        if(target<0 && queued>0){
            queued--;float u=DefenseBasin.ENTER,v=d.basin.center(u);
            counterfire(d,DefenseBasin.x(u,v),DefenseBasin.y(u,v));
        }
        if(target<0)return;
        if(shooter!=null){
            if(!d.inbound(shooter)){target=-1;shooter=null;ticks=0;return;}
            fromX=shooter.x;fromY=shooter.y;
        }
        if(--ticks==AIR){shooter=null;g.sounds.firework();}
        if(ticks==0){strike(g,target,power);target=-1;}
    }
    boolean busy(){return target>=0 || queued>0;}
    void strike(Game g,int i,int damage){
        RiverDefense d=g.defense;
        if(!valid(d,i))return;
        hp[i]=Math.max(0,hp[i]-damage);flash[i]=FALL;
        DefenseBasin.Site a=yard.site(i);
        if(hp[i]==0)destroyed++;
        for(int k=-1;k<=1;k++)g.smoke.shore(a.x+9*k,a.y-5*k,35,1);
        g.abilities.burstLight.burst(a.x,a.y,34,0xffff7f30);
        g.sounds.metalImpact(80);g.haptic(Game.HAPTIC_IMPACT);
        g.splashes.shake.hit(hp[i]==0?.8f:.4f,a.x-g.tug.x,a.y-g.tug.y,true);
        if(i>=yard.pads){
            String kind=i<yard.towers?RiverDefense.NAMES[d.plants[i-yard.pads].type]:"CRANE";
            d.note(kind+(hp[i]==0?" destroyed! Tap the ruins to rebuild":" hit! Tap to repair"));
        }
    }
    void debris(Game g,Painter p,int i,DefenseBasin.Site a,float rise){
        float t=1-flash[i]/(float)FALL;
        if(t<.4f){
            RiverCamera c=g.layout.camera;
            p.material(a.screenX(c),a.screenY(c)-(rise+15)*c.scale,118*c.scale,0,0,118*c.scale,
                    ArcadeFx.BURST,10,t/.4f,0xffff9538);
        }
        if(hp[i]>0)return;
        // Bent truss members retain length as they arc outward and turn.
        for(int j=0;j<4;j++){
            float yaw=j*1.5707963f+.38f;
            float x=a.x+(float)StrictMath.cos(yaw)*(12+18*t),y=a.y+(float)StrictMath.sin(yaw)*(12+18*t);
            float z=18+(1-t)*(24+90*t);
            DefenseIndustry.kit(DefenseIndustry.BEAM,2).draw(g,p,x,y,rise+z*ArticulatedModel.Z_SCALE,yaw,.63f+t*4.1f,t*6);
        }
    }
}
