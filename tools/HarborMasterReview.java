package com.bargeboss.game;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Actual renderer portraits plus asset, location mapping and animation contracts. */
public final class HarborMasterReview {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void main(String[] args)throws Exception{
        File dir=new File("out/harbor-masters");dir.mkdirs();
        for(int location=0;location<Challenges.LOCATION_COUNT;location++){
            int id=Challenges.menuId(location),atlas=HarborMasters.atlas(id);
            for(int job:Challenges.locationJobs(id))check(HarborMasters.atlas(job)==atlas,"Jobs retain location host");
            if(!HarborMasters.newPortrait(atlas))continue;
            int count=0;for(int a:LevelAssets.challenge(id).preparationAtlases())if(HarborMasters.newPortrait(a)){check(a==atlas || DialogueBook.requiredPortrait(a,DialogueBook.LOCATIONS[location]),"Unrelated host loaded");if(a==atlas)count++;}
            check(count==1,"Host prepared exactly once");
            check(SpriteAtlas.count(atlas)==6,"Six expression frames");
            BufferedImage sheet=ImageIO.read(new File("assets/sprites/"+SpriteAtlas.file(atlas)));
            check(sheet.getWidth()==576 && sheet.getHeight()==384 && sheet.getColorModel().hasAlpha(),"Standard transparent grid");
            for(int f=0;f<6;f++){
                int transparent=0,solid=0;
                for(int y=0;y<192;y++)for(int x=0;x<192;x++){
                    int c=sheet.getRGB(f%3*192+x,f/3*192+y),alpha=c>>>24;
                    if(alpha==0)transparent++;if(alpha>200)solid++;
                    check(!(alpha>20 && (c>>16&255)>200 && (c&255)>200 && (c>>8&255)<40),"Chroma key remains");
                    if(y>=139)check(c==sheet.getRGB(x,y),"Shoulder base drifts");
                }
                check(transparent>3000 && solid>5000,"Nonempty clean cutout");
                check(SpriteAtlas.pivotX(atlas,f)==.5f && SpriteAtlas.pivotY(atlas,f)==.5f,"Fixed pivots");
            }
            Game g=new Game();g.configureCanvas(1333,600);g.challengeId=id;g.reset();
            for(int i=0;i<80;i++)g.step();
            if(g.brawl()){
                check(!g.dialogue.active,"Barge Brawl opens on a countdown, never a radio briefing");
            }else if(g.arena!=null && g.arena.islands!=null){
                check(g.dialogue.owns(g.arena.islands.prompt) && g.dialogue.portrait()==atlas,"Island organizer owns the race briefing");
                check(!g.harborMasters.visible(),"Ambient greeting does not compete with organizer");
            }else{
                check(!g.dialogue.active,"Welcome must not pause control");
                check(DialogueBook.find("harbor.welcome",g)==null || g.harborMasters.visible(),"Enabled welcome panel must actually open");
            }
            check(SpeakerPortrait.atlas(g,HarborMasters.name(id)+" / HARBOR CONTROL")==atlas,"Radio identity");
            BufferedImage image=new BufferedImage(1333,600,BufferedImage.TYPE_INT_RGB);Graphics2D p=image.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Renderer.draw(g,new DesktopPainter(p));p.dispose();ImageIO.write(image,"png",new File(dir,HarborMasters.name(id).toLowerCase()+"-welcome.png"));
            g.dialogue.showFrom(g,RadioAudio.DOCKMASTER,HarborMasters.name(id)+" / HARBOR CONTROL","READY, CAPTAIN?","TAKE YOUR TIME.","READY");
            for(int t=0;t<120;t++)g.radio.step();
            check(SpeakerPortrait.atlas(g,HarborMasters.name(id)+" / HARBOR CONTROL")==atlas,"Portrait retained after transmission");
        }
        for(int tick=0;tick<420;tick++){
            check(HarborMasters.frame(tick,true)<=2,"Speech must not cycle angry/wince");
            int idle=HarborMasters.frame(tick,false);check(idle==0 || idle==3,"Idle is neutral/blink");
        }
        System.out.println("Harbor hosts: 30 transparent poses, fixed bases, scoped preload, location identities and nonblocking welcomes passed.");
    }
}
