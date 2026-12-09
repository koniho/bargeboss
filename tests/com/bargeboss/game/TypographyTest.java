package com.bargeboss.game;
/** Shared font roles, fitted widths and cached-face bounds. */
public final class TypographyTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    public static void run(){
        for(int style=0;style<3;style++){
            String chars=style==2?BoatGlyphs.CHARS:style==1?ArcadeGlyphs.CHARS:BodyGlyphs.CHARS;
            float[][] faces=style==2?BoatGlyphs.FACES:style==1?ArcadeGlyphs.FACES:BodyGlyphs.FACES;
            float[] advances=style==2?BoatGlyphs.ADVANCES:style==1?ArcadeGlyphs.ADVANCES:BodyGlyphs.ADVANCES;
            for(int i=0;i<chars.length();i++){
                check(faces[i].length>0 && faces[i].length%8==0,"complete glyph trapezoids");
                for(int j=0;j<faces[i].length;j+=2){
                    check(faces[i][j]>=-.12f && faces[i][j]<=advances[i]+.01f,"glyph fits advance and cache padding");
                    check(faces[i][j+1]>=-.20f && faces[i][j+1]<=1.4f,"glyph fits vertical cache bounds");
                }
            }
        }
        check(Lettering.width("Ease forward",16)>0 && Lettering.width("Ease forward",16)!=Lettering.width("EASE FORWARD",16),"body supports readable mixed case");
        check(Lettering.headingWidth("Set Sail",24)==Lettering.headingWidth("SET SAIL",24),"display headings share uppercase forms");
        check(Lettering.headingWidth("SET SAIL",24)!=Lettering.width("SET SAIL",24),"body/display metrics remain distinct");
        check(Lettering.boatWidth("MOVE IT, TUG!",20)!=Lettering.width("MOVE IT, TUG!",20),"boat speech uses the supplied comic face");
        System.out.println("Shared display/body glyph metrics, case and cache bounds passed");
    }
}
