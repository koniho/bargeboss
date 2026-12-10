package com.bargeboss.game;

import java.util.ArrayList;

/** Live shoreline response over immutable, short shore strips. Never part of StaticTerrain. */
public final class ShorelineView {
    static final float MAX_LENGTH=48,FOAM_WIDTH=12,WET_HEIGHT=6,SHALLOW_WIDTH=42;
    private static final class PracticeSegments {static final Segment[] DATA=calumet();}
    private static final class MarinaSegments {static final Segment[] DATA=marina();}
    private ShorelineView(){}
    /** Prepare fixed level geometry during reset, outside active drawing. */
    public static void prepare(boolean marina){segments(marina);if(marina){DockTopLight.prepare();MontroseBeachShore.prepare();}}
    public static void prepare(Game g){
        segments(g);if(g.montroseStage()){DockTopLight.prepare();MontroseBeachShore.prepare();}
    }
    static final class Segment {
        final float ax,ay,bx,by,nx,ny,u0,u1,rise,height;
        final boolean wallVisible;
        final float width;
        final float[] shallow,shallowUV,projectedShallow=new float[8];
        final float[] foam,foamUV,wallUV,projectedFoam=new float[8],projectedWall=new float[8];
        Segment(float x,float y,float xx,float yy,float normalX,float normalY,float u,float end,float height){
            ax=x;ay=y;bx=xx;by=yy;nx=normalX;ny=normalY;u0=u;u1=end;rise=Math.min(WET_HEIGHT,height);this.height=height;
            wallVisible=-nx+ny>.001f;
            width=height==0?42:height<=MontroseHarbor.DOCK_RISE?9:22;
            shallow=new float[]{ax,ay,bx,by,bx+nx*width,by+ny*width,ax+nx*width,ay+ny*width};
            shallowUV=new float[]{u0,0,u1,0,u1,1,u0,1};
            foam=new float[]{ax,ay,bx,by,bx+nx*FOAM_WIDTH,by+ny*FOAM_WIDTH,ax+nx*FOAM_WIDTH,ay+ny*FOAM_WIDTH};
            foamUV=new float[]{u0,0,u1,0,u1,FOAM_WIDTH,u0,FOAM_WIDTH};
            wallUV=new float[]{u0,0,u1,0,u1,rise,u0,rise};
        }
    }
    private static Segment[] calumet(){ArrayList<Segment> out=new ArrayList<Segment>();float[] bank=TrainingChannel.WATER_BOUNDARY;float u=0;
        for(int i=0;i<bank.length;i+=2){int next=(i+2)%bank.length;u=edge(out,bank[i],bank[i+1],bank[next],bank[next+1],u,GroundArt.LAND_RISE,false);}
        return finish(out);
    }
    private static Segment[] marina(){ArrayList<Segment> out=new ArrayList<Segment>();float[] coast=MontroseHarbor.COAST;float u=0;
        for(int i=0;i<coast.length-2;i+=2){float x=(coast[i]+coast[i+2])*.5f,y=(coast[i+1]+coast[i+3])*.5f;
            if(MontroseBeach.beachEdge(coast[i],coast[i+1],coast[i+2],coast[i+3]))continue;
            u=edge(out,coast[i],coast[i+1],coast[i+2],coast[i+3],u,MontroseShoreArt.riseAt(x,y),true);}
        // DOCK_EDGES already excludes internal seams between overlapping deck pieces.
        for(float[] e:MontroseShoreArt.DOCK_EDGES)u=edge(out,e[0],e[1],e[2],e[3],u,MontroseHarbor.DOCK_RISE,true);
        return finish(out);
    }
    private static boolean water(int stage,SurveyLevel level,float x,float y){return level!=null?level.contains(x,y):stage==1?MontroseHarbor.contains(x,y):CalumetMap.contains(x,y);}
    /** Seawall receivers along a survey coast; open play bounds are skipped. */
    static Segment[] polygon(SurveyLevel level){ArrayList<Segment> out=new ArrayList<Segment>();float u=0;float[] bank=level.coast();HarborPolygonGeometry geo=level.geometry();
        for(int i=0;i<bank.length;i+=2){int j=(i+2)%bank.length;if(geo.shoreEdge(bank[i],bank[i+1],bank[j],bank[j+1]))u=edge(out,bank[i],bank[i+1],bank[j],bank[j+1],u,geo.edgeRise(bank[i],bank[i+1],bank[j],bank[j+1]),-1,level);}
        return finish(out);
    }
    static HarborPolygonGeometry.Index index(Segment[] s){float[][] boxes=new float[s.length][];
        for(int i=0;i<s.length;i++)boxes[i]=new float[]{Math.min(s[i].ax,s[i].bx)-SHALLOW_WIDTH*2,Math.min(s[i].ay,s[i].by)-SHALLOW_WIDTH*2,Math.max(s[i].ax,s[i].bx)+SHALLOW_WIDTH*2,Math.max(s[i].ay,s[i].by)+SHALLOW_WIDTH*2};
        return new HarborPolygonGeometry.Index(boxes);
    }
    static float edge(ArrayList<Segment> out,float ax,float ay,float bx,float by,float u,float rise,boolean marina){return edge(out,ax,ay,bx,by,u,rise,marina?1:0,null);}
    private static float edge(ArrayList<Segment> out,float ax,float ay,float bx,float by,float u,float rise,int stage,SurveyLevel level){
        float dx=bx-ax,dy=by-ay,length=Physics.length(dx,dy);if(length<.01f)return u;
        float nx=-dy/length,ny=dx/length;
        int count=Math.max(1,(int)StrictMath.ceil(length/MAX_LENGTH));
        for(int i=0;i<count;i++){float a=i/(float)count,b=(i+1)/(float)count;
            float x=ax+dx*a,y=ay+dy*a,xx=ax+dx*b,yy=ay+dy*b,mx=(x+xx)*.5f,my=(y+yy)*.5f;
            float normalX=nx,normalY=ny;
            if(!water(stage,level,mx+normalX*.5f,my+normalY*.5f)){normalX=-normalX;normalY=-normalY;}
            // A dock root may cover a short coast section; omit that buried receiver.
            if(!water(stage,level,mx+normalX*.5f,my+normalY*.5f))continue;
            out.add(new Segment(x,y,xx,yy,normalX,normalY,u+length*a,u+length*b,rise));}
        return u+length;
    }
    /** Join connected strips once at preparation, avoiding doubled alpha at ordinary corners. */
    static Segment[] finish(ArrayList<Segment> out){
        Segment[] strips=out.toArray(new Segment[out.size()]);
        for(int i=0;i<strips.length;i++){
            Segment a=strips[i],b=strips[(i+1)%strips.length];
            if(Math.abs(a.bx-b.ax)>.01f || Math.abs(a.by-b.ay)>.01f || a.width!=b.width)continue;
            float dot=a.nx*b.nx+a.ny*b.ny;if(dot<-.5f)continue;
            float x=a.bx+(a.nx+b.nx)*a.width/(1+dot),y=a.by+(a.ny+b.ny)*a.width/(1+dot);
            // Keep tiny dock pieces convex when an acute concave miter would cross its far end.
            float la=Physics.length(a.bx-a.ax,a.by-a.ay),lb=Physics.length(b.bx-b.ax,b.by-b.ay);
            float slide=Math.abs((x-a.bx)*(-a.ny)+(y-a.by)*a.nx);
            if(slide>Math.min(la,lb)*.45f)continue;
            a.shallow[4]=b.shallow[6]=x;a.shallow[5]=b.shallow[7]=y;
        }
        return strips;
    }
    static boolean refined(Game g){return g.settings.waterCaustics && !g.settings.waterCausticsLegacy && g.settings.waterDetail>0;}
    static Segment[] segments(boolean marina){return marina?MarinaSegments.DATA:PracticeSegments.DATA;}
    static Segment[] segments(Game g){SurveyLevel level=g.level();return level!=null?level.shoreline():segments(g.montroseStage());}
    static Segment[] near(Game g,float l,float t,float r,float b){
        SurveyLevel level=g.level();if(level==null)return segments(g);
        Segment[] all=level.shoreline();HarborPolygonGeometry.Index index=level.shorelineIndex();
        int[] candidates=index.area(l,t,r,b);Segment[] result=new Segment[candidates.length];for(int i=0;i<result.length;i++)result[i]=all[candidates[i]];return result;
    }
    private static Segment[] visible(Game g){RiverCamera c=g.layout.camera;float l=Float.MAX_VALUE,t=l,r=-l,b=-l;
        for(int i=0;i<4;i++){float sx=i%2==0?-32:g.layout.width+32,sy=i<2?-32:g.layout.height+32+g.maxLandRise()*c.scale;
            float x=c.worldX(sx,sy),y=c.worldY(sx,sy);l=Math.min(l,x);t=Math.min(t,y);r=Math.max(r,x);b=Math.max(b,y);}
        return near(g,l,t,r,b);
    }
    static float phase(Game g){return g.visualTicks*Physics.DT;}
    static float energy(Game g,Segment s){return Physics.clamp(g.water.energy(g,(s.ax+s.bx)*.5f+s.nx*6,(s.ay+s.by)*.5f+s.ny*6,null)/1.8f,0,1);}
    private static boolean project(Game g,Segment s,boolean wall){
        RiverCamera c=g.layout.camera;float[] out=wall?s.projectedWall:s.projectedFoam;
        float l=Float.MAX_VALUE,t=l,r=-l,b=-l;
        for(int i=0;i<8;i+=2){float x,y;
            if(wall){boolean end=i==2 || i==4;x=end?s.bx:s.ax;y=end?s.by:s.ay;}else{x=s.foam[i];y=s.foam[i+1];}
            float sx=c.screenX(x,y),sy=c.screenY(x,y)-(wall && i>=4?s.rise*c.scale:0);
            out[i]=sx;out[i+1]=sy;l=Math.min(l,sx);r=Math.max(r,sx);t=Math.min(t,sy);b=Math.max(b,sy);
        }
        return r>=-2 && l<=g.layout.width+2 && b>=-2 && t<=g.layout.height+2;
    }
    private static float detail(Game g,Segment s){
        return g.montroseStage() && s.height<=MontroseHarbor.DOCK_RISE
                ?SceneDetail.dockWater(g,(s.ax+s.bx)*.5f,(s.ay+s.by)*.5f):1;
    }
    /** Before opaque ground: raised tops and walls cover corner overlaps and landward pixels. */
    public static void water(Game g,Painter p){if(refined(g)){refinedWater(g,p,visible(g));return;}for(Segment s:visible(g)){
        float detail=detail(g,s);if(detail<.01f || !project(g,s,false))continue;
        p.shoreline(s.projectedFoam,s.foamUV,phase(g),energy(g,s),0,((int)(181*detail)<<24)|0xb9c9b1);
    }}
    /** Geometry follows the actual coast/dock normals; no screen-space halo around land. */
    static void refinedWater(Game g,Painter p){if(refined(g))refinedWater(g,p,visible(g));}
    static void refinedWater(Game g,Painter p,Segment[] strips){
        if(!refined(g))return;
        RiverCamera c=g.layout.camera;
        for(Segment s:strips){
            float detail=s.height==0?1:detail(g,s);if(detail<.01f)continue;
            float l=Float.MAX_VALUE,t=l,r=-l,b=-l;
            for(int i=0;i<8;i+=2){float x=c.screenX(s.shallow[i],s.shallow[i+1]),y=c.screenY(s.shallow[i],s.shallow[i+1]);
                s.projectedShallow[i]=x;s.projectedShallow[i+1]=y;l=Math.min(l,x);r=Math.max(r,x);t=Math.min(t,y);b=Math.max(b,y);}
            if(r<0 || l>g.layout.width || b<0 || t>g.layout.height)continue;
            float phase=phase(g),energy=energy(g,s);
            // Soft mineral tint and broken ripples, fading continuously to deep water.
            p.shoreline(s.projectedShallow,s.shallowUV,phase,energy,2,SoftCue.alpha(g.lighting().glint,(s.height==0?.24f:.15f)*detail));
            // Contact shade is narrow on solid walls; sandy edges use a gentler wet wash.
            p.shoreline(s.projectedShallow,s.shallowUV,phase,energy,3,SoftCue.alpha(0xff020c13,(s.height==0?.22f:.5f)*detail));
            // Broken shore-parallel crests. They inherit world-distance UVs across segment joins.
            p.shoreline(s.projectedShallow,s.shallowUV,phase,energy,4,SoftCue.alpha(g.lighting().glint,(s.height==0?.28f:.2f)*detail));
        }
    }
    /** After opaque walls, before top receivers/props/vessels: never paints foam over a hull. */
    public static void walls(Game g,Painter p){
        p.pushClipOutside(ShoreTopClip.get(g));
        try {for(Segment s:visible(g)){
            float detail=detail(g,s);if(detail<.01f || !s.wallVisible || !project(g,s,true))continue;
            p.shoreline(s.projectedWall,s.wallUV,phase(g),energy(g,s),1,((int)(176*detail)<<24)|0x1d393c);
        }} finally {p.popClip();}
    }
}
