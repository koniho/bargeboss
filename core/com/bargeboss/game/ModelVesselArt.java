package com.bargeboss.game;
/** Isolated phone art trial. Shared frame metadata; never changes gameplay dimensions. */
public final class ModelVesselArt {
    private ModelVesselArt(){}
    static int source(int a){
        if(a==61)return 0;
        if(a==21||a==22||a==25||a==37)return 1;
        if(a==23||a==24||a==36)return 0;
        return a==0||a==1?a:-1;
    }
    static boolean family(int a){return source(a)>=0;}
    static boolean padded(int a){return a==21||a==22||a==23||a==24||a==25;}
    static int count(int a){return a==24||a==25?128:a==36||a==37?256:64;}
    static String file(int a){String base=source(a)==0?"model-tug-v7":"model-barge-v5";
        return base+(a==24||a==25?"-shadow":a==36||a==37?"-surface":a==21||a==23?"-gold":a==22?"-mint":"")+".png";
    }
    static float offset(String id,float angle,boolean river,boolean vertical){
        float heading=angle/(float)(StrictMath.PI/32)+(river?RiverCamera.DIRECTION_OFFSET*2:0);
        int whole=(int)StrictMath.floor(heading),a=(whole%64+64)%64,b=(a+1)%64;float t=heading-whole;t=t*t*(3-2*t);
        float[] values=ModelVesselAnchors.values(id,vertical);
        return values[a]+(values[b]-values[a])*t-(vertical?.72f:.5f);
    }
}
