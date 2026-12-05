package com.bargeboss.game;
import java.awt.*;import java.awt.image.*;import java.io.*;import javax.imageio.*;
/** Reproducible, frame-sized phone trial from the accepted-for-test model studies. */
public final class InstallModelVessels {
    static File study(int source){return new File("docs/art-studies/"+(source==104?"tug-model-v7":source==61?"short-teacher-tug-v1":source==0?"long-harbor-tug-v1":"barge-model-v6"));}
    static BufferedImage cell(BufferedImage sheet,int frame,int size){return sheet.getSubimage(frame%8*size,frame/8*size,size,size);}
    static void write(BufferedImage im,int atlas,int frame)throws Exception{File f=new File("assets/sprites/"+SpriteAtlas.packedFile(atlas,frame));f.getParentFile().mkdirs();ImageIO.write(im,"png",f);}
    static void surface(int source,boolean check)throws Exception{
        BufferedImage normals=ImageIO.read(new File(study(source),"normal-height-64.png")),mat=ImageIO.read(new File(study(source),"material-64.png"));
        int atlas=SurfaceLightArt.forSource(source),n=96;
        BufferedImage sheet=new BufferedImage(8*n,32*n,BufferedImage.TYPE_INT_ARGB);
        for(int h=0;h<64;h++)for(int d=0;d<4;d++){
            BufferedImage out=new BufferedImage(n,n,BufferedImage.TYPE_INT_ARGB);
            for(int y=1;y<n-1;y++)for(int x=1;x<n-1;x++){
                int px=h%8*256+(int)((x+.5)*256/n),py=h/8*256+(int)((y+.5)*256/n),p=normals.getRGB(px,py),m=mat.getRGB(px,py);
                int a=p>>>24;if(a<245)continue;
                double nx=((p>>16)&255)/127.5-1,ny=((p>>8)&255)/127.5-1,nz=1-Math.abs(nx)-Math.abs(ny);
                if(nz<0){double old=nx;nx=(1-Math.abs(ny))*Math.signum(old);ny=(1-Math.abs(old))*Math.signum(ny);}
                double sx=(nx+ny)/Math.sqrt(2),sy=(ny-nx)/Math.sqrt(6)-nz*Math.sqrt(2.0/3),sum=0,value=0;
                for(int k=0;k<4;k++){double v=Math.max(0,sx*Math.cos(k*Math.PI/2)+sy*Math.sin(k*Math.PI/2))+.15*Math.max(0,nz);sum+=v;if(k==d)value=v;}
                int alpha=(int)Math.round(a*(1-((m>>8)&255)/255.0)*value/Math.max(.001,sum));
                out.setRGB(x,y,alpha<<24|0x081220);
            }
            int f=d*64+h;sheet.getRaster().setRect(f%8*n,f/8*n,out.getRaster());
            if(check){BufferedImage old=ImageIO.read(new File("assets/sprites/"+SpriteAtlas.packedFile(atlas,f)));for(int y=0;y<n;y++)for(int x=0;x<n;x++)if(old.getRGB(x,y)!=out.getRGB(x,y))throw new AssertionError("Stale model lighting "+f);}
            else write(out,atlas,f);
        }
        if(!check)ImageIO.write(sheet,"png",new File("assets/sprites/"+SpriteAtlas.file(atlas)));
    }
    public static void main(String[] args)throws Exception{
        for(int source:new int[]{0,1,104,61}){
            BufferedImage lit=ImageIO.read(new File(study(source),"lit-64.png")),shadows=ImageIO.read(new File(study(source),"shadows-64.png"));
            ImageIO.write(lit,"png",new File("assets/sprites/"+SpriteAtlas.file(source)));
            for(int h=0;h<64;h++){
                BufferedImage runtime=new BufferedImage(192,192,BufferedImage.TYPE_INT_ARGB);Graphics2D painter=runtime.createGraphics();painter.setRenderingHint(RenderingHints.KEY_INTERPOLATION,RenderingHints.VALUE_INTERPOLATION_BICUBIC);painter.drawImage(cell(lit,h,256),0,0,192,192,null);painter.dispose();write(runtime,source,h);
                if(source==61)continue;
                for(int soft=0;soft<2;soft++)write(cell(shadows,h+soft*64,128),ShadowArt.forSource(source),h+soft*64);
                for(int variant=0;variant<(source==1?2:1);variant++){
                    BufferedImage glow=new BufferedImage(128,128,BufferedImage.TYPE_INT_ARGB),mask=cell(shadows,h+64,128),hard=cell(shadows,h,128);
                    for(int y=0;y<128;y++)for(int x=0;x<128;x++){int alpha=Math.max(0,Math.min(255,(int)((mask.getRGB(x,y)>>>24)*1.6-(hard.getRGB(x,y)>>>24)*1.45)));glow.setRGB(x,y,alpha<<24|(variant==0?0xffd464:0x80ffd2));}
                    write(glow,source==104?107:source==0?23:variant==0?21:22,h);
                }
            }
            if(source!=61)surface(source,false);
        }
        for(int atlas:SpriteAtlas.rotationAtlases())if(ModelVesselArt.family(atlas)){
            BufferedImage first=ImageIO.read(new File("assets/sprites/"+SpriteAtlas.packedFile(atlas,0)));
            int n=first.getWidth();BufferedImage sheet=new BufferedImage(8*n,SpriteAtlas.rows(atlas)*n,BufferedImage.TYPE_INT_ARGB);
            for(int f=0;f<SpriteAtlas.count(atlas);f++)sheet.getRaster().setRect(f%8*n,f/8*n,ImageIO.read(new File("assets/sprites/"+SpriteAtlas.packedFile(atlas,f))).getRaster());
            ImageIO.write(sheet,"png",new File("assets/sprites/"+SpriteAtlas.file(atlas)));
        }
        System.out.println("Installed 64-heading model hulls and fresh shadow/glow/geometry-normal lighting frame packs");
    }
}
