package com.bargeboss.game;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Actual shared renderer, with the explicitly coarse Java2D caustic reference. */
public final class WaterCausticsPreview {
    public static void main(String[] args)throws Exception{
        File out=new File("out/water-caustics");out.mkdirs();
        for(String scene:new String[]{"canal-middle","montrose-overview"}){
            Game root=new Game();ProfileScenario.prepare(root,scene,960,600);
            for(boolean on:new boolean[]{false,true}){
                root.activeGame().settings.waterCaustics=on;
                BufferedImage image=new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB);
                Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Renderer.draw(root,new DesktopPainter(g));g.dispose();
                ImageIO.write(image,"png",new File(out,scene+(on?"-reference-on":"-off")+".png"));
            }
        }
    }
}
