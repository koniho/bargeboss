package com.bargeboss.game;

/** First shared Marina City study: 18 scalloped bays, 19 parking decks, residential
 * balconies and roof core. Fixed geometry prepared at level entry, no raster cache.
 * Separate floor parts use exact Z separation for ordering; no monolithic tower BSP. */
final class MarinaCity {
    static final int FLOORS=60,BAYS=18,ARC=4;
    static final float HEIGHT=179*ChicagoSurvey.UNITS_PER_METRE,RADIUS=19.5f*ChicagoSurvey.UNITS_PER_METRE;
    private static final float FLOOR=HEIGHT/61,RISE=ChicagoRiver.STREET_RISE/ArticulatedModel.Z_SCALE;
    private static final int STONE=0xffb4ada1,GLASS=0xff344750,GARAGE=0xff242c32;
    private static final class Tower {
        final ArticulatedModel model;
        final ArticulatedModel.Pose[] placed=new ArticulatedModel.Pose[ChicagoCity.COUNT];
        Tower(int stride,int arc){model=build(stride,arc);ArticulatedModel.Pose base=model.motion(0,0,0,1).pose(0);
            for(int i=0;i<placed.length;i++)if(matches(ChicagoCity.name(i))){float[] b=ChicagoCity.bounds(i);
                placed[i]=model.translation(base).pose((b[0]+b[2])*.5f,(b[1]+b[3])*.5f,RISE);}
        }
    }
    private static final class Models {
        static final Tower NEAR=new Tower(1,ARC),FAR=new Tower(3,2);
    }
    private MarinaCity(){}
    static boolean matches(String name){return name.equals("MARINA CITY 1") || name.equals("MARINA CITY 2");}
    static void prepare(){Models.NEAR.model.sourceFaceCount();Models.FAR.model.sourceFaceCount();}
    static int sourceFaces(){return Models.NEAR.model.sourceFaceCount();}
    static void draw(Game g,Painter p,int id,float alpha){
        // Below 2.2 logical pixels per deck, group tiny balconies into quiet floor bands.
        // Both finite variants are prebuilt; no mesh/cache rebuild on a zoom transition.
        Tower tower=FLOOR*ArticulatedModel.Z_SCALE*g.layout.camera.scale<2.2f?Models.FAR:Models.NEAR;
        tower.model.draw(g,alpha<.99f?new OpacityPainter(p,alpha):p,tower.placed[id]);}
    /** Conservative circular footprint also drives building-fade coverage and screen bounds. */
    static float[] footprint(float[] original){float[] b=PolygonWater.bounds(original);float x=(b[0]+b[2])*.5f,y=(b[1]+b[3])*.5f;float[] ring=new float[72];
        for(int i=0;i<36;i++){double a=2*StrictMath.PI*i/36;ring[i*2]=x+RADIUS*(float)StrictMath.cos(a);ring[i*2+1]=y+RADIUS*(float)StrictMath.sin(a);}return ring;}
    private static ArticulatedModel build(int stride,int arc){ArticulatedModel.Builder b=new ArticulatedModel.Builder();int root=b.node("marina-city",-1,0,0,0,0,0);
        int count=BAYS*arc;float[] ring=new float[count*2];
        for(int i=0;i<count;i++){double a=2*StrictMath.PI*i/count,d=2*StrictMath.PI*((i+arc/2)%arc-arc/2)/count;
            double rc=RADIUS*.82,rp=RADIUS*.18,r=rc*StrictMath.cos(d)+StrictMath.sqrt(Math.max(0,rp*rp-rc*rc*StrictMath.sin(d)*StrictMath.sin(d)));
            ring[i*2]=(float)(r*StrictMath.cos(a));ring[i*2+1]=(float)(r*StrictMath.sin(a));}
        for(int f=0;f<FLOORS;){
            int next=Math.min(f+stride,f<19?19:FLOORS);float floorHeight=(next-f)*FLOOR,slab=1.8f*(next-f);
            int node=b.node("floor-"+f,root,0,0,f*FLOOR,0,0);boolean parking=f<19;float core=RADIUS*(parking?.72f:.88f);
            // A thin real slab and parapet. Deep glazing/garage voids sit behind its edge.
            for(int i=0;i<count;i++){int j=(i+1)%count;float ax=ring[i*2],ay=ring[i*2+1],bx=ring[j*2],by=ring[j*2+1];
                double aa=2*StrictMath.PI*i/count,bb=2*StrictMath.PI*j/count;float ix=core*(float)StrictMath.cos(aa),iy=core*(float)StrictMath.sin(aa),jx=core*(float)StrictMath.cos(bb),jy=core*(float)StrictMath.sin(bb);
                b.materialPolygon(node,STONE,SurfaceMaterial.CONCRETE,ax,ay,0,bx,by,0,bx,by,slab,ax,ay,slab);
                b.materialPolygon(node,0xff98978f,SurfaceMaterial.CONCRETE,ax,ay,slab,bx,by,slab,jx,jy,slab,ix,iy,slab);
            }
            for(int bay=0;bay<BAYS;bay++){double aa=2*StrictMath.PI*(bay-.5)/BAYS,bb=2*StrictMath.PI*(bay+.5)/BAYS;
                float ax=core*(float)StrictMath.cos(aa),ay=core*(float)StrictMath.sin(aa),bx=core*(float)StrictMath.cos(bb),by=core*(float)StrictMath.sin(bb);
                int tone=parking?GARAGE:((bay*13+f*7)%9<2?0xff53616a:GLASS);
                b.polygon(node,tone,ax,ay,slab,bx,by,slab,bx,by,floorHeight,ax,ay,floorHeight);
                // Slender structural ribs at each bay division, including open parking decks.
                float x=(float)StrictMath.cos(aa)*RADIUS*.90f,y=(float)StrictMath.sin(aa)*RADIUS*.90f;
                float tx=-(float)StrictMath.sin(aa)*.65f,ty=(float)StrictMath.cos(aa)*.65f;
                b.materialPolygon(node,STONE,SurfaceMaterial.CONCRETE,x-tx,y-ty,slab,x+tx,y+ty,slab,x+tx,y+ty,floorHeight,x-tx,y-ty,floorHeight);
            }
            f=next;
        }
        int roof=b.node("roof",root,0,0,FLOORS*FLOOR,0,0);b.cylinder(roof,0,FLOOR,RADIUS*.63f,RADIUS*.63f,16,STONE);
        return b.build();
    }
}
