package com.bargeboss.game;

/** Broad variation is deterministic, continuous at cell/tile boundaries and bounded in color. */
public final class EarthSurfaceTest {
    public static void main(String[] args){
        int lo=255,hi=0;
        for(int y=-2000;y<=2000;y+=13)for(int x=-2000;x<=2000;x+=17){
            int c=EarthSurface.color(x,y,0xff808080);
            if(c!=EarthSurface.color(x,y,0xff808080) || c>>>24!=255)throw new AssertionError("Stable opaque field");
            for(int shift=0;shift<=16;shift+=8){int channel=c>>shift&255;lo=Math.min(lo,channel);hi=Math.max(hi,channel);}
            float n=EarthSurface.noise(x*.0065f,y*.0065f),next=EarthSurface.noise(x*.0065f+.0001f,y*.0065f);
            if(n<0 || n>1 || Math.abs(n-next)>.001f)throw new AssertionError("Continuous bounded field");
        }
        if(lo<95 || hi>146 || hi-lo<20)throw new AssertionError("Restrained but visible palette range "+lo+".."+hi);
        for(int i=-20;i<=20;i++){
            float left=EarthSurface.noise(i-.00001f,3.7f),right=EarthSurface.noise(i+.00001f,3.7f);
            if(Math.abs(left-right)>.0001f)throw new AssertionError("Noise cell seam");
        }
        System.out.println("Earth field continuity, determinism and palette bounds passed");
    }
}
