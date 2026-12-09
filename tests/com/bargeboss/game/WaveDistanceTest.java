package com.bargeboss.game;

/** Ambient detail follows projected size while close-view commands stay unchanged. */
public final class WaveDistanceTest {
    static final class Trace implements Painter {
        final java.util.ArrayList<float[]> shapes=new java.util.ArrayList<float[]>();
        final java.util.ArrayList<Integer> colors=new java.util.ArrayList<Integer>();
        int polygons,clips,ripples,broad;RiverCamera camera;long hash=0xcbf29ce484222325L;
        public boolean prefersPolygonBatches(){return false;}
        public boolean supportsUnionClips(){return true;}
        private void add(int value){hash=(hash^value)*0x100000001b3L;}
        public void poly(float[] xy,int color){shapes.add(xy.clone());colors.add(color);polygons++;add(color);add(xy.length);for(float v:xy){if(!Float.isFinite(v))throw new AssertionError("finite ambient geometry");add(Float.floatToIntBits(v));}}
        public void pushClipOutside(float[] mask){clips++;}
        public void shoreline(float[] xy,float[] uv,float phase,float energy,int kind,int color){if(kind==5)ripples++;}
        public void waterFoam(float x,float y,float ax,float ay,float bx,float by,float phase,int kind,float alpha){if(kind==5)broad++;}
        public void rect(float x,float y,float w,float h,int c){}public void line(float x,float y,float xx,float yy,float w,int c){}
        public void circle(float x,float y,float r,int c){}public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}
        public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){}
    }
    static Game scene(boolean storm){Game g=new Game();g.selectChallenge(Challenges.MONTROSE);g.reset();g.visualTicks=123;if(storm)g.settings.adjustWaves(8);return g;}
    static Trace draw(Game g,float scale){g.layout=Layout.focused(960,600,MontroseHarbor.mapX(2200),MontroseHarbor.mapY(1600),scale,480,300);Trace t=new Trace();t.camera=g.layout.camera;WaveView.surface(g,t);return t;}
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    private static boolean sameWorld(float[] a,RiverCamera ac,float[] b,RiverCamera bc){
        if(a.length!=b.length)return false;
        for(int i=0;i<a.length;i+=2)if(Math.abs(ac.worldX(a[i],a[i+1])-bc.worldX(b[i],b[i+1]))>.02f || Math.abs(ac.worldY(a[i],a[i+1])-bc.worldY(b[i],b[i+1]))>.02f)return false;
        return true;
    }
    public static void run(){
        // Actual pre-change commands captured at the same world position/tick, calm/storm.
        long[][] closeHashes={{0xe731b911e5369bf6L,0x075a9f0197904524L},{0x2037a281621aadcaL,0x0648e4df76a9ce6aL}};
        int[][] closeCounts={{708,611},{2646,876}};int comparisons=0;
        for(int storm=0;storm<2;storm++){
            Game g=scene(storm==1);int tick=g.visualTicks;float x=g.tug.x,y=g.tug.y;
            for(float scale:new float[]{.02f,.12f,.35f}){
                Trace far=draw(g,scale);
                check(far.polygons==0 && far.clips==0,"overview rejects fine crests before clip setup");
                Trace surface=new Trace();WaterTexture.draw(g,surface,0xff102030);
                check(surface.ripples>0 && surface.ripples<=WaterRippleMesh.MAX_PATCHES,"overview retains bounded cellular ripples");
            }
            Trace broad=new Trace();SeaWaves.draw(g,new RiverPainter(broad,g.layout.camera));
            check(broad.broad>0,"broad swell survives fine-crest removal");
            Trace mid=draw(g,.5f);check(mid.polygons>0 && mid.polygons<1000,"mid-view fine-crest work stays bounded in calm and storm");
            int n=0;for(float scale:new float[]{1.25f,2.4f}){
                Trace close=draw(g,scale);check(close.hash==closeHashes[storm][n] && close.polygons==closeCounts[storm][n++],"close commands match accepted pre-LOD rendering exactly");
            }
            for(float scale:new float[]{.5f,.8f,1.25f,2.4f}){
                Trace a=draw(g,scale),repeat=draw(g,scale),b=draw(g,scale*1.00001f);
                check(a.hash==repeat.hash,"render is deterministic");
                for(int i=0;i<a.shapes.size();i++){
                    float[] shape=a.shapes.get(i);int color=a.colors.get(i);
                    if((color>>>24)<3 || shape[0]<50 || shape[0]>910 || shape[1]<50 || shape[1]>550)continue;
                    int found=-1;for(int j=0;j<b.shapes.size();j++)if((color&0xffffff)==(b.colors.get(j)&0xffffff) && sameWorld(shape,a.camera,b.shapes.get(j),b.camera)){found=j;break;}
                    check(found>=0,"zoom preserves visible world-anchored crests");
                    check(Math.abs((color>>>24)-(b.colors.get(found)>>>24))<=1,"small zoom changes fade without opacity jumps");comparisons++;
                }
            }
            check(g.visualTicks==tick && g.tug.x==x && g.tug.y==y,"water detail never advances or changes gameplay");
        }
        System.out.println(comparisons+" ambient crest zoom anchors/fades, close command parity, distant work bounds and retained swell/ripples passed");
    }
    public static void main(String[] args){run();}
}
