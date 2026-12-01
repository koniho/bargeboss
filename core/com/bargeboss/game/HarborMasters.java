package com.bargeboss.game;

/** Location radio hosts. Atlas identity, animation and greeting timing are shared by every host. */
final class HarborMasters {
    static final String[] NAMES={"MARA","GAVIN","OTTO","JUNE","RICO","NELL"};
    private static final String[] FILES={"mara","otto","june","rico","nell"};
    private static final int[] ATLASES={SpriteAtlas.MARA_PORTRAIT,SpriteAtlas.GAVIN_PORTRAIT,SpriteAtlas.OTTO_PORTRAIT,SpriteAtlas.JUNE_PORTRAIT,SpriteAtlas.RICO_PORTRAIT,SpriteAtlas.NELL_PORTRAIT};
    private static final String[] WELCOME={"KEEP YOUR TOW TIDY. THE STEELWORKS NEVER SLEEP.","", "WELCOME TO THE WORKING WATERFRONT, CAPTAIN.","MIND THE BRIDGES. THE CITY IS WATCHING.","WELCOME, CAPTAIN! LET'S SEE YOUR BEST LINE.","PLENTY OF ISLANDS. ONLY ONE OF YOU. TAKE CARE."};
    private final InstructionPanel panel=new InstructionPanel();
    private InstructionPanel.Content content;
    private int age;
    static int atlas(int challenge){int i=Challenges.locationIndex(challenge);return i<0?-1:ATLASES[i];}
    static String name(int challenge){int i=Challenges.locationIndex(challenge);return i<0?"":NAMES[i];}
    static boolean newPortrait(int atlas){return atlas>=SpriteAtlas.MARA_PORTRAIT && atlas<=SpriteAtlas.NELL_PORTRAIT;}
    static String file(int atlas){return "portrait-"+FILES[atlas-SpriteAtlas.MARA_PORTRAIT]+"-harbormaster-v1.png";}
    /** Six authored states: neutral, two speech shapes, blink, angry and wince. */
    static int frame(int tick,boolean speaking){
        if(!speaking)return tick%210>=202?3:0;
        int phase=Math.max(0,tick)%30;
        return phase<6?0:phase<14?1:phase<22?2:1;
    }
    void reset(){age=0;content=null;panel.reset();}
    void step(Game g){
        if(Challenges.locationIndex(g.challengeId)<0 || g.tutorial!=null || g.montroseStage() || g.mode!=Game.PLAY || g.dying())return;
        if(g.dialogue.active)return;
        if(age==45 && g.radio.progress()<1)return;
        age++;
        if(age==46){
            panel.reset();
            int location=Challenges.locationIndex(g.challengeId);
            content=new InstructionPanel.Content("harbor-welcome","WELCOME, CAPTAIN",WELCOME[location],"",-1,0,name(g.challengeId)+" / HARBOR CONTROL","RADIO / RX");
            g.radio.receiveDockmaster();
        }
        if(age==466)content=null;
        panel.step(content);
    }
    boolean visible(){return content!=null && !panel.hidden() && panel.open()>0;}
    void draw(Game g,Painter p){if(age>=46 && g.tutorial==null && !g.montroseStage() && !g.dialogue.active && !g.dying())panel.draw(g,p);}
}
