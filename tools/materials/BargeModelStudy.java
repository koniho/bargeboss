package com.bargeboss.game;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Offline controlled-source proof; deliberately not a production atlas exporter. */
public final class BargeModelStudy implements BakeWatercraftMaterials.Surface {
    private final BufferedImage paint,weather;
    private WatercraftOcclusion occlusion;
    BargeModelStudy(File file,File weatherFile)throws IOException{paint=ImageIO.read(file);weather=ImageIO.read(weatherFile);}
    private static boolean rubber(int c){return c==0x171f25||c==0x1e272d||c==0x46535b;}
    public double roughness(int c){return rubber(c)?.96:c==0xd7a452||c==0xc88a37?.48:c==0x746b5a?.56:.78;}
    public void normal(int source,double x,double y,double z,double[] n){
        if(source!=0x171f25)return;
        boolean stern=x < -35;double cx=stern?-39:-27+18*Math.round((x+27)/18),cy=stern?Math.copySign(9,y):Math.copySign(18,y);
        double across=stern?y-cy:x-cx,vertical=z-5.5,radial=Math.sqrt(across*across+vertical*vertical);
        if(radial<1e-8)return;
        double ringAcross=3.64*across/radial,ringZ=3.64*vertical/radial;
        n[0]=stern?x-cx:across-ringAcross;n[1]=stern?across-ringAcross:y-cy;n[2]=vertical-ringZ;
    }
    public double occlusion(int source,double x,double y,double z,double[] n){return occlusion.sample(source,x,y,z,n);}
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
            case 0x242d34:base=0x494039;break;
            case 0x4b4740:base=0x958779;break;
            case 0x5e3930:case 0x896048:base=0x704632;break;
            case 0x8a412d:case 0xba6a3e:base=0xb44e28;break;
            case 0xc88a37:case 0xd7a452:base=0xf3b52b;break;
            case 0xefb844:base=0xf5c242;break;
            case 0x171f25:base=0x575751;break;
            case 0x302f2c:base=0x64594d;break;
            default:base=source;
        }
        double variation=rubber(source)?1:.35+.75*grain;
        if(source==0x171f25){
            double across=x < -35?y-Math.copySign(9,y):x-(-27+18*Math.round((x+27)/18));
            double radial=Math.sqrt(across*across+(z-5.5)*(z-5.5));
            // Charcoal inner sidewall, rubbed outer rubber; fixed material pattern, not a key light.
            variation=.25+.75*Math.max(0,Math.min(1,(radial-2.1)/2));
        }
        // Sparse rubbed upper edges, fixed in local coordinates, not a baked key light.
        if(z>10.7)variation+=.06;
        // Broad local-space rubs and subtle brushed patches survive small sprite sizes.
        if(!rubber(source))variation+=.025*Math.sin(x*.73+Math.sin(x*.217)+Math.sin(y*1.13+z*2));
        if(source==0x242d34)variation+=.10*Math.exp(-Math.pow((z-6.8)/1.3,2));
        int out=0;for(int shift:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((base>>shift)&255)*variation)<<shift;
        if(!rubber(source)){
            boolean hull=source==0x242d34,trim=source==0xd7a452||source==0xc88a37||source==0xb99135;
            double wu=(Math.abs(nx)>.6?y+20:x+40)+(ny<0?7:0);
            double wv=Math.abs(nz)>.6?(y+20)/40:(hull?(7.5-z)/7.5:(14.3-z)/7.0);
            int wx=mirror((int)(wu/80*weather.getWidth()),weather.getWidth());
            int wy=Math.max(0,Math.min(weather.getHeight()-1,(int)(wv*weather.getHeight())));
            int rust=weather.getRGB(wx,wy);
            double corrosion=Math.max(0,Math.min(1,(((rust>>16)&255)-((rust>>8)&255)-5)/35.0));
            double mix=hull?.72:source==0x746b5a?.65:trim?.12+.52*corrosion:source==0x4b4740?.26:.18+.32*corrosion;
            int painted=0;for(int shift:new int[]{16,8,0})painted|=BakeWatercraftMaterials.clamp(((out>>shift)&255)*(1-mix)+((rust>>shift)&255)*mix*1.25)<<shift;
            out=painted;
            if(hull){
                double streak=0;
                for(int i=0;i<7;i++){
                    double center=-32+i*10.3+1.4*Math.sin(i*2.9+y*.1);
                    double width=.45+.35*(1+Math.sin(i*3.1));
                    double tail=Math.max(0,Math.min(1,(z-(.8+1.1*Math.sin(i*2.3)))/3));
                    streak=Math.max(streak,Math.exp(-Math.pow((x-center)/width,2))*tail*.62);
                }
                int stained=0;int rustColor=0xa45a2e;
                for(int shift:new int[]{16,8,0})stained|=BakeWatercraftMaterials.clamp(((out>>shift)&255)*(1-streak)+((rustColor>>shift)&255)*streak)<<shift;
                out=stained;
                // Dark wet waterline and subtle plate-to-plate variation follow the model.
                double band=.65+.35*Math.min(1,Math.max(0,z/1.6));
                double plate=.95+.05*Math.sin(Math.floor((x+36)/12)*2.7+y*.1);
                int paintedBand=0;for(int shift:new int[]{16,8,0})paintedBand|=BakeWatercraftMaterials.clamp(((out>>shift)&255)*band*plate)<<shift;out=paintedBand;
            }
        }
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
            double ao=.2+.8*(maps[3].getRGB(x,y)&255)/255.0;
            // Linear-light diffuse with cool ambient and a warm broad key, then sRGB output.
            double hx=(reverse?.55:-.55)-.577,hy=-.35+.577,hz=.76+.577,hl=Math.sqrt(hx*hx+hy*hy+hz*hz);
            double rough=((maps[2].getRGB(x,y)>>16)&255)/255.0;
            double spec=.035*Math.pow(Math.max(0,(nx*hx+ny*hy+nz*hz)/hl),6+25*(1-rough));
            int rgb=0;
            for(int shift:new int[]{16,8,0}){
                double sky=shift==16?.85:shift==8?.94:1.08,key=shift==16?1.08:shift==8?1:.86;
                double linear=Math.pow(((b>>shift)&255)/255.0,2.2)*((rough>.9?.31:.18)*sky+.88*dot*key)*ao+spec*key;
                rgb|=BakeWatercraftMaterials.clamp(Math.pow(Math.max(0,linear),1/2.2)*255)<<shift;
            }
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
    static void anchors(File dir)throws Exception{
        java.util.List<String> lines=java.nio.file.Files.readAllLines(new File(dir.getParentFile(),"barge-isometric-v1-64-guide-anchors.csv").toPath(),java.nio.charset.StandardCharsets.UTF_8);
        try(PrintWriter out=new PrintWriter(new File(dir,"anchors-64.csv"),"UTF-8")){
            out.println(lines.get(0));
            for(int i=1;i<lines.size();i++){
                String[] f=lines.get(i).split(",",-1);String id=f[1];
                double x=Double.parseDouble(f[3]),y=Double.parseDouble(f[4]),z=Double.parseDouble(f[5]),r=Double.parseDouble(f[9]);
                if(id.startsWith("mooring.")){x-=Math.copySign(.2,x);y+=Math.copySign(.8,y);z+=4.8;}
                if(id.equals("tow.stern"))x-=1.5;
                if(id.contains("tire.")){
                    r=id.startsWith("contact.")?1.61:5.25;
                    if(id.startsWith("contact.")){
                        if(id.contains("stern"))x=-39+(x+39)*2.3;
                        else y=Math.copySign(18,y)+(y-Math.copySign(18,y))*2.3;
                    }
                }
                z=id.contains("tire.")?5.5:z*WatercraftModels.BARGE_HEIGHT_SCALE;
                double a=Integer.parseInt(f[0])*Math.PI/32,rx=x*Math.cos(a)-y*Math.sin(a),ry=x*Math.sin(a)+y*Math.cos(a),span=77.5/.78;
                double[] values={x,y,z};for(int j=0;j<3;j++)f[j+3]=String.format(Locale.ROOT,"%.5f",values[j]);
                f[9]=String.format(Locale.ROOT,"%.5f",r);f[10]=String.format(Locale.ROOT,"%.7f",.5+rx/span);f[11]=String.format(Locale.ROOT,"%.7f",.72+(ry/Math.sqrt(3)-z*Math.sqrt(2.0/3))/span);f[12]=String.format(Locale.ROOT,"%.7f",r/span);f[13]="unverified";
                out.println(String.join(",",f));
            }
            for(int h=0;h<64;h++)for(int side:new int[]{-1,1})for(int end:new int[]{-1,1}){
                double x=end*18,y=side*16.3,z=7.61*WatercraftModels.BARGE_HEIGHT_SCALE,a=h*Math.PI/32,span=77.5/.78;
                double u=.5+(x*Math.cos(a)-y*Math.sin(a))/span,v=.72+((x*Math.sin(a)+y*Math.cos(a))/Math.sqrt(3)-z*Math.sqrt(2.0/3))/span;
                out.printf(Locale.ROOT,"%d,hardware.deck.%s.%s,decorative,%.5f,%.5f,%.5f,0,0,1,.85,%.7f,%.7f,%.7f,unverified,%s,,non-interactive-deck-post%n",h,side<0?"port":"starboard",end<0?"stern":"bow",x,y,z,u,v,.85/span,side<0?"port":"starboard");
            }
        }
    }
    static void comparison(File dir,BufferedImage current)throws Exception{
        BufferedImage old=ImageIO.read(new File(dir.getParentFile(),"barge-model-v4/lit-64.png")),painted=ImageIO.read(new File("assets/sprites/barge-isometric-v3-32.png"));
        BufferedImage out=new BufferedImage(1024,810,BufferedImage.TYPE_INT_RGB);Graphics2D g=out.createGraphics();g.setColor(new Color(0x0c2631));g.fillRect(0,0,1024,810);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.setFont(new Font("SansSerif",Font.PLAIN,18));
        BufferedImage[] sources={old,current,painted};String[] labels={"Previous finish","Rounded edges / smooth tires / geometry occlusion","Accepted painted reference"};
        for(int row=0;row<3;row++){
            g.setColor(new Color(0xeadcc4));g.drawString(labels[row],20,row*270+28);
            BufferedImage im=sources[row];int rows=row==2?4:8;
            for(int col=0;col<4;col++){
                int h=col*(row==2?4:8),x0=(int)Math.round(h%8*im.getWidth()/8.0),x1=(int)Math.round((h%8+1)*im.getWidth()/8.0),y0=(int)Math.round(h/8*im.getHeight()/(double)rows),y1=(int)Math.round((h/8+1)*im.getHeight()/(double)rows);
                g.drawImage(im,col*256,row*270+20,(col+1)*256,row*270+276,x0,y0,x1,y1,null);
            }
        }g.dispose();ImageIO.write(out,"png",new File(dir,"comparison.png"));
    }
    public static void main(String[] args)throws Exception{
        File dir=new File(args.length>0?args[0]:"docs/art-studies/barge-model-v5");
        BargeModelStudy surface=new BargeModelStudy(new File(dir.getParentFile(),"barge-model-v1/painted-steel.png"),new File(dir.getParentFile(),"barge-model-v4/weathered-steel.png"));WatercraftMesh mesh=WatercraftModels.barge();surface.occlusion=new WatercraftOcclusion(mesh);
        BufferedImage[] sheets=new BufferedImage[6];for(int i=0;i<6;i++)sheets[i]=new BufferedImage(2048,2048,BufferedImage.TYPE_INT_ARGB);
        BufferedImage shadows=new BufferedImage(1024,2048,BufferedImage.TYPE_INT_ARGB);
        File frames=new File("build/materials/barge-model-v5-frames");frames.mkdirs();Set<Integer> hashes=new HashSet<Integer>();
        BufferedImage review=new BufferedImage(1024,640,BufferedImage.TYPE_INT_RGB);Graphics2D g=review.createGraphics();g.setColor(new Color(0x0c2631));g.fillRect(0,0,1024,640);
        g.setFont(new Font("SansSerif",Font.PLAIN,17));g.setColor(new Color(0xeadcc4));g.drawString("CONTROLLED BARGE / painted texture + fixed geometry / 64 headings",24,30);
        for(int h=0;h<64;h++){
            BufferedImage[] maps=BakeWatercraftMaterials.bake(mesh,h*.5,77.5/.78,surface);BufferedImage lit=shade(maps,h,false);
            int hash=1;
            for(int y=0;y<256;y++)for(int x=0;x<256;x++){
                int a=maps[0].getRGB(x,y)>>>24;hash=31*hash+maps[0].getRGB(x,y);
                for(int m=1;m<4;m++)if((maps[m].getRGB(x,y)>>>24)!=a)throw new AssertionError("coverage");
                if((x==0||y==0||x==255||y==255)&&a!=0)throw new AssertionError("gutter");
            }if(!hashes.add(hash))throw new AssertionError("duplicate heading");
            BufferedImage packed=new BufferedImage(256,1024,BufferedImage.TYPE_INT_ARGB);
            for(int m=0;m<3;m++){sheets[m].getRaster().setRect(h%8*256,h/8*256,maps[m].getRaster());packed.getRaster().setRect(0,m*256,maps[m].getRaster());}
            packed.getRaster().setRect(0,768,maps[3].getRaster());
            sheets[5].getRaster().setRect(h%8*256,h/8*256,maps[3].getRaster());
            sheets[4].getRaster().setRect(h%8*256,h/8*256,shade(maps,h,true).getRaster());
            sheets[3].getRaster().setRect(h%8*256,h/8*256,lit.getRaster());ImageIO.write(packed,"png",new File(frames,String.format(Locale.ROOT,"%02d.png",h)));
            for(int soft=0;soft<2;soft++)shadows.getRaster().setRect(h%8*128,(h/8+soft*8)*128,shadow(maps[0],soft==0?1:3.2).getRaster());
            if(h%8==4){int index=h/8;g.drawImage(lit,index%4*256,index/4*270+25,null);g.drawString(String.format(Locale.ROOT,"%.1f degrees",h*5.625),index%4*256+75,index/4*270+282);}
        }
        g.drawString("One model; fixed bow / stern / tires. Art study only; current game artwork retained.",24,615);g.dispose();
        String[] names={"albedo","normal-height","material","lit","lit-reverse","occlusion"};for(int m=0;m<6;m++)ImageIO.write(sheets[m],"png",new File(dir,names[m]+"-64.png"));
        ImageIO.write(review,"png",new File(dir,"review.png"));ImageIO.write(shadows,"png",new File(dir,"shadows-64.png"));
        anchors(dir);comparison(dir,sheets[3]);
        System.out.println("PASS: 64 distinct rigid poses, matching material coverage, clear color/shadow gutters; "+mesh.faces.size()+" faces");
    }
}
