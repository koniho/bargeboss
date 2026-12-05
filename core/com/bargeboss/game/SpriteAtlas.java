package com.bargeboss.game;

/** Shared atlas layout and pose selection: crisp 64-pose views, blended legacy views. */
public final class SpriteAtlas {
    public static final int TUG=0, BARGE=1, STEEL=2, CONTAINER=3, BULK=4, WATER=5, NORTH_QUAY=6, SOUTH_QUAY=7, SCENERY=8, PIERS=9, BRIDGE=10,
            TITLE_BACKDROP=11, TITLE_HARBOR=12, TITLE_VESSELS=13, TITLE_WATER=14, TITLE_LAND=15, STATIC_HARBOR=16, TUTORIAL_SCENERY=17, CHIMNEYS=18, FACTORY=19, GROUND=20, BARGE_GOLD=21, BARGE_MINT=22, TUG_GOLD=23;
    public static final int FOAM=31, BUOY=32, LAND_MARKER=34,YACHT=43,MARINA=44,YACHT_GOLD=47,YACHT_MINT=48,SHORE_BOLLARDS=49,SHORE_LOADING=50,SHORE_TRUCKS=51,SHORE_TILES=52,STEELWORKS=53,MOORED_BOATS=54,MOORED_NORMALS=55,SPLASH=56,TITLE_STEEL=57,TITLE_ROCKS=58,RIPPLES=59,SWIMMERS=60,TEACHER_TUG=61,FIREWORKS=62,FIRE_BARGE=63,TITLE_LOGO=68,INSTRUCTOR_PORTRAIT=69,BRIDGE_OPERATOR_STEEL=70,BRIDGE_OPERATOR_NIGHT=71,HARBOR_DISPATCHER_PORTRAIT=72,LOCK_KEEPER_PORTRAIT=73,DOCK_FOREMAN_PORTRAIT=74,FIRE_RESCUE_PORTRAIT=75,FLAME=76,MOORED_BIMINI=77,GAVIN_PORTRAIT=78,CHAS_PORTRAIT=79,RACING_SHADOW=80,ALEX_PORTRAIT=81,WHITNEY_PORTRAIT=92,WESLEY_PORTRAIT=93,DOT_PORTRAIT=94,POLICE_SHADOW=95,POLICE_PORTRAIT=96,ISLAND_WOODLAND=97,ISLAND_GROUND=98,MARA_PORTRAIT=99,OTTO_PORTRAIT=100,JUNE_PORTRAIT=101,RICO_PORTRAIT=102,NELL_PORTRAIT=103,SHORT_TUG=104,SHORT_TUG_SHADOW=105,SHORT_TUG_SURFACE=106,SHORT_TUG_GOLD=107,ATLAS_COUNT=108;
    public static final int TITLE_SKY_FADE_SLICES=64;
    private static final String[] FILES={"tug-isometric-v5-32.png","barge-isometric-v3-32.png","cargo-steel-isometric-v1-32.png","cargo-container-isometric-v2-32.png","cargo-coal-isometric-v3-32.png"};
    // Alpha-bound registration preserves the previous hull footprint and fixed world anchor.
    private static final float[] BARGE_X={.498408f,.511182f,.488854f,.500000f,.500000f,.490415f,.495223f,.496805f,.498408f,.514377f,.498408f,.477636f,.495223f,.482428f,.500000f,.500000f};
    private static final float[] BARGE_Y={.628726f,.625541f,.622357f,.606433f,.541182f,.544377f,.547572f,.553962f,.588917f,.587325f,.568217f,.549108f,.542780f,.547572f,.545974f,.563546f};
    private static final float[] CONTAINER_X={.498408f,.501597f,.498408f,.514377f,.503185f,.485623f,.485669f,.490415f,.500000f,.503195f,.506369f,.531949f,.503185f,.487220f,.482484f,.493610f};
    private static final float[] CONTAINER_Y={.651656f,.630955f,.618217f,.602293f,.594377f,.583195f,.586390f,.581597f,.589554f,.594331f,.587962f,.573631f,.572013f,.573610f,.580000f,.573610f};
    private static final float[] STEEL_X={.512658f,.534700f,.520570f,.511076f,.511076f,.488959f,.496835f,.500000f,.512658f,.518927f,.496835f,.482595f,.514241f,.490536f,.493671f,.479430f};
    private static final float[] STEEL_Y={.755241f,.726302f,.684502f,.649132f,.597685f,.620193f,.652347f,.681286f,.657419f,.631613f,.589677f,.559032f,.531768f,.559100f,.589646f,.600900f};
    private static final float[] BULK_X={.507962f,.500000f,.487261f,.484026f,.507962f,.501597f,.485669f,.485623f,.504777f,.500000f,.480892f,.485623f,.514331f,.498403f,.484076f,.490415f};
    private static final float[] BULK_Y={.798153f,.798153f,.790191f,.772675f,.717380f,.717380f,.723770f,.726965f,.678726f,.680318f,.673949f,.643694f,.607157f,.610351f,.627923f,.634313f};
    private static final String[] HALF_FILES={"tug-half.png","barge-arcade-v3-half.png","steel-half.png","container-half.png","bulk-half.png"};
    private static final float[][] HALF_PX={
        {0.507962f,0.543131f,0.523885f,0.525559f,0.520701f,0.503195f,0.507962f,0.504792f,0.515924f,0.522364f,0.527070f,0.520767f,0.498408f,0.479233f,0.487261f,0.490415f},
        {0.485669f,0.496805f,0.484076f,0.493610f,0.466561f,0.472843f,0.485669f,0.477636f,0.479299f,0.498403f,0.476115f,0.461661f,0.476115f,0.460064f,0.468153f,0.476038f},
        {0.515823f,0.526814f,0.512658f,0.498418f,0.514241f,0.488959f,0.488924f,0.484177f,0.509494f,0.501577f,0.484177f,0.471519f,0.514241f,0.485804f,0.485759f,0.482595f},
        {0.504777f,0.501597f,0.509554f,0.514377f,0.490446f,0.482428f,0.485669f,0.495208f,0.490446f,0.500000f,0.509554f,0.535144f,0.493631f,0.472843f,0.482484f,0.509585f},
        {0.506369f,0.498403f,0.484076f,0.477636f,0.509554f,0.500000f,0.477707f,0.484026f,0.504777f,0.498403f,0.480892f,0.480831f,0.509554f,0.492013f,0.476115f,0.485623f},
    };
    private static final float[][] HALF_PY={
        {0.732043f,0.746531f,0.748029f,0.741158f,0.718631f,0.728666f,0.749430f,0.728380f,0.725674f,0.724238f,0.706628f,0.690203f,0.712241f,0.712692f,0.714287f,0.721991f},
        {0.638280f,0.638280f,0.625541f,0.603248f,0.549169f,0.549169f,0.547572f,0.563546f,0.587325f,0.582548f,0.569809f,0.550701f,0.541182f,0.547572f,0.560351f,0.569936f},
        {0.758457f,0.724695f,0.678071f,0.645916f,0.596077f,0.620193f,0.655563f,0.679678f,0.644516f,0.630000f,0.586452f,0.560645f,0.531768f,0.563923f,0.589646f,0.602508f},
        {0.658025f,0.626178f,0.611847f,0.607070f,0.594377f,0.580000f,0.583195f,0.580000f,0.589554f,0.597516f,0.584777f,0.576815f,0.576805f,0.573610f,0.580000f,0.573610f},
        {0.796561f,0.799745f,0.790191f,0.769490f,0.715783f,0.709393f,0.720575f,0.720575f,0.673949f,0.669172f,0.667580f,0.637325f,0.608754f,0.602364f,0.621534f,0.626326f},
    };
    private static final float[][] HALF_SX={
        {0.891546f,0.971371f,0.913802f,0.964222f,1.049133f,1.059071f,1.024578f,1.013268f,0.902006f,0.958563f,0.910444f,0.967923f,1.179334f,1.070867f,1.056841f,1.007542f},
        {0.984868f,0.996406f,0.810290f,0.960575f,1.286364f,1.230346f,1.111047f,1.047716f,0.970543f,0.972095f,0.851741f,1.005545f,1.239582f,1.149472f,1.076989f,1.016604f},
        {1.000416f,0.984170f,0.972222f,0.961240f,1.368752f,1.096930f,1.040816f,1.026718f,1.015604f,0.971670f,0.997596f,0.902439f,1.430627f,1.059125f,1.055102f,1.032567f},
        {0.982563f,0.991540f,0.900637f,0.946359f,1.161366f,1.026619f,1.006237f,1.004902f,0.986592f,0.933621f,0.908198f,0.919416f,1.217277f,1.012996f,0.988396f,0.977324f},
        {1.035332f,0.995579f,1.018859f,1.062331f,1.189550f,1.102157f,1.075315f,1.055663f,1.028335f,1.060135f,0.994982f,1.080934f,1.164651f,1.124713f,1.115875f,1.019693f},
    };
    private static final float[][] HALF_SY={
        {1.044444f,0.986000f,1.047325f,1.020996f,1.000000f,1.011905f,0.973140f,1.019086f,1.075342f,1.016327f,0.998016f,1.015537f,0.971591f,0.968750f,0.949393f,0.978720f},
        {1.330189f,1.033708f,1.025253f,0.973746f,0.985646f,0.962085f,0.930000f,0.823410f,1.268182f,1.039106f,1.009756f,0.994748f,0.966518f,0.959906f,0.934211f,0.857892f},
        {1.362745f,1.096045f,1.066667f,1.021186f,1.000000f,0.986486f,0.923469f,0.936482f,1.147059f,1.251852f,1.064286f,1.045270f,0.989796f,1.015982f,0.935233f,0.932331f},
        {1.124161f,0.976303f,0.954955f,0.978304f,0.970183f,0.946667f,0.946512f,0.882418f,1.080128f,1.000000f,0.997758f,0.957222f,0.983721f,0.954751f,0.951691f,0.874496f},
        {1.114583f,1.084821f,1.057692f,1.015583f,0.985915f,0.941176f,1.009009f,0.993536f,1.059140f,1.028302f,1.053719f,1.008707f,0.993007f,0.988550f,0.957265f,1.018800f},
    };
    private static final float STEP=(float)(Math.PI/16);
    private SpriteAtlas() {}
    /** Complete heading families for native preparation, including every effect variant.
     * Cache hints only: frame selection and animation remain in shared drawing code. */
    public static int[] rotationAtlases() {
        return new int[]{SHORT_TUG,SHORT_TUG_SHADOW,SHORT_TUG_SURFACE,SHORT_TUG_GOLD,FIREWORKS,FIRE_BARGE,64,65,66,67,TUG,TEACHER_TUG,BARGE,STEEL,CONTAINER,BULK,BARGE_GOLD,BARGE_MINT,TUG_GOLD,
            ShadowArt.forSource(TUG),ShadowArt.forSource(BARGE),
            SurfaceLightArt.forSource(TUG),SurfaceLightArt.forSource(BARGE),SurfaceLightArt.forSource(STEEL),
            SurfaceLightArt.forSource(CONTAINER),SurfaceLightArt.forSource(BULK),YACHT,YACHT_GOLD,YACHT_MINT,ShadowArt.forSource(YACHT),SurfaceLightArt.forSource(YACHT)};
    }
    /** Expand only the requested hull/cargo sources into complete heading/effect sets. */
    public static int[] rotationAtlases(int... sources) {
        boolean[] selected=new boolean[ATLAS_COUNT];
        for(int source:sources){
            if((source<TUG || source>BULK) && source!=YACHT && source!=TEACHER_TUG && source!=SHORT_TUG && !BargeEquipment.art(source))throw new IllegalArgumentException("Not a directional watercraft source: "+source);
            selected[source]=true;if(source==TEACHER_TUG || source==TUG)selected[SHORT_TUG]=true;
        }
        int[] all=rotationAtlases(),result=new int[all.length];int count=0;
        for(int atlas:all) {
            int source=ShadowArt.atlas(atlas)?ShadowArt.source(atlas):SurfaceLightArt.atlas(atlas)?SurfaceLightArt.source(atlas):VesselHighlight.atlas(atlas)?VesselHighlight.source(atlas):atlas;
            if(selected[source])result[count++]=atlas;
        }
        int[] trimmed=new int[count];System.arraycopy(result,0,trimmed,0,count);return trimmed;
    }
    public static boolean rotationAtlas(int atlas) {if(ModelVesselArt.family(atlas))return true; if(BargeEquipment.family(atlas))return true; if(atlas==TEACHER_TUG)atlas=TUG;
        if(ShadowArt.atlas(atlas))return rotationAtlas(ShadowArt.source(atlas));
        if(SurfaceLightArt.atlas(atlas))return rotationAtlas(SurfaceLightArt.source(atlas));
        return atlas==YACHT || (atlas>=TUG && atlas<=BULK) || VesselHighlight.atlas(atlas);
    }
    /** Equipment and small canvas overlays use frame packs; painted hull/cargo retain their approved sheets. */
    public static boolean framePack(int atlas){if(ModelVesselArt.family(atlas))return true;if(SpotlightArt.atlas(atlas))return true;return atlas==ISLAND_GROUND || atlas==ISLAND_WOODLAND || (atlas==RACING_SHADOW || atlas==POLICE_SHADOW) || atlas==MOORED_BIMINI || BargeEquipment.family(atlas);}
    public static String packedFile(int atlas,int frame){if(SpotlightArt.atlas(atlas))return "frames/spotlight-"+SpotlightArt.source(atlas)+"/"+frame+".png";String name=file(atlas);return "frames/"+name.substring(0,name.length()-4)+"/"+frame+".png";}
    private static boolean singleSheet(int atlas) { return CargoArt.atlas(atlas) || atlas==YACHT || atlas==TUG || atlas==BARGE || atlas==BULK || VesselHighlight.atlas(atlas); }
    public static String file(int atlas) {if(ModelVesselArt.family(atlas))return ModelVesselArt.file(atlas); if(atlas==ISLAND_GROUND)return "islands-ground-v1.png"; if(atlas==ISLAND_WOODLAND)return "islands-woodland-v1.png"; if(SpotlightArt.atlas(atlas))return "spotlight-"+SpotlightArt.source(atlas)+".png"; if(atlas==POLICE_SHADOW)return "police-m3-shadows-v1.png"; if(atlas==RACING_SHADOW)return "racing-boat-shadows-v1.png"; if(atlas==MOORED_BIMINI)return "montrose-bimini-v1.png"; if(atlas==FLAME)return "flame-loop-v1.png"; if(PortraitRegistration.atlas(atlas))return PortraitRegistration.file(atlas); if(atlas==TITLE_LOGO)return "title-logo-v1.png"; if(BargeEquipment.family(atlas))return BargeEquipment.file(atlas); if(atlas==TEACHER_TUG)atlas=TUG;
        if(atlas==SWIMMERS)return "swimmers-rescue-v1.png"; if(atlas==RIPPLES)return "vessel-ripples-v1.png"; if(atlas==TITLE_STEEL)return "title-steel-side-v1.png"; if(atlas==TITLE_ROCKS)return "title-rocks-lighthouse-v1.png"; if(atlas==SPLASH)return "collision-splash-stamps-v1.png"; if(atlas==MOORED_NORMALS)return "montrose-moored-normals-v1.png"; if(atlas==MOORED_BOATS)return "montrose-moored-boats-v1.png";
        if(atlas>=SHORE_BOLLARDS && atlas<=STEELWORKS)return new String[]{"shore-bollards-v1.png","shore-loading-v1.png","shore-trucks-v1.png","shore-tiles-v1.png","steelworks-factory-v1.png"}[atlas-SHORE_BOLLARDS];
        if(atlas==YACHT)return "yacht-80ft-v1-32.png";
        if(atlas==MARINA)return "marina-tiles-v1.png";
        if(atlas==YACHT_GOLD)return "yacht-glow-gold-32.png";
        if(atlas==YACHT_MINT)return "yacht-glow-mint-32.png";
        if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.file(atlas);
        if(atlas==LAND_MARKER)return LandMarkerArt.file(0);
        if(atlas==BUOY)return BuoyArt.file(0);
        if(atlas==FOAM)return "vessel-foam-v1.png";
        if(ShadowArt.atlas(atlas))return ShadowArt.file(atlas);
        if(VesselHighlight.atlas(atlas)) return atlas==TUG_GOLD?"tug-glow-gold-32.png":atlas==BARGE_GOLD?"barge-glow-gold-32.png":"barge-glow-mint-32.png";
        if(atlas==GROUND) return "ground-industrial-v1.png";
        if(atlas==FACTORY) return FactoryArt.file(0);
        if(atlas==CHIMNEYS) return "chimneys-v1.png";
        if(atlas==TUTORIAL_SCENERY) return "tutorial-isometric-props-v2.png";
        if(atlas==STATIC_HARBOR) return "static-harbor-v1.png";
        if(atlas==TITLE_LAND) return "title-land-v1.png";
        if(atlas>=TITLE_BACKDROP) return atlas==TITLE_HARBOR?"title-harbor-v2.png":atlas==TITLE_VESSELS?"title-vessels-v1.png":"title-backdrop-v3.png";
        if(atlas==WATER) return "water-arcade-v2.png";
        if(atlas==SCENERY || atlas==PIERS || atlas==BRIDGE) return "harbor-arcade-v2.png";
        return atlas==BRIDGE?"bridge-v1.png":atlas==SCENERY?"harbor-props-v1.png":atlas==PIERS?"harbor-piers-v1.png":atlas>=WATER?"harbor-base-v1.png":FILES[atlas];
    }
    public static String file(int atlas,int frame) { if(framePack(atlas))return packedFile(atlas,frame); if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==LAND_MARKER)return LandMarkerArt.file(frame); if(atlas==BUOY)return BuoyArt.file(frame); if(atlas==FACTORY) return FactoryArt.file(frame); return singleSheet(atlas) || atlas>=WATER?file(atlas):frame%2==0?FILES[atlas]:HALF_FILES[atlas]; }
    public static float widthScale(int atlas,int frame) {if(ModelVesselArt.family(atlas))return ModelVesselArt.padded(atlas)?4f/3:1; atlas=SpotlightArt.source(atlas); if(BargeEquipment.family(atlas))return atlas==64 || atlas==65?128f/96:1; if(atlas==TEACHER_TUG)atlas=TUG; if(CargoArt.atlas(atlas))return CargoArt.scale(atlas); if(atlas==YACHT)return YachtArt.SCALE; if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.scale(atlas,frame,false); if(ShadowArt.atlas(atlas))return ShadowArt.scale(atlas,frame,false); if(VesselHighlight.atlas(atlas)) return VesselHighlight.scale(atlas); if(atlas==TUG) return TugArt.SCALE; if(atlas==BARGE) return BargeArt.HULL_SCALE; return atlas>=WATER || frame%2==0?1:HALF_SX[atlas][frame/2]; }
    public static float heightScale(int atlas,int frame) {if(ModelVesselArt.family(atlas))return ModelVesselArt.padded(atlas)?4f/3:1; atlas=SpotlightArt.source(atlas); if(BargeEquipment.family(atlas))return atlas==64 || atlas==65?128f/96:1; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==STEELWORKS)return .75f; if(CargoArt.atlas(atlas))return CargoArt.scale(atlas); if(atlas==YACHT)return YachtArt.SCALE; if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.scale(atlas,frame,true); if(ShadowArt.atlas(atlas))return ShadowArt.scale(atlas,frame,true); if(VesselHighlight.atlas(atlas)) return VesselHighlight.scale(atlas); if(atlas==TUG) return TugArt.SCALE; if(atlas==BARGE) return BargeArt.HULL_SCALE; return atlas>=WATER || frame%2==0?1:HALF_SY[atlas][frame/2]; }
    public static int sourceFrame(int atlas,int frame) { atlas=SpotlightArt.source(atlas); if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==BUOY || atlas==LAND_MARKER)return 0; return singleSheet(atlas) || atlas>=WATER?frame:frame/2; }
    public static int count(int atlas) {if(ModelVesselArt.family(atlas))return ModelVesselArt.count(atlas); if(atlas==ISLAND_GROUND)return 4; if(atlas==ISLAND_WOODLAND)return 6; atlas=SpotlightArt.source(atlas); if((atlas==RACING_SHADOW || atlas==POLICE_SHADOW))return 64; if(atlas==MOORED_BIMINI)return BiminiArt.FRAMES; if(atlas==FLAME)return FlameArt.FRAMES; if(PortraitRegistration.atlas(atlas))return 6; if(atlas==TITLE_LOGO)return 1; if(BargeEquipment.family(atlas))return BargeEquipment.art(atlas)?64:atlas<66?128:256; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==SWIMMERS)return 12; if(atlas==TITLE_STEEL || atlas==TITLE_ROCKS)return 1; if(atlas==SPLASH)return 4; if(atlas==MOORED_NORMALS)return MooredBoats.BASE_FRAMES; if(atlas==MOORED_BOATS)return MooredBoats.FRAMES; if(atlas>=SHORE_BOLLARDS)return atlas==STEELWORKS?1:atlas==SHORE_BOLLARDS || atlas==SHORE_TILES?6:4; if(atlas==YACHT)return 32;if(atlas==MARINA)return 8; if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.count(atlas); if(atlas==LAND_MARKER)return LandMarkerArt.COUNT; if(atlas==BUOY)return BuoyArt.COUNT; if(atlas==FOAM)return 4; if(ShadowArt.atlas(atlas))return ShadowArt.count(atlas); if(VesselHighlight.atlas(atlas)) return 32; if(atlas==FACTORY) return FactoryArt.COUNT; if(atlas==CHIMNEYS) return 2; if(atlas==TUTORIAL_SCENERY) return 4; if(atlas==STATIC_HARBOR) return 3; if(atlas==TITLE_LAND) return 4; return atlas==TITLE_BACKDROP?TITLE_SKY_FADE_SLICES+1:atlas==SCENERY?8:atlas==PIERS || atlas==BRIDGE || atlas==TITLE_VESSELS?2:atlas>=WATER?1:32; }
    public static int columns(int atlas) {if(ModelVesselArt.family(atlas))return 8; if(atlas==ISLAND_GROUND)return 2; if(atlas==ISLAND_WOODLAND)return 3; atlas=SpotlightArt.source(atlas); if((atlas==RACING_SHADOW || atlas==POLICE_SHADOW))return 8; if(atlas==MOORED_BIMINI)return 16; if(atlas==FLAME)return 4; if(PortraitRegistration.atlas(atlas))return 3; if(atlas==TITLE_LOGO)return 1; if(BargeEquipment.family(atlas))return 8; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==SWIMMERS)return 4; if(atlas==TITLE_STEEL || atlas==TITLE_ROCKS)return 1; if(atlas==SPLASH)return 2; if(atlas==MOORED_NORMALS)return MooredBoats.COLUMNS; if(atlas==MOORED_BOATS)return MooredBoats.COLUMNS; if(atlas>=SHORE_BOLLARDS)return atlas==STEELWORKS?1:atlas==SHORE_BOLLARDS || atlas==SHORE_TILES?3:2; if(atlas==MARINA)return 4; if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.columns(atlas); if(atlas==FOAM)return 2; if(ShadowArt.atlas(atlas))return ShadowArt.columns(atlas); if(atlas==CHIMNEYS) return 2; if(atlas==TUTORIAL_SCENERY) return 2; if(atlas==STATIC_HARBOR) return 3; if(singleSheet(atlas)) return 8; if(atlas==TITLE_LAND) return 4; return atlas>=WATER?1:4; }
    public static int rows(int atlas) {if(ModelVesselArt.family(atlas))return ModelVesselArt.count(atlas)/8; if(atlas==ISLAND_GROUND)return 2; if(atlas==ISLAND_WOODLAND)return 2; atlas=SpotlightArt.source(atlas); if((atlas==RACING_SHADOW || atlas==POLICE_SHADOW))return 8; if(atlas==MOORED_BIMINI)return BiminiArt.FRAMES/16; if(atlas==FLAME)return 4; if(PortraitRegistration.atlas(atlas))return 2; if(atlas==TITLE_LOGO)return 1; if(BargeEquipment.family(atlas))return count(atlas)/8; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==SWIMMERS)return 3; if(atlas==TITLE_STEEL || atlas==TITLE_ROCKS)return 1; if(atlas==SPLASH)return 2; if(atlas==MOORED_NORMALS)return MooredBoats.BASE_FRAMES/16; if(atlas==MOORED_BOATS)return MooredBoats.ROWS; if(atlas>=SHORE_BOLLARDS)return atlas==STEELWORKS?1:2; if(atlas==YACHT)return 4;if(atlas==MARINA)return 2; if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.rows(atlas); if(atlas==FOAM)return 2; if(ShadowArt.atlas(atlas))return ShadowArt.rows(atlas); if(VesselHighlight.atlas(atlas)) return 4; if(atlas==CHIMNEYS) return 1; if(atlas==TUTORIAL_SCENERY) return 2; return atlas>=WATER?1:4; }
    public static float pivotX(int atlas,int frame) {if(ModelVesselArt.family(atlas))return .5f; if(atlas==ISLAND_GROUND)return .5f; if(atlas==ISLAND_WOODLAND)return IslandWoodland.pivotX(frame); atlas=SpotlightArt.source(atlas); if((atlas==RACING_SHADOW || atlas==POLICE_SHADOW))return .5f; if(atlas==MOORED_BIMINI)return .5f; if(atlas==FLAME)return .5f; if(PortraitRegistration.atlas(atlas))return PortraitRegistration.pivot(atlas,frame,false); if(atlas==TITLE_LOGO)return .5f; if(BargeEquipment.family(atlas))return .5f; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==SWIMMERS)return .5f; if(atlas==RIPPLES || atlas==TITLE_STEEL || atlas==TITLE_ROCKS)return .5f; if(atlas==SPLASH)return .5f; if(atlas==MOORED_NORMALS)return .5f; if(atlas==MOORED_BOATS)return .5f; if(atlas>=SHORE_BOLLARDS)return CalumetArt.pivotX(atlas,frame); if(CargoArt.atlas(atlas))return CargoArt.pivotX(atlas,frame); if(atlas==YACHT)return YachtArt.pivotX(frame);if(atlas==MARINA)return MarinaArt.pivotX(frame); if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.pivot(atlas,frame,false); if(atlas==LAND_MARKER)return LandMarkerArt.PIVOT_X; if(atlas==BUOY)return BuoyArt.pivotX(frame); if(ShadowArt.atlas(atlas))return ShadowArt.pivot(atlas,frame,false); if(VesselHighlight.atlas(atlas)) return VesselHighlight.pivot(pivotX(VesselHighlight.source(atlas),frame)); if(atlas==GROUND) return GroundArt.PIVOT_X; if(atlas==FACTORY) return FactoryArt.pivotX(frame); if(atlas==CHIMNEYS) return ChimneyArt.pivotX(frame); if(atlas==TUTORIAL_SCENERY) return TutorialSceneryArt.pivotX(frame); if(atlas==STATIC_HARBOR) return StaticHarborArt.pivotX(frame); if(atlas==TUG) return TugArt.pivotX(frame); if(atlas==BARGE || atlas==BULK) return BargeArt.pivotX(atlas==BULK,frame); if(atlas>=WATER) return .5f; if(frame%2!=0) return HALF_PX[atlas][frame/2]; frame/=2; return atlas==BARGE?BARGE_X[frame]:atlas==STEEL?STEEL_X[frame]:atlas==CONTAINER?CONTAINER_X[frame]:BULK_X[frame]; }
    public static float pivotY(int atlas,int frame) {if(ModelVesselArt.family(atlas))return ModelVesselArt.padded(atlas)?.665f:.72f; if(atlas==ISLAND_GROUND)return .5f; if(atlas==ISLAND_WOODLAND)return IslandWoodland.pivotY(frame); atlas=SpotlightArt.source(atlas); if((atlas==RACING_SHADOW || atlas==POLICE_SHADOW))return .7f; if(atlas==MOORED_BIMINI)return (128*.7f-BiminiArt.TOP)/BiminiArt.HEIGHT; if(atlas==FLAME)return 232f/256; if(PortraitRegistration.atlas(atlas))return PortraitRegistration.pivot(atlas,frame,true); if(atlas==TITLE_LOGO)return .5f; if(BargeEquipment.family(atlas))return atlas==64 || atlas==65?(16+96*.72f)/128:.72f; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==SWIMMERS)return .71875f; if(atlas==RIPPLES || atlas==TITLE_STEEL || atlas==TITLE_ROCKS)return .5f; if(atlas==SPLASH)return .5f; if(atlas==MOORED_NORMALS)return .7f; if(atlas==MOORED_BOATS)return .7f; if(atlas>=SHORE_BOLLARDS)return CalumetArt.pivotY(atlas,frame); if(CargoArt.atlas(atlas))return CargoArt.pivotY(atlas,frame); if(atlas==YACHT)return YachtArt.pivotY(frame);if(atlas==MARINA)return MarinaArt.pivotY(frame); if(SurfaceLightArt.atlas(atlas))return SurfaceLightArt.pivot(atlas,frame,true); if(atlas==LAND_MARKER)return LandMarkerArt.PIVOT_Y; if(atlas==BUOY)return BuoyArt.pivotY(frame); if(ShadowArt.atlas(atlas))return ShadowArt.pivot(atlas,frame,true); if(VesselHighlight.atlas(atlas)) return VesselHighlight.pivot(pivotY(VesselHighlight.source(atlas),frame)); if(atlas==GROUND) return GroundArt.PIVOT_Y; if(atlas==FACTORY) return FactoryArt.pivotY(frame); if(atlas==CHIMNEYS) return ChimneyArt.pivotY(frame); if(atlas==TUTORIAL_SCENERY) return TutorialSceneryArt.pivotY(frame); if(atlas==STATIC_HARBOR) return StaticHarborArt.pivotY(frame); if(atlas==TUG) return TugArt.pivotY(frame); if(atlas==BARGE || atlas==BULK) return BargeArt.pivotY(atlas==BULK,frame); if(atlas>=WATER) return .5f; if(frame%2!=0) return HALF_PY[atlas][frame/2]; frame/=2; return atlas==BARGE?BARGE_Y[frame]:atlas==STEEL?STEEL_Y[frame]:atlas==CONTAINER?CONTAINER_Y[frame]:BULK_Y[frame]; }
    // Irregular cells from the painted source sheets. Hosts use these same normalized crop bounds.
    private static final int[][] TERRAIN={{130,340,1640,570},{120,0,1000,223},{630,680,1150,908}};
    private static int[] region(int atlas,int frame) { return TERRAIN[atlas-WATER]; }
    private static boolean arcade(int atlas) { return atlas==SCENERY || atlas==PIERS || atlas==BRIDGE; }
    private static int arcadeCell(int atlas,int frame) { return frame+(atlas==PIERS?8:atlas==BRIDGE?10:0); }
    public static float sourceLeft(int atlas,int frame) { if(framePack(atlas))return 0; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas>=SHORE_BOLLARDS)return (frame%columns(atlas))/(float)columns(atlas); if(atlas==MARINA)return (frame%4)/4f; if(SurfaceLightArt.atlas(atlas))return (frame%8)/8f; if(atlas==FOAM)return (frame%2)/2f; if(ShadowArt.atlas(atlas))return (frame%ShadowArt.columns(atlas))/(float)ShadowArt.columns(atlas); if(atlas==CHIMNEYS) return frame/2f; if(atlas==TUTORIAL_SCENERY) return (frame%2)/2f; if(atlas==STATIC_HARBOR) return frame/3f; if(singleSheet(atlas)) return (frame%8)/8f; if(atlas==TITLE_LAND) return frame/4f; if(atlas==TITLE_BACKDROP) return frame==0?.12f:(frame-1)*.12f/TITLE_SKY_FADE_SLICES; if(atlas==WATER) return 0; if(arcade(atlas)) return (arcadeCell(atlas,frame)%4)/4f; if(atlas>=TITLE_BACKDROP) return atlas==TITLE_VESSELS && frame==0?200/1536f:0; return atlas>=WATER?region(atlas,frame)[0]/1732f:(sourceFrame(atlas,frame)%4)/4f; }
    public static float sourceTop(int atlas,int frame) { if(framePack(atlas))return 0; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas>=SHORE_BOLLARDS)return (frame/columns(atlas))/(float)rows(atlas); if(atlas==MARINA)return (frame/4)/2f; if(SurfaceLightArt.atlas(atlas))return (frame/8)/(float)SurfaceLightArt.rows(atlas); if(atlas==FOAM)return (frame/2)/2f; if(ShadowArt.atlas(atlas))return (frame/ShadowArt.columns(atlas))/(float)ShadowArt.rows(atlas); if(atlas==CHIMNEYS) return 0; if(atlas==TUTORIAL_SCENERY) return (frame/2)/2f; if(atlas==STATIC_HARBOR) return 0; if(singleSheet(atlas)) return (frame/8)/4f; if(atlas==WATER) return 0; if(arcade(atlas)) return (arcadeCell(atlas,frame)/4)/3f; if(atlas>=TITLE_BACKDROP) return atlas==TITLE_WATER?.88f:atlas==TITLE_VESSELS && frame==1?600/1024f:0; return atlas>=WATER?region(atlas,frame)[1]/908f:(sourceFrame(atlas,frame)/4)/4f; }
    public static float sourceRight(int atlas,int frame) { if(framePack(atlas))return 1; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas>=SHORE_BOLLARDS)return (frame%columns(atlas)+1)/(float)columns(atlas); if(atlas==MARINA)return (frame%4+1)/4f; if(SurfaceLightArt.atlas(atlas))return (frame%8+1)/8f; if(atlas==FOAM)return (frame%2+1)/2f; if(ShadowArt.atlas(atlas))return (frame%ShadowArt.columns(atlas)+1)/(float)ShadowArt.columns(atlas); if(atlas==CHIMNEYS) return (frame+1)/2f; if(atlas==TUTORIAL_SCENERY) return (frame%2+1)/2f; if(atlas==STATIC_HARBOR) return (frame+1)/3f; if(singleSheet(atlas)) return (frame%8+1)/8f; if(atlas==TITLE_LAND) return (frame+1)/4f; if(atlas==TITLE_BACKDROP) return frame==0?1:frame*.12f/TITLE_SKY_FADE_SLICES; if(atlas==WATER) return 1; if(arcade(atlas)) return (arcadeCell(atlas,frame)%4+1)/4f; if(atlas>=TITLE_BACKDROP) return atlas==TITLE_VESSELS && frame==0?1300/1536f:1; return atlas>=WATER?region(atlas,frame)[2]/1732f:(sourceFrame(atlas,frame)%4+1)/4f; }
    public static float sourceBottom(int atlas,int frame) { if(framePack(atlas))return 1; if(atlas==TEACHER_TUG)atlas=TUG; if(atlas>=SHORE_BOLLARDS)return (frame/columns(atlas)+1)/(float)rows(atlas); if(atlas==MARINA)return (frame/4+1)/2f; if(SurfaceLightArt.atlas(atlas))return (frame/8+1)/(float)SurfaceLightArt.rows(atlas); if(atlas==FOAM)return (frame/2+1)/2f; if(ShadowArt.atlas(atlas))return (frame/ShadowArt.columns(atlas)+1)/(float)ShadowArt.rows(atlas); if(atlas==CHIMNEYS) return 1; if(atlas==TUTORIAL_SCENERY) return (frame/2+1)/2f; if(atlas==STATIC_HARBOR) return 1; if(singleSheet(atlas)) return (frame/8+1)/4f; if(atlas==WATER) return 1; if(arcade(atlas)) return (arcadeCell(atlas,frame)/4+1)/3f; if(atlas>=TITLE_BACKDROP) return atlas==TITLE_VESSELS && frame==0?540/1024f:1; return atlas>=WATER?region(atlas,frame)[3]/908f:(sourceFrame(atlas,frame)/4+1)/4f; }
    public static float artWidth(int atlas,int frame) { if(atlas==ISLAND_GROUND)return 256; if(atlas==ISLAND_WOODLAND)return 96; atlas=SpotlightArt.source(atlas); if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==LAND_MARKER)return LandMarkerArt.SIZE; if(atlas==BUOY)return BuoyArt.MARKER_SIZE; if(atlas==GROUND) return GroundArt.SIZE; if(atlas==FACTORY) return FactoryArt.size(frame); if(atlas==CHIMNEYS) return ChimneyArt.WORLD_SIZE; if(atlas==TUTORIAL_SCENERY) return TutorialSceneryArt.size(frame); if(atlas==STATIC_HARBOR) return 144; if(atlas==WATER) return 300; if(arcade(atlas)) return 100; int[] r=region(atlas,frame); return (r[2]-r[0])*688f/1732; }
    public static float artHeight(int atlas,int frame) { if(atlas==ISLAND_GROUND)return 256f*2/3; if(atlas==ISLAND_WOODLAND)return 96; atlas=SpotlightArt.source(atlas); if(atlas==TEACHER_TUG)atlas=TUG; if(atlas==LAND_MARKER)return LandMarkerArt.SIZE; if(atlas==BUOY)return BuoyArt.MARKER_SIZE; if(atlas==GROUND) return GroundArt.SIZE; if(atlas==FACTORY) return FactoryArt.size(frame); if(atlas==CHIMNEYS) return ChimneyArt.WORLD_SIZE; if(atlas==TUTORIAL_SCENERY) return TutorialSceneryArt.size(frame); if(atlas==STATIC_HARBOR) return 144; if(atlas==WATER) return 300; if(arcade(atlas)) return 100; int[] r=region(atlas,frame); return (r[3]-r[1])*688f/1732; }
    /** Position-only easing between adjacent authored effect anchors. Full-sector
     * smoothstep keeps attachments moving outside the hull's brief image crossfade.
     * Pure heading evaluation: paused/repeated draws never integrate hidden state. */
    public static float attachmentBlend(float angle) {
        float heading=angle/(STEP*.5f),t=heading-(float)StrictMath.floor(heading);
        return t*t*(3-2*t);
    }
    public static float stackOffset(float angle,boolean river,boolean vertical) {
        return ModelVesselArt.offset("stack.main",angle,river,vertical);
    }
    private static float paintedStackOffset(float angle,boolean river,boolean vertical) {
        float heading=angle/STEP;int whole=(int)StrictMath.floor(heading);
        int a=((whole+(river?RiverCamera.DIRECTION_OFFSET:0))%32+32)%32,b=(a+1)%32;
        float blend=attachmentBlend(angle);
        float first=vertical?(TugArt.stackY(a)-pivotY(TUG,a))*heightScale(TUG,a):(TugArt.stackX(a)-pivotX(TUG,a))*widthScale(TUG,a);
        float next=vertical?(TugArt.stackY(b)-pivotY(TUG,b))*heightScale(TUG,b):(TugArt.stackX(b)-pivotX(TUG,b))*widthScale(TUG,b);
        return first+(next-first)*blend;
    }
    /** Rotation sectors follow the source hull/load, including its derived effect atlases. */
    public static int rotationCount(int atlas){
        if(ModelVesselArt.family(atlas))return 64;
        atlas=SpotlightArt.source(atlas);
        if(BargeEquipment.family(atlas))return 64;
        if(ShadowArt.atlas(atlas))atlas=ShadowArt.source(atlas);
        if(SurfaceLightArt.atlas(atlas))atlas=SurfaceLightArt.source(atlas);
        if(VesselHighlight.atlas(atlas))atlas=VesselHighlight.source(atlas);
        if(atlas==TEACHER_TUG)atlas=TUG;
        return atlas>=TUG && atlas<=BULK || atlas==YACHT?count(atlas):32;
    }
    public static int direction(float angle) { return (Math.round(angle/STEP)%32+32)%32; }
    public static float turn(float angle,int frame) { return Physics.angle(angle-frame*STEP); }
    /** 64-pose vessels select one authored view; legacy 32-pose families retain crossfades. */
    public static float poseBlend(int poses,float heading) {
        float fraction=heading-(float)StrictMath.floor(heading);
        if(poses==64)return fraction<.5f?0:1;
        float t=Physics.clamp((fraction-.4f)*5,0,1);return t*t*(3-2*t);
    }
    public static int pose(int atlas,float angle,boolean river) {
        int poses=rotationCount(atlas),f=(int)StrictMath.floor(angle/(poses==64?STEP*.5f:STEP)+.5f);
        if(river)f+=RiverCamera.DIRECTION_OFFSET*(poses/32);
        return (f%poses+poses)%poses;
    }
    public static void draw(Painter p,int atlas,float angle,float cx,float cy,float width,float height,float alpha) {
        int poses=rotationCount(atlas);float heading=angle/(poses==64?STEP*.5f:STEP);
        int whole=(int)StrictMath.floor(heading),a=(whole%poses+poses)%poses,b=(a+1)%poses;
        // No residual bitmap rotation: every view shares one stationary world anchor.
        // 64-pose craft use one nearest view; only legacy families crossfade.
        float blend=poseBlend(poses,heading);
        if(poses==64){p.sprite(atlas,blend==0?a:b,cx,cy,width,height,0,alpha);return;}
        p.spriteBlend(atlas,a,b,cx,cy,width,height,0,blend,alpha);
    }
}
