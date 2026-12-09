package com.bargeboss.game;

/** Deterministic user gestures shared by tests and real-renderer captures. */
public final class ReplayInput {
    private ReplayInput() {}
    /** Stable local cargo fixture for isolated control/art tests, separate from feeder replays. */
    public static void controlFixture(Game g) {
        g.resetPracticeYard(); g.tug=new Body(0,-1,376,390,(float)Math.PI); for(Feeder f:g.feeders) { f.phase=Feeder.IDLE; f.load=null; }
        g.addCargo(2,292,290); g.addCargo(1,320,480);
    }
    /** Isolated later Montrose job; production entry starts with the haulout. */
    static Game montroseJob(int id){
        Game g=new Game();g.challengeId=Challenges.MONTROSE;g.reset();
        g.montroseArrival.clear();g.challengeId=id;for(int i=0;i<g.cargo.length;i++)g.cargo[i]=null;
        g.dialogue.close(g);g.mission.setup(g);return g;
    }
    /** Returning player: captain chosen and first tutorial spent, so title Start enters the harbor. */
    public static Game veteran(Game g){g.settings.setCaptain(PlayerPortrait.WHITNEY);g.settings.completeTutorial();return g;}
    public static void tap(Game g,float x,float y) { g.pointerDown(0,x,y); g.pointerUp(0,x,y); finishMenu(g); }
    static void finishMenu(Game root){
        for(int i=0;i<12 && (root.menuFeedback.busy() || root.activeGame().menuFeedback.busy());i++){
            root.menuFeedback.advance(root,1.0/60);
            if(root.activeGame()!=root)root.activeGame().menuFeedback.advance(root.activeGame(),1.0/60);
        }
        root.finishPractice();
    }
    public static void tap(Game g,Layout.Box box) {
        if(box==Layout.LEARN && g.mode==Game.TITLE && g.activeGame()==g){
            tap(g,Layout.CHALLENGES);tap(g,Layout.TRAINING_HARBOR);tap(g,Layout.CHALLENGE_START);return;
        }
        box=g.activeGame().controlBox(box); tap(g,box.centerX(),box.centerY()); }
    public static void down(Game g,float x,float y) { RiverCamera camera=g.activeGame().layout.camera; g.pointerDown(0,camera.screenX(x,y),camera.screenY(x,y)); }
    public static void move(Game g,float x,float y) { RiverCamera camera=g.activeGame().layout.camera; g.pointerMove(0,camera.screenX(x,y),camera.screenY(x,y)); }
    public static void up(Game g,float x,float y) { RiverCamera camera=g.activeGame().layout.camera; g.pointerUp(0,camera.screenX(x,y),camera.screenY(x,y)); }
    /** Public screen-space throttle input, with a world-space steering vector. */
    public static void throttleDown(Game root){Game g=root.activeGame();root.pointerDown(0,Joystick.centerX(g),Joystick.centerY(g));}
    public static void throttle(Game root,float dx,float dy){
        Game g=root.activeGame();if(g.pointer && !g.joystick.active)root.pointerCancel(0);if(!g.pointer)throttleDown(root);
        float distance=Physics.length(dx,dy),power=Physics.clamp((distance-26)/60,0,1);
        float sx=RiverCamera.Q*(dx+dy),sy=RiverCamera.Q*RiverCamera.DEPTH*(dy-dx),len=Math.max(.001f,Physics.length(sx,sy));
        float radius=power>0?Joystick.DEAD_ZONE+(Joystick.TRAVEL-Joystick.DEAD_ZONE)*power:0;
        root.pointerMove(0,Joystick.centerX(g)+radius*sx/len,Joystick.centerY(g)+radius*sy/len);
    }
    public static void releaseTow(Game root) {releaseTow(root,root.activeGame().tow.primary());}
    public static void releaseTow(Game root,Body b) {
        if(b!=null) { down(root,b.x,b.y);up(root,b.x,b.y);Game g=root.activeGame();if(b.ability!=BargeAbilities.NONE){Towline l=g.tow.incoming(b);if(l!=null)tap(root,TowRelease.point(g,l,.5f,true),TowRelease.point(g,l,.5f,false));} }
    }
    public static void lasso(Game root,Body b) {
        Game g=root.activeGame();
        down(root,b.x,b.y); move(root,g.bollardX(b),g.bollardY(b));
        up(root,g.bollardX(b),g.bollardY(b));
    }
    public static void work(Game g) {
        if(g.mode!=Game.PLAY || g.ropePhase!=0) return;
        if(g.dialogue.active){if(g.dialogue.ready())tap(g,g.dialogue.choiceBox(g,0).centerX(),g.dialogue.choiceBox(g,0).centerY());return;}
        if(MontroseHaulout.active(g)){haulout(g);return;}
        if(MontroseRescue.swimmers(g)){swimmerRescue(g);return;}
        if(MontroseRescue.cruisers(g))return; // Dedicated phase fixtures cover raft release and both narrow slips.
        if(g.indianaStage()){indianaTow(g);return;}
        if(g.montroseStage()){marinaTow(g);return;}
        if(g.lockStage()){lockPassage(g);return;}
        if(g.sharedBerthStage() && clearSharedSlip(g))return;
        // A covered or drifting hull can make a press miss; lift before retrying.
        if(g.pointer && g.heldCargo()==null && !g.joystick.active) up(g,g.pointerX,g.pointerY);
        Body target=null;
        for(Body b:g.cargo) if(b!=null && b.active && !b.deliveryRecorded && !b.lineAttached && (!g.depthStage() || b.berth==g.nextRequiredBerth())) { target=b; break; }
        if(g.pointer && g.heldCargo()!=null && g.heldCargo()!=target)up(g,g.pointerX,g.pointerY);
        if(target!=null && (!g.pointer || g.joystick.active) && !g.layout.camera.contains(g.layout.camera.screenX(target.x,target.y),g.layout.camera.screenY(target.x,target.y))) {
            drive(g,300,target.y);return;
        }
        if(target!=null && g.joystick.active && Math.abs(target.y-g.tug.y)>220) { drive(g,300,target.y);return; }
        // Return down the outer basin beside the parked empty hull.
        if(target!=null && g.sharedBerthStage() && target.awaitingPickup && g.heldCargo()==null && g.tug.x>300 && g.tug.y<625 && g.delivered>0){
            if(g.tug.x>340)drive(g,315,g.tug.y);else drive(g,325,665);
            return;
        }
        // Lift each feeder load north into the turning basin before crossing toward the eastern slip.
        if(target!=null && g.orderStage() && target.y>645){
            if(g.joystick.active)up(g,g.pointerX,g.pointerY);
            if(!g.pointer)down(g,target.x,target.y);
            if(g.heldCargo()==target && g.pushing)move(g,g.downX,g.downY-90);
            return;
        }
        if(target!=null && g.orderStage() && g.heldCargo()==target && g.manualSteering)move(g,g.downX,g.downY);
        if(target!=null) {
            if(g.joystick.active) up(g,g.pointerX,g.pointerY);
            if(g.pointer && g.canTie(g.heldCargo())) up(g,g.pointerX,g.pointerY);
            if(!g.pointer) { if(g.canTie(target)) lasso(g,target); else down(g,target.x,target.y); }
        } else {
            // Clear the arrival channel while the crew works, using the same drag gesture.
            float dx=300-g.tug.x,dy=610-g.tug.y,len=Physics.length(dx,dy);
            if(len<22) {
                if(g.pointer) up(g,g.pointerX,g.pointerY);
            } else {
                if(!g.pointer) throttleDown(g);
                throttle(g,dx/len*90,dy/len*90);
            }
        }
    }
    /** Swap an unloaded hull out of the single slip using an actual tow throw and drag. */
    private static boolean clearSharedSlip(Game g){
        Body empty=null;
        for(Body b:g.cargo)if(b!=null && b.active && b.deliveryRecorded && (b.lineAttached || g.tow.incoming(b)!=null)){empty=b;break;}
        if(empty==null)return false;
        if(g.pointer && !g.joystick.active)up(g,g.pointerX,g.pointerY);
        if(g.tow.incoming(empty)==null){
            if(Physics.length(g.tug.x-empty.x,g.tug.y-empty.y)>140 || g.tug.y<empty.y+65){drive(g,PhysicalBerths.CENTER,empty.y+100);return true;}
            if(g.pointer)up(g,g.pointerX,g.pointerY);
            down(g,empty.x,empty.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return true;
        }
        if(empty.x>500 && empty.y<635){drive(g,PhysicalBerths.CENTER,780);return true;}
        // Cross above the two waiting feeder loads at y=730, not through them.
        if(empty.x>390){drive(g,300,620);return true;}
        float parkY=g.delivered==1?240:430;
        if(empty.y>parkY+155){drive(g,350,parkY);return true;}
        if(g.pointer)up(g,g.pointerX,g.pointerY);releaseTow(g);return true;
    }
    /** Actual feeder handoff and two lasso gestures, followed by a fully physical loaded passage. */
    private static void lockPassage(Game g){
        if(g.pointer && !g.joystick.active)up(g,g.pointerX,g.pointerY);
        int loads=0;Body next=null;
        for(Body b:g.cargo)if(b!=null && b.active && b.id>0){loads++;if(g.tow.incoming(b)==null && next==null)next=b;}
        if(loads<Lock.REQUIRED){drive(g,300,600);return;}
        if(next!=null){
            if(Physics.length(g.tug.x-next.x,g.tug.y-next.y)>135 || g.tug.y>next.y-65){drive(g,300,next.y-95);return;}
            if(g.pointer)up(g,g.pointerX,g.pointerY);
            down(g,next.x,next.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return;
        }
        drive(g,300,g.lock.phase>=Lock.EXIT?-280:90);
    }
    /** Public gestures through the inlet, clear turning fairway and physical yacht slip. */
    private static void indianaTow(Game g){
        Body b=g.cargo[0];if(b==null || b.lineAttached || b.deliveryRecorded)return;
        if(g.canTie(b)){if(g.pointer)up(g,g.pointerX,g.pointerY);if(g.tow.incoming(b)!=null)releaseTow(g);lasso(g,b);return;}
        if(!g.tow.connected(b,g.tug)){if(g.pointer)up(g,g.pointerX,g.pointerY);down(g,b.x,b.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return;}
        float x=g.tug.y<1200?375:325,y=g.tug.y< -250?-180:1640;
        float dx=x-g.tug.x,dy=y-g.tug.y,len=Math.max(1,Physics.length(dx,dy));
        if(!g.pointer)throttleDown(g);
        throttle(g,dx/len*52,dy/len*52);
    }
    private static void swimmerRescue(Game g){
        RescueBarge r=g.rescue.barge;Body b=r.boat;if(b==null)return;
        if(!r.towed){down(g,b.x,b.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return;}
        int target=-1;float nearest=Float.MAX_VALUE;
        for(int i=0;i<MontroseRescue.PEOPLE;i++)if(g.rescue.state[i]==0){float d=Physics.length(b.x-g.rescue.x[i],b.y-g.rescue.y[i]);if(d<nearest){nearest=d;target=i;}}
        if(target<0)return;
        float x=g.rescue.x[target],y=g.rescue.y[target];g.spotlight.aim(g,(float)StrictMath.atan2(y-g.tug.y,x-g.tug.x));
        if(nearest<190 && b.speed()<20){if(g.pointer)up(g,g.pointerX,g.pointerY);if(r.cooldown==0)flingRescue(g,x,y);return;}
        if(!g.tow.connected(b,g.tug)){down(g,b.x,b.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return;}
        drive(g,x,y+140);
    }
    private static void flingRescue(Game g,float x,float y){
        Body b=g.rescue.barge.boat;if(g.abilities.selected!=b){down(g,b.x,b.y);up(g,b.x,b.y);return;}
        float cx=g.abilities.buttonX(g,0),cy=g.abilities.buttonY(g),dx=x-b.x,dy=y-b.y;
        RiverCamera c=g.layout.camera;float sx=c.screenX(dx,dy)-c.screenX(0,0),sy=c.screenY(dx,dy)-c.screenY(0,0),len=Math.max(1,Physics.length(sx,sy)),drag=(float)StrictMath.sqrt(Math.max(0,(Physics.length(dx,dy)-18)/192))*60;
        g.pointerDown(8,cx,cy);g.pointerMove(8,cx+sx/len*drag,cy+sy/len*drag);g.pointerUp(8,cx+sx/len*drag,cy+sy/len*drag);
    }
    private static void haulout(Game g){
        Body b=g.cargo[0];
        if(!g.haulout.requested){if(!g.haulout.radio.waiting())tap(g,TravelLiftRadio.x(g),TravelLiftRadio.y(g));return;}
        if(!g.haulout.lowered())return;
        if(g.haulout.warping){if(g.pointer)up(g,g.pointerX,g.pointerY);return;}
        if(!g.tow.connected(b,g.tug)){
            if(g.haulout.towed){
                if(g.joystick.active)up(g,g.pointerX,g.pointerY);
                if(!g.pointer)down(g,b.x,b.y);
                return;
            }
            if(g.pointer)up(g,g.pointerX,g.pointerY);
            down(g,b.x,b.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return;
        }
        if(b.y<MontroseHaulout.APPROACH_Y+80 && Math.abs(b.x-MontroseHaulout.X)<10){
            throttle(g,0,0);if(b.speed()<6 && g.tug.speed()<6){if(g.pointer)up(g,g.pointerX,g.pointerY);releaseTow(g);}return;
        }
        float dx=MontroseHaulout.X-g.tug.x,dy=MontroseHarbor.mapY(279)-g.tug.y,len=Math.max(1,Physics.length(dx,dy));
        if(len<8)throttle(g,0,0);else throttle(g,dx/len*44,dy/len*44);
    }
    private static void marinaTow(Game g) {
        Body b=g.cargo[0];
        // Police and scenery fixtures have no tow target; their simulation still advances.
        if(b==null)return;
        if(g.mission.warping){if(g.pointer)up(g,g.pointerX,g.pointerY);return;}
        if(g.tow.connected(b,g.tug) && g.mission.entered && Physics.length(b.x-MontroseHarbor.SLIP_X,b.y-MontroseHarbor.SLIP_Y)<85 && b.speed()<28){
            if(g.pointer)up(g,g.pointerX,g.pointerY);down(g,b.x,b.y);up(g,b.x,b.y);return;
        }
        if(!g.tow.connected(b,g.tug)){
            if(g.pointer)up(g,g.pointerX,g.pointerY);
            down(g,b.x,b.y);move(g,g.tug.x,g.tug.y);up(g,g.tug.x,g.tug.y);return;
        }
        float mx=MontroseHarbor.planX(g.tug.x),my=MontroseHarbor.planY(g.tug.y),x=1003,y=345;
        if(my>1190){x=440;y=1160;}
        else if(mx<500 && my>980){x=330;y=950;}
        else if(mx<440 && my>700){x=330;y=650;}
        else if(mx<820){x=860;y=570;}
        else if(mx<1000 && my>520){x=1015;y=550;}
        float dx=MontroseHarbor.mapX(x)-g.tug.x,dy=MontroseHarbor.mapY(y)-g.tug.y,len=Physics.length(dx,dy);
        if(!g.pointer)throttleDown(g);
        // Keel-aligned steering turns a real tow instead of translating sideways.
        // Moderate thrust gives the yacht time to follow without stretching its line.
        float drag=y==345 && len<90?42:52;
        if(len<8)throttle(g,0,0);
        else throttle(g,dx/len*drag,dy/len*drag);
    }
    private static void drive(Game g,float x,float y) {
        if(g.bridgeStage() && !g.bridge.passable() && g.bridge.separates(g.tug.y,y)) y=Bridge.Y+(g.tug.y>Bridge.Y?90:-90);
        if(g.tutorial==null && PhysicalBerths.active(g.challengeId)){float[] route=new float[2];PhysicalBerths.waypoint(g.challengeId,g.tug.x,g.tug.y,x,y,18,route);x=route[0];y=route[1];}
        float dx=x-g.tug.x,dy=y-g.tug.y,len=Physics.length(dx,dy);
        if(!g.pointer) throttleDown(g);
        if(len<25) throttle(g,0,0);
        else throttle(g,dx/len*90,dy/len*90);
    }
    public static void helmDrive(Game g,float x,float y,boolean reverse){
        if(!g.pointer){
            throttleDown(g);
            float sign=reverse?-1:1;
            throttle(g,sign*65*(float)StrictMath.cos(g.tug.angle),sign*65*(float)StrictMath.sin(g.tug.angle));
        }
        float dx=x-g.tug.x,dy=y-g.tug.y,len=Math.max(1,Physics.length(dx,dy));
        float distance=g.tutorial!=null && g.tutorial.lesson==Tutorial.MOVE && g.tutorial.helm.phase==HelmPractice.FORWARD?(g.tutorial.helm.pace==0?48:80):60;
        throttle(g,dx/len*distance,dy/len*distance);
    }
    public static void channel(Game root) {
        Game g=root.activeGame();
        TutorialCanalBridge bridge=g.tutorial.canal;
        if(g.dialogue.active){
            if(g.dialogue.ready()){Layout.Box b=g.dialogue.choiceBox(g,0);tap(root,b.centerX(),b.centerY());}
            return;
        }
        if(!bridge.authorized && bridge.contactable(g)){
            if(g.pointer)up(root,g.pointerX,g.pointerY);
            tap(root,bridge.houseX(g),bridge.houseY(g));return;
        }
        if(bridge.phase!=TutorialCanalBridge.IDLE && !g.passages.passable(0)){
            if(g.pointer)up(root,g.pointerX,g.pointerY);return;
        }
        Body teacher=g.teacherBoat();
        if(bridge.authorized && teacher!=null && (!bridge.escort.leading || teacher.x<TrainingChannel.MIN+60
                || Physics.length(teacher.x-g.tug.x,teacher.y-g.tug.y)<60)){
            if(g.pointer)up(root,g.pointerX,g.pointerY);return;
        }
        float[] target=new float[2];TrainingChannel.guide(g.tug.x,g.tug.y,g.tutorial.channelGate,target);
        float dx=target[0]-g.tug.x,dy=target[1]-g.tug.y,len=Math.max(1,Physics.length(dx,dy));
        if(!g.pointer) throttleDown(root);
        throttle(root,dx/len*55,dy/len*55);
    }
    public static void pushPractice(Game root) {
        Game g=root.activeGame();Body b=g.cargo[0];
        // The canal now opens into this same harbor. Drive through its mouth
        // before touching the load, instead of selecting an off-screen hull.
        if(g.tug.x<215) { drive(g,240,500);return; }
        if(Physics.length(g.tug.x-b.x,g.tug.y-b.y)>190) { drive(g,360,620);return; }
        if(g.joystick.active) up(root,g.pointerX,g.pointerY);
        if(!g.pointer) down(root,b.x,b.y);
        if(!g.pushing)return; // Deliberately hold for push ownership before steering.
        float dx=g.dockX(b)-b.x,dy=g.dockY(b)-b.y,len=Math.max(1,Physics.length(dx,dy));
        move(root,g.downX+90*dx/len,g.downY+90*dy/len);
    }
    /** Focused exercise fixture; entrance motion is covered by TutorialEntranceTest. */
    public static void startPractice(Game root){root.startTutorial();Game g=root.activeGame();g.tutorial.setup(g);}
    /** Real bridge-house press/reply and a safe approach before either gate. */
    public static boolean towRadio(Game root){
        Game g=root.activeGame();TutorialTowBridges radio=g.tutorial.towBridges;
        int index=radio.current(g);if(index==0)return false;
        if(g.dialogue.active){if(g.dialogue.ready()){Layout.Box b=g.dialogue.choiceBox(g,0);tap(root,b.centerX(),b.centerY());}return true;}
        if(radio.phase!=0 || radio.authorized[index]){if(g.pointer)up(root,g.pointerX,g.pointerY);return true;}
        if(radio.contactable(g)){if(g.pointer)up(root,g.pointerX,g.pointerY);tap(root,radio.houseX(g,index),radio.houseY(g,index));return true;}
        drive(g,300,g.passages.bridges[index].y+100);return true;
    }
    static void hoseAim(Game root,int id,float wx,float wy){
        Game g=root.activeGame();Body b=g.abilities.selected;RiverCamera c=g.layout.camera;
        float dx=c.screenX(wx,wy)-c.screenX(b.x,b.y),dy=c.screenY(wx,wy)-c.screenY(b.x,b.y);
        float distance=Math.max(.001f,Physics.length(dx,dy));
        float reach=Math.min(210,Physics.length(wx-b.x,wy-b.y))/210*BargeAbilities.AIM_RADIUS;
        root.pointerMove(id,g.abilities.buttonX(g,0)+dx/distance*reach,g.abilities.buttonY(g)+dy/distance*reach);
    }
    /** Aim at a pile's timber footprint, dragged a fifth farther: the monitor's arc lands short
     * of the aim point, as the panel's "DRAG FARTHER FOR REACH" hint tells players. */
    static void hosePile(Game root,int id,int pile){
        Game g=root.activeGame();Body b=g.abilities.selected;
        float cx=FireworksLesson.x(pile)+FireworksLesson.FOOT_OFFSET,cy=FireworksLesson.y(pile);
        hoseAim(root,id,b.x+(cx-b.x)*1.2f,b.y+(cy-b.y)*1.2f);
    }
    static void abilityLesson(Game root){
        Game g=root.activeGame();boolean fire=g.tutorial.lesson==Tutorial.EXTINGUISH;
        Body b=fire?g.cargo[3]:g.cargo[0];
        if(g.tutorial.fireworks.launched && !fire){if(g.pointer)up(root,g.pointerX,g.pointerY);return;}
        FireworksLesson f=g.tutorial.fireworks;
        if(fire && f.heat>0 && !f.onStation(b) && Tutorial.direct(g,b)){
            // Next quay group is out of reach: stop spraying and tow the barge to its station.
            if(g.abilities.owner>=0)root.pointerCancel(88);
            float tx=g.tutorial.towTargetX(g),ty=g.tutorial.towTargetY(g);
            if(Physics.length(tx-g.tug.x,ty-g.tug.y)<40){
                // At the route's end with the barge still short or overshot: pull it across the station.
                int k=f.targetGroup();float sx=FireworksLesson.STATION_X[k],sy=FireworksLesson.STATION_Y[k];
                float dx=sx-b.x,dy=sy-b.y,len=Math.max(1,Physics.length(dx,dy));tx=sx+dx/len*140;ty=sy+dy/len*140;
            }
            drive(g,tx,ty);return;
        }
        if(Physics.length(g.tug.x-b.x,g.tug.y-b.y)>155){drive(g,300,b.y-85);return;}
        if(g.pointer)up(root,g.pointerX,g.pointerY);
        if(g.abilities.selected!=b || g.abilities.visibleTicks==0){down(root,b.x,b.y);up(root,b.x,b.y);return;}
        float x=g.abilities.buttonX(g,0),y=g.abilities.buttonY(g);
        if(!fire){tap(root,x,y);return;}
        if(g.abilities.owner<0)root.pointerDown(88,x,y);
        hosePile(root,88,f.targetPile(b));
    }
    /** Woodpile-basin route: the west canal and east corridor only meet through the open basin row. */
    private static int basinRegion(float x,float y){return y>-1320 && x<100?0:y>-1320 && x>240?2:1;}
    private static void basinDrive(Game g,float x,float y){
        int from=basinRegion(g.tug.x,g.tug.y),to=basinRegion(x,y);
        if(from!=to){
            float nx=from!=1?(from==0?-50:300):(to==0?-50:300),ny=-1350;
            if(from!=1 || Physics.length(g.tug.x-nx,g.tug.y-ny)>40){drive(g,nx,ny);return;}
        }
        drive(g,x,y);
    }
    /** Single-barge shuttle through the public gestures: lasso to tug, tow east, tie at the far quay. */
    public static void challenge(Game root){
        Game g=root.activeGame();TowingChallenge c=g.tutorial.challenge;
        if(c.phase==TowingChallenge.APPROACH){drive(g,TowingChallenge.START_X,TowingChallenge.START_Y-120);return;}
        if(c.phase!=TowingChallenge.RUN){if(g.pointer)up(root,g.pointerX,g.pointerY);return;}
        if(g.ropePhase!=0)return;
        Body towed=null;for(Body b:c.barges)if(b!=null && g.tow.connected(b,g.tug) && b!=g.tug){towed=b;break;}
        if(towed!=null){
            if(g.canTie(towed)){
                if(g.pointer)up(root,g.pointerX,g.pointerY);
                if(towed.speed()>45)return; // Let the hull settle before throwing.
                lasso(root,towed);return;
            }
            if(g.tug.x<TowingChallenge.BERTH_X-100)drive(g,TowingChallenge.BERTH_X+20,towed.y);
            else drive(g,TowingChallenge.BERTH_X+20,g.tug.y-150);
            return;
        }
        Body next=c.nearestWaiting(g);if(next==null){if(g.pointer)up(root,g.pointerX,g.pointerY);return;}
        if(Physics.length(g.tug.x-next.x,g.tug.y-next.y)>120){drive(g,next.x+95,next.y);return;}
        if(g.pointer)up(root,g.pointerX,g.pointerY);
        down(root,next.x,next.y);move(root,g.tug.x,g.tug.y);up(root,g.tug.x,g.tug.y);
    }
    public static void tutorial(Game root) {
        Game g=root.activeGame();
        if(g.tutorial.entering){
            if(g.dialogue.ready()){Layout.Box b=g.dialogue.choiceBox(g,0);root.pointerDown(991,b.centerX(),b.centerY());root.pointerUp(991,b.centerX(),b.centerY());finishMenu(root);}
            return;
        }
        if(g.tutorial.instructorRadio.teach){InstructorRadio radio=g.tutorial.instructorRadio;tap(root,radio.x(g),radio.y(g));return;}
        if(g.tutorial.instructorRadio.phase!=0){if(g.dialogue.ready()){Layout.Box b=g.dialogue.choiceBox(g,0);tap(root,b.centerX(),b.centerY());}return;}
        if(g.dialogue.active){if(g.dialogue.ready()){Layout.Box b=g.dialogue.choiceBox(g,0);tap(root,b.centerX(),b.centerY());}return;}
        if(towRadio(root))return;
        switch(g.tutorial.lesson) {
            case Tutorial.MOVE:
                helmDrive(g,g.tutorial.driveTargetX(),g.tutorial.driveTargetY(),g.tutorial.helm.phase==HelmPractice.REVERSE);break;
            case Tutorial.FIGURE_EIGHT:
            case Tutorial.REVERSE:
                helmDrive(g,g.tutorial.driveTargetX(),g.tutorial.driveTargetY(),g.tutorial.lesson==Tutorial.REVERSE);break;
            case Tutorial.SLIP:
                if(g.tutorial.navigation.readyToRelease(g)){if(g.pointer)up(g,g.pointerX,g.pointerY);break;}
                helmDrive(g,g.tutorial.navigation.targetX(g),g.tutorial.navigation.targetY(g),!g.tutorial.navigation.retry && g.tutorial.navigation.slipPhase==2);break;
            case Tutorial.MAP:
                if(g.tutorial.navigation.mapPhase==2){if(g.pointer)up(root,g.pointerX,g.pointerY);Layout.Box slider=OverviewMap.sliderBounds(g);tap(root,slider.x+24,slider.centerY());}
                else helmDrive(g,g.tutorial.navigation.targetX(g),g.tutorial.navigation.targetY(g),false);break;
            case Tutorial.CHANNEL:
                channel(root);break;
            case Tutorial.HOLD:
                pushPractice(root);break;
            case Tutorial.STEER:
                if(!g.pointer) down(root,g.cargo[0].x,g.cargo[0].y);
                move(root,g.downX,g.downY); break;
            case Tutorial.DOCK:
                if(!g.pointer) down(root,g.cargo[0].x,g.cargo[0].y); break;
            case Tutorial.TIE:
                if(!g.cargo[0].lineAttached && g.ropePhase==0) lasso(root,g.cargo[0]); break;
            case Tutorial.CONNECT:
                if(g.ropePhase==0 && g.tow.cargo==null) {
                    Body b=g.cargo[0];
                    // Follow the open basin around the peninsula, approaching the
                    // waiting load from the mouth of its narrow arm.
                    if(Physics.length(g.tug.x-b.x,g.tug.y-b.y)>125) {
                        drive(g,g.tutorial.towTargetX(g),g.tutorial.towTargetY(g));break;
                    }
                    if(g.pointer) up(root,g.pointerX,g.pointerY);
                    down(root,g.cargo[0].x,g.cargo[0].y);move(root,g.tug.x,g.tug.y);up(root,g.tug.x,g.tug.y);
                } break;
            case Tutorial.CASTOFF:
                if(g.cargo[0].x>480 || g.cargo[0].y<600){drive(g,g.tutorial.towTargetX(g),g.tutorial.towTargetY(g));break;}
                if(g.pointer)up(root,g.pointerX,g.pointerY);releaseTow(root,g.cargo[0]);break;
            case Tutorial.PULL:
            case Tutorial.BRIDGE:
            case Tutorial.TRAIN:
                drive(g,g.tutorial.towTargetX(g),g.tutorial.towTargetY(g));break;
            case Tutorial.FIRE_TOW:{
                Body b=g.cargo[3];
                if(Tutorial.direct(g,b)){drive(g,g.tutorial.towTargetX(g),g.tutorial.towTargetY(g));break;}
                if(g.ropePhase!=0)break;
                if(Physics.length(g.tug.x-b.x,g.tug.y-b.y)>125){drive(g,g.tutorial.towTargetX(g),g.tutorial.towTargetY(g));break;}
                if(g.pointer)up(root,g.pointerX,g.pointerY);
                down(root,b.x,b.y);move(root,g.tug.x,g.tug.y);up(root,g.tug.x,g.tug.y);break;
            }
            case Tutorial.SHOW:
            case Tutorial.EXTINGUISH:
                abilityLesson(root);break;
            case Tutorial.DOUBLE:
                if(g.ropePhase==0) {
                    Body b=!Tutorial.direct(g,g.cargo[0])?g.cargo[0]:g.cargo[2];
                    if(Tutorial.direct(g,b))break;
                    if(g.tow.incoming(b)!=null){if(g.pointer)up(root,g.pointerX,g.pointerY);releaseTow(root,b);break;}
                    if(Physics.length(b.x-g.tug.x,b.y-g.tug.y)>145){drive(g,b.x-65,b.y-85);break;}
                    if(g.pointer)up(root,g.pointerX,g.pointerY);
                    down(root,b.x,b.y);move(root,g.tug.x,g.tug.y);up(root,g.tug.x,g.tug.y);
                }break;
            case Tutorial.LINK:
                if(g.ropePhase==0) {
                    if(g.pointer)up(root,g.pointerX,g.pointerY);
                    Body spare=g.cargo[2],parent=g.cargo[0];
                    if(g.tow.incoming(spare)!=null){releaseTow(root,spare);break;}
                    if(!g.tow.connected(parent,g.tug)){down(root,parent.x,parent.y);move(root,g.tug.x,g.tug.y);up(root,g.tug.x,g.tug.y);break;}
                    down(root,spare.x,spare.y);move(root,parent.x,parent.y);up(root,parent.x,parent.y);
                }break;
            case Tutorial.RELEASE:
                if(g.pointer) up(root,g.pointerX,g.pointerY);
                releaseTow(root);break;
            case Tutorial.CHALLENGE:
                challenge(root);break;
            case Tutorial.MOOR:{
                // Fetch each fireworks barge, tow it to the mooring ball and lasso it on.
                if(g.ropePhase!=0)break;
                Body b=null;for(int k=0;k<PracticeMooring.HULLS;k++){Body h=PracticeMooring.hull(g,k);if(h!=null && !h.lineAttached){b=h;break;}}
                if(b==null){if(g.pointer)up(root,g.pointerX,g.pointerY);break;}
                float bx=g.tutorial.mooring.x(g),by=g.tutorial.mooring.y(g);
                if(Physics.length(b.x-bx,b.y-by)<=PracticeMooring.REACH-30){
                    if(g.pointer)up(root,g.pointerX,g.pointerY);
                    if(b.speed()>40)break;
                    lasso(root,b);break;
                }
                if(!g.tow.connected(b,g.tug)){
                    if(Physics.length(g.tug.x-b.x,g.tug.y-b.y)>120){basinDrive(g,b.x,b.y-75);break;}
                    if(g.pointer)up(root,g.pointerX,g.pointerY);
                    down(root,b.x,b.y);move(root,g.tug.x,g.tug.y);up(root,g.tug.x,g.tug.y);break;
                }
                basinDrive(g,bx,by);break;
            }
            default: break;
        }
    }
}
