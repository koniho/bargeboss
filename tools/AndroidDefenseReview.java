package com.bargeboss.game;

import android.content.res.AssetManager;
import android.content.res.Resources;
import android.content.res.loader.ResourcesLoader;
import android.content.res.loader.ResourcesProvider;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.PixelFormat;
import android.media.Image;
import android.media.ImageReader;
import android.os.Debug;
import android.os.ParcelFileDescriptor;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.Arrays;

/** On-device, offscreen check of the actual profile APK. No Activity, save data,
 * display capture or external input. Game rules and both painters come from its DEX. */
public final class AndroidDefenseReview implements AutoCloseable {
    private final AssetManager assets;
    private final CanvasPainter painter;
    private final File output;
    private VulkanPainter gpu;
    private ImageReader reader;
    private Viewport viewport;

    @SuppressWarnings("deprecation")
    private AndroidDefenseReview(File apk,File output)throws Exception {
        this.output=output;
        Resources sys=Resources.getSystem();
        Resources res=new Resources(sys.getAssets(),sys.getDisplayMetrics(),sys.getConfiguration());
        ResourcesLoader loader=new ResourcesLoader();
        try(ParcelFileDescriptor fd=ParcelFileDescriptor.open(apk,ParcelFileDescriptor.MODE_READ_ONLY)){
            loader.addProvider(ResourcesProvider.loadFromApk(fd));
        }
        res.addLoaders(loader);
        assets=res.getAssets();
        painter=new CanvasPainter(assets);
    }
    private void prepare(Game root,int scale)throws Exception {
        root.settings.developerTools=true; // Match GameView on the Dev APK.
        Game g=root.activeGame();
        int w=(int)g.layout.width*scale,h=(int)g.layout.height*scale;
        if(reader==null || reader.getWidth()!=w || reader.getHeight()!=h){
            if(gpu!=null)gpu.close();
            if(reader!=null)reader.close();
            viewport=new Viewport(w,h);
            reader=ImageReader.newInstance(w,h,PixelFormat.RGBA_8888,3);
            gpu=new VulkanPainter(reader.getSurface(),assets,painter,0);
        }
        prepareAssets(root);
    }
    private void prepareAssets(Game root)throws Exception {
        painter.lighting(root.activeGame().lighting());
        painter.prepareRotations(LevelAssets.upcoming(root).preparationAtlases());
        painter.profileAwaitRotations(30000);
        if(!painter.profileRotationsReady())throw new AssertionError("Preparation failed "+painter.profileRotationFailure());
    }
    public void close(){
        if(gpu!=null)gpu.close();
        if(reader!=null)reader.close();
        painter.close();
    }
    private int waits;
    private long submitted;
    private Image render(Game root)throws Exception {
        long deadline=System.nanoTime()+10000000000L;
        for(;;){
            gpu.start(viewport.logicalWidth(),viewport.logicalHeight());
            root.render(gpu);
            try{gpu.present(viewport);break;}
            catch(VulkanPainter.PreparingLayer pending){
                if(System.nanoTime()>deadline)throw new AssertionError("Layer preparation timed out");
                waits++;Thread.sleep(5);
            }
        }
        submitted=System.nanoTime();
        while(System.nanoTime()<deadline){
            Image next=reader.acquireNextImage();
            if(next!=null)return next;
            Thread.sleep(1);
        }
        throw new AssertionError("No Vulkan buffer");
    }
    private void save(Bitmap surface,String name)throws IOException {
        try(FileOutputStream stream=new FileOutputStream(new File(output,name+".png"))){
            if(!surface.compress(Bitmap.CompressFormat.PNG,100,stream))throw new IOException(name);
        }
    }
    private void frame(Game root,String name)throws Exception {
        prepare(root,1);
        Game g=root.activeGame();int tick=g.ticks;
        int w=reader.getWidth(),h=reader.getHeight();
        Bitmap surface=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);
        Canvas canvas=new Canvas(surface);
        painter.bind(canvas);
        // Glyphs can be drawn directly while their static layer is queued.
        // Capture only after the actual device painter reports a warm frame.
        CanvasPainter.Profile cache=painter.enableProfile();
        for(int i=0;;i++){
            surface.eraseColor(0xff101e25);root.render(painter);
            if(canvas.getSaveCount()!=1)throw new AssertionError("Unbalanced Canvas clip");
            if(!painter.profileRotationsReady())prepareAssets(root);
            else if(i>0 && cache.builds==0 && cache.fallbacks==0)break;
            if(i>=60)throw new AssertionError("Canvas layers did not settle in "+name);
        }
        save(surface,name+"-canvas");
        for(int i=0;i<3;i++)try(Image image=render(root)){
            if(!painter.profileRotationsReady())prepareAssets(root);
            if(i<2)continue;
            Image.Plane plane=image.getPlanes()[0];
            if(plane.getPixelStride()!=4 || image.getWidth()!=w || image.getHeight()!=h)throw new AssertionError("Unexpected GPU format");
            int stride=plane.getRowStride();
            ByteBuffer data=plane.getBuffer();
            if(stride!=w*4){
                ByteBuffer tight=ByteBuffer.allocateDirect(w*h*4);
                for(int y=0;y<h;y++){
                    data.limit(y*stride+w*4);data.position(y*stride);tight.put(data);
                }
                tight.rewind();data=tight;
            }
            surface.copyPixelsFromBuffer(data);
            save(surface,name+"-vulkan");
        }
        surface.recycle();
        if(g.ticks!=tick)throw new AssertionError("Rendering advanced the convoy");
        System.out.println(name+" "+w+"x"+h+" tick "+tick+" on Canvas and Vulkan");
    }
    private static Game convoy(){
        Game root=new Game();
        ProfileScenario.prepare(root,"calumet-defense",1320,600);
        return root;
    }
    private void pictures()throws Exception {
        frame(new Game(),"title");
        DefenseReplay s=new DefenseReplay(960,600,1);
        frame(s.root,"board");s.plan();s.action(DefenseControls.LAUNCH);
        boolean lift=false,wreck=false,tow=false;
        for(int i=0;i<2250 && !(lift && wreck && tow);i++){
            s.patrol();s.root.step();Body load=s.d.docks[1].load;
            if(!lift && load!=null && load.unloadingTicks==76){frame(s.root,"lift");lift=true;}
            if(!wreck && s.d.salvage.free()>0){frame(s.root,"wreck");wreck=true;}
            if(!tow && s.d.salvage.player!=null && s.d.pilot.home>=0){frame(s.root,"tow");tow=true;}
        }
        if(!lift || !wreck || !tow)throw new AssertionError("Missing a real lift or salvage phase");
        Game cut=new Game();ProfileScenario.prepare(cut,"calumet-cut-salvage",1320,600);
        frame(cut,"foundry-cut");frame(convoy(),"convoy");
    }
    // One transition per completed draw. Acquire and release without mapping
    // pixels in this run. Throughput includes the ImageReader queue, not vsync.
    private void replay(int scale)throws Exception {
        Game root=convoy(),g=root.activeGame();
        prepare(root,scale);
        CanvasPainter.Profile profile=painter.enableProfile();
        final int warm=120,n=360,first=g.ticks;
        long[] intervals=new long[n];
        StringBuilder csv=new StringBuilder("tick,interval_ns,step_ns,render_submit_ns,acquire_close_ns,cpu_ns,layer_waits,decode_ns,layer_ns,frame_build_ns,frame_builds,frame_evictions,layer_builds,layer_fallbacks,layer_evictions,frame_bytes,layer_bytes\n");
        long sum=0,previous=0;
        for(int i=-warm;i<n;i++){
            // The first graded frame can change the active palette. Allow the
            // same preparation barrier as GameView before measuring any draw.
            if(!painter.profileRotationsReady()){
                if(i>=0)throw new AssertionError("Atlas preparation changed during measurement");
                prepareAssets(root);
            }
            int before=waits;long cpu=Debug.threadCpuTimeNanos(),start=System.nanoTime();
            ProfileScenario.replayTick(root);
            long draw=System.nanoTime();
            render(root).close();
            long end=System.nanoTime(),consumed=Debug.threadCpuTimeNanos()-cpu;
            if(g.ticks!=first+warm+i+1 || !g.defense.running)throw new AssertionError("Replay interrupted at "+g.ticks);
            if(i<0){previous=end;continue;}
            intervals[i]=end-previous;previous=end;sum+=intervals[i];
            csv.append(g.ticks).append(',').append(intervals[i]).append(',').append(draw-start)
               .append(',').append(submitted-draw).append(',').append(end-submitted).append(',').append(consumed)
               .append(',').append(waits-before)
               .append(',').append(profile.decodeNs).append(',').append(profile.buildNs)
               .append(',').append(profile.frameBuildNs).append(',').append(profile.frameBuilds)
               .append(',').append(profile.frameEvictions).append(',').append(profile.builds).append(',').append(profile.fallbacks)
               .append(',').append(profile.evictions).append(',').append(painter.profileFrameBytes()).append(',').append(painter.profileCacheBytes()).append('\n');
        }
        try(Writer writer=new FileWriter(new File(output,"convoy-"+scale+"x.csv"))){writer.write(csv.toString());}
        Arrays.sort(intervals);
        System.out.println("Offscreen Vulkan "+reader.getWidth()+"x"+reader.getHeight()+" "+n+" frames after "+warm+
                " warmup, mean "+sum/n/1e6+" ms, median "+intervals[n/2]/1e6+" ms, p95 "+intervals[n*95/100]/1e6+" ms");
        System.out.println(root.automationStatus());
        System.out.println("End of run cached bytes for source images "+painter.profileSourceBytes()+", frames "+painter.profileFrameBytes()+", layers "+painter.profileCacheBytes());
    }
    public static void main(String[] args){
        try(AndroidDefenseReview review=new AndroidDefenseReview(new File(args[0]),new File(args[1]))){
            if(args[2].equals("pictures"))review.pictures();
            else review.replay(args[2].equals("replay")?2:1);
        }catch(Throwable error){error.printStackTrace(System.out);System.exit(1);}
    }
}
