package com.bargeboss.game;

/** Shared opaque face-material identities. UV distance is measured in model/world units. */
public final class SurfaceMaterial {
    public static final int RUST=0,CONCRETE=1,SAFETY=2,STEEL=3,WOOD=4,CORRUGATED=5,GRASS=6,FOLIAGE=7,STONE=8,PAINTED_METAL=9,DIRT=10,SAND=11;
    public static final int GLASS_FACADE=12,STONE_FACADE=13,BRICK_FACADE=14;
    /** Flat emissive model lenses bypass scenery grading and material shaders. */
    public static final int EMISSIVE=-2;
    /** Shared lighting is already applied; hosts retain the base procedural texture. */
    public static final int LIT=256;
    public static int base(int material){return material<0?material:material&~LIT;}
    /** New surface modes occupy their own range, away from foam/shore/light commands. */
    public static int shaderKind(int material){int m=base(material);return m<6?14+m:38+m;}
    private SurfaceMaterial(){}
}
