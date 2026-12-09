package com.bargeboss.game;
import java.util.*;
/** Offline route authoring: connect survey-safe waypoints through a 25-unit grid and simplify visible spans. */
public class WakeRouteAuthor {
    static final float[] GOALS={
        -140,-700,-40,-810,170,-830,400,-840,460,-740,380,-700,260,-670,210,-660,0,-620,
        -70,-540,-20,-420,200,-430,390,-470,520,-500,670,-520,920,-630,1080,-640,1340,-680,
        1500,-790,1740,-900,1730,-980,1760,-900,1900,-820,1710,-740,1520,-640,1400,-540,
        1200,-460,960,-450,730,-390,490,-240,280,-200,0,-200,-100,-100,
        740,-900,940,-870,1170,-1030,1320,-1050,1470,-1070,1650,-1030,
        580,-710,900,-760,1050,-820,1350,-900,1520,-880,
        570,-130,880,-110,1130,-160,1310,-270,1510,-400,1750,-520,1840,-660,
        -80,200,120,580,900,900,2200,900,3000,400,3300,-1000,3100,-2500,
        2790,-3000,2150,-2300,1650,-2450,1050,-2750,450,-3100,0,-3500,1000,-3150,1900,-2800
    };
 static final int STEP=25,COLS=161,ROWS=205,N=COLS*ROWS;static final float LEFT=-500,TOP=-4000;
 static float x(int i){return LEFT+(i%COLS)*STEP;}static float y(int i){return TOP+(i/COLS)*STEP;}
 public static void main(String[]args){
 boolean[] free=new boolean[N];int[] prev=new int[N],queue=new int[N];Arrays.fill(prev,-1);
 for(int i=0;i<N;i++)free[i]=WakePatrolRoutes.clearPoint(x(i),y(i));
 int root=nearest(-140,-700,free,null);int head=0,tail=0;prev[root]=root;queue[tail++]=root;
 while(head<tail){int a=queue[head++];for(int dy=-1;dy<=1;dy++)for(int dx=-1;dx<=1;dx++){
 int cx=a%COLS+dx,cy=a/COLS+dy;if(cx<0||cx>=COLS||cy<0||cy>=ROWS)continue;int b=cy*COLS+cx;
 if(free[b]&&prev[b]<0&&WakePatrolRoutes.clear(x(a),y(a),x(b),y(b))){prev[b]=a;queue[tail++]=b;}
 }}
 ArrayList<Integer> points=new ArrayList<Integer>();points.add(root);
 for(int k=0;k<GOALS.length/2;k++){
 int end=nearest(GOALS[k*2],GOALS[k*2+1],free,prev);
 float delta=Physics.length(x(end)-GOALS[k*2],y(end)-GOALS[k*2+1]);
 System.err.println("goal "+k+" offset "+delta);
 ArrayList<Integer> reverse=new ArrayList<Integer>();for(int i=end;;i=prev[i]){reverse.add(i);if(i==root)break;}
 Collections.reverse(reverse);int a=0;while(a<reverse.size()-1){int b=reverse.size()-1;
 while(b>a+1&&!WakePatrolRoutes.clear(x(reverse.get(a)),y(reverse.get(a)),x(reverse.get(b)),y(reverse.get(b))))b--;
 if(!points.contains(reverse.get(b)))points.add(reverse.get(b));a=b;
 }
 }
 System.out.println("package com.bargeboss.game;\n\n/** Survey-clear route graph; regenerate with tools/WakeRouteAuthor.java. */\nfinal class WakePatrolRouteData {\n    static final float[] POINTS={");for(int i:points)System.out.println((int)x(i)+","+(int)y(i)+",");
 System.out.println("    };\n    static final int[] EDGES={");int edges=0;for(int a=0;a<points.size();a++)for(int b=0;b<a;b++){
 int aa=points.get(a),bb=points.get(b);if(WakePatrolRoutes.clear(x(aa),y(aa),x(bb),y(bb))){System.out.println(a+","+b+",");edges++;}}
 System.out.println("    };\n}");
 System.err.println("reachable="+tail+" points="+points.size()+" edges="+edges);
 }
 static int nearest(float x,float y,boolean[]free,int[]prev){int best=-1;float d=Float.POSITIVE_INFINITY;
 for(int i=0;i<N;i++)if(free[i]&&(prev==null||prev[i]>=0)){float dd=Physics.length(x(i)-x,y(i)-y);if(dd<d){best=i;d=dd;}}return best;}
}
