import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import javax.imageio.ImageIO;

/** Offline chroma-key export. One scale/pivot per sheet; neutral shoulders stay pixel-fixed. */
public final class PackHarborPortraits {
    static final String[] NAMES={"mara","otto","june","rico","nell"};
    static int clamp(double v){return (int)Math.max(0,Math.min(255,Math.round(v)));}
    public static void main(String[] args)throws Exception{
        BufferedImage review=new BufferedImage(1152,5*220,BufferedImage.TYPE_INT_RGB);
        Graphics2D rg=review.createGraphics();rg.setColor(new Color(0x091923));rg.fillRect(0,0,review.getWidth(),review.getHeight());
        for(int n=0;n<NAMES.length;n++){
            BufferedImage source=ImageIO.read(new File("docs/art-studies/harbor-masters/"+NAMES[n]+"-key-v1.png"));
            int cw=source.getWidth()/3,ch=source.getHeight()/2;
            BufferedImage[] cells=new BufferedImage[6];
            for(int f=0;f<6;f++){
                BufferedImage key=new BufferedImage(cw,ch,BufferedImage.TYPE_INT_ARGB);
                for(int y=0;y<ch;y++)for(int x=0;x<cw;x++){
                    int rgb=source.getRGB(f%3*cw+x,f/3*ch+y),r=rgb>>16&255,g=rgb>>8&255,b=rgb&255;
                    // Magenta coverage from excess blue and red. Dark ink remains opaque.
                    double matte=Math.max(0,Math.min(1,(Math.min(r,b)-g-20)/235.0));
                    if(r>240 && b>240 && g<20)matte=1;
                    double alpha=1-matte;
                    if(alpha<.03)continue;
                    int rr=clamp((r-255*matte)/alpha),bb=clamp((b-255*matte)/alpha),gg=clamp(g/alpha);
                    key.setRGB(x,y,clamp(alpha*255)<<24|rr<<16|gg<<8|bb);
                }
                cells[f]=new BufferedImage(192,192,BufferedImage.TYPE_INT_ARGB);
                Graphics2D g=cells[f].createGraphics();g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.drawImage(key,4,2,184,184,null);g.dispose();
            }
            // Retain authored expression/jaw shapes; lock upper hat and lower bust to neutral.
            for(int f=1;f<6;f++)for(int y=0;y<192;y++)for(int x=0;x<192;x++){
                double w=y<35?0:y<43?(y-35)/8.0:y<125?1:y<139?(139-y)/14.0:0;
                if(w==1)continue;
                int a=cells[0].getRGB(x,y),b=cells[f].getRGB(x,y),c=0;
                for(int shift:new int[]{0,8,16,24})c|=clamp((a>>>shift&255)*(1-w)+(b>>>shift&255)*w)<<shift;
                cells[f].setRGB(x,y,c);
            }
            BufferedImage sheet=new BufferedImage(576,384,BufferedImage.TYPE_INT_ARGB);Graphics2D sg=sheet.createGraphics();
            for(int f=0;f<6;f++){sg.drawImage(cells[f],f%3*192,f/3*192,null);rg.drawImage(cells[f],f*192,n*220+22,null);}
            sg.dispose();ImageIO.write(sheet,"png",new File("assets/sprites/portrait-"+NAMES[n]+"-harbormaster-v1.png"));
            rg.setColor(new Color(0xffd16b));rg.setFont(new Font("SansSerif",Font.BOLD,17));rg.drawString(NAMES[n].toUpperCase()+"   /   NEUTRAL · SPEAK · SPEAK WIDE · BLINK · ANGRY · WINCE",12,n*220+20);
        }
        rg.dispose();ImageIO.write(review,"png",new File("docs/art-studies/harbor-masters/harbor-masters-review-v1.png"));
    }
}
