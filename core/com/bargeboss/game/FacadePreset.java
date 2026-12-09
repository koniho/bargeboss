package com.bargeboss.game;

/** Immutable facade layout. Bay/floor dimensions are world units, independent of lighting.
 * Facade UVs count bays/floors; their surface parameter is detail [0,1], not wetness. */
public final class FacadePreset {
    public static final FacadePreset GLASS=new FacadePreset(SurfaceMaterial.GLASS_FACADE,7.2f,11.52f);
    public static final FacadePreset STONE=new FacadePreset(SurfaceMaterial.STONE_FACADE,12.8f,12.8f);
    public static final FacadePreset BRICK=new FacadePreset(SurfaceMaterial.BRICK_FACADE,16,13.44f);
    public final int material;
    public final float bay,floor;
    private FacadePreset(int material,float bay,float floor){this.material=material;this.bay=bay;this.floor=floor;}
    public static FacadePreset forMaterial(int material){switch(SurfaceMaterial.base(material)){
        case SurfaceMaterial.GLASS_FACADE:return GLASS;
        case SurfaceMaterial.STONE_FACADE:return STONE;
        case SurfaceMaterial.BRICK_FACADE:return BRICK;
        default:return null;
    }}
    /** Fade bays before they become subpixel. Oblique faces use their narrower screen axis. */
    float detail(float screenBay,float screenFloor){return Physics.clamp((Math.min(screenBay,screenFloor)-1.5f)/5,0,1);}
    float[] uv(float length,float height,int seed){float u=(seed*37&255);return new float[]{u,0,u+length/bay,0,u+length/bay,height/floor,u,height/floor};}
}
