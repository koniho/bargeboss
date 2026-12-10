package com.bargeboss.game;
/** On a host that grades through the LUT, a mission's time change must only ease the LUT: the painter keeps
 * the neutral baseline before, during and between frames, never the new preset (that showed as a jump). */
final class LutLightingTest {
    private static void check(boolean ok,String what){if(!ok)throw new AssertionError(what);}
    private static final class Grading implements Painter{
        LightingProfile profile=LightingProfile.DUSK;
        public void lighting(LightingProfile p){profile=p;}public LightingProfile lighting(){return profile;}
        public boolean supportsWorldGrade(){return true;}public boolean fastWorldGrade(){return true;}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}
        public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){}
        public void rect(float x,float y,float w,float h,int c){}public void circle(float x,float y,float r,int c){}
        public void line(float x,float y,float xx,float yy,float w,int c){}public void poly(float[] xy,int c){}
    }
    static void run(){
        Game g=new Game();g.configureCanvas(1205,540);g.selectChallenge(Challenges.HAULOUT);g.reset();g.dialogue.close(g);g.montroseArrival.clear();g.mode=Game.PLAY;
        for(int i=0;i<120;i++)g.step();
        Grading p=new Grading();Renderer.draw(g,p);
        check(p.profile==LightingProfile.neutral() && g.lighting()==LightingProfile.neutral(),"graded Montrose frames use the neutral baseline");
        g.delivered=g.quota();
        try{java.lang.reflect.Method advance=Game.class.getDeclaredMethod("advanceMontroseJob");advance.setAccessible(true);advance.invoke(g);}
        catch(ReflectiveOperationException e){throw new AssertionError("advance the Montrose day",e);}
        check(g.timeOfDay()==LightingProfile.NIGHT && g.easingTime() && g.gradeTime()<2.01f,"haulout to rafted cruisers eases the LUT from dusk");
        check(g.lighting()==LightingProfile.neutral(),"layer preparation between frames keeps the neutral baseline");
        g.step();Renderer.draw(g,p);
        check(p.profile==LightingProfile.neutral(),"the night preset never reaches a grading painter mid-ease");
        System.out.println("Graded hosts ease mission time through the LUT without preset jumps");
    }
}
