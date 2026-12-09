package com.bargeboss.game;

/** Island route boost arrows: three open cyan chevrons with a forward chase, a bright forward
 * surge when taken, and a dim rest while the tug's pickup rearms. Reads state only. */
final class IslandBoostView {
    private IslandBoostView(){}
    /** Drawn on the water before island ground, so rims and props cover any overlap. */
    static void water(Game g,Painter p,IslandBoosts b){
        Painter water=new RiverPainter(p,g.layout.camera);
        for(int i=0;i<b.count();i++){
            float age=b.flash[i]>0?1-b.flash[i]/(float)IslandBoosts.FLASH:-1;
            boolean resting=b.spent[0][i]>0 && age<0;
            for(int j=0;j<3;j++){
                // Chase runs nose-ward: the rear chevron lights first.
                float phase=Math.floorMod(g.visualTicks*3-j*20,60)/60f,chase=.35f+.65f*(1-phase)*(1-phase);
                float along=(j-1)*20,alpha=resting?.22f:.55f+.45f*chase,surge=0,width=3.2f;int color=SoftCue.CYAN;
                if(age>=0){
                    float ease=1-(1-age)*(1-age);
                    surge=30*ease;alpha=(1-age)*(1-age);width=3.2f+2.3f*(1-age);
                    color=TriangleShade.mix(0xffffffff,SoftCue.CYAN,Math.min(1,age*2.5f));
                }
                if(alpha<=0)continue;
                chevron(water,b.x[i],b.y[i],b.dx[i],b.dy[i],along+surge,width*2.2f,SoftCue.alpha(color,.18f*alpha));
                chevron(water,b.x[i],b.y[i],b.dx[i],b.dy[i],along+surge,width,SoftCue.alpha(color,.92f*alpha));
            }
        }
    }
    /** One open chevron in arrow-local (along, across) space pointing along (dx, dy). */
    private static void chevron(Painter p,float x,float y,float dx,float dy,float along,float width,int color){
        float tipX=x+dx*(along+7),tipY=y+dy*(along+7);
        for(int side=-1;side<=1;side+=2){
            float tailX=x+dx*(along-7)-dy*side*11,tailY=y+dy*(along-7)+dx*side*11;
            p.line(tailX,tailY,tipX,tipY,width,color);
        }
    }
    /** Boost bar for the tug's active burst and combo. */
    static void hud(Game g,Painter p,IslandBoosts b){
        if(b.ticks[0]<=0 && b.combo[0]<2)return;
        float x=g.layout.width*.5f,y=g.layout.height-70,w=160,f=b.ticks[0]/(float)IslandBoosts.BOOST_TICKS;
        PilotGlass.panel(p,x-w*.5f-14,y-29,w+28,44,PilotGlass.FILL);
        Lettering.centerHeading(p,b.combo[0]>1?"BOOST x"+b.combo[0]:"BOOST",x,y-24,16,PilotGlass.TEXT);
        p.rect(x-w*.5f,y,w,5,PilotGlass.TRACK);
        if(f<=0)return;
        p.rect(x-w*.5f,y,w*f,5,SoftCue.CYAN);
        p.rect(x-w*.5f,y,w*f,1,0xdffff0ce);
        p.material(x-w*.5f+w*f,y+2,16,0,0,10,EffectMaterial.GLOW,0,1,0x802fe6ff);
    }
}
