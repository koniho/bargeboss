package com.bargeboss.game;
import java.awt.*;import java.awt.image.BufferedImage;import java.io.File;import javax.imageio.ImageIO;
/** Actual shared landscape previews; all outputs are disposable. */
public final class EarthReview {
    public static void main(String[] args)throws Exception{
        File out=new File(args.length==0?"out/earth":args[0]);out.mkdirs();
        for(String scene:new String[]{"calumet-offload","calumet-basin","indiana-harbor","indiana-hick","chicago-start","chicago-downtown","montrose-green-shore","montrose-overview","montrose-beach","islands-channel-study"})for(int lighting:new int[]{1,2}){
            Game g=new Game();ProfileScenario.prepare(g,scene,1333,750);g.changeLighting(lighting);g.settings.waterCaustics=true;
            BufferedImage image=new BufferedImage(1333,750,BufferedImage.TYPE_INT_RGB);Graphics2D p=image.createGraphics();
            p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            Renderer.draw(g,new DesktopPainter(p));p.dispose();
            ImageIO.write(image,"png",new File(out,scene+"-"+lighting+".png"));
        }
    }
}
