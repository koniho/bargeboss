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
    static String file(int a){String base=source(a)==0?"model-long-tug-v1":"model-barge-v6";
        return base+(a==24||a==25?"-shadow":a==36||a==37?"-surface":a==21||a==23?"-gold":a==22?"-mint":"")+".png";
    }
    static float offset(String id,float angle,boolean river,boolean vertical){
        int frame=SpriteAtlas.pose(SpriteAtlas.TUG,angle,river);
        return ModelVesselAnchors.values(id,vertical)[frame]-(vertical?.72f:.5f);
    }
}
