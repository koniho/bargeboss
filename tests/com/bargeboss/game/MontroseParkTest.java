package com.bargeboss.game;

/** Relief must stay strictly inside dry parkland and leave walking/navigation edges level. */
public final class MontroseParkTest {
    public static void main(String[] args){
        if(MontrosePark.faceCount()!=384)throw new AssertionError("Eight retained varied rises");
        for(int seed=0;seed<10;seed++){
            MontroseTree tree=new MontroseTree(seed,0,0,18,130);
            if(tree.near.sourceFaceCount()>80 || tree.far.sourceFaceCount()>18)throw new AssertionError("Tree topology budget");
        }
        int probes=0;
        for(float[] p:new float[][]{{560,-270},{1450,-130},{310,-490},{1020,1130},{1900,360},{-80,-220},{1020,-220},{1770,-110}})
            if(MontrosePark.height(MontroseHarbor.mapX(p[0]),MontroseHarbor.mapY(p[1]))<8)throw new AssertionError("Missing lawn relief");
        float[] trail={670,1010,790,1050,975,1070,1160,1055,1350,980,1520,860,1645,705,1750,525,1790,340};
        for(int i=0;i<trail.length-2;i+=2)for(int k=0;k<=20;k++){
            float x=trail[i]+(trail[i+2]-trail[i])*k/20,y=trail[i+1]+(trail[i+3]-trail[i+1])*k/20;
            if(MontrosePark.height(MontroseHarbor.mapX(x),MontroseHarbor.mapY(y))!=0)throw new AssertionError("Walking trail must stay level");probes++;
        }
        float[] road={-200,270,200,205,540,155,730,90,810,10,910,-140};
        for(int i=0;i<road.length-2;i+=2)for(int k=0;k<=20;k++){
            float x=road[i]+(road[i+2]-road[i])*k/20,y=road[i+1]+(road[i+3]-road[i+1])*k/20;
            if(MontrosePark.height(MontroseHarbor.mapX(x),MontroseHarbor.mapY(y))!=0)throw new AssertionError("Service road must stay level");probes++;
        }
        float[] coast=MontroseHarbor.COAST;
        for(int i=0;i<coast.length-2;i+=2)for(int k=0;k<=20;k++){
            float x=coast[i]+(coast[i+2]-coast[i])*k/20,y=coast[i+1]+(coast[i+3]-coast[i+1])*k/20;
            if(MontrosePark.height(x,y)!=0)throw new AssertionError("Shoreline elevation changed");probes++;
        }
        for(int y=-1200;y<1400;y+=17)for(int x=-100;x<2200;x+=17){
            float wx=MontroseHarbor.mapX(x),wy=MontroseHarbor.mapY(y),z=MontrosePark.height(wx,wy);
            if(!Float.isFinite(z) || z<0 || z>62.001f)throw new AssertionError("Bounded finite elevation");
            if(z>0 && (MontroseHarbor.openWater(wx,wy) || MontroseBeach.sandy(x,y) || MontroseBeach.buildingArea(x,y)))throw new AssertionError("Relief outside interior lawn");
            if(Math.abs(z-MontrosePark.height(wx+.1f,wy))>.15f)throw new AssertionError("Discontinuous terrain height");probes++;
        }
        System.out.println(probes+" park relief continuity, dry-land and shoreline checks passed");
    }
}
