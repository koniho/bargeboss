package com.bargeboss.game;

final class BoatCalloutTest {
    static void run(){
        for(int size=6;size<=10;size++){
            BoatCallout.Text text=BoatCallout.text("SPEED LIMIT? NEVER HEARD OF IT! CAN WE TALK ABOUT THIS?",size);
            if(text.lines.length<2)throw new AssertionError("long boat speech wraps");
            for(String line:text.lines)if(Lettering.boatWidth(line,size)>BoatCallout.WRAP+.01f)throw new AssertionError("wrapped line fits");
            for(float sx:new float[]{0,480,960})for(float sy:new float[]{0,300,600}){
                float x=BoatCallout.textX(sx,960,text),y=BoatCallout.textY(sy,600,text);
                if(x<12 || x+text.width()>948.01f || y<78 || y+text.height()>576.01f)throw new AssertionError("angled speech stays within canvas");
            }
            if(BoatCallout.text("SPEED LIMIT? NEVER HEARD OF IT! CAN WE TALK ABOUT THIS?",size)!=text)throw new AssertionError("stable speech reuses layer");
        }
        System.out.println("Boat callouts: wrapped italic text, angled bounds and reusable layers passed");
    }
}
