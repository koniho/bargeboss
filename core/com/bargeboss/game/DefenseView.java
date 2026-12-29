package com.bargeboss.game;

import static com.bargeboss.game.DefenseBasin.ENTER;
import static com.bargeboss.game.DefenseBasin.EXIT;
import static com.bargeboss.game.DefenseBasin.PICK;
import static com.bargeboss.game.DefenseBasin.lane;
import static com.bargeboss.game.DefenseBasin.x;
import static com.bargeboss.game.DefenseBasin.y;
import com.bargeboss.game.DefenseBasin.Site;
import static com.bargeboss.game.DefenseControls.*;

/** World-space shipping lanes, range previews and feedback from simulated hits.
 * All interface markers project the same site used by the pointer router. */
final class DefenseView {
    private DefenseView(){}
    private static final int GOLD=PilotGlass.AMBER,CYAN=SoftCue.CYAN,RED=SoftCue.RED,CREAM=PilotGlass.TEXT;
    static void water(Game g,Painter world){
        RiverDefense d=g.defense;DefenseControls ui=d.controls;
        for(int i=0;i<2;i++)for(float u=EXIT+12;u<ENTER-16;u+=27){
            float a=lane(u,i),b=lane(u+12,i);
            world.line(x(u,a),y(u,a),x(u+12,b),y(u+12,b),1.5f,0x6628e7ff);
        }
        // Closing the far end of both lanes costs one breach per loaded hull.
        float lo=lane(EXIT,0)-34,hi=lane(EXIT,1)+31;
        for(float v=lo;v<hi;v+=16)world.line(x(EXIT,v),y(EXIT,v),x(EXIT,v+9),y(EXIT,v+9),3,SoftCue.animated(g,0xcfff534b));
        RiverPainter river=(RiverPainter)world;Painter p=river.canvas();RiverCamera c=river.camera;
        for(int i=0;i<2;i++)for(int k=0;k<3;k++){
            float u=ENTER-36-k*316-(g.visualTicks%156)*.24f,v=lane(u,i);
            p.material(c.screenX(x(u,v),y(u,v)),c.screenY(x(u,v),y(u,v)),
                    -31*c.scale,0,0,22*c.scale,ArcadeFx.CHEVRON,0,1,0x9928e7ff);
        }
        if(ui.kind==BERTH){
            RiverDefense.Battery gun=d.guns[ui.site];Site site=DefenseBasin.BERTH[ui.site];
            radius(p,c,site,gun==null?192:gun.range(),CYAN);
            if(gun==null)radius(p,c,site,238,SoftCue.alpha(GOLD,.65f));
        }else if(ui.kind==CREW || ui.transfer>=0 || d.hold){
            for(int i=0;i<d.docks.length;i++)if(ui.site==i || ui.transfer>=0 && !d.docks[i].staffed || d.hold && d.docks[i].staffed && d.docks[i].load==null)
                radius(p,c,PICK[i],RiverDefense.CREW_RANGE,GOLD);
        }
    }
    private static void radius(Painter p,RiverCamera c,Site at,float r,int color){
        float x=at.screenX(c),y=at.screenY(c),w=r*2*c.scale/.98f;
        p.material(x,y,w,0,0,w*RiverCamera.DEPTH,EffectMaterial.RING,2.6f/w,1,SoftCue.alpha(color,.8f));
        p.material(x,y,w,0,0,w*RiverCamera.DEPTH,EffectMaterial.RING,8/w,1,SoftCue.alpha(color,.14f));
    }
    static void action(Game g,Painter p){
        RiverDefense d=g.defense;RiverCamera c=g.layout.camera;
        for(int i=0;i<d.guns.length;i++)if(d.guns[i]!=null)shot(g,p,d.guns[i],g.cargo[i]);
        for(RiverDefense.Shipment s:d.ships)if(s!=null && s.inbound()){
            Body b=s.hull;float x=c.screenX(b.x,b.y),y=c.screenY(b.x,b.y)-(10+WaterSurface.lift(g,b))*c.scale;
            if(d.priority==b)SoftCue.target(g,p,x,y,38*c.scale,1,GOLD,1.2f);
            float top=y-23*c.scale,w=50*c.scale;
            int color=s.flash>0?CREAM:DefenseBasin.along(b)<EXIT+190?RED:0xffff9a49;
            p.rect(x-w/2-2,top-2,w+4,8,0xed081423);
            p.rect(x-w/2,top,w*s.hp/s.armor,4,color);
            if(d.crane(b)>=0){
                float pin=x-w/2-11;
                p.circle(pin,top+2,10,0xef101c30);PilotGlass.tick(p,pin-2,top+2,4,GOLD);
            }
            if(d.horn>0 || s.slow>0)p.rect(x-w/2,top+5,w,1.4f,CYAN);
        }
        for(int k=0;k<=LOT;k++)for(int i=0;i<sites(k).length;i++)marker(g,p,k,i);
        for(int i=0;i<d.docks.length;i++){
            RiverDefense.Dock dock=d.docks[i];
            if(dock.landed<=0)continue;
            String label=RiverDefense.reward(dock.kind);
            // Keep the full payout to the left of the adjacent factory name.
            float left=DefenseBasin.LOT[i].screenX(c)-68-Lettering.width(label,12)*.5f;
            float center=Math.min(DefenseBasin.CREW[i].screenX(c),left);
            award(p,label,center,markerY(g,CREW,i)-32-(86-dock.landed)*.31f,dock.landed);
        }
        if(d.horn>0){
            float t=1-(d.horn%60)/60f;
            SoftCue.ring(p,c.screenX(g.tug.x,g.tug.y),c.screenY(g.tug.x,g.tug.y)-13*c.scale,40+t*48,1,SoftCue.alpha(CYAN,1-t),1.2f);
        }
    }
    private static void award(Painter p,String s,float x,float y,int ticks){
        float width=Lettering.width(s,12)+18,alpha=Math.min(1,ticks/20f);
        p.rect(x-width/2,y-5,width,22,SoftCue.alpha(0xee101c30,alpha));
        Lettering.center(p,s,x,y,12,SoftCue.alpha(GOLD,alpha));
    }
    private static void marker(Game g,Painter p,int kind,int i){
        RiverCamera c=g.layout.camera;RiverDefense d=g.defense;DefenseControls ui=d.controls;
        float x=sites(kind)[i].screenX(c),y=markerY(g,kind,i);
        boolean selected=ui.kind==kind && ui.site==i;
        int ink=selected?GOLD:kind==BERTH?CYAN:kind==CREW?GOLD:CREAM;
        boolean first=ui.kind==NONE && d.wave==0 && !d.running;
        boolean prompt=first && (d.gunCount()==0?kind==BERTH && i==2:d.crewCount()==0 && kind==CREW && i==d.suggestedCrew());
        if(ui.transfer>=0 && (kind!=CREW || d.docks[i].staffed && ui.transfer!=i))return;
        if(kind==BERTH && d.guns[i]!=null){
            RiverDefense.Battery a=d.guns[i];
            if(selected)SoftCue.target(g,p,x,y,41*c.scale,1,GOLD,1.1f);
            for(int k=0;k<a.level;k++){
                float cx=x+(k-(a.level-1)*.5f)*10,cy=y+21*c.scale;
                p.line(cx-3,cy,cx,cy-3,2.2f,ink);p.line(cx,cy-3,cx+3,cy,2.2f,ink);
            }
            return;
        }
        if(kind==LOT && d.plants[i]!=null){
            RiverDefense.Plant a=d.plants[i];float yy=y+24*c.scale;
            if(a.pulse>0){
                SoftCue.burst(p,x,y,17,1-a.pulse/48f,GOLD);
                if(a.type!=RiverDefense.POWER && a.ticks>0)award(p,a.type==RiverDefense.MILL?"+1 steel":"+1 part",x,yy-50+a.pulse*.3f,a.pulse);
            }
            if(selected)SoftCue.target(g,p,x,y,36,1,GOLD,1.1f);
            float base=yy+15*c.scale;
            String name=RiverDefense.NAMES[a.type];
            float w=Lettering.width(name,10)+18;
            p.rect(x-w*.5f,base-4,w,20,0xf4101c30);
            Lettering.center(p,name,x,base,10,CREAM);
            p.rect(x-w*.5f,base+13,w*(a.period()>0?a.ticks/(float)a.period():1),2,GOLD);
            return;
        }
        if(kind==CREW && d.docks[i].staffed){
            Body b=d.docks[i].load;
            if(selected)SoftCue.target(g,p,x,y,27,1,GOLD,1.2f);
            if(b!=null)SoftCue.ring(p,x,y,25,b.unloadingTicks/(float)Game.UNLOAD_TICKS,GOLD,1.6f);
            else {p.circle(x,y,10,0xef101c30);PilotGlass.tick(p,x-2,y,4,GOLD);}
            return;
        }
        if(selected || prompt || ui.transfer>=0)SoftCue.target(g,p,x,y,22,1,selected?GOLD:ink,1.2f);
        if(kind==BERTH){
            float w=65*c.scale,h=31*c.scale;
            for(int side=-1;side<=1;side+=2)for(int end=-1;end<=1;end+=2){
                float xx=x+side*w*.5f,yy=y+end*h*.5f;
                p.line(xx,yy,xx-side*13,yy,1.9f,SoftCue.alpha(ink,.78f));
                p.line(xx,yy,xx,yy-end*7,1.9f,SoftCue.alpha(ink,.78f));
            }
            p.line(x-7,y,x+7,y,3.2f,ink);p.line(x,y-7,x,y+7,3.2f,ink);
        }else{
            PilotGlass.panel(p,x-18,y-16,36,32,0xe6101c30);
            if(kind==CREW)helmet(p,x,y,ink);else factory(p,x,y,ink);
        }
    }
    static void helmet(Painter p,float x,float y,int ink){
        p.circle(x,y+1,8,ink);p.rect(x-9,y+2,18,8,PilotGlass.NAVY);
        p.rect(x-11,y+2,22,3,ink);p.rect(x-3,y-8,6,8,PilotGlass.NAVY);p.rect(x-1.5f,y-9,3,9,ink);
    }
    static void factory(Painter p,float x,float y,int ink){
        p.poly(new float[]{x-10,y+7,x-10,y-2,x-3,y-6,x-3,y-2,x+4,y-6,x+4,y-2,x+6,y-2,x+6,y-9,x+10,y-9,x+10,y+7},ink);
        for(int j=-1;j<=1;j++)p.rect(x+j*6-1.5f,y+1,3,3,PilotGlass.NAVY);
    }
    private static void shot(Game g,Painter p,RiverDefense.Battery a,Body b){
        RiverCamera c=g.layout.camera;boolean jet=a.weapon==RiverDefense.JET;
        int color=jet?CYAN:0xffffae3b;
        float tx=c.screenX(a.tx,a.ty),ty=c.screenY(a.tx,a.ty)-11*c.scale;
        if(a.flight>0){
            float t=1-a.flight/(float)a.travel();
            float sx=c.screenX(a.sx,a.sy),sy=c.screenY(a.sx,a.sy)-((jet?22*ArticulatedModel.Z_SCALE:14)+WaterSurface.lift(g,b))*c.scale;
            float lift=(jet?42:202)*c.scale;
            float x=sx+(tx-sx)*t,y=sy+(ty-sy)*t-lift*t*(1-t);
            float next=Math.max(0,t-(jet?.45f:.18f));
            float xx=sx+(tx-sx)*next,yy=sy+(ty-sy)*next-lift*next*(1-next);
            p.line(xx,yy,x,y,6,SoftCue.alpha(color,.22f));p.line(xx,yy,x,y,2.8f,color);
            p.circle(x,y,jet?2.6f:3.7f,CREAM);SoftCue.dot(p,x,y,7,SoftCue.alpha(color,.6f));
        }
        if(a.hit>0){
            float r=(jet?40:88)*c.scale;
            p.material(tx,ty,r,0,0,r,ArcadeFx.BURST,jet?6:11,ArcadeFx.progress(12-a.hit,12),color);
        }
    }
}
