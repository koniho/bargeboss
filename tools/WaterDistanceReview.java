package com.bargeboss.game;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Actual shared renderer at the fine-crest LOD transitions; disposable output only. */
public final class WaterDistanceReview {
    public static void main(String[] args)throws Exception{
        File out=new File(args.length==0?"out/water-distance/review":args[0]);out.mkdirs();
        for(String scene:new String[]{"water-response-calm","water-response-swell"})
            for(float zoom:new float[]{.25f,.4f,.55f,.8f,1.25f,2.4f}){
                Game g=new Game();ProfileScenario.prepare(g,scene,1333,750);
                ProfileScenario.cameraZoom(g,1333,750,zoom);g.changeLighting(2);g.settings.waterCaustics=true;
                BufferedImage image=new BufferedImage(1333,750,BufferedImage.TYPE_INT_RGB);
                Graphics2D p=image.createGraphics();p.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Renderer.draw(g,new DesktopPainter(p));p.dispose();
                ImageIO.write(image,"png",new File(out,scene+"-"+zoom+".png"));
            }
    }
}
