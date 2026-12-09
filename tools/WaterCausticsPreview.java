package com.bargeboss.game;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Actual shared renderer, including the bounded Java2D water/shore reference. */
public final class WaterCausticsPreview {
    public static void main(String[] args)throws Exception{
        File out=new File("out/water-caustics");out.mkdirs();
        for(String scene:new String[]{"canal-middle","montrose-green-shore","montrose-beach","montrose-moorings-dusk"}){
            Game root=new Game();ProfileScenario.prepare(root,scene,960,600);
            root.activeGame().changeLighting(2);
            for(int variant=0;variant<3;variant++){
                root.activeGame().settings.waterCaustics=variant>0;
                root.activeGame().settings.waterCausticsLegacy=variant==1;
                BufferedImage image=new BufferedImage(960,600,BufferedImage.TYPE_INT_RGB);
                Graphics2D g=image.createGraphics();g.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                Renderer.draw(root,new DesktopPainter(g));g.dispose();
                ImageIO.write(image,"png",new File(out,scene+(variant==2?"-shore-v2":variant==1?"-legacy-v1":"-off")+".png"));
            }
        }
    }
}
