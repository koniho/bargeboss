package com.bargeboss.game;

/** One-way boost arrows laid along an island route. Any boat (tug or rival) crossing an
 * arrow in its marked direction gets a short burst; arrows taken back to back build a combo
 * that strengthens the burst. Fixed-step and deterministic; drawing only reads this state. */
final class IslandBoosts {
    static final float REACH=42,MIN_SPEED=20,BOOST=1.4f,COMBO_STEP=.1f,SPACING=230;
    static final int BOOST_TICKS=80,COMBO_TICKS=200,COMBO_CAP=4,REARM=240,FLASH=36,BOATS=4;
    /** Travel within 55 degrees of the arrow counts as following it. */
    private static final float ALIGN_COS=(float)StrictMath.cos(55*StrictMath.PI/180);
    final float[] x,y,dx,dy;
    /** Per boat (0 = tug, 1..3 = rivals) and per arrow rearm ticks. */
    final int[][] spent;
    final int[] ticks=new int[BOATS],combo=new int[BOATS],comboTicks=new int[BOATS],flash;

    /** Arrows on every leg of the ordered route, evenly spaced, pointing along travel. */
    IslandBoosts(float[] routeX,float[] routeY){
        int n=routeX.length,total=0;
        for(int i=0;i<n;i++)total+=perLeg(routeX,routeY,i);
        x=new float[total];y=new float[total];dx=new float[total];dy=new float[total];
        spent=new int[BOATS][total];flash=new int[total];
        int a=0;
        for(int i=0;i<n;i++){
            int j=(i+1)%n,count=perLeg(routeX,routeY,i);
            float lx=routeX[j]-routeX[i],ly=routeY[j]-routeY[i],len=Physics.length(lx,ly);
            for(int k=0;k<count;k++){
                float f=(k+1f)/(count+1);
                x[a]=routeX[i]+lx*f;y[a]=routeY[i]+ly*f;dx[a]=lx/len;dy[a]=ly/len;a++;
            }
        }
    }
    private static int perLeg(float[] routeX,float[] routeY,int i){
        int j=(i+1)%routeX.length;
        return Math.max(1,Math.round(Physics.length(routeX[j]-routeX[i],routeY[j]-routeY[i])/SPACING));
    }
    int count(){return x.length;}
    /** Drive multiplier for one boat right now. */
    float factor(int boat){return ticks[boat]>0?BOOST+COMBO_STEP*(combo[boat]-1):1;}
    /** Start or chain a burst; returns the new combo. */
    int grant(int boat){
        combo[boat]=comboTicks[boat]>0?Math.min(COMBO_CAP,combo[boat]+1):1;
        ticks[boat]=BOOST_TICKS;comboTicks[boat]=COMBO_TICKS;
        return combo[boat];
    }
    boolean following(int arrow,Body b){
        float speed=b.speed();
        return speed>=MIN_SPEED && b.vx*dx[arrow]+b.vy*dy[arrow]>=speed*ALIGN_COS;
    }
    /** One fixed step: timers, then pickups for the tug and each racing rival. */
    void step(Game g,Body[] rivals){
        for(int boat=0;boat<BOATS;boat++){
            if(ticks[boat]>0)ticks[boat]--;
            if(comboTicks[boat]>0 && --comboTicks[boat]==0)combo[boat]=0;
            for(int i=0;i<spent[boat].length;i++)if(spent[boat][i]>0)spent[boat][i]--;
        }
        for(int i=0;i<flash.length;i++)if(flash[i]>0)flash[i]--;
        pickup(g,0,g.tug);
        for(int r=0;r<rivals.length && r+1<BOATS;r++)if(rivals[r].active)pickup(g,r+1,rivals[r]);
    }
    private void pickup(Game g,int boat,Body b){
        for(int i=0;i<x.length;i++){
            if(spent[boat][i]>0 || Physics.length(b.x-x[i],b.y-y[i])>REACH || !following(i,b))continue;
            spent[boat][i]=REARM;flash[i]=FLASH;
            int chain=grant(boat);
            // Rivals flash too: every boosted watercraft shows the same POWER pickup.
            g.bursts.pickup(b.x,b.y,chain);
            if(boat!=0)continue;
            g.score+=25*chain;g.haptic(Game.HAPTIC_TICK);g.sounds.boost();
            if(chain>=3)g.tell(chain==COMBO_CAP?"MAX BOOST!":"BOOST x"+chain+"!");
        }
    }
}
