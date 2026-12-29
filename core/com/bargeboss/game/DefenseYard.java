package com.bargeboss.game;

import static com.bargeboss.game.DefenseBasin.*;

/** Survey landmarks for the industrial reach. The three pads share the same
 * factory registration, shadow, lighting and stack animation as the workyard.
 * Ground cuts, vessel depth and crane parts stay in the normal survey pipeline. */
final class DefenseYard {
    private DefenseYard(){}
    // Same cutouts and shore heights as the voyage, with poured concrete
    // instead of the survey's grass and soil cover on this terminal.
    static final SurveyGround TERRAIN=new SurveyGround(CalumetWaterGeometry.geometry(),CalumetSurveyData.CELL,
            new SurveyGround.Style(){
                public int cover(float x,float y){return 0;}
                public int color(int kind){return 0xff253545;}
                public int material(int kind){return SurfaceMaterial.CONCRETE;}
                public float wetness(int kind){return .28f;}
                public int wallColor(float high){return 0xff344654;}
            },new float[0][],new int[0],new float[0][][],new int[0]);

    private static final int[] FACTORIES={4,5,6};
    // Permanent plants, set back from the shipping channel and playable pads.
    private static final int[] CELLS={1,7,3,8,0,2,7,11,10,7,12,13,14,11,8,7,10};
    private static final Site[] FIXED={
        new Site(1180,-53),new Site(1340,110),new Site(1695,179),
        new Site(1980,145),new Site(2350,221),new Site(2525,249),
        new Site(1190,812),new Site(1344,819),new Site(1480,818),
        new Site(1650,893),new Site(1828,892),new Site(1980,849),
        new Site(2140,816),new Site(2300,806),
        new Site(1520,131),new Site(1849,167),new Site(2188,137)
    };
    static final int PADS=FIXED.length,HANDS=PADS+LOT.length,COUNT=HANDS+CREW.length*2;
    private static Site at(int i){return i<PADS?FIXED[i]:i<HANDS?LOT[i-PADS]:CREW[(i-HANDS)/2];}
    private static int cell(Game g,int i){
        if(i<PADS)return CELLS[i];
        RiverDefense.Plant plant=g.defense.plants[i-PADS];
        return plant==null?-1:FACTORIES[plant.type-RiverDefense.MILL];
    }
    static float depth(Game g,int i){return at(i).screenY(g.layout.camera);}
    static boolean box(Game g,int i,float[] out){
        RiverCamera c=g.layout.camera;Site a=at(i);
        int cell=i<HANDS?cell(g,i):-1;
        float s=cell<0?52:FactoryArt.size(cell),x=a.screenX(c),y=depth(g,i)-g.landRise(a.x,a.y)*c.scale;
        out[0]=x-s*c.scale;out[1]=y-(s+96)*c.scale;
        out[2]=x+s*c.scale;out[3]=y+s*c.scale;return true;
    }
    static void draw(Game g,Painter p,int i){
        Site a=at(i);
        if(i<HANDS){
            int f=cell(g,i);
            if(f>=0)FactoryArt.draw(g,p,f,a.x,a.y);
            return;
        }
        int dock=(i-HANDS)/2,side=i%2==0?-1:1;
        RiverDefense.Dock d=g.defense.docks[dock];if(!d.staffed)return;
        float x=a.x+side*16*RiverCamera.Q,y=a.y+side*16*RiverCamera.Q;
        float swing=(float)StrictMath.sin(g.visualTicks*(d.load==null?.04:.14)+side);
        DockWorkers.dockhand(g,p,x,y,g.landRise(x,y),d.load==null?.25f+.1f*swing:1.7f+.55f*swing,.18f*swing);
    }
    static void lights(Game g,SceneryLighting out){
        for(int i=0;i<CREW.length;i++){
            Site a=CREW[i];
            float power=g.defense.docks[i].staffed?.8f:.24f;
            out.add(a.x,a.y,(g.landRise(a.x,a.y)+31)/ArticulatedModel.Z_SCALE,110,power,0xffffc679);
        }
    }
    // Rail siding on the foreground bank, following the shoulder of the bend.
    private static final Site[] TRACK={new Site(1070,735),new Site(1440,735),new Site(1650,814),
            new Site(1780,817),new Site(1960,708),new Site(2550,708)};
    private static final Site[] LIGHTS={
        new Site(1358,192),new Site(1538,350),new Site(1680,395),new Site(1845,394),
        new Site(1994,354),new Site(2148,350),new Site(2280,336),
        new Site(1440,698),new Site(1590,753),new Site(1890,695),new Site(2080,691),new Site(2270,692)
    };
    private static void rails(Game g,Painter p){
        RiverCamera c=g.layout.camera;
        float h=GroundArt.LAND_RISE*c.scale;
        for(int i=1;i<TRACK.length;i++){
            Site a=TRACK[i-1],b=TRACK[i];
            float x=a.screenX(c),y=a.screenY(c)-h,xx=b.screenX(c),yy=b.screenY(c)-h;
            float s=c.scale;
            p.line(x,y,xx,yy,18*s,0x70071220);
            int n=Math.round((b.u-a.u)/13);
            for(int j=0;j<n;j++){
                float t=(j+.5f)/n,u=x+(xx-x)*t,v=y+(yy-y)*t;
                p.line(u,v-7*s,u,v+7*s,4*s,0xff18212c);
            }
            for(int side=-1;side<=1;side+=2){
                float d=side*4.6f*s;
                p.line(x,y+d+s,xx,yy+d+s,3*s,0xff141e26);
                p.line(x,y+d,xx,yy+d,1.5f*s,0xff556170);
            }
        }
    }
    private static void apron(Game g,Painter p){
        RiverCamera c=g.layout.camera;float s=c.scale;
        for(Site a:CRANE){
            float x=a.screenX(c),y=a.screenY(c)-g.landRise(a.x,a.y)*s;
            p.rect(x-24*s,y-15*s,48*s,30*s,0xff131c26);
            p.rect(x-22*s,y-14*s,44*s,26*s,0xff3d4b52);
            for(int j=-2;j<=2;j++)p.line(x+(j*8-3)*s,y+12*s,x+j*8*s,y+8*s,3*s,0xffbf8734);
        }
        for(Site a:LIGHTS){
            float x=a.screenX(c),y=a.screenY(c)-g.landRise(a.x,a.y)*s;
            p.material(x,y,78*s,0,0,40*s,EffectMaterial.GLOW,0,1,0x71ffc063);
            p.line(x,y,x,y-13*s,4*s,0xff0f1823);
            p.line(x-2*s,y-3*s,x-2*s,y-11*s,s,0xffdb9e45);
            p.circle(x,y-13*s,2.4f*s,0xffffe7b2);
            SceneryEffects.compactGlow(p,x,y-13*s,2.4f*s,0xffffb453,1,g.visualTicks,a.u);
        }
    }
    static void ground(Game g,Painter p){
        rails(g,p);apron(g,p);
        RiverCamera c=g.layout.camera;
        for(int i=0;i<HANDS;i++){
            int f=cell(g,i);Site a=at(i);float rise=g.landRise(a.x,a.y);
            if(i>=PADS){
                // Concrete apron with recessed corners and paired safety stripes.
                float x=a.screenX(c),y=a.screenY(c)-rise*c.scale;
                float w=73*c.scale,h=44*c.scale;
                p.poly(new float[]{x-w,y,x,y-h,x+w,y,x,y+h},g.lighting().scenery(0xff101b26));
                p.poly(new float[]{x-w+5,y,x,y-h+3,x+w-5,y,x,y+h-3},g.lighting().scenery(0xff455767));
                for(int side=-1;side<=1;side+=2)for(int k=0;k<5;k++){
                    float u=x+side*(w*.36f+k*6*c.scale),v=y+h*(.5f-k*.08f);
                    p.line(u,v,u+side*4*c.scale,v-7*c.scale,3*c.scale,g.lighting().scenery(0xfff5b740));
                }
            }
            if(f>=0)ShadowView.scenery(g,p,SpriteAtlas.FACTORY,f,a.x,a.y,rise,FactoryArt.size(f));
        }
    }
}
