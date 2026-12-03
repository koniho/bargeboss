package com.bargeboss.game;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Offline controlled-source proof; deliberately not a production atlas exporter. */
public final class BargeModelStudy implements BakeWatercraftMaterials.Surface {
    private final BufferedImage paint;
    BargeModelStudy(File file)throws IOException{paint=ImageIO.read(file);}
    private static boolean rubber(int c){return c==0x171f25||c==0x1e272d||c==0x46535b;}
    public double roughness(int c){return rubber(c)?.94:.78;}
    public int color(int source,double x,double y,double z,double nx,double ny,double nz){
        // Object-space planar coordinates, mirrored at tile boundaries to avoid an unverified seam.
        double u=Math.abs(nz)>.6?x:Math.abs(nx)>.6?y:x;
        double v=Math.abs(nz)>.6?y:z;
        int tx=mirror((int)Math.floor((u+45)*paint.getWidth()/85),paint.getWidth());
        int ty=mirror((int)Math.floor((v+20)*paint.getHeight()/45),paint.getHeight());
        int sample=paint.getRGB(tx,ty);
        double grain=(((sample>>16)&255)*.3+((sample>>8)&255)*.6+(sample&255)*.1)/112;
        int base;
        switch(source){
            case 0x242d34:base=0x384047;break;
            case 0x4b4740:base=0x9a8270;break;
            case 0x5e3930:case 0x896048:base=0x886044;break;
            case 0x8a412d:case 0xba6a3e:base=0xa46643;break;
            case 0xc88a37:case 0xd7a452:base=0xe7aa30;break;
            case 0xefb844:base=0xe4b755;break;
            case 0x171f25:base=0x44484a;break;
            case 0x302f2c:base=0x64594d;break;
            default:base=source;
        }
        double variation=rubber(source)?1:.55+.55*grain;
        // Sparse rubbed upper edges, fixed in local coordinates, not a baked key light.
        if(z>10.7)variation+=.06;
        int out=0;for(int shift:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((base>>shift)&255)*variation)<<shift;
        return out;
    }
    private static int mirror(int n,int size){int p=Math.floorMod(n,size*2);return p<size?p:size*2-1-p;}
    static BufferedImage shade(BufferedImage[] maps,double heading,boolean reverse){
        BufferedImage out=new BufferedImage(256,256,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<256;y++)for(int x=0;x<256;x++){
            int b=maps[0].getRGB(x,y),a=b>>>24;if(a==0)continue;
            int n=maps[1].getRGB(x,y);double nx=((n>>16)&255)/127.5-1,ny=((n>>8)&255)/127.5-1,nz=1-Math.abs(nx)-Math.abs(ny);
            if(nz<0){double old=nx;nx=(1-Math.abs(ny))*Math.signum(old);ny=(1-Math.abs(old))*Math.signum(ny);}
            double len=Math.sqrt(nx*nx+ny*ny+nz*nz);nx/=len;ny/=len;nz/=len;
            double dot=Math.max(0,nx*(reverse?.55:-.55)+ny*-.35+nz*.76);
            double height=(n&255)*96.0/255-8;
            // Broad well occlusion for this proof, kept out of exported albedo.
            double sx=((x+.5)/256-.5)*(77.5/.78),sy=(((y+.5)/256-.72)*(77.5/.78)+height*Math.sqrt(2.0/3))*Math.sqrt(3);
            double angle=heading*Math.PI/32,localX=sx*Math.cos(angle)+sy*Math.sin(angle),localY=-sx*Math.sin(angle)+sy*Math.cos(angle);
            double wallDistance=Math.min(31-Math.abs(localX),12-Math.abs(localY));
            double ao=height<4?.94-.32*Math.exp(-Math.max(0,wallDistance)/2):1;
            double light=(.52+.60*dot)*ao;
            int rgb=0;for(int shift:new int[]{16,8,0})rgb|=BakeWatercraftMaterials.clamp(((b>>shift)&255)*light)<<shift;
            out.setRGB(x,y,(a<<24)|rgb);
        }return out;
    }
    static BufferedImage shadow(BufferedImage source,double sigma){
        int size=128;float[] mask=new float[size*size],tmp=new float[size*size];
        BufferedImage small=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);Graphics2D g=small.createGraphics();g.drawImage(source,16,16,96,96,null);g.dispose();
        for(int i=0;i<mask.length;i++)mask[i]=small.getRGB(i%size,i/size)>>>24;
        int r=(int)Math.ceil(sigma*3);double[] k=new double[r*2+1];double sum=0;
        for(int i=-r;i<=r;i++){k[i+r]=Math.exp(-i*i/(2*sigma*sigma));sum+=k[i+r];}for(int i=0;i<k.length;i++)k[i]/=sum;
        for(int y=0;y<size;y++)for(int x=0;x<size;x++)for(int j=-r;j<=r;j++)if(x+j>=0&&x+j<size)tmp[y*size+x]+=mask[y*size+x+j]*k[j+r];
        BufferedImage out=new BufferedImage(size,size,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<size;y++)for(int x=0;x<size;x++){double a=0;for(int j=-r;j<=r;j++)if(y+j>=0&&y+j<size)a+=tmp[(y+j)*size+x]*k[j+r];int alpha=(int)Math.round(a);if((x==0||y==0||x==127||y==127)&&alpha!=0)throw new AssertionError("shadow gutter");out.setRGB(x,y,alpha<<24|0x01060d);}return out;
    }
    public static void main(String[] args)throws Exception{
        File dir=new File(args.length>0?args[0]:"docs/art-studies/barge-model-v1");
        BargeModelStudy surface=new BargeModelStudy(new File(dir,"painted-steel.png"));WatercraftMesh mesh=WatercraftModels.barge();
        BufferedImage[] sheets=new BufferedImage[5];for(int i=0;i<5;i++)sheets[i]=new BufferedImage(2048,2048,BufferedImage.TYPE_INT_ARGB);
        BufferedImage shadows=new BufferedImage(1024,2048,BufferedImage.TYPE_INT_ARGB);
        File frames=new File("build/materials/barge-model-v1-frames");frames.mkdirs();Set<Integer> hashes=new HashSet<Integer>();
        BufferedImage review=new BufferedImage(1024,640,BufferedImage.TYPE_INT_RGB);Graphics2D g=review.createGraphics();g.setColor(new Color(0x0c2631));g.fillRect(0,0,1024,640);
        g.setFont(new Font("SansSerif",Font.PLAIN,17));g.setColor(new Color(0xeadcc4));g.drawString("CONTROLLED BARGE / painted texture + fixed geometry / 64 headings",24,30);
        for(int h=0;h<64;h++){
            BufferedImage[] maps=BakeWatercraftMaterials.bake(mesh,h*.5,77.5/.78,surface);BufferedImage lit=shade(maps,h,false);
            int hash=1;
            for(int y=0;y<256;y++)for(int x=0;x<256;x++){
                int a=maps[0].getRGB(x,y)>>>24;hash=31*hash+maps[0].getRGB(x,y);
                for(int m=1;m<3;m++)if((maps[m].getRGB(x,y)>>>24)!=a)throw new AssertionError("coverage");
                if((x==0||y==0||x==255||y==255)&&a!=0)throw new AssertionError("gutter");
            }if(!hashes.add(hash))throw new AssertionError("duplicate heading");
            BufferedImage packed=new BufferedImage(256,768,BufferedImage.TYPE_INT_ARGB);
            for(int m=0;m<3;m++){sheets[m].getRaster().setRect(h%8*256,h/8*256,maps[m].getRaster());packed.getRaster().setRect(0,m*256,maps[m].getRaster());}
            sheets[4].getRaster().setRect(h%8*256,h/8*256,shade(maps,h,true).getRaster());
            sheets[3].getRaster().setRect(h%8*256,h/8*256,lit.getRaster());ImageIO.write(packed,"png",new File(frames,String.format(Locale.ROOT,"%02d.png",h)));
            for(int soft=0;soft<2;soft++)shadows.getRaster().setRect(h%8*128,(h/8+soft*8)*128,shadow(maps[0],soft==0?1:3.2).getRaster());
            if(h%8==4){int index=h/8;g.drawImage(lit,index%4*256,index/4*270+25,null);g.drawString(String.format(Locale.ROOT,"%.1f degrees",h*5.625),index%4*256+75,index/4*270+282);}
        }
        g.drawString("One model; fixed bow / stern / tires. Art study only; current game artwork retained.",24,615);g.dispose();
        String[] names={"albedo","normal-height","material","lit","lit-reverse"};for(int m=0;m<5;m++)ImageIO.write(sheets[m],"png",new File(dir,names[m]+"-64.png"));
        ImageIO.write(review,"png",new File(dir,"review.png"));ImageIO.write(shadows,"png",new File(dir,"shadows-64.png"));
        System.out.println("PASS: 64 distinct rigid poses, matching material coverage, clear color/shadow gutters; "+mesh.faces.size()+" faces");
    }
}
