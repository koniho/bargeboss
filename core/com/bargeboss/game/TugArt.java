package com.bargeboss.game;
/** Long harbor tug: fixed waterline pivot and geometry-owned exhaust registration. */
public final class TugArt {
    public static final float HULL_FRACTION=.78f,SCALE=1;
    public static final float PLAYER_LENGTH=145*.55f;
    private TugArt(){}
    public static float pivotX(int frame){return .5f;}
    public static float pivotY(int frame){return .72f;}
    public static float stackX(int frame){return ModelVesselAnchors.values("stack.main",false)[frame];}
    public static float stackY(int frame){return ModelVesselAnchors.values("stack.main",true)[frame];}
    public static boolean stackReviewed(int frame){return false;}
}
