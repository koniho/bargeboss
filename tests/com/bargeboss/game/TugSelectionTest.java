package com.bargeboss.game;
final class TugSelectionTest {
    static void check(boolean v,String message){if(!v)throw new AssertionError(message);}
    static void run(){
        for(int choice=0;choice<2;choice++){
            Game g=new Game();g.configureCanvas(960,600);
            Layout.Box b=g.controlBox(choice==0?Layout.SHORT_TUG:Layout.LONG_TUG);
            g.pointerDown(1,b.centerX(),b.centerY());g.pointerUp(1,b.centerX(),b.centerY());
            ReplayInput.finishMenu(g);
            check(g.settings.tugChoice()==choice,"title selects tug through pointer router");
            Game restored=new Game();restored.restoreProgress(g.saveProgress());
            check(restored.settings.tugChoice()==choice,"tug preference survives save");
            restored.reset();check(restored.tug.longTug==(choice==1),"departure uses chosen hull");
            check(VehicleCatalog.hullAtlas(restored,restored.tug,true)==(choice==0?104:0),"hull art matches body");
            restored.startTutorial();Game practice=restored.activeGame();
            check(practice.tug.longTug==(choice==1),"practice uses selected tug");
            check(!practice.teacherBoat().longTug,"instructor always compact");
            check(VehicleCatalog.hullAtlas(practice,practice.teacherBoat(),true)==SpriteAtlas.TEACHER_TUG,"instructor owns green art");
            for(int h=0;h<64;h++)check(Float.isFinite(ModelVesselArt.offset(practice.teacherBoat(),"stack.main",h*.1f,true,true)),"compact stack anchor available");
        }
        for(int c:new int[]{0xffe8dfc8,0xffb9b5ad,0xffa73527})check(SpriteGrade.argb(SpriteAtlas.TEACHER_TUG,c)==c,"instructor has no runtime color heuristic");
        System.out.println("Tug selection, persistence, practice hull and instructor livery passed");
    }
}
