package com.bargeboss.game;

/** Both native brightness adapters consume the same active-game policy. */
public final class DisplayPolicyTest {
    private static void check(boolean value,String why){if(!value)throw new AssertionError(why);}
    static void run(){
        Game g=new Game();
        for(int mode=Game.TITLE;mode<=Game.CAPTAINS;mode++){
            g.mode=mode;check(g.holdDisplayBrightness()==(mode==Game.PLAY),"Only play holds display brightness");
        }
        g.mode=Game.TITLE;g.startTutorial();
        check(g.holdDisplayBrightness(),"Tutorial uses its active game policy");
        g.pause();check(!g.holdDisplayBrightness(),"Paused tutorial releases brightness");
        g.pause();check(g.holdDisplayBrightness(),"Resumed tutorial recaptures brightness");
        g.background();check(!g.holdDisplayBrightness(),"Background releases tutorial brightness");
        System.out.println("Shared play, menus, tutorial and background brightness policy passed");
    }
    public static void main(String[] args){run();}
}
