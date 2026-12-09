package com.bargeboss.game;

/** Three dockside culprits, identified by a sustained searchlight sweep after the boats are safe. */
final class AdriftSuspects {
    static final int COUNT=3,HOLD=120;
    private static final int[] ROWS={5,2,0},COATS={0xff634552,0xff375c78,0xff59603a};
    final float[] x=new float[COUNT],y=new float[COUNT];final int[] progress=new int[COUNT],spark=new int[COUNT];
    final boolean[] found=new boolean[COUNT];int identified,finishTicks;boolean searching;
    private final InstructionPanel panel=new InstructionPanel();private InstructionPanel.Content content;
    AdriftSuspects(){for(int i=0;i<COUNT;i++){float[] d=MontroseHarbor.DOCK_LINES[ROWS[i]];float len=Physics.length(d[2]-d[0],d[3]-d[1]);x[i]=d[2]-(d[2]-d[0])*12/len;y[i]=d[3]-(d[3]-d[1])*12/len;}}
    boolean lit(Game g,int i){
        if(g.spotlight.cone(g,x[i],y[i])<.65f)return false;
        // The beam is above the low floating piers, but cannot see through a land peninsula.
        float dx=x[i]-g.tug.x,dy=y[i]-g.tug.y;int steps=Math.max(1,(int)(Physics.length(dx,dy)/8));
        for(int n=0;n<steps;n++)if(!MontroseHarbor.openWater(g.tug.x+dx*n/steps,g.tug.y+dy*n/steps))return false;
        return true;
    }
    void step(Game g,boolean ready){
        if(ready && !searching){searching=true;
            DialogueBook.Entry e=DialogueBook.find("montrose.loose_boats.search",g);
            String body=e==null?"TAP YOUR TUG TO AIM THE SEARCHLIGHT. HOLD THE BEAM ON EACH OF THREE HOOLIGANS.":e.body;
            int split=body.indexOf(". ");
            content=new InstructionPanel.Content("adrift-search",e==null?"BOATS SAFE / FIND THE HOOLIGANS":e.title,
                    split<0?body:body.substring(0,split+1),
                    split<0?"HOLD THE BEAM STEADY":body.substring(split+2),-1,0,"GAVIN / MONTROSE","RADIO / RX");
            g.radio.receiveAmbientDockmaster();
        }
        panel.step(searching && identified<COUNT?content:null);
        for(int i=0;i<COUNT;i++){
            if(spark[i]>0)spark[i]--;
            if(!searching || found[i])continue;
            if(lit(g,i))progress[i]=Math.min(HOLD,progress[i]+1);else progress[i]=Math.max(0,progress[i]-2);
            if(progress[i]>=HOLD){found[i]=true;identified++;spark[i]=36;g.score+=350;g.haptic(Game.HAPTIC_SUCCESS);g.sounds.complete();g.tell("HOOLIGAN IDENTIFIED / "+identified+" OF "+COUNT);}
        }
        if(identified==COUNT)finishTicks++;
    }
    void objective(Game g,Painter p){
        int nearest=-1;float best=Float.MAX_VALUE;
        for(int i=0;i<COUNT;i++)if(!found[i]){float d=Physics.length(x[i]-g.tug.x,y[i]-g.tug.y);if(d<best){nearest=i;best=d;}}
        if(nearest>=0)MontroseJob.arrow(g,p,x[nearest],y[nearest],"SWEEP DOCK END / SEARCHLIGHT");
    }
    float depth(Game g,int i){return g.layout.camera.screenY(x[i],y[i]);}
    void draw(Game g,Painter p,int i){
        RiverCamera c=g.layout.camera;float sx=c.screenX(x[i],y[i]),sy=c.screenY(x[i],y[i]);
        if(sx<-40 || sx>g.layout.width+40 || sy<-40 || sy>g.layout.height+80)return;
        DockWorkers.suspect(g,p,x[i],y[i],MontroseHarbor.DOCK_RISE,COATS[i],found[i]);
    }
    void overlay(Game g,Painter p){if(!searching)return;
        RiverCamera c=g.layout.camera;
        for(int i=0;i<COUNT;i++){float sx=c.screenX(x[i],y[i]),sy=c.screenY(x[i],y[i])-20*c.scale;
            if(sx<0 || sx>g.layout.width || sy<0 || sy>g.layout.height)continue;
            if(!found[i] && progress[i]>0)SoftCue.ring(p,sx,sy,18,progress[i]/(float)HOLD,SoftCue.CYAN,1.6f);
            if(spark[i]>0)SoftCue.burst(p,sx,sy,12,1-spark[i]/36f,SoftCue.YELLOW);
        }
    }
    void hud(Game g,Painter p){if(searching && !g.conversation())panel.draw(g,p);}
}
