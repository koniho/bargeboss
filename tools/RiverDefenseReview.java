package com.bargeboss.game;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;
import static com.bargeboss.game.DefenseControls.*;
import static com.bargeboss.game.RiverDefense.*;

/** Real title, public input, first lift and a complete earned-resource run. */
public final class RiverDefenseReview {
    private static final File OUT=new File("out/river-defense");
    private static BufferedImage frame(Game root){
        Layout l=root.activeGame().layout;
        BufferedImage image=new BufferedImage((int)l.width,(int)l.height,BufferedImage.TYPE_INT_RGB);
        Graphics2D p=image.createGraphics();
        p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
        try{root.render(new DesktopPainter(p));}finally{p.dispose();}
        return image;
    }
    private static void save(Game root,String name)throws Exception{
        Game g=root.activeGame();int tick=g.ticks;
        BufferedImage image=frame(root);
        if(name.equals("lift")){
            // DesktopPainter admits one text layer per frame. Cold vector text and
            // its cached raster can differ at the edges. Compare the entire board
            // between the two HUD plates, including the rig and the moving load.
            int w=image.getWidth(),h=(int)DefensePilot.padY(g)-125;
            BufferedImage repeat=frame(root);
            if(!Arrays.equals(image.getRGB(0,64,w,h,null,0,w),repeat.getRGB(0,64,w,h,null,0,w)))
                throw new AssertionError("Lift changes between identical draws");
        }
        if(g.ticks!=tick)throw new AssertionError("Drawing advanced the convoy");
        ImageIO.write(image,"png",new File(OUT,name+".png"));
    }
    public static void main(String[] args)throws Exception{
        if(!OUT.isDirectory() && !OUT.mkdirs())throw new IllegalStateException("Cannot create "+OUT);
        save(new Game(),"title");
        DefenseReplay s=new DefenseReplay(960,600,1);Game root=s.root,g=s.g;RiverDefense d=s.d;
        save(root,"board");s.action(GUIDE);save(root,"guide");s.action(DISMISS);
        save(new DefenseReplay(960,600,0,DefenseBasin.CUT).root,"foundry-cut");
        s.site(BERTH,2);save(root,"deploy");s.action(JET);
        s.site(CREW,1);save(root,"staff");s.action(ASSIGN);
        boolean lift=false,jet=false,late=false,hook=false,tow=false,rival=false,hit=false;
        for(int wave=0;wave<COUNT;wave++){
            if(wave==1){
                s.site(LOT,1);save(root,"factory");s.action(CLOSE);
                root.configureCanvas(1320,600);
            }
            if(wave>0)s.plan();
            s.action(LAUNCH);
            if(wave==0){
                s.action(FIRE_ORDER);save(root,"hold-fire");s.action(FIRE_ORDER);
            }
            for(int tick=0;d.running && g.mode==Game.PLAY && tick<3600;tick++){
                s.patrol();root.step();
                if(!jet && d.pilot.hits>0){save(root,"jet");jet=true;}
                if(!hook && d.salvage.free()>0){save(root,"wreck");hook=true;}
                if(!tow && d.salvage.player!=null && d.pilot.home>=0){save(root,"tow");tow=true;}
                if(!rival && d.salvage.active() && DefenseBasin.along(d.salvage.rival)<864){save(root,"rival");rival=true;}
                if(!hit && d.structures.destroyed>0){save(root,"damage");hit=true;}
                Body b=d.docks[1].load;
                if(!lift && b!=null && b.unloadingTicks==76){save(root,"lift");lift=true;}
                if(!late && wave==COUNT-1 && d.launched>=6 && d.guns[3]!=null && d.guns[3].flight==14){
                    save(root,"blockade");late=true;
                }
            }
            if(d.cleared!=wave+1)throw new AssertionError("Failed wave "+(wave+1));
        }
        if(d.cleanup())save(root,"last-salvage");
        for(int i=0;i<5200 && d.cleanup();i++){s.patrol();root.step();}
        if(!jet || !lift || !late || !hook || !tow || !rival || !hit || !d.won() || g.mode!=Game.FINISH)
            throw new AssertionError("Missing review phase "+jet+"/"+lift+"/"+late+"/"+hook+"/"+tow+"/"+rival+"/"+hit);
        save(root,"results");
        System.out.println(d.status()+" / "+d.plantCount()+" factories. Review in "+OUT);
    }
}
