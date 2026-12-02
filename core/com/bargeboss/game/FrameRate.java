package com.bargeboss.game;

/** Host-fed render telemetry. Never advances simulation or reads a clock itself. */
public final class FrameRate {
    private double last,elapsed;
    private int frames;
    private boolean started;
    private String label="FPS --";
    void reset(){started=false;elapsed=0;frames=0;label="FPS --";}
    public void presented(double seconds){
        if(!Double.isFinite(seconds))return;
        if(!started){last=seconds;started=true;return;}
        double dt=seconds-last;
        if(dt<=0)return;
        last=seconds;
        // Ignore background/resume gaps rather than reporting them as sustained render load.
        if(dt>2){elapsed=0;frames=0;label="FPS --";return;}
        elapsed+=dt;frames++;
        if(elapsed>=.5){label="FPS "+Math.round(frames/elapsed);elapsed=0;frames=0;}
    }
    String label(){return label;}
    void draw(Game g,Painter p){
        if(!g.settings.developerTools || !g.settings.showFps)return;
        // Keep telemetry clear of rounded display corners, including the glyph shadow.
        float size=12,x=g.layout.width-40-Lettering.width(label,size),y=g.layout.height-40;
        Lettering.changingNumbers(p,label,x+1,y+1,size,0xff07121c);
        Lettering.changingNumbers(p,label,x,y,size,0xffffff00);
    }
}
