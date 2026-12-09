package com.bargeboss.game;
public final class DeveloperPanelTest {
    private static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void run(){
        Game root=new Game();root.configureCanvas(960,600);
        root.startDeveloperMission(Challenges.SWIMMER_RESCUE);
        check(root.activeGame()==root,"release cannot jump missions");
        ReplayInput.tap(root,40,DeveloperPanel.BUTTON_Y+16);check(!root.developerPanel.open,"release has no dev button");
        root.settings.developerTools=true;ReplayInput.tap(root,40,DeveloperPanel.BUTTON_Y+16);check(!root.developerPanel.open,"no title developer panel");root.reset();String save=root.saveProgress();
        ReplayInput.tap(root,40,DeveloperPanel.BUTTON_Y+16);check(root.developerPanel.open,"open from title");
        ReplayInput.tap(root,300,524);check(root.settings.showFps,"FPS toggle enables overlay");
        Layout.Box fpsSlider=OverviewMap.sliderBounds(root);check(fpsSlider.y+fpsSlider.h<root.layout.height-22,"FPS footer clears the chart zoom control");
        root.framePresented(0);for(int i=1;i<=60;i++)root.framePresented(i/60.0);
        check(root.frameRate.label().equals("FPS 60"),"FPS uses rendered frames, not paused simulation ticks");
        check(root.saveProgress().equals(save),"FPS preference is session-only");
        ReplayInput.tap(root,300,524);check(!root.settings.showFps && root.frameRate.label().equals("FPS --"),"FPS toggle clears old samples");
        ReplayInput.tap(root,650,524);check(root.settings.worldGrade && root.lighting().neutral,"LUT toggle selects neutral lighting");
        check(root.saveProgress().equals(save),"LUT comparison is session-only");
        WaveControls.adjust(root,15);check(root.settings.worldGradeMix==.25f,"LUT time controls support fractional blends");
        ReplayInput.tap(root,650,524);check(!root.settings.worldGrade,"LUT toggle restores legacy rendering");
        FrameRate slow=new FrameRate();slow.presented(0);for(int i=1;i<=30;i++)slow.presented(i/30.0);
        check(slow.label().equals("FPS 30"),"30 FPS rendering is measured independently of 60 Hz physics");
        slow.presented(5);check(slow.label().equals("FPS --"),"resume gap resets diagnostic");
        slow.presented(Double.NaN);slow.presented(4);for(int i=1;i<=30;i++)slow.presented(5+i/30.0);
        check(slow.label().equals("FPS 30"),"invalid or out-of-order host samples do not poison telemetry");
        int tick=root.ticks;root.advance(1);check(root.ticks==tick,"picker freezes world");
        float left=130;
        for(int area=0;area<3;area++){
            root=new Game();root.configureCanvas(960,600);root.settings.developerTools=true;
            root.challengeId=Challenges.menuId(area);root.reset();save=root.saveProgress();
            root.startDeveloperMission(area==0?Challenges.MONTROSE:Challenges.TWO_BANKS);
            check(root.activeGame()==root,"other locations cannot be launched");
            int[] jobs=Challenges.locationJobs(Challenges.menuId(area));
            for(int row=0;row<jobs.length;row++){
                if(!root.developerPanel.open)ReplayInput.tap(root,40,DeveloperPanel.BUTTON_Y+16);
                float[] at=DeveloperPanel.jobCenter(root,row);ReplayInput.tap(root,at[0],at[1]);
                Game g=root.activeGame();check(g!=root && g.challengeId==jobs[row],"exact job starts: row "+row);
                check(!root.developerPanel.open && g.tutorial==null,"picker closed, playable mission");
                if(Challenges.calumet(jobs[row])){
                    check(g.voyage.job==jobs[row],"correct contiguous Calumet objective");
                    check(g.cargo[0]!=null,"Calumet cargo initialized");
                    if(jobs[row]==2)check(g.cargo[0].deliveryRecorded,"convoy has empty previous-job hulls");
                }
                if(jobs[row]==Challenges.SWIMMER_RESCUE)check(g.rescue.x.length==MontroseRescue.PEOPLE,"swimmer targets initialized");
                root.pointerDown(9,900,570);root.pointerCancel(9);
                check(root.saveProgress().equals(save),"debug launch leaves saved career alone");
            }
        }
        ReplayInput.tap(root,40,DeveloperPanel.BUTTON_Y+16);root.back();check(!root.developerPanel.open,"back closes panel");
        root.startDeveloperMission(-1);check(root.activeGame().challengeId==Challenges.INDIANA,"invalid jump ignored");
        ReplayInput.tap(root,40,DeveloperPanel.BUTTON_Y+16);ReplayInput.tap(root,600,180);
        Game active=root.activeGame();int ticks=active.ticks;Body tug=active.tug;
        ReplayInput.tap(root,790,410);check(active.settings.worldGrade && active.selectedLighting()==3 && active.settings.worldGradeMix>0,"continuous embedded time control");
        float beforeX=active.tug.x,beforeY=active.tug.y;
        root.pointerDown(71,240,428);
        float previous=-1;for(int step=0;step<=30;step++){float at=240+step*18;root.pointerMove(71,at,428);float time=active.selectedLighting()+active.settings.worldGradeMix;check(time>=previous,"continuous time slider monotonic");previous=time;}
        root.pointerUp(71,780,428);check(previous>3.99f,"slider reaches night-to-dawn end");
        check(active.tug.x==beforeX && active.tug.y==beforeY && active.ticks==ticks,"time drag leaves simulation still");
        ReplayInput.tap(root,790,302);check(active.settings.rainLevel()==1,"embedded rain control");
        ReplayInput.tap(root,790,392);ReplayInput.tap(root,790,392);check(active.settings.blizzardLevel()==2 && active.weather.blizzard(active)>.6f && active.weather.blizzard==0,"embedded blizzard control snows on any stage without the Deep Freeze mission");
        check(active.weather.fog(active)>1 && active.weather.gust(active,0)>0,"a standard blizzard brings whiteout fog and gusts");
        ReplayInput.tap(root,(root.layout.width-700)/2+40,392);check(active.settings.blizzardLevel()==1,"blizzard eases from the panel");
        root.advance(1);check(active.ticks==ticks && active.tug==tug,"environment changes preserve frozen mission");
        root.back();root.startDeveloperMission(Challenges.INDIANA);
        check(root.activeGame().selectedLighting()==LightingProfile.NIGHT.id,"mission jump preserves selected live time");
        Game training=new Game();training.configureCanvas(960,600);
        ReplayInput.tap(training,Layout.CHALLENGES);ReplayInput.tap(training,Layout.TRAINING_HARBOR);
        check(training.trainingSelected,"training is a selectable harbor");
        ReplayInput.tap(training,Layout.CHALLENGE_START);check(training.activeGame().tutorial!=null,"training harbor sets sail into tutorial");
        System.out.println("Developer picker: current-location jobs, cross-location rejection, release gating, modal routing and career isolation passed");
    }
    public static void main(String[] args){run();}
}
