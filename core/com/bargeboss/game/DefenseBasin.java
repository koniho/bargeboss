package com.bargeboss.game;

/** A reach of the surveyed Calumet at Turning Basin Five. The local axes are
 * orthonormal world distances along/across the channel, independent of zoom. */
final class DefenseBasin {
    private DefenseBasin(){}
    static final float ENTER=2300,EXIT=1370,OUT=1318;
    static final float HEADING=(float)(-3*StrictMath.PI/4);
    static float x(float u,float v){return (u-v)*RiverCamera.Q;}
    static float y(float u,float v){return (u+v)*RiverCamera.Q;}
    static float along(Body b){return (b.x+b.y)*RiverCamera.Q;}
    static float across(Body b){return (b.y-b.x)*RiverCamera.Q;}
    static final class Site {
        final float u,v,x,y;
        Site(float u,float v){this.u=u;this.v=v;x=x(u,v);y=y(u,v);}
        float distance(Body b){return Physics.length(b.x-x,b.y-y);}
        float screenX(RiverCamera c){return c.screenX(x,y);}
        float screenY(RiverCamera c){return c.screenY(x,y);}
    }
    static final Site TUG=new Site(1375,587);
    static final Site[] BERTH={
        new Site(1495,615),new Site(1640,460),new Site(1734,687),
        new Site(1950,434),new Site(1990,596),new Site(2185,599)
    };
    static final Site[] CRANE={new Site(1468,187),new Site(1740,299),new Site(2040,246)};
    static final Site[] PICK={new Site(1500,395),new Site(1800,462),new Site(2100,405)};
    static final Site[] CREW={new Site(1500,323),new Site(1800,400),new Site(2100,331)};
    static final Site[] LOT={new Site(1592,292),new Site(1892,312),new Site(2192,278)};

    // Through the dogleg at the head of the basin. Rows are along, mill lane, yard lane.
    private static final float[][] ROUTE={
        {1240,318,438},{1380,395,494},{1510,462,545},{1660,528,605},
        {1740,535,620},{1880,494,566},{2020,469,541},{2180,457,535},{2360,460,545}
    };
    static float lane(float u,int lane){
        int i=1;
        while(i<ROUTE.length-1 && u>ROUTE[i][0])i++;
        float[] a=ROUTE[i-1],b=ROUTE[i];
        return a[lane+1]+(b[lane+1]-a[lane+1])*Physics.clamp((u-a[0])/(b[0]-a[0]),0,1);
    }
    static void camera(Game g){
        float w=g.layout.width,h=g.layout.height;
        float scale=Math.min(w/1040,(h-166)/384);
        float base=Math.min(w/RiverCamera.BOARD_WIDTH,(h-104)/RiverCamera.BOARD_HEIGHT);
        g.layout=Layout.focused(w,h,x(1810,501),y(1810,501),scale/base,w*.5f,h*.5f+18);
    }
    static DockView.Crane[] cranes(){
        DockView.Crane[] result=new DockView.Crane[CRANE.length];
        for(int i=0;i<result.length;i++){
            Site from=CRANE[i],to=PICK[i];
            float dx=to.x-from.x,dy=to.y-from.y;
            result[i]=DockView.crane(from.x,from.y,(float)StrictMath.atan2(dy,dx),Physics.length(dx,dy));
        }
        return result;
    }
}
