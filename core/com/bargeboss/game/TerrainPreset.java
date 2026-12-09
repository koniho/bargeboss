package com.bargeboss.game;

/** Immutable terrain appearance, independent of level geometry, base palette and lighting.
 * Shader parameter functions are generated from this registry by GenerateTerrainPresets. */
public final class TerrainPreset {
    public static final class Tint {
        public final float r,g,b;
        private Tint(float r,float g,float b){this.r=r;this.g=g;this.b=b;}
    }
    /** Scale is inverse world/model units; offsets decorrelate the two fields. */
    public static final class Patch {
        public final float scale,u,v;
        private Patch(float scale,float u,float v){this.scale=scale;this.u=u;this.v=v;}
    }
    public static final class Grain {
        public final float u,v,strength,fleckWidth,fleckHeight;
        public final int light,dark;
        private Grain(float u,float v,float strength,float width,float height,int light,int dark){
            this.u=u;this.v=v;this.strength=strength;fleckWidth=width;fleckHeight=height;this.light=light;this.dark=dark;
        }
    }
    // Keep the accepted grass POC parameters unchanged.
    public static final TerrainPreset GRASS=new TerrainPreset("grass",SurfaceMaterial.GRASS,
        new Patch(.0065f,31.7f,19.3f),new Patch(.018f,-8.1f,47.2f),.32f,.40f,.64f,
        new Tint(1.02f,1.035f,.96f),new Tint(.78f,.94f,.89f),new Tint(1.13f,1.045f,.78f),
        new Grain(.42f,1.6f,.03f,.32f,.07f,260,250));
    public static final TerrainPreset DIRT=new TerrainPreset("dirt",SurfaceMaterial.DIRT,
        new Patch(.009f,11.3f,-27.1f),new Patch(.029f,63.4f,5.7f),.30f,.44f,.55f,
        new Tint(1.0f,1.0f,1.0f),new Tint(.80f,.83f,.86f),new Tint(1.12f,1.04f,.91f),
        new Grain(1.1f,1.1f,.045f,.18f,.12f,261,249));
    public static final TerrainPreset SAND=new TerrainPreset("sand",SurfaceMaterial.SAND,
        new Patch(.004f,-13.8f,41.1f),new Patch(.014f,25.2f,-9.6f),.28f,.46f,.40f,
        new Tint(1.0f,1.0f,1.0f),new Tint(.90f,.92f,.94f),new Tint(1.07f,1.045f,.97f),
        new Grain(1.8f,1.8f,.02f,.12f,.08f,258,252));
    public final String key;
    public final int material;
    public final Patch broad,patch;
    public final float threshold,transition,patchStrength;
    public final Tint base,low,high;
    public final Grain grain;
    private TerrainPreset(String key,int material,Patch broad,Patch patch,float threshold,float transition,float strength,Tint base,Tint low,Tint high,Grain grain){
        this.key=key;this.material=material;this.broad=broad;this.patch=patch;this.threshold=threshold;this.transition=transition;
        patchStrength=strength;this.base=base;this.low=low;this.high=high;this.grain=grain;
    }
    public static TerrainPreset forMaterial(int material){
        switch(SurfaceMaterial.base(material)){
            case SurfaceMaterial.GRASS:return GRASS;
            case SurfaceMaterial.DIRT:return DIRT;
            case SurfaceMaterial.SAND:return SAND;
            default:return null;
        }
    }
    /** Fresh registry array; callers cannot mutate the registered presets. */
    public static TerrainPreset[] all(){return new TerrainPreset[]{GRASS,DIRT,SAND};}
}
