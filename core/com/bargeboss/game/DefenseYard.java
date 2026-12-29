package com.bargeboss.game;

import java.util.ArrayList;
import static com.bargeboss.game.DefenseIndustry.*;
import static com.bargeboss.game.DefenseBasin.Site;

/** Fixed survey placements only. Per-run damage and factory choices live in RiverDefense. */
final class DefenseYard {
    private final DefenseBasin basin;
    private final Site[] works,lamps;
    private final int[] shapes;
    final int pads,towers,hands;
    private final int lampBase;
    private final float[][] cap;
    private static final int[][] BEND={
        {-192,-270,TANKS},{-96,-193,BOILER},{-5,-337,SHOP},
        {297,-378,PIPES},{404,-293,SMELTER},{514,-301,BOILER},{623,-302,PIPES},{732,-304,TANKS},
        {1082,-382,PIPES},{1176,-281,BOILER},
        {-132,384,PIPES},{-34,356,TANKS},{23,276,PIPES},{112,322,BOILER},{207,342,SMELTER},
        {305,318,TANKS},{388,430,PIPES},{510,468,BOILER},{664,449,PIPES},{741,416,SHOP},
        {815,330,BOILER},{921,375,PIPES},{1043,343,TANKS},{1113,280,SMELTER},{1194,403,BOILER}
    };
    private static final int[][] CUT={
        {-171,-275,SHOP},{-78,-155,TANKS},{-45,-299,SMELTER},{40,-326,BOILER},
        {237,-237,POWER},{325,-320,PIPES},{746,-366,TANKS},{863,-353,BOILER},{984,-315,PIPES},
        {1105,-283,SMELTER},{1202,-311,SHOP},
        {-49,422,TANKS},{75,447,BOILER},{198,413,PIPES},{289,325,TANKS},{382,298,SMELTER},
        {452,354,BOILER},{562,345,PIPES},{668,338,SHOP},{736,281,TANKS},
        {805,382,PIPES},{938,437,BOILER},{1152,392,PIPES}
    };
    DefenseYard(DefenseBasin basin){
        this.basin=basin;
        int[][] sites=basin.variant==DefenseBasin.MILL?BEND:CUT;
        pads=sites.length;towers=pads+basin.lots.length;hands=towers+basin.cranes.length;
        works=new Site[hands];shapes=new int[pads];
        for(int i=0;i<pads;i++){
            works[i]=new Site(sites[i][0],sites[i][1]);shapes[i]=sites[i][2];
        }
        System.arraycopy(basin.lots,0,works,pads,basin.lots.length);
        System.arraycopy(basin.cranes,0,works,towers,basin.cranes.length);
        lampBase=hands+2*basin.crew.length;
        ArrayList<Site> points=new ArrayList<Site>();
        for(int side=-1;side<=1;side+=2)for(int u=-184;u<1200;u+=96){
            Site a=new Site(u,basin.shore(u,side)+side*15);boolean free=true;
            for(Site k:basin.crew)if(Physics.length(k.u-a.u,k.v-a.v)<61)free=false;
            if(free)points.add(a);
        }
        lamps=points.toArray(new Site[points.size()]);
        cap=new float[2*(basin.coast().length/4-1)][];
        int j=0;
        for(int side=-1;side<=1;side+=2)for(int u=-400;u<1400;u+=50){
            float a=basin.shore(u,side),b=basin.shore(u+50,side);
            cap[j++]=new float[]{u,a,u+50,b,side};
        }
    }
    static SurveyGround terrain(HarborPolygonGeometry water){
        return new SurveyGround(water,112,new SurveyGround.Style(){
            public int cover(float x,float y){return 0;}
            public int color(int kind){return 0xff344350;}
            public int material(int kind){return SurfaceMaterial.CONCRETE;}
            public float wetness(int kind){return .24f;}
            public int wallColor(float high){return 0xff455663;}
        },new float[0][],new int[0],new float[0][][],new int[0]);
    }
    void prepare(){DefenseIndustry.prepare();}
    int count(){return lampBase+lamps.length;}
    Site site(int i){
        if(i>=lampBase)return lamps[i-lampBase];
        return i<hands?works[i]:basin.crew[(i-hands)/2];
    }
    private int type(Game g,int i){
        if(i>=lampBase)return LAMP;
        if(i>=hands)return -1;
        if(i>=towers)return g.defense.structures.hp[i]==0?RUIN:-1;
        if(i<pads)return shapes[i];
        RiverDefense.Plant plant=g.defense.plants[i-pads];
        return plant==null?-1:plant.type-RiverDefense.MILL;
    }
    float depth(Game g,int i){return site(i).screenY(g.layout.camera);}
    boolean box(Game g,int i,float[] out){
        RiverCamera c=g.layout.camera;Site a=site(i);
        float x=a.screenX(c),y=a.screenY(c)-g.landRise(a.x,a.y)*c.scale;
        float w=(i>=lampBase?20:i>=hands?35:100)*c.scale;
        out[0]=x-w;out[1]=y-(i>=hands?54:210)*c.scale;
        out[2]=x+w;out[3]=y+57*c.scale;return true;
    }
    void draw(Game g,Painter p,int i){
        Site a=site(i);RiverCamera c=g.layout.camera;
        float u=a.screenX(c),v=a.screenY(c),sc=c.scale;
        if(u< -100*sc || u>g.layout.width+100*sc || v< -48*sc || v>g.layout.height+235*sc)return;
        if(i>=hands && i<lampBase){
            int dock=(i-hands)/2,side=(i-hands)%2==0?-1:1;
            RiverDefense.Dock d=g.defense.docks[dock];if(!d.staffed || !g.defense.craneReady(dock))return;
            float x=a.x+side*16*RiverCamera.Q,y=a.y+side*16*RiverCamera.Q;
            float swing=(float)StrictMath.sin(g.visualTicks*(d.load==null?.04:.14)+side);
            DockWorkers.dockhand(g,p,x,y,g.landRise(x,y),d.load==null?.25f+.1f*swing:1.7f+.55f*swing,.18f*swing);
            return;
        }
        int type=type(g,i);if(type<0)return;
        int hp=i<hands?g.defense.structures.hp[i]:2;
        float rise=g.landRise(a.x,a.y);
        Kit model=kit(type,hp);
        if(type==LAMP)p.material(u,v-rise*sc,73*sc,0,0,37*sc,EffectMaterial.GLOW,0,1,0x65ffab44);
        p.beginSurfaceBatch();
        try{model.draw(g,p,a.x,a.y,rise,0,0,0);}finally{p.endSurfaceBatch();}
        for(Outlet o:model.outlets){
            float x=c.screenX(a.x+o.x,a.y+o.y),y=c.screenY(a.x+o.x,a.y+o.y)-(rise+o.z*ArticulatedModel.Z_SCALE)*sc;
            float phase=i*1.97f+o.x*.05f;
            if(o.color==0)SceneryEffects.smoke(p,x,y,o.r*sc,sc,hp==1?1:.72f,g.visualTicks,phase,true);
            else SceneryEffects.compactGlow(p,x,y,o.r*sc,o.color,1,g.visualTicks,phase);
        }
        if(i<hands && g.defense.structures.flash[i]>0)g.defense.structures.debris(g,p,i,a,rise);
    }
    void lights(Game g,SceneryLighting out){
        for(int i=0;i<count();i++){
            int type=type(g,i);if(type<0)continue;
            Site a=site(i);float z=g.landRise(a.x,a.y)/ArticulatedModel.Z_SCALE;
            for(Outlet o:kit(type,i<hands?g.defense.structures.hp[i]:2).outlets)if(o.color!=0)
                out.add(a.x+o.x+o.nx*5,a.y+o.y+o.ny*5,z+o.z+o.nz,50+o.r*8,.27f*o.r,o.color);
        }
        for(int i=0;i<basin.crew.length;i++){
            Site a=basin.crew[i];if(g.defense.craneReady(i))
                out.add(a.x,a.y,(g.landRise(a.x,a.y)+31)/ArticulatedModel.Z_SCALE,95,g.defense.docks[i].staffed?.75f:.22f,0xffffc679);
        }
    }
    private static void stripe(Painter p,RiverCamera c,float u,float v,float a,float b,float rise,float w,int color){
        p.line(c.screenX(DefenseBasin.x(u,v),DefenseBasin.y(u,v)),c.screenY(DefenseBasin.x(u,v),DefenseBasin.y(u,v))-rise*c.scale,
               c.screenX(DefenseBasin.x(a,b),DefenseBasin.y(a,b)),c.screenY(DefenseBasin.x(a,b),DefenseBasin.y(a,b))-rise*c.scale,w*c.scale,color);
    }
    /** Projected railbed and quay coping on the actual bank vertices. Ties do not extend into the water. */
    private void rails(Game g,Painter p){
        RiverCamera c=g.layout.camera;
        for(float[] section:cap){
            float u=section[0],v=section[1],uu=section[2],vv=section[3],s=section[4];
            float h=g.landRise(DefenseBasin.x(u,v),DefenseBasin.y(u,v));
            stripe(p,c,u,v+4*s,uu,vv+4*s,h,5,0xff45515a);
            stripe(p,c,u,v+10*s,uu,vv+10*s,h,1.4f,0xff182530);
            stripe(p,c,u,v+31*s,uu,vv+31*s,h,15,0x8a0b111a);
            for(int i=0;i<4;i++){
                float t=(i+.5f)/4,x=u+(uu-u)*t,y=v+(vv-v)*t;
                stripe(p,c,x,y+20*s,x,y+42*s,h,3.7f,0xff202730);
            }
            for(int k=25;k<=38;k+=13)stripe(p,c,u,v+s*k,uu,vv+s*k,h,1.5f,0xff596472);
            stripe(p,c,u,v+4*s,u+5,v+(vv-v)*.1f+4*s,h,3,0xffb18a4a);
        }
    }
    private static void foundation(Painter p,float x,float y,float w,float h,int ink){
        p.convexQuad(x-w,y,x,y-h,x+w,y,x,y+h,ink);
    }
    void ground(Game g,Painter p){
        RiverCamera c=g.layout.camera;float sc=c.scale;
        rails(g,p);
        for(int i=0;i<hands;i++){
            Site a=site(i);float rise=g.landRise(a.x,a.y),x=a.screenX(c),y=a.screenY(c)-rise*sc;
            int hp=g.defense.structures.hp[i];boolean crane=i>=towers;
            if(type(g,i)>=0 || crane){
                float h=hp==0?15:crane?60:36;
                LightingProfile light=g.lighting();
                float sx=-light.sunX*h,sy=-light.sunY*h;
                float dx=(sx+sy)*RiverCamera.Q*sc,dy=(sy-sx)*RiverCamera.Q*RiverCamera.DEPTH*sc;
                float r=(crane?34:48)*sc;
                foundation(p,x+dx,y+dy,r,r*.6f,SoftCue.alpha(0x5306111a,light.shadowStrength));
                foundation(p,x,y,r+2*sc,r*.63f,0x8005131f);
            }
            if(i<pads)continue;
            if(crane){
                p.rect(x-24*sc,y-15*sc,48*sc,30*sc,0xff131c26);p.rect(x-22*sc,y-14*sc,44*sc,26*sc,0xff3d4b52);
                for(int j=-2;j<=2;j++)p.line(x+(j*8-3)*sc,y+12*sc,x+j*8*sc,y+8*sc,3*sc,0xffbf8734);
            }else{
                foundation(p,x,y,57*sc,33*sc,0xff101b26);foundation(p,x,y,53*sc,30*sc,0xff36485a);
                for(int side=-1;side<=1;side+=2)for(int k=0;k<4;k++){
                    float u=x+side*(22+k*6)*sc,v=y+(18-k*3)*sc;
                    p.line(u,v,u+side*4*sc,v-6*sc,3*sc,0xffbc913a);
                }
            }
        }
    }
}
