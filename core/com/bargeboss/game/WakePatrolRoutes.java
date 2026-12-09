package com.bargeboss.game;

/** Bounded, shared fairway graph. A 30-unit swept disc clears the largest racer at every heading. */
final class WakePatrolRoutes {
    static final float CLEARANCE=30;
    static final float[] POINTS=WakePatrolRouteData.POINTS;
    static final int COUNT=POINTS.length/2;
    static final boolean[][] LINKS=links();
    static final int[][] NEXT=paths();
    private static boolean[][] links(){
        boolean[][] links=new boolean[COUNT][COUNT];int[] e=WakePatrolRouteData.EDGES;
        for(int i=0;i<e.length;i+=2)links[e[i]][e[i+1]]=links[e[i+1]][e[i]]=true;
        return links;
    }
    private static int[][] paths(){
        float[][] d=new float[COUNT][COUNT];int[][] next=new int[COUNT][COUNT];
        for(int a=0;a<COUNT;a++)for(int b=0;b<COUNT;b++){
            d[a][b]=a==b?0:LINKS[a][b]?Physics.length(x(a)-x(b),y(a)-y(b)):Float.POSITIVE_INFINITY;
            next[a][b]=a==b || LINKS[a][b]?b:-1;
        }
        for(int k=0;k<COUNT;k++)for(int a=0;a<COUNT;a++)for(int b=0;b<COUNT;b++)
            if(d[a][k]+d[k][b]<d[a][b]){d[a][b]=d[a][k]+d[k][b];next[a][b]=next[a][k];}
        return next;
    }
    static float x(int i){return POINTS[i*2];}
    static float y(int i){return POINTS[i*2+1];}
    static boolean clear(float ax,float ay,float bx,float by){
        int steps=Math.max(1,(int)StrictMath.ceil(Physics.length(bx-ax,by-ay)/10));
        for(int i=0;i<=steps;i++)if(!clearPoint(ax+(bx-ax)*i/steps,ay+(by-ay)*i/steps))return false;
        return true;
    }
    static boolean clearPoint(float x,float y){
        if(x>-420 && x<-240 && y>-660 && y<-180)return false;
        if(!MontroseHarbor.contains(x,y) || nearEdges(MontroseHarbor.COAST,x,y,CLEARANCE,false))return false;
        for(float[] d:MontroseHarbor.DOCKS)if(nearEdges(d,x,y,CLEARANCE,true))return false;
        for(MooredBoats.Berth b:MooredBoats.BERTHS)
            if(Math.abs(x-b.x)<b.length+30 && Math.abs(y-b.y)<b.length+30 &&
                    (PolygonWater.contains(b.hull,x,y) || nearEdges(b.hull,x,y,CLEARANCE,true)))return false;
        return true;
    }
    private static boolean nearEdges(float[] p,float x,float y,float r,boolean closed){
        for(int i=0;i<(closed?p.length:p.length-2);i+=2){int j=(i+2)%p.length;
            float ax=p[i],ay=p[i+1],dx=p[j]-ax,dy=p[j+1]-ay;
            if(x<Math.min(ax,p[j])-r || x>Math.max(ax,p[j])+r || y<Math.min(ay,p[j+1])-r || y>Math.max(ay,p[j+1])+r)continue;
            float t=Physics.clamp(((x-ax)*dx+(y-ay)*dy)/Math.max(.001f,dx*dx+dy*dy),0,1);
            float ex=x-ax-dx*t,ey=y-ay-dy*t;if(ex*ex+ey*ey<r*r)return true;
        }return false;
    }
    /** Only used on a delayed recovery beat, never while drawing. */
    static int reachable(float x,float y,int avoid){
        int best=-1;float distance=Float.POSITIVE_INFINITY;
        for(int i=0;i<COUNT;i++){float d=Physics.length(x(i)-x,y(i)-y);
            if(i!=avoid && d<distance && d<500 && clear(x,y,x(i),y(i))){best=i;distance=d;}}
        return best;
    }
}
