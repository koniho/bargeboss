package com.bargeboss.game;

/** Reserved dry work plots; level authoring stays separate from reusable NPC behavior. */
final class ConstructionSites {
    static final float SIZE=192;
    static final float[][] PLOTS=plots();
    private static float[][] plots(){
        java.util.ArrayList<float[]> chosen=new java.util.ArrayList<float[]>();
        for(float[] preferred:new float[][]{{650,500},{-850,500},{350,-1300},{-1800,200}}){
            float best=Float.MAX_VALUE,bx=0,by=0;
            for(int row=IndustrialRoadView.MIN_ROW;row+3<IndustrialRoadView.MAX_ROW;row++)for(int col=IndustrialRoadView.MIN_COL;col+3<IndustrialRoadView.MAX_COL;col++){
                if(Math.floorMod(col,5)>1 || Math.floorMod(row,5)>1)continue;
                float x=col*64,y=row*64;
                if(!IndustrialRoadView.clearance(x,y,SIZE,SIZE,24) || !TrainingScenery.nearWater(x,y,SIZE,SIZE)
                        || !CalumetArt.clearFactory(x-8,y-8,SIZE+16,SIZE+16))continue;
                boolean clear=true;
                for(int r=row;r<row+3;r++)for(int c=col;c<col+3;c++)if(IndustrialRoadView.roadClear(c,r))clear=false;
                if(!IndustrialRoadView.roadClear(col-1,row) && !IndustrialRoadView.roadClear(col,row-1))clear=false;
                for(float[] old:chosen)if(Physics.length(x-old[0],y-old[1])<400)clear=false;
                if(!clear)continue;
                float distance=Physics.length(x+96-preferred[0],y+96-preferred[1]);
                if(distance<best){best=distance;bx=x;by=y;}
            }
            if(best<Float.MAX_VALUE)chosen.add(new float[]{bx,by});
        }
        return chosen.toArray(new float[chosen.size()][]);
    }
    static boolean overlaps(float x,float y,float w,float h){
        for(float[] p:PLOTS)if(x<p[0]+SIZE+8 && x+w>p[0]-8 && y<p[1]+SIZE+8 && y+h>p[1]-8)return true;
        return false;
    }
    private ConstructionSites(){}
}
