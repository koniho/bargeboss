package com.bargeboss.game;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.Arrays;
import javax.imageio.ImageIO;

/** Reproducible unlit color / octahedral normal-height / emission-roughness export.
 * Rigid geometry and material coordinates rotate together; no painted pixels infer normals. */
public final class BakeWatercraftMaterials {
    static final int CELL=256,AA=2,SIZE=CELL*AA,HEADINGS=32;
    static final String[] FAMILIES={"tug","barge","yacht","motorboat-0","motorboat-1","motorboat-2","sailboat-3","sailboat-4","sailboat-5"};
    static double span(String name){return name.equals("barge")?77.5/.78:name.equals("tug")||name.equals("yacht")?100/.78:96;}
    static final double D=1/StrictMath.sqrt(3),H=StrictMath.sqrt(2.0/3),Q=StrictMath.sqrt(.5);
    static final double PIVOT_X=.5,PIVOT_Y=.72;
    static final double MIN_HEIGHT=-8,HEIGHT_RANGE=96;
    static final class Frame {
        final int[][] pixels={new int[SIZE*SIZE],new int[SIZE*SIZE],new int[SIZE*SIZE],new int[SIZE*SIZE]};
        final double[] depth=new double[SIZE*SIZE];
        double[][] aoSamples;int[] aoSource;
        double cameraDistance=WatercraftCamera.DISTANCE;
        Frame(){Arrays.fill(depth,Double.NEGATIVE_INFINITY);}
    }
    static int clamp(double v){return Math.max(0,Math.min(255,(int)StrictMath.round(v)));}
    static double noise(double x,double y,double z){return StrictMath.sin(x*12.9898+y*78.233+z*37.719)*43758.5453%1;}
    /** Authored palette, not light baked onto opposing faces. */
    static int material(int rgb){
        int r=(rgb>>16)&255,g=(rgb>>8)&255,b=rgb&255;
        if(r>180 && g>140 && b<150)return 0xdca83c;
        if(r>105 && r>g*1.45 && g>b*1.05)return 0xad4227;
        if(r>170 && g>170 && b>150)return 0xccc9b6;
        if(b>r*1.1 && r<90)return 0x203641;
        if(r<85 && g<100 && b<105)return 0x292f32;
        return rgb;
    }
    interface Surface {
        int color(int source,double x,double y,double z,double nx,double ny,double nz);
        double roughness(int source);
        default double emission(int source){return 0;}
        default double opacity(int source){return 1;}
        default void normal(int source,double x,double y,double z,double[] n) {}
        default double occlusion(int source,double x,double y,double z,double[] n){return 1;}

    }
    static void triangle(Frame f,double[][] v,int color,double heading,double span,Surface surface){
        double angle=heading*StrictMath.PI/16,ca=StrictMath.cos(angle),sa=StrictMath.sin(angle),scale=SIZE/span;
        double[] sx=new double[3],sy=new double[3],depth=new double[3];
        for(int i=0;i<3;i++){
            double rx=v[i][0]*ca-v[i][1]*sa,ry=v[i][0]*sa+v[i][1]*ca;
            depth[i]=ry*H+v[i][2]*D;
            double perspective=WatercraftCamera.factor(depth[i],f.cameraDistance);
            sx[i]=SIZE*PIVOT_X+rx*scale*perspective;sy[i]=SIZE*PIVOT_Y+(ry*D-v[i][2]*H)*scale*perspective;
        }
        double ux=v[1][0]-v[0][0],uy=v[1][1]-v[0][1],uz=v[1][2]-v[0][2];
        double vx=v[2][0]-v[0][0],vy=v[2][1]-v[0][1],vz=v[2][2]-v[0][2];
        double nx=uy*vz-uz*vy,ny=uz*vx-ux*vz,nz=ux*vy-uy*vx,n=StrictMath.sqrt(nx*nx+ny*ny+nz*nz);
        if(n<1e-8)return;nx/=n;ny/=n;nz/=n;
        double rx=nx*ca-ny*sa,ry=nx*sa+ny*ca;
        if(ry*H+nz*D<0){rx=-rx;ry=-ry;nz=-nz;}
        // Authored sprite heading is world heading -45 degrees. Export world normals.
        nx=(rx-ry)*Q;ny=(rx+ry)*Q;
        double l=StrictMath.abs(nx)+StrictMath.abs(ny)+StrictMath.abs(nz),ox=nx/l,oy=ny/l;
        if(nz<0){double old=ox;ox=(1-StrictMath.abs(oy))*StrictMath.copySign(1,old);oy=(1-StrictMath.abs(old))*StrictMath.copySign(1,oy);}
        int normal=0xff000000|(clamp((ox+1)*127.5)<<16)|(clamp((oy+1)*127.5)<<8);
        int minX=Math.max(0,(int)StrictMath.floor(Math.min(sx[0],Math.min(sx[1],sx[2])))),maxX=Math.min(SIZE-1,(int)StrictMath.ceil(Math.max(sx[0],Math.max(sx[1],sx[2]))));
        int minY=Math.max(0,(int)StrictMath.floor(Math.min(sy[0],Math.min(sy[1],sy[2])))),maxY=Math.min(SIZE-1,(int)StrictMath.ceil(Math.max(sy[0],Math.max(sy[1],sy[2]))));
        double den=(sy[1]-sy[2])*(sx[0]-sx[2])+(sx[2]-sx[1])*(sy[0]-sy[2]);if(StrictMath.abs(den)<1e-9)return;
        boolean emission=surface==null && color==0xffdd7d;int albedo=material(color);
        double roughness=emission?.25:albedo==0x203641?.22:albedo==0x292f32?.85:.67;
        if(surface!=null)roughness=surface.roughness(color);
        double localNx=rx*ca+ry*sa,localNy=-rx*sa+ry*ca,localNz=nz;
        double[] smooth=new double[3];double opacity=surface==null?1:surface.opacity(color);
        for(int y=minY;y<=maxY;y++)for(int x=minX;x<=maxX;x++){
            double a=((sy[1]-sy[2])*(x+.5-sx[2])+(sx[2]-sx[1])*(y+.5-sy[2]))/den;
            double b=((sy[2]-sy[0])*(x+.5-sx[2])+(sx[0]-sx[2])*(y+.5-sy[2]))/den,c=1-a-b;if(a<0||b<0||c<0)continue;
            if(f.cameraDistance!=0){a/=f.cameraDistance-depth[0];b/=f.cameraDistance-depth[1];c/=f.cameraDistance-depth[2];double sum=a+b+c;a/=sum;b/=sum;c/=sum;}
            int at=y*SIZE+x;double z=a*depth[0]+b*depth[1]+c*depth[2];if(z<=f.depth[at])continue;f.depth[at]=z;
            double px=a*v[0][0]+b*v[1][0]+c*v[2][0],py=a*v[0][1]+b*v[1][1]+c*v[2][1],pz=a*v[0][2]+b*v[1][2]+c*v[2][2];
            // Local-space paint wear stays attached through every heading. No directional lighting.
            double grain=noise(StrictMath.floor(px*3),StrictMath.floor(py*3),StrictMath.floor(pz*3));
            double coarse=noise(StrictMath.floor(px*.65),StrictMath.floor(py*.65),StrictMath.floor(pz*.65));
            double variation=emission?1:.84+.13*grain+.10*coarse;
            int r=clamp(((albedo>>16)&255)*variation),g=clamp(((albedo>>8)&255)*variation),bb=clamp((albedo&255)*variation);
            if(surface!=null){
                // Return to object coordinates for texture projection; geometry owns the normal.
                int painted=surface.color(color,px,py,pz,rx*ca+ry*sa,-rx*sa+ry*ca,nz);
                r=(painted>>16)&255;g=(painted>>8)&255;bb=painted&255;
            }
            int pixelNormal=normal;
            double ao=1;
            if(surface!=null&&opacity==1){
                smooth[0]=localNx;smooth[1]=localNy;smooth[2]=localNz;
                surface.normal(color,px,py,pz,smooth);
                double sn=StrictMath.sqrt(smooth[0]*smooth[0]+smooth[1]*smooth[1]+smooth[2]*smooth[2]);
                if(!Double.isFinite(sn)||sn<1e-8)throw new IllegalArgumentException("Invalid authored normal");
                for(int k=0;k<3;k++)smooth[k]/=sn;
                // Defer expensive ray queries until the depth buffer has its final surface.
                if(f.aoSamples!=null){
                    f.aoSamples[0][at]=px;f.aoSamples[1][at]=py;f.aoSamples[2][at]=pz;
                    for(int k=0;k<3;k++)f.aoSamples[k+3][at]=smooth[k];
                    f.aoSource[at]=color;
                }else{
                    ao=surface.occlusion(color,px,py,pz,smooth);
                    if(!Double.isFinite(ao)||ao<0||ao>1)throw new IllegalArgumentException("Invalid occlusion");
                }
                double ax=smooth[0]*ca-smooth[1]*sa,ay=smooth[0]*sa+smooth[1]*ca,az=smooth[2];
                double wx=(ax-ay)*Q,wy=(ax+ay)*Q,denom=StrictMath.abs(wx)+StrictMath.abs(wy)+StrictMath.abs(az);
                double ex=wx/denom,ey=wy/denom;
                if(az<0){double old=ex;ex=(1-StrictMath.abs(ey))*StrictMath.copySign(1,old);ey=(1-StrictMath.abs(old))*StrictMath.copySign(1,ey);}
                pixelNormal=0xff000000|(clamp((ex+1)*127.5)<<16)|(clamp((ey+1)*127.5)<<8);
            }
            if(opacity<1){
                int behind=f.pixels[0][at];double ba=(behind>>>24)/255.0,alpha=opacity+ba*(1-opacity);
                int[] front={r,g,bb};int blended=clamp(alpha*255)<<24;
                for(int k=0;k<3;k++){int shift=16-k*8;blended|=clamp((front[k]*opacity+((behind>>shift)&255)*ba*(1-opacity))/alpha)<<shift;}
                f.pixels[0][at]=blended;
                if(ba==0){f.pixels[1][at]=(blended&0xff000000)|(pixelNormal&0xffff00)|clamp((pz-MIN_HEIGHT)*255/HEIGHT_RANGE);f.pixels[2][at]=(blended&0xff000000)|(clamp(roughness*255)<<16);f.pixels[3][at]=(blended&0xff000000)|0xffffff;}
                else for(int m=1;m<4;m++)f.pixels[m][at]=(f.pixels[m][at]&0xffffff)|(blended&0xff000000);
                continue;
            }
            f.pixels[0][at]=0xff000000|(r<<16)|(g<<8)|bb;
            f.pixels[1][at]=pixelNormal|clamp((pz-MIN_HEIGHT)*255/HEIGHT_RANGE);
            int ambient=clamp(ao*255);f.pixels[3][at]=0xff000000|ambient<<16|ambient<<8|ambient;
            f.pixels[2][at]=0xff000000|(clamp(roughness*255)<<16)|(surface==null?(emission?0xff00:0):(clamp(surface.emission(color)*255)<<8));
        }
    }
    static BufferedImage[] bake(WatercraftMesh mesh,double heading,double span){
        return bake(mesh,heading,span,null);
    }
    static BufferedImage[] bake(WatercraftMesh mesh,double heading,double span,Surface surface){
        return bake(mesh,heading,span,surface,WatercraftCamera.DISTANCE);
    }
    static BufferedImage[] bake(WatercraftMesh mesh,double heading,double span,Surface surface,double cameraDistance){
        Frame f=new Frame();f.cameraDistance=cameraDistance;if(surface!=null){f.aoSamples=new double[6][SIZE*SIZE];f.aoSource=new int[SIZE*SIZE];}
        for(WatercraftMesh.Face face:mesh.faces)if(surface==null||surface.opacity(face.color)==1)for(int i=1;i<face.xyz.length-1;i++)triangle(f,new double[][]{face.xyz[0],face.xyz[i],face.xyz[i+1]},face.color,heading,span,surface);
        if(surface!=null){
            double[] n=new double[3];
            for(int at=0;at<SIZE*SIZE;at++)if(f.pixels[0][at]!=0){
                for(int k=0;k<3;k++)n[k]=f.aoSamples[k+3][at];
                double ao=surface.occlusion(f.aoSource[at],f.aoSamples[0][at],f.aoSamples[1][at],f.aoSamples[2][at],n);
                if(!Double.isFinite(ao)||ao<0||ao>1)throw new IllegalArgumentException("Invalid occlusion");
                int ambient=clamp(ao*255);f.pixels[3][at]=0xff000000|ambient<<16|ambient<<8|ambient;
            }
        }
        if(surface!=null){
            java.util.List<WatercraftMesh.Face> glass=new java.util.ArrayList<WatercraftMesh.Face>();
            for(WatercraftMesh.Face face:mesh.faces)if(surface.opacity(face.color)<1)glass.add(face);
            final double ca=StrictMath.cos(heading*StrictMath.PI/16),sa=StrictMath.sin(heading*StrictMath.PI/16);
            java.util.Collections.sort(glass,java.util.Comparator.comparingDouble(face->{double d=0;for(double[] p:face.xyz)d+=(p[0]*sa+p[1]*ca)*H+p[2]*D;return d/face.xyz.length;}));
            for(WatercraftMesh.Face face:glass)for(int i=1;i<face.xyz.length-1;i++)triangle(f,new double[][]{face.xyz[0],face.xyz[i],face.xyz[i+1]},face.color,heading,span,surface);
        }
        BufferedImage[] out=new BufferedImage[surface==null?3:4];
        for(int i=0;i<out.length;i++)out[i]=new BufferedImage(CELL,CELL,BufferedImage.TYPE_INT_ARGB);
        for(int y=0;y<CELL;y++)for(int x=0;x<CELL;x++)for(int map=0;map<out.length;map++){
            int count=0,r=0,g=0,b=0;double alphaSum=0;for(int j=0;j<AA;j++)for(int i=0;i<AA;i++){int p=f.pixels[map][(y*AA+j)*SIZE+x*AA+i];if((p>>>24)==0)continue;count++;alphaSum+=(p>>>24);r+=(p>>16)&255;g+=(p>>8)&255;b+=p&255;}
            if(count>0)out[map].setRGB(x,y,(clamp(alphaSum/(AA*AA))<<24)|((r/count)<<16)|((g/count)<<8)|(b/count));
        }return out;
    }
    public static void main(String[] args)throws Exception{
        File dir=new File(args.length==0?"build/materials/export":args[0]);if(!dir.isDirectory()&&!dir.mkdirs())throw new java.io.IOException("Cannot create "+dir);
        for(String name:FAMILIES){
            WatercraftMesh mesh=new WatercraftMesh();if(name.equals("tug"))mesh=WatercraftModels.tug();else if(name.equals("barge"))BargePoseGuide.materialModel(mesh::face);else if(name.equals("yacht"))YachtPoseGuide.materialModel(mesh::face);else BakeMooredBoats.materialModel(name.charAt(name.length()-1)-'0',mesh::face);
            double span=span(name);
            BufferedImage[] sheets=new BufferedImage[3];for(int i=0;i<3;i++)sheets[i]=new BufferedImage(CELL*8,CELL*4,BufferedImage.TYPE_INT_ARGB);
            File frames=new File(dir,name+"-frames");if(!frames.isDirectory()&&!frames.mkdirs())throw new java.io.IOException("Cannot create "+frames);
            for(int frame=0;frame<HEADINGS;frame++){
                BufferedImage[] cell=bake(mesh,frame,span);
                BufferedImage packed=new BufferedImage(CELL,CELL*3,BufferedImage.TYPE_INT_ARGB);
                for(int i=0;i<3;i++){
                    sheets[i].getRaster().setRect(frame%8*CELL,frame/8*CELL,cell[i].getRaster());
                    packed.getRaster().setRect(0,i*CELL,cell[i].getRaster());
                }
                ImageIO.write(packed,"png",new File(frames,String.format(java.util.Locale.ROOT,"%02d.png",frame)));
            }
            java.util.Properties metadata=new java.util.Properties();
            metadata.setProperty("status","prototype-not-production");
            metadata.setProperty("cameraProjection","perspective");metadata.setProperty("cameraDistance",Double.toString(WatercraftCamera.DISTANCE));
            metadata.setProperty("format","watercraft-material-v1");
            metadata.setProperty("headings","32");metadata.setProperty("cell","256");
            metadata.setProperty("pivot","0.5,0.72");metadata.setProperty("worldSpan",Double.toString(span));
            metadata.setProperty("heightMin",Double.toString(MIN_HEIGHT));metadata.setProperty("heightRange",Double.toString(HEIGHT_RANGE));
            metadata.setProperty("bands","srgb-albedo,linear-oct-rg-height-b,linear-roughness-r-emission-g-reserved-b");
            // Stable serialization (Properties.store adds a wall-clock timestamp).
            try(java.io.PrintWriter writer=new java.io.PrintWriter(new File(dir,name+".properties"),"UTF-8")){
                for(String key:new java.util.TreeSet<String>(metadata.stringPropertyNames()))writer.println(key+"="+metadata.getProperty(key));
            }
            String[] maps={"base","normal-height","material"};for(int i=0;i<3;i++)ImageIO.write(sheets[i],"png",new File(dir,name+"-"+maps[i]+".png"));
            System.out.println(name+": "+mesh.faces.size()+" rigid faces, 32 registered material headings, cell span "+span);
        }
    }
}
