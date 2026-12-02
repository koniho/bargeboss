package com.bargeboss.game;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;
/** Uses the shared player-panel draw path at open, held and closing ticks. */
public final class PlayerTransmissionReview {
    public static void main(String[] args)throws Exception{
        Game g=new Game();g.configureCanvas(1243,600);g.resetPracticeYard();
        g.radio.reply("BRIDGE CONTROL, REQUESTING PASSAGE.");
        BufferedImage out=new BufferedImage(1200,190,BufferedImage.TYPE_INT_RGB);Graphics2D review=out.createGraphics();
        review.setColor(new Color(0x091923));review.fillRect(0,0,1200,190);
        int frame=0;
        for(int tick=1;tick<=152;tick++){
            g.radio.step();g.portrait.step(g);g.visualTicks++;
            if(tick!=12 && tick!=149 && tick!=152)continue;
            BufferedImage image=new BufferedImage(1243,600,BufferedImage.TYPE_INT_RGB);Graphics2D p=image.createGraphics();p.setColor(new Color(0x091923));p.fillRect(0,0,1243,600);
            PlayerPortrait.draw(g,new DesktopPainter(p));p.dispose();
            review.drawImage(image.getSubimage(0,50,400,150),frame*400,30,null);
            review.setColor(Color.WHITE);review.drawString(tick==12?"OPEN / TRANSMITTING":tick==149?"HELD / SENT":"CLOSING / SAME CAPTION",frame*400+18,20);frame++;
        }
        review.dispose();new File("out").mkdirs();ImageIO.write(out,"png",new File("out/player-transmission-lifecycle.png"));
    }
}
