package com.bargeboss.game;
import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.*;
/** Paired side headings at identical hull scale and registered waterlines. */
final class TugProfileReview {
    public static void main(String[] args)throws IOException{File dir=new File(args[0]);write(ImageIO.read(new File(dir,"lit-64.png")),dir);}
    private static void sprite(Graphics2D g,BufferedImage im,int frame,int rows,double cx,double cy,double size,double px,double py){
        int x0=(int)Math.round(frame%8*im.getWidth()/8.0),x1=(int)Math.round((frame%8+1)*im.getWidth()/8.0),y0=(int)Math.round(frame/8*im.getHeight()/(double)rows),y1=(int)Math.round((frame/8+1)*im.getHeight()/(double)rows);
        int x=(int)Math.round(cx-px*size),y=(int)Math.round(cy-py*size);g.drawImage(im,x,y,x+(int)Math.round(size),y+(int)Math.round(size),x0,y0,x1,y1,null);
    }
    static void write(BufferedImage current,File dir)throws IOException{
        write(current,dir,false);write(current,dir,true);
    }
    private static void write(BufferedImage current,File dir,boolean endOn)throws IOException{
        BufferedImage previous=ImageIO.read(new File("docs/art-studies/tug-model-v5/lit-64.png")),painted=ImageIO.read(new File("assets/sprites/tug-isometric-v5-32.png"));
        BufferedImage out=new BufferedImage(1200,1040,BufferedImage.TYPE_INT_RGB);Graphics2D g=out.createGraphics();g.setColor(new Color(0x173946));g.fillRect(0,0,1200,1040);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        String[] labels={"ORTHOGRAPHIC MODEL / v5","SUBTLE PERSPECTIVE / v6","ACCEPTED PAINTED TUG / same hull scale"};
        for(int row=0;row<3;row++){
            int cy=300+row*330;g.setColor(new Color(0x325460));g.drawLine(30,cy,1170,cy);g.setColor(new Color(0xeadcc4));g.setFont(new Font("SansSerif",Font.PLAIN,18));g.drawString(labels[row],24,30+row*330);
            for(int side=0;side<2;side++){int frame=side*32+(endOn?16:0),o=frame/2;double cx=300+side*600,size=480;
                if(row==2)sprite(g,painted,o,4,cx,cy,size*TugArt.SCALE,TugArt.pivotX(o),TugArt.pivotY(o));
                else sprite(g,row==0?previous:current,frame,8,cx,cy,size,.5,.72);
            }
        }g.dispose();ImageIO.write(out,"png",new File(dir,endOn?"end-profiles.png":"side-profiles.png"));
    }
}
