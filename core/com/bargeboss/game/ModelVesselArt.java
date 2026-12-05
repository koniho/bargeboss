package com.bargeboss.game;
/** Isolated phone art trial. Shared frame metadata; never changes gameplay dimensions. */
public final class ModelVesselArt {
    private ModelVesselArt(){}
    static int source(int a){
        if(a==61 || a>=104 && a<=107)return 104;
        if(a==21||a==22||a==25||a==37)return 1;
        if(a==23||a==24||a==36)return 0;
        return a==0||a==1?a:-1;
    }
    static boolean family(int a){return source(a)>=0;}
    static boolean padded(int a){return a==21||a==22||a==23||a==24||a==25||a==105||a==107;}
    static int count(int a){return a==24||a==25||a==105?128:a==36||a==37||a==106?256:64;}
    static String file(int a){
        if(source(a)==104)return a==61?"model-short-teacher-v1.png":a==105?"model-short-tug-shadow-v1.png":a==106?"model-tug-v7-surface.png":a==107?"model-tug-v7-gold.png":"model-tug-v7.png";
        String base=source(a)==0?"model-long-tug-v1":"model-barge-v6";
        return base+(a==24||a==25?"-shadow":a==36||a==37?"-surface":a==21||a==23?"-gold":a==22?"-mint":"")+".png";
    }
    static float offset(Body body,String id,float angle,boolean river,boolean vertical){
        if(body.longTug)return offset(id,angle,river,vertical);
        if(id.startsWith("stack."))id="stack.main";
        if(id.equals("light.roof.work"))id="light.mast";
        int frame=SpriteAtlas.pose(SpriteAtlas.SHORT_TUG,angle,river);
        return ShortTugAnchors.values(id,vertical)[frame]-(vertical?.72f:.5f);
    }
    static float offset(String id,float angle,boolean river,boolean vertical){
        int frame=SpriteAtlas.pose(SpriteAtlas.TUG,angle,river);
        return ModelVesselAnchors.values(id,vertical)[frame]-(vertical?.72f:.5f);
    }
}
