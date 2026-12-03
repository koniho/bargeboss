package com.bargeboss.game;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Independent long-tug study, using the shared material rasterizer/camera. */
public final class LongHarborTugStudy implements BakeWatercraftMaterials.Surface {
    final WatercraftMesh mesh;final WatercraftOcclusion ao;final BufferedImage paint,weather;
    LongHarborTugStudy(WatercraftMesh m)throws IOException{mesh=m;ao=new WatercraftOcclusion(m);paint=ImageIO.read(new File("docs/art-studies/barge-model-v1/painted-steel.png"));weather=ImageIO.read(new File("docs/art-studies/barge-model-v4/weathered-steel.png"));}
    public double emission(int c){return c==LongHarborTugModels.LAMP||c==0xe95140||c==0x5bc49a?1:0;}
    public double roughness(int c){return c==LongHarborTugModels.GLASS?.2:c==LongHarborTugModels.RUBBER?.94:c==LongHarborTugModels.METAL?.47:.78;}
    static double clamp(double a){return Math.max(0,Math.min(1,a));}
    static int mix(int a,int b,double t){t=clamp(t);int out=0;for(int s:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((a>>s)&255)*(1-t)+((b>>s)&255)*t)<<s;return out;}
    static double seam(double x,double spacing,double width){double q=x-Math.floor(x/spacing)*spacing;return 1-clamp(Math.min(q,spacing-q)/width);}
    public int color(int c,double x,double y,double z,double nx,double ny,double nz){
        if(emission(c)>0)return c;
        double u=Math.abs(nx)>.7?y+30:x+80,v=Math.abs(nz)>.7?y+30:80-z;
        int tx=Math.floorMod((int)(u/150*paint.getWidth()),paint.getWidth()),ty=Math.floorMod((int)(v/95*paint.getHeight()),paint.getHeight());
        int pixel=paint.getRGB(tx,ty);double gray=(((pixel>>16)&255)*.3+((pixel>>8)&255)*.6+(pixel&255)*.1)/150;
        int out=0;double factor=.86+.16*gray;for(int s:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((c>>s)&255)*factor)<<s;
        double speck=(Math.sin(Math.floor(x*6)*12.9898+Math.floor(y*6)*78.233+Math.floor(z*6)*37.719)*43758.5453)%1;
        out=mix(out,0x293438,.035*(speck+1));
        if(c==LongHarborTugModels.HULL){out=mix(out,weather.getRGB(tx,ty)&0xffffff,.10);out=mix(out,0x101e29,.25*seam(x+69,13,.14));out=mix(out,0x8e8773,.12*clamp((z-10)/8)*clamp(speck));}
        if(c==LongHarborTugModels.WHITE){out=mix(out,0x81796a,.04+.08*clamp((16-z)/5));out=mix(out,0x8d9187,.12*seam(x,10,.15));}
        if(c==LongHarborTugModels.DECK){out=mix(out,0x223039,.15*Math.max(seam(x,10,.15),seam(y,7,.13)));out=mix(out,0x9b9783,.05*clamp(speck));}
        if(c==LongHarborTugModels.GLASS){out=mix(0x122631,0x6e8181,.16+.08*Math.sin(x*.7+z*.3));out=mix(out,0xb1b8a8,.1*clamp(1-Math.abs(Math.sin(u*.5+z*.6))/.12));}
        if(c==LongHarborTugModels.RUBBER){WatercraftMesh.Anchor a=nearestTire(x,y,z);if(a!=null){double r=Math.sqrt((x-a.x)*(x-a.x)+(z-a.z)*(z-a.z));out=mix(out,0x7f8177,.15*clamp(1-Math.abs(r-(a.radius-.6))/.25));}out=mix(out,0x121e25,.12);}
        return out;
    }
    WatercraftMesh.Anchor nearestTire(double x,double y,double z){WatercraftMesh.Anchor best=null;double d=100;for(WatercraftMesh.Anchor a:mesh.anchors)if(a.kind.equals("tire")){double q=(x-a.x)*(x-a.x)+(y-a.y)*(y-a.y)+(z-a.z)*(z-a.z);if(q<d){d=q;best=a;}}return best;}
    public void normal(int c,double x,double y,double z,double[] n){
        if(c==LongHarborTugModels.RUBBER){WatercraftMesh.Anchor a=nearestTire(x,y,z);if(a!=null){double dx=x-a.x,dz=z-a.z,r=Math.sqrt(dx*dx+dz*dz),major=a.radius-1.15;if(r>1e-6){n[0]=dx-major*dx/r;n[1]=y-a.y;n[2]=dz-major*dz/r;}}}
        if(c==LongHarborTugModels.HULL&&z<14&&(Math.abs(y)>17||Math.abs(x)>65)){double hx=x< -50?(x+50)/(22.5*22.5):x>43?(x-43)/(29.5*29.5):0,hy=y/400,len=Math.sqrt(hx*hx+hy*hy),h=Math.sqrt(n[0]*n[0]+n[1]*n[1]);if(len>1e-6){n[0]=hx/len*h;n[1]=hy/len*h;}}
    }
    public double occlusion(int c,double x,double y,double z,double[] n){return ao.sample(c,x,y,z,n);}
    static void registration(WatercraftMesh mesh,File dir)throws IOException{WatercraftModelCatalog.projectAnchors(mesh,new File(dir,"anchors-64.csv"),64,LongHarborTugModels.SPAN);WatercraftModelCatalog.exportObj(mesh,new File(dir,"model.obj"));try(PrintWriter p=new PrintWriter(new File(dir,"anchors.js"),"UTF-8")){p.println("const attachmentData=[");boolean first=true;for(WatercraftMesh.Anchor a:mesh.anchors){if(!first)p.println(",");first=false;p.printf(Locale.ROOT,"{id:'%s',kind:'%s',x:%.8f,y:%.8f,z:%.8f}",a.id,a.kind,a.x,a.y,a.z);}p.println("]; ");}}
    static void checkMesh(WatercraftMesh mesh){Set<String> ids=new HashSet<String>();int lights=0,tires=0,stacks=0,cleats=0;for(WatercraftMesh.Anchor a:mesh.anchors){if(!ids.add(a.id))throw new AssertionError("Duplicate anchor");double len=Math.sqrt(a.nx*a.nx+a.ny*a.ny+a.nz*a.nz);if(!Double.isFinite(a.x+a.y+a.z+a.radius)||Math.abs(len-1)>1e-6)throw new AssertionError("Invalid anchor "+a.id);if(a.kind.equals("light"))lights++;if(a.kind.equals("tire"))tires++;if(a.kind.equals("smokestack"))stacks++;if(a.kind.equals("mooring"))cleats++;}if(lights!=8||tires!=16||stacks!=2||cleats!=6)throw new AssertionError("Fixture counts "+lights+"/"+tires+"/"+stacks+"/"+cleats);if(LongHarborTugModels.LENGTH/100!=1.45)throw new AssertionError("Not 45% longer");}
    static void profiles(BufferedImage longSheet,BufferedImage hero,File dir)throws IOException{
        BufferedImage image=new BufferedImage(1400,840,BufferedImage.TYPE_INT_RGB);Graphics2D g=image.createGraphics();g.setColor(new Color(0x173946));g.fillRect(0,0,1400,840);g.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BILINEAR);g.setColor(new Color(0xeadcc4));g.setFont(new Font("SansSerif",Font.PLAIN,20));
        g.drawString("LONG HARBOR TUG / 145 units",30,32);g.drawString("HERO MODEL v3 / 100 units, same scale",820,32);
        for(int row=0;row<2;row++){int h=row*32,sy=h/8*256;double size=760,heroSize=size/1.45,waterline=370+row*370;g.drawImage(longSheet,0,(int)(waterline-size*.72),(int)size,(int)(waterline+size*.28),0,sy,256,sy+256,null);int hx=(int)(1070-heroSize*.5),hy=(int)(waterline-heroSize*.72);g.drawImage(hero,hx,hy,hx+(int)heroSize,hy+(int)heroSize,0,sy,256,sy+256,null);g.setColor(new Color(0x577582));g.drawLine(20,(int)waterline,1380,(int)waterline);}
        g.dispose();ImageIO.write(image,"png",new File(dir,"side-profiles.png"));
    }
    public static void main(String[] args)throws Exception{
        boolean proof=args.length>0&&args[0].equals("--proof"),registrationOnly=args.length>0&&args[0].equals("--registration");File dir=new File("docs/art-studies/long-harbor-tug-v1");dir.mkdirs();WatercraftMesh mesh=WatercraftModelCatalog.build(WatercraftModelCatalog.load(new File("models/watercraft/long-harbor-tug.properties")));checkMesh(mesh);if(registrationOnly){registration(mesh,dir);return;}LongHarborTugStudy finish=new LongHarborTugStudy(mesh);
        int count=proof?4:64;BufferedImage[] sheets=new BufferedImage[6];for(int i=0;i<6;i++)sheets[i]=new BufferedImage(2048,2048,BufferedImage.TYPE_INT_ARGB);BufferedImage shadows=new BufferedImage(1024,2048,BufferedImage.TYPE_INT_ARGB),comparison=new BufferedImage(1024,620,BufferedImage.TYPE_INT_RGB),hero=ImageIO.read(new File("docs/art-studies/tug-model-v3/lit-64.png"));
        Graphics2D g=comparison.createGraphics();g.setColor(new Color(0x0c2631));g.fillRect(0,0,1024,620);g.setColor(new Color(0xeadcc4));g.setFont(new Font("SansSerif",Font.PLAIN,18));g.drawString("LONG HARBOR TUG / 145-unit hull, forward bridge and open aft deck",16,27);g.drawString("CURRENT HERO TUG / 100-unit hull at the same world scale",16,332);
        File frames=new File("build/long-harbor-tug/frames");frames.mkdirs();Set<Integer> hashes=new HashSet<Integer>();
        for(int i=0;i<count;i++){int h=proof?i*16:i;BufferedImage[] maps=BakeWatercraftMaterials.bake(mesh,h*.5,LongHarborTugModels.SPAN,finish);BufferedImage lit=BargeModelStudy.shade(maps,h,false),reverse=BargeModelStudy.shade(maps,h,true);int hash=1;for(int y=0;y<256;y++)for(int x=0;x<256;x++){int a=maps[0].getRGB(x,y)>>>24;hash=hash*31+maps[0].getRGB(x,y);for(int m=1;m<4;m++)if((maps[m].getRGB(x,y)>>>24)!=a)throw new AssertionError("Map coverage");if(a>0&&(x==0||x==255||y==0||y==255))throw new AssertionError("Gutter heading "+h);}if(!hashes.add(hash))throw new AssertionError("Duplicate heading");
            BufferedImage pack=new BufferedImage(256,1024,BufferedImage.TYPE_INT_ARGB);for(int m=0;m<4;m++)pack.getRaster().setRect(0,m*256,maps[m].getRaster());ImageIO.write(pack,"png",new File(frames,String.format(Locale.ROOT,"%02d.png",h)));
            BufferedImage[] all={maps[0],maps[1],maps[2],lit,reverse,maps[3]};for(int m=0;m<6;m++)sheets[m].getRaster().setRect(h%8*256,h/8*256,all[m].getRaster());for(int soft=0;soft<2;soft++)shadows.getRaster().setRect(h%8*128,(h/8+soft*8)*128,BargeModelStudy.shadow(maps[0],soft==0?1:3.2).getRaster());
            if(h%16==0){int col=h/16;g.drawImage(lit,col*256,45,null);double size=256/1.45;int dx=(int)Math.round(col*256+128-size*.5),dy=(int)Math.round(540-size*.72);g.drawImage(hero,dx,dy,dx+(int)size,dy+(int)size,h%8*256,h/8*256,h%8*256+256,h/8*256+256,null);}
            if(h%8==0)System.out.println("Rendered heading "+h);
        }
        g.dispose();ImageIO.write(comparison,"png",new File(dir,proof?"proof.png":"comparison.png"));profiles(sheets[3],hero,dir);if(!proof){String[] names={"albedo","normal-height","material","lit","lit-reverse","occlusion"};for(int m=0;m<6;m++)ImageIO.write(sheets[m],"png",new File(dir,names[m]+"-64.png"));ImageIO.write(shadows,"png",new File(dir,"shadows-64.png"));registration(mesh,dir);}System.out.println("PASS "+count+" real poses, registered four-map coverage/gutters; "+mesh.faces.size()+" faces; "+mesh.anchors.size()+" anchors; 1.45x hero hull length");
    }
}
