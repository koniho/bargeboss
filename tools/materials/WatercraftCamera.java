package com.bargeboss.game;
/** Shared authoring camera for model-based watercraft, anchors and visibility rays. */
public final class WatercraftCamera {
    public static final double DISTANCE=600;
    public static final double DEPTH=1/StrictMath.sqrt(3),HEIGHT=StrictMath.sqrt(2.0/3);
    private WatercraftCamera(){}
    public static double factor(double depth,double distance){
        if(distance==0)return 1; // Explicit orthographic comparison only.
        if(!Double.isFinite(distance)||distance<=depth)throw new IllegalArgumentException("Watercraft intersects camera plane");
        return distance/(distance-depth);
    }
}
