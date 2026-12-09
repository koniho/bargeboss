package com.bargeboss.game;

/** Shared sRGB 17-cube LUTs: red within each blue slice, green rows, four time bands.
 * Native hosts sample these exact bytes; no host owns palette or time decisions. */
public final class WorldGrade {
    public static final int SIZE=17,WIDTH=SIZE*SIZE,HEIGHT=SIZE*4;
    private static final int[] PIXELS=build();
    private WorldGrade(){}
    public static int[] pixels(){return PIXELS.clone();}
    private static int byteValue(double v){return (int)StrictMath.round(Math.max(0,Math.min(1,v))*255);}
    private static int[] build(){
        int[] out=new int[WIDTH*HEIGHT];
        for(int t=0;t<4;t++)for(int b=0;b<SIZE;b++)for(int g=0;g<SIZE;g++)for(int r=0;r<SIZE;r++){
            double rr=r/16.0,gg=g/16.0,bb=b/16.0,l=.2126*rr+.7152*gg+.0722*bb;
            double brightness=t==0?.82:t==1?1:t==2?.64:.44;
            // Keep bright lamp cores visible; preserve neutral stone/paint at dawn.
            double highlight=Math.max(0,(Math.max(rr,Math.max(gg,bb))-.70)/.30);brightness+=(1-brightness)*highlight*highlight;
            double cool=t==2?.10:t==3?.17:0,warm=t==0?.025*Math.max(0,(l-.45)/.55):0;
            double red=brightness*(1-cool+warm),green=brightness,blue=brightness*(1+cool-warm);
            if(t==2){
                // Golden-hour midtones, cool shadows and near-neutral lamp cores.
                double gold=Math.max(0,Math.min(1,(l-.10)/.45));
                double core=highlight*highlight;
                red=.76*(.92+.34*gold);green=.76*(1+.03*gold);blue=.76*(1.08-.38*gold);
                red+=(1-red)*core;green+=(1-green)*core;blue+=(1-blue)*core;
            }
            if(t==3){
                // Match the original navy night: suppress teal water and ambient shore,
                // retaining bright lamp cores instead of lifting the whole scene.
                double toe=.65+.35*Math.min(1,l/.4);
                double peak=Math.max(rr,Math.max(gg,bb));
                double light=Math.max(0,(peak-.55)/.45);light*=light;
                red=.24*toe+(1-.24*toe)*light;
                green=.30*toe+(1-.30*toe)*light;
                blue=.43*toe+(1-.43*toe)*light;
            }
            out[(t*SIZE+g)*WIDTH+b*SIZE+r]=0xff000000|byteValue(rr*red)<<16|byteValue(gg*green)<<8|byteValue(bb*blue);
        }return out;
    }
    /** Cyclic dawn/day/dusk/night coordinate; blend output RGB, not LUT coordinates. */
    public static float time(float time){if(!Float.isFinite(time))throw new IllegalArgumentException("Grade time");return time-(float)StrictMath.floor(time/4)*4;}
    public static int apply(int argb,float time){
        time=time(time);int lo=(int)time,hi=(lo+1)%4;float mix=time-lo;
        int a=sample(argb,lo),b=sample(argb,hi),out=argb&0xff000000;
        for(int shift=0;shift<=16;shift+=8)out|=Math.round((a>>shift&255)*(1-mix)+(b>>shift&255)*mix)<<shift;
        return out;
    }
    private static int sample(int c,int t){
        float r=(c>>16&255)*16/255f,g=(c>>8&255)*16/255f,b=(c&255)*16/255f;
        int ri=Math.min(15,(int)r),gi=Math.min(15,(int)g),bi=Math.min(15,(int)b),out=0;
        float rf=r-ri,gf=g-gi,bf=b-bi;
        for(int shift=0;shift<=16;shift+=8){float sum=0;
            for(int z=0;z<2;z++)for(int y=0;y<2;y++)for(int x=0;x<2;x++)sum+=(PIXELS[(t*SIZE+gi+y)*WIDTH+(bi+z)*SIZE+ri+x]>>shift&255)*(x==0?1-rf:rf)*(y==0?1-gf:gf)*(z==0?1-bf:bf);
            out|=Math.round(sum)<<shift;
        }return out;
    }
    public static void applyArgb(int[] pixels,float time){for(int i=0;i<pixels.length;i++)pixels[i]=apply(pixels[i],time);}
    public static void applyRgba(byte[] pixels,float time){for(int i=0;i<pixels.length;i+=4){int a=pixels[i+3]&255;if(a==0)continue;
        int c=apply(a<<24|SpriteGrade.straight(pixels[i]&255,a)<<16|SpriteGrade.straight(pixels[i+1]&255,a)<<8|SpriteGrade.straight(pixels[i+2]&255,a),time);
        pixels[i]=(byte)SpriteGrade.premultiplied(c>>16&255,a);pixels[i+1]=(byte)SpriteGrade.premultiplied(c>>8&255,a);pixels[i+2]=(byte)SpriteGrade.premultiplied(c&255,a);
    }}
}
