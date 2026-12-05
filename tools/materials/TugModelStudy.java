package com.bargeboss.game;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.util.*;
import javax.imageio.ImageIO;

/** Controlled hero-tug study: geometry, materials and anchors share one source model. */
public final class TugModelStudy implements BakeWatercraftMaterials.Surface {
    private final BufferedImage paint,weather;
    private final WatercraftMesh mesh;
    private final double heightScale;
    private boolean instructor;
    TugModelStudy(WatercraftMesh mesh,double heightScale,boolean instructor)throws IOException{this(mesh,heightScale);this.instructor=instructor;}
    private final WatercraftOcclusion occlusion;
    TugModelStudy(WatercraftMesh mesh,double heightScale)throws IOException{
        this.mesh=mesh;this.heightScale=heightScale;WatercraftMesh opaque=new WatercraftMesh();for(WatercraftMesh.Face f:mesh.faces)if(f.color!=0x52747b)opaque.face(f.xyz,f.color);occlusion=new WatercraftOcclusion(opaque);
        paint=ImageIO.read(new File("docs/art-studies/barge-model-v1/painted-steel.png"));weather=ImageIO.read(new File("docs/art-studies/barge-model-v4/weathered-steel.png"));
    }
    public double opacity(int c){return c==0x52747b?.42:1;}
    public double emission(int c){return c==0xffdd7d?1:c==0x71502e?.35:0;}
    public double roughness(int c){return c==0x203641||c==0x263d43||c==0x71502e?.18:c==0x24292b?.96:c==0xffdd7d?.2:c==0xc59235||c==0x747a72?.5:.76;}
    public int color(int c,double x,double y,double z,double nx,double ny,double nz){
        if(c==0x52747b)return 0x203438;
        int base=c;
        switch(c){
            case 0x343b3e:case 0x303638:base=0x353936;break;
            case 0x71502e:base=0xa96c2d;break;
            case 0x24292b:base=0x55544f;break;
            case 0x97402d:case 0x79392e:base=instructor?0x28744b:0xa73527;break;
            case 0xc6c6b4:case 0xcac9ba:base=0xe8dfc8;break;
            case 0x9b3725:case 0xb94929:base=instructor?0x34915d:0xcb4d28;break;
            case 0x203641:case 0x263d43:base=0x243238;break;
            case 0xc27c36:case 0xd6a24c:base=0xe59c33;break;
        }
        double u=Math.abs(nx)>.7?y+25:x+55,v=Math.abs(nz)>.7?y+25:70-z;
        int sx=Math.floorMod((int)(u/110*paint.getWidth()),paint.getWidth()),sy=Math.floorMod((int)(v/75*paint.getHeight()),paint.getHeight());
        int texture=paint.getRGB(sx,sy);double gray=(((texture>>16)&255)*.3+((texture>>8)&255)*.6+(texture&255)*.1)/110;
        double variation=c==0xffdd7d?1:.86+.16*gray;
        if(c==0x24292b){WatercraftMesh.Anchor a=tire(x,y,z);double d=Math.sqrt((x-a.x)*(x-a.x)+(z-a.z)*(z-a.z));variation=.35+.65*Math.max(0,Math.min(1,(d-2.25)/2.1));}
        int out=0;for(int shift:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((base>>shift)&255)*variation)<<shift;
        if(c==0x343b3e||c==0x303638||c==0x745040||c==0x693723){int stain=weather.getRGB(sx,sy);int blended=0;for(int shift:new int[]{16,8,0})blended|=BakeWatercraftMaterials.clamp(((out>>shift)&255)*.76+((stain>>shift)&255)*.3)<<shift;out=blended;}
        return TugPaintFinish.apply(c,out,x,y,z/heightScale,nx,ny,nz,heightScale,c==0x24292b?tire(x,y,z):null);
    }
    private WatercraftMesh.Anchor tire(double x,double y,double z){WatercraftMesh.Anchor best=null;double d=Double.POSITIVE_INFINITY;for(WatercraftMesh.Anchor a:mesh.anchors)if(a.kind.equals("tire")){double q=(x-a.x)*(x-a.x)+(y-a.y)*(y-a.y)+(z-a.z)*(z-a.z);if(q<d){d=q;best=a;}}if(best==null)throw new IllegalStateException("Missing fender anchors");return best;}
    public void normal(int source,double x,double y,double z,double[] n){
        if(source==0x24292b){WatercraftMesh.Anchor a=tire(x,y,z);double dx=x-a.x,dz=z-a.z,r=Math.sqrt(dx*dx+dz*dz);if(r>1e-8){n[0]=dx-3.8*dx/r;n[1]=y-a.y;n[2]=dz-3.8*dz/r;}}
        else if(source==0x343b3e){double hx=Math.abs(x)>29?x-Math.copySign(29,x):0,hy=y,len=Math.sqrt(hx*hx+hy*hy),horizontal=Math.sqrt(n[0]*n[0]+n[1]*n[1]);if(len>1e-8){n[0]=hx/len*horizontal;n[1]=hy/len*horizontal;}}
        else if(source==0x303638&&Math.abs(n[2])<.5&&Math.abs(x+18-WatercraftModels.TUG_CABIN_FORWARD)<5.6&&Math.abs(y)<5.6){n[0]=x+18-WatercraftModels.TUG_CABIN_FORWARD;n[1]=y;n[2]=0;}
    }
    public double occlusion(int source,double x,double y,double z,double[] n){return occlusion.sample(source,x,y,z,n);}
    private static void registration(WatercraftMesh mesh,File dir,TugModelStudy surface)throws IOException{
        WatercraftModelCatalog.projectAnchors(mesh,new File(dir,"anchors-64.csv"),64,100/.78,WatercraftCamera.DISTANCE);
        WatercraftModelCatalog.exportObj(mesh,new File(dir,"model.obj"),surface);
        try(PrintWriter out=new PrintWriter(new File(dir,"anchors.js"),"UTF-8")){
            out.println("const cameraDistance="+WatercraftCamera.DISTANCE+";");
            out.println("const attachmentData=[");boolean first=true;
            for(WatercraftMesh.Anchor a:mesh.anchors)if(a.kind.equals("light")||a.kind.equals("mooring")){
                if(!first)out.println(",");first=false;
                out.printf(Locale.ROOT,"{id:'%s',kind:'%s',x:%.9f,y:%.9f,z:%.9f}",a.id,a.kind,a.x,a.y,a.z);
            }out.println("]; ");
        }
    }
    public static void main(String[] args)throws Exception{
        boolean proof=args.length>0&&args[0].equals("--proof");int count=proof?4:64;
        boolean teacher=args.length>0&&args[0].equals("--teacher");
        File dir=new File(teacher?"docs/art-studies/short-teacher-tug-v1":"docs/art-studies/tug-model-v7");dir.mkdirs();
        WatercraftModelCatalog.Recipe recipe=WatercraftModelCatalog.load(new File("models/watercraft/hero-tug.properties"));WatercraftMesh mesh=WatercraftModelCatalog.build(recipe);TugModelStudy surface=new TugModelStudy(mesh,recipe.heightScale);surface.instructor=teacher;if(args.length>0&&args[0].equals("--registration")){registration(mesh,dir,surface);return;}
        double span=100/.78;BufferedImage[] sheets=new BufferedImage[6];for(int i=0;i<6;i++)sheets[i]=new BufferedImage(2048,2048,BufferedImage.TYPE_INT_ARGB);
        BufferedImage shadows=new BufferedImage(1024,2048,BufferedImage.TYPE_INT_ARGB),comparison=new BufferedImage(1024,620,BufferedImage.TYPE_INT_RGB),painted=ImageIO.read(new File("assets/sprites/tug-isometric-v5-32.png"));
        Graphics2D g=comparison.createGraphics();g.setColor(new Color(0x0c2631));g.fillRect(0,0,1024,620);g.setColor(new Color(0xeadcc4));g.setFont(new Font("SansSerif",Font.PLAIN,18));g.drawString("WHEELHOUSE DETAIL / glass, rails, roof and wider stack",20,30);g.drawString("ACCEPTED PAINTED TUG",20,330);
        File frames=new File("build/materials/tug-model-v7-frames");frames.mkdirs();Set<Integer> hashes=new HashSet<Integer>();
        int lightCount=0;for(WatercraftMesh.Anchor a:mesh.anchors)if(a.kind.equals("light"))lightCount++;
        for(int i=0;i<count;i++){
            int h=proof?i*16:i;BufferedImage[] maps=BakeWatercraftMaterials.bake(mesh,h*.5,span,surface,WatercraftCamera.DISTANCE);
            BufferedImage lit=BargeModelStudy.shade(maps,h,false),reverse=BargeModelStudy.shade(maps,h,true);
            int hash=1;for(int y=0;y<256;y++)for(int x=0;x<256;x++){int a=maps[0].getRGB(x,y)>>>24;hash=31*hash+maps[0].getRGB(x,y);for(int m=1;m<4;m++)if((maps[m].getRGB(x,y)>>>24)!=a)throw new AssertionError("Coverage mismatch");if(a>0&&(x==0||y==0||x==255||y==255))throw new AssertionError("Crop gutter "+h);}
            if(!hashes.add(hash))throw new AssertionError("Repeated pose");
            BufferedImage packed=new BufferedImage(256,1024,BufferedImage.TYPE_INT_ARGB);for(int m=0;m<4;m++)packed.getRaster().setRect(0,m*256,maps[m].getRaster());ImageIO.write(packed,"png",new File(frames,String.format(Locale.ROOT,"%02d.png",h)));
            BufferedImage[] all={maps[0],maps[1],maps[2],lit,reverse,maps[3]};for(int m=0;m<6;m++)sheets[m].getRaster().setRect(h%8*256,h/8*256,all[m].getRaster());
            for(int soft=0;soft<2;soft++)shadows.getRaster().setRect(h%8*128,(h/8+soft*8)*128,BargeModelStudy.shadow(maps[0],soft==0?1:3.2).getRaster());
            if(h%16==0){int col=h/16,o=h/2;g.drawImage(lit,col*256,45,null);double size=256*TugArt.SCALE;int x0=(int)Math.round(o%8*painted.getWidth()/8.0),x1=(int)Math.round((o%8+1)*painted.getWidth()/8.0),y0=(int)Math.round(o/8*painted.getHeight()/4.0),y1=(int)Math.round((o/8+1)*painted.getHeight()/4.0);int dx=(int)(col*256+128-TugArt.pivotX(o)*size),dy=(int)(345+184-TugArt.pivotY(o)*size);g.drawImage(painted,dx,dy,dx+(int)size,dy+(int)size,x0,y0,x1,y1,null);}
        }
        TugProfileReview.write(sheets[3],dir);
        g.dispose();ImageIO.write(comparison,"png",new File(dir,proof?"proof.png":"comparison.png"));
        if(!proof){String[] names={"albedo","normal-height","material","lit","lit-reverse","occlusion"};for(int m=0;m<6;m++)ImageIO.write(sheets[m],"png",new File(dir,names[m]+"-64.png"));ImageIO.write(shadows,"png",new File(dir,"shadows-64.png"));registration(mesh,dir,surface);}
        System.out.println("PASS: "+count+" distinct poses, four-map coverage, crop gutters; "+mesh.faces.size()+" faces; "+mesh.anchors.size()+" stable anchors including "+lightCount+" lights");
    }
}
