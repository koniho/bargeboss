package com.bargeboss.game;

/** Exercise complete fixture request streams: isolated cache hits miss cyclic eviction. */
public final class ShoreCacheWorkingSetTest {
    private static final class Sink implements Painter {
        final boolean union;
        Sink(boolean union){this.union=union;}
        public boolean supportsUnionClips(){return union;}
        public boolean preparesLayers(){return true;}
        // Native static layers are warm; execute all shared scene/occlusion composition.
        public void layer(StaticLayer layer,float x,float y,float scale,float alpha){}
        public void rect(float x,float y,float w,float h,int color){}
        public void circle(float x,float y,float r,int color){}
        public void line(float x,float y,float xx,float yy,float w,int color){}
        public void poly(float[] xy,int color){}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}
        public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){}
        public void waterFoam(float x,float y,float ax,float ay,float bx,float by,float phase,int kind,float alpha){}
        public void waterReflection(float x,float y,float ax,float ay,float bx,float by,float phase,int color){}
    }
    private static void stable(Game root,Painter painter,String label){
        root.render(painter);root.render(painter);
        long before=MontroseHarbor.shoreMaskBuilds();
        for(int i=0;i<3;i++)root.render(painter);
        long builds=MontroseHarbor.shoreMaskBuilds()-before;
        if(builds!=0)throw new AssertionError(label+": warm scene rebuilt "+builds+" shore masks");
        if(MontroseHarbor.shoreRetainedFloats()>MontroseHarbor.SHORE_CACHE_FLOAT_BUDGET)
            throw new AssertionError(label+": canonical float budget exceeded");
    }
    public static void main(String[] args){
        int checks=0;
        for(String scene:new String[]{"montrose-overview","montrose-marina","montrose-haulout","montrose-yacht-dawn"})
            for(int width:new int[]{960,1333,1920})for(boolean union:new boolean[]{false,true}){
                Game root=new Game();ProfileScenario.prepare(root,scene,width,600);Painter painter=new Sink(union);
                String label=scene+" width="+width+" union="+union;
                stable(root,painter,label);checks++;
                // Changing requests may build masks; they must settle after motion stops.
                for(int i=0;i<12;i++){ProfileScenario.replayTick(root);root.render(painter);}
                stable(root,painter,label+" after replay");checks++;
                ProfileScenario.cameraZoom(root,width,600,.65f);
                stable(root,painter,label+" after zoom");checks++;
                Game game=root.activeGame();RiverCamera camera=game.layout.camera;
                game.layout=Layout.focused(width,600,camera.worldX(width*.5f,300)+25,
                        camera.worldY(width*.5f,300)-20,camera.scale,width*.5f,300);
                stable(root,painter,label+" after pan");checks++;
            }
        System.out.println(checks+" whole-scene warmed shoreline-cache checks passed");
    }
}
