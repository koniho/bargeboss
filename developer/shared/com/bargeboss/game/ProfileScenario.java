package com.bargeboss.game;

/** Debug-only fixtures reached through real tutorial input; no alternate gameplay implementation. */
public final class ProfileScenario {
    public static final String[] NAMES={"effects-showcase","chicago-lut-glass-study","chicago-lut-fade-approach","islands-sweep","islands-brawl","islands-brawl-fight","islands-race-radio","islands-tie-review","islands-race","islands-showdown","islands-slalom","islands-courier","islands-cove","islands-rescue","islands-rematch","montrose-burst-scenery","montrose-burst-shore","water-response-calm","water-response-swell","water-response-wind","montrose-yacht-dawn","montrose-rescue-dock","training-construction-dump","training-construction-loader","training-construction-tanker","tutorial-first-tow","montrose-powerup-review","montrose-markers-review","montrose-boost-review","damage-sink-review","damage-impact-review","montrose-pavilion-study","montrose-concession-study","islands-cottage-study","islands-channel-study","islands-lift-study","training-spotlight","montrose-tow-one","montrose-tow-two","sink-demo","montrose-chas","montrose-storm-return","montrose-racer","montrose-police","montrose-police-radio","montrose-arrival","land-bridge-lit","land-workers-lit","montrose-moorings-lit","montrose-swimmers-lit","montrose-moorings-day","montrose-moorings-dusk","montrose-bimini-day","montrose-bimini-dusk","montrose-bimini-night","montrose-dock-i","montrose-dispatch","montrose-haulout","montrose-lift-lowering","montrose-lift-carry","montrose-lift-water","tutorial-fireworks","tutorial-firefight","seawall-audio","barge-abilities","instructor-teach","instructor-call","instructor-choice","tutorial-yard","calumet-offload","calumet-defense","calumet-bend-salvage","calumet-cut-salvage","calumet-bridge","calumet-skyway","indiana-bridges","calumet-inlet","calumet-basin","shared-slip-wide","montrose-raft","montrose-swimmers","tutorial-entrance","canal-radio","canal-operator","canal-opening","canal-follow","canal-milestone","seawall-corner","buoy-complete","tow-tight-circle","indiana-harbor","indiana-hick","chicago-fade-approach","chicago-marina-study","chicago-marina-overview","chicago-glass-study","chicago-stone-study","chicago-brick-study","chicago-overview","chicago-start","chicago-downtown","chicago-wolf","splash-impact","basin-entry","canal-entry","canal-middle","barge-arrival","barge-push","harbor-close","barge-tow","barge-bridge","montrose-inlet","montrose-lights","montrose-docks","montrose-overview","montrose-green-shore","montrose-beach","montrose-beacon","montrose-marina","towing-challenge","towing-challenge-wide","tutorial-six-fires","montrose-adrift-brief","montrose-adrift-dock","montrose-adrift-tied","montrose-adrift-search","montrose-wake-pen-full","montrose-radio-typography","montrose-wake-beach","montrose-wake-pen","montrose-wake-callouts","montrose-fireworks-pickup","montrose-fireworks-show","montrose-lut-turnaround-dusk","montrose-lut-steps-dusk","montrose-lut-dawn","montrose-lut-day","montrose-lut-dusk","montrose-lut-night","montrose-lut-blend","montrose-lut-baseline","montrose-lut-baseline-night"};
    private static final java.util.WeakHashMap<Game,float[]> CONSTRUCTION=new java.util.WeakHashMap<Game,float[]>();
    private static final java.util.WeakHashMap<Game,Boolean> RECEIVERS=new java.util.WeakHashMap<Game,Boolean>();
    private static final java.util.WeakHashMap<Game,Boolean> CIRCLES=new java.util.WeakHashMap<Game,Boolean>();
    private static final java.util.WeakHashMap<Game,Boolean> MARINA_TOWS=new java.util.WeakHashMap<Game,Boolean>();
    /** effects-showcase: an island race driven through its boost arrows, plus a hard hit and a goal every few seconds. */
    private static final java.util.WeakHashMap<Game,Boolean> SHOWCASE=new java.util.WeakHashMap<Game,Boolean>();
    static float circleX(){return IndianaHarbor.START_X;}
    static float circleY(){return IndianaHarbor.START_Y;}
    private ProfileScenario(){}
    private static void bridgeApproach(Game g,LandmarkBridge b,float[][] route){
        float mid=(b.right-b.left)*.5f,tx=b.x+b.dx*mid-b.dy*140,ty=b.y+b.dy*mid+b.dx*140,best=Float.MAX_VALUE;
        for(int i=1;i<route.length;i++){
            float ax=route[i-1][0],ay=route[i-1][1],dx=route[i][0]-ax,dy=route[i][1]-ay;
            float t=Math.max(0,Math.min(1,((tx-ax)*dx+(ty-ay)*dy)/(dx*dx+dy*dy))),x=ax+t*dx,y=ay+t*dy,d=(x-tx)*(x-tx)+(y-ty)*(y-ty);
            if(d<best){best=d;g.tug.x=x;g.tug.y=y;g.tug.angle=(float)StrictMath.atan2(b.y-y,b.x-x);}
        }
    }
    /** Developer-only fixed camera; same anchor and projection on every host. */
    public static void cameraZoom(Game root,float width,float height,float zoom) {
        if(!Float.isFinite(zoom) || zoom<.25f || zoom>5)throw new IllegalArgumentException("Profile zoom requires .25..5");
        Game g=root.activeGame();RiverCamera c=g.layout.camera;float x=width*.5f,y=height*.52f;
        g.changeCamera(Layout.focused(width,height,c.worldX(x,y),c.worldY(x,y),zoom,x,y));
    }
    public static void prepare(Game root,String name,float width,float height) {
        if(name.equals("effects-showcase")){prepare(root,"islands-race",width,height);SHOWCASE.put(root,Boolean.TRUE);return;}
        if(name.startsWith("chicago-lut-")){
            root.settings.worldGrade=true;prepare(root,name.replace("chicago-lut-","chicago-"),width,height);return;
        }
        if(name.startsWith("montrose-lut-")){
            root.settings.worldGrade=!name.contains("baseline");root.settings.setTugChoice(1);
            prepare(root,"montrose-green-shore",width,height);
            root.changeLighting(name.endsWith("day")?1:name.endsWith("dusk")?2:name.endsWith("night")?3:0);
            root.settings.worldGradeMix=name.endsWith("blend")?.5f:0;
            root.tug.x=MontroseHarbor.mapX(360);root.tug.y=MontroseHarbor.mapY(1340);root.tug.angle=.2f;
            RiverCamera review=root.layout.camera;root.layout=Layout.focused(width,height,review.worldX(width*.5f,height*.30f),review.worldY(width*.5f,height*.30f),1.8f,width*.5f,height*.52f);
            if(name.equals("montrose-lut-steps-dusk"))root.layout=Layout.focused(width,height,MontroseHarbor.mapX(560),MontroseHarbor.mapY(1120),1.8f,width*.5f,height*.55f);
            if(name.equals("montrose-lut-turnaround-dusk"))root.layout=Layout.focused(width,height,MontroseHarbor.mapX(700),MontroseHarbor.mapY(1020),1.35f,width*.5f,height*.45f);
            return;
        }

        if(name.equals("montrose-burst-scenery") || name.equals("montrose-burst-shore")){
            boolean shore=name.endsWith("shore");prepare(root,shore?"montrose-green-shore":"montrose-pavilion-study",width,height);
            float x=MontroseHarbor.mapX(shore?340:1080),y=MontroseHarbor.mapY(shore?1230:-545);
            root.abilities.burstLight.burst(x+50,y+30,150,0xffff534b);return;
        }
        if(name.startsWith("water-response-")){
            prepare(root,"montrose-beach",width,height);
            Game g=root.activeGame();g.settings.adjustWaves(-12);
            if(!name.equals("water-response-calm"))g.settings.adjustWaves(10);
            if(name.equals("water-response-wind"))g.weather.blizzard=.7f;
            g.settings.waterCaustics=true;g.changeLighting(2);return;
        }

        if(name.startsWith("montrose-fireworks-")){
            root.configureCanvas(width,height);root.selectChallenge(Challenges.FIREWORKS_NIGHT);root.reset();root.challengeId=Challenges.FIREWORKS_NIGHT;java.util.Arrays.fill(root.cargo,null);root.job=MontroseJob.create(Challenges.FIREWORKS_NIGHT);root.job.setup(root);root.montroseArrival.clear();root.dialogue.close(root);root.dialogue.clearQueue();root.mode=Game.PLAY;
            FireworksNightJob f=(FireworksNightJob)root.job;boolean show=name.endsWith("show");
            if(show){for(int i=0;i<2;i++){Body b=f.barges[i];b.x=FireworksNightJob.markX(i);b.y=FireworksNightJob.MARK_Y;}f.step(root);root.tug.x=FireworksNightJob.MARK_X+100;root.tug.y=FireworksNightJob.MARK_Y+140;
                for(Body b:f.barges){root.abilities.selected=b;float bx=root.abilities.buttonX(root,0),by=root.abilities.buttonY(root);root.abilities.down(root,42,bx,by);root.abilities.up(root,42,bx,by);}root.abilities.deselect();for(int i=0;i<95;i++){root.abilities.step(root);f.step(root);root.visualTicks++;}
            }
            float x=show?FireworksNightJob.MARK_X+100:FireworksNightJob.PICKUP_X+45,y=show?FireworksNightJob.MARK_Y:FireworksNightJob.PICKUP_Y;
            root.layout=Layout.focused(width,height,x,y,1.65f,width*.5f,height*.67f);return;
        }
        if(name.startsWith("montrose-adrift-")){BoatsAdriftFixture.prepare(root,name,width,height);return;}
        if(name.equals("montrose-markers-review") || name.equals("montrose-boost-review") || name.equals("montrose-powerup-review")){
            root.configureCanvas(width,height);root.selectChallenge(Challenges.MONTROSE);root.reset();root.montroseArrival.clear();root.dialogue.close(root);root.changeLighting(2);
            float x=MontroseHarbor.mapX(453),y=MontroseHarbor.mapY(1274),zoom=1.6f;
            if(name.equals("montrose-boost-review")){int k=3;x=MontroseTransit.BUOYS[k*2];y=MontroseTransit.BUOYS[k*2+1];root.tug.x=x;root.tug.y=y;root.tug.vx=90;root.tug.angle=0;root.step();zoom=2.1f;}
            if(name.equals("montrose-powerup-review")){int k=3;x=MontroseTransit.BUOYS[k*2];y=MontroseTransit.BUOYS[k*2+1];root.tug.x=x+90;root.tug.y=y+20;root.tug.angle=0;root.visualTicks=67;zoom=2.1f;}
            root.layout=Layout.focused(width,height,x,y,zoom,width*.5f,height*.58f);RECEIVERS.put(root,Boolean.TRUE);return;
        }
        if(name.equals("damage-sink-review") || name.equals("damage-impact-review")){
            root.configureCanvas(width,height);root.resetPracticeYard();for(Feeder f:root.feeders){f.phase=Feeder.IDLE;f.load=null;}
            for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;
            root.tug.x=260;root.tug.y=500;root.addCargo(0,330,500);Body b=root.cargo[0];b.angle=0;
            if(name.equals("damage-sink-review")){b.health=1;root.ticks+=HullDamage.COOLDOWN;HullDamage.contact(root,root.tug,b,100);}
            root.splashes.contact(root.tug,b,300,500,100,0,0,0,100);root.changeLighting(2);
            root.layout=Layout.focused(width,height,315,500,2.4f,width*.5f,height*.6f);return;
        }
        if(name.equals("islands-race-radio")){
            root.configureCanvas(width,height);root.selectChallenge(Challenges.ISLAND_TAG);root.reset();root.startArenaRound(Challenges.ISLAND_TAG);root.changeLighting(2);root.step();return;
        }
        if(name.equals("islands-tie-review")){
            prepare(root,"islands-showdown",width,height);IslandMissions m=root.arena.islands;
            Body b=root.arena.npcs[0];m.bumped[0]=true;b.x=m.moorX[0];b.y=m.moorY[0];b.angle=1.57f;b.vx=b.vy=0;
            root.tug.x=b.x+70;root.tug.y=b.y+70;root.tow.attach(root,b,root.tug);m.tieTicks[0]=60;
            root.layout=Layout.focused(width,height,b.x,b.y,1.6f,width*.5f,height*.55f);return;
        }
        if(name.equals("islands-brawl") || name.equals("islands-brawl-fight")){
            root.configureCanvas(width,height);root.selectChallenge(Challenges.ISLAND_TAG);root.reset();
            IslandMissions m=root.arena.islands;BargeBrawl b=m.brawl;m.started=true;m.countdown=0;root.changeLighting(2);
            if(name.equals("islands-brawl")){root.layout=Layout.focused(width,height,root.tug.x+120,root.tug.y+40,1.2f,width*.5f,height*.55f);return;}
            // Mid-fight: a hose barge and a plain barge on the tug's line, spraying a rival while another tows away.
            Body tug=root.tug,hose=null,plain=null,stolen=null;
            for(Body c:root.cargo){if(!b.barge(c))continue;if(hose==null)hose=c;else if(plain==null)plain=c;else if(stolen==null)stolen=c;}
            tug.x=1260;tug.y=1040;tug.angle=0;hose.x=1180;hose.y=1040;hose.angle=0;plain.x=1100;plain.y=1050;plain.angle=0;
            hose.ability=BargeAbilities.FIRE;b.charge[b.slot(root,hose)]=BargeBrawl.HOSE_TICKS;
            root.tow.attach(root,hose,tug);root.tow.attach(root,plain,hose);
            Body r0=root.arena.npcs[0],r1=root.arena.npcs[1];r0.x=1250;r0.y=1180;r0.angle=-.6f;r1.x=1440;r1.y=930;r1.angle=.3f;
            stolen.x=1360;stolen.y=900;stolen.angle=.3f;root.tow.attach(root,stolen,r1,false);
            root.arena.stunned[2]=IslandArena.STUN_TICKS;Body r2=root.arena.npcs[2];r2.x=1060;r2.y=920;
            root.layout=Layout.focused(width,height,1250,1060,1.6f,width*.5f,height*.55f);
            root.abilities.reveal(root,hose);
            for(int i=0;i<40;i++){root.abilities.spraying=true;root.step();root.layout=Layout.focused(width,height,1250,1060,1.6f,width*.5f,height*.55f);}
            return;
        }
        if(name.startsWith("islands-") && !name.endsWith("-study")){
            String[] names={"islands-race","islands-showdown","islands-slalom","islands-courier","islands-cove","islands-rescue","islands-rematch","islands-sweep"};
            int[] jobs={Challenges.ISLAND_TAG,Challenges.ISLAND_CHASE,Challenges.ISLAND_SLALOM,Challenges.ISLAND_COURIER,Challenges.ISLAND_COVE,Challenges.ISLAND_RESCUE,Challenges.ISLAND_REMATCH,Challenges.ISLAND_SWEEP};
            for(int i=0;i<names.length;i++)if(name.equals(names[i])){
                root.configureCanvas(width,height);root.selectChallenge(Challenges.ISLAND_TAG);root.reset();root.startArenaRound(jobs[i]);root.dialogue.close(root);
                root.arena.islands.briefed=root.arena.islands.started=true;root.arena.islands.countdown=0;
                if(root.arena.islands.sweep!=null){
                    FlotsamSweep s=root.arena.islands.sweep;root.tug.x=1050;root.tug.y=600;s.boom.body.x=945;s.boom.body.y=600;s.previousX=945;s.previousY=600;
                }
                root.changeLighting(2);root.layout=Layout.focused(width,height,root.tug.x+40,root.tug.y,1.05f,width*.5f,height*.55f);return;
            }
        }
        if(name.endsWith("-study") && (name.startsWith("montrose-") || name.startsWith("islands-"))){
            boolean islands=name.startsWith("islands-");root.configureCanvas(width,height);
            root.selectChallenge(islands?Challenges.ISLAND_TAG:Challenges.MONTROSE);root.reset();root.dialogue.close(root);
            float x,y,zoom;
            if(islands){boolean cottage=name.equals("islands-cottage-study");x=cottage?2200:1090;y=cottage?330:840;zoom=cottage?2.1f:1.15f;
                root.tug.x=x-140;root.tug.y=y+160;
                if(name.equals("islands-lift-study")){root.tug.x=1090;root.tug.y=905;}
            }else{root.montroseArrival.clear();boolean pavilion=name.equals("montrose-pavilion-study");
                x=MontroseHarbor.mapX(pavilion?1080:1280);y=MontroseHarbor.mapY(pavilion?-545:-465);zoom=pavilion?2.2f:2.8f;
                root.tug.x=x+150;root.tug.y=y-180;
            }
            root.changeLighting(2);root.visualTicks=120;root.layout=Layout.focused(width,height,x,y,zoom,width*.5f,height*.57f);return;
        }

        boolean valid=false;for(String n:NAMES)if(n.equals(name))valid=true;
        if(!valid)throw new IllegalArgumentException("Unknown profile scene: "+name);
        if(name.equals("sink-demo")){
            // Health bars and the sinking sequence: a towed cruiser on its last hit takes a hard contact.
            prepare(root,"montrose-tow-two",width,height);Game g=root.activeGame();
            Body b=null;for(Body c:g.cargo)if(c!=null && c.active)b=c;
            if(b==null)throw new IllegalStateException("sink-demo needs a cruiser");
            g.hull=20;b.health=HullDamage.percent(100,HullDamage.hp(b));g.ticks+=HullDamage.COOLDOWN;
            g.splashes.contact(g.tug,b,(g.tug.x+b.x)*.5f,(g.tug.y+b.y)*.5f,100,0,0,0,100);return;
        }
        if(name.startsWith("land-")){
            boolean bridge=name.equals("land-bridge-lit");prepare(root,bridge?"canal-opening":"tutorial-firefight",width,height);
            Game g=root.activeGame();g.changeLighting(3);g.abilities.cancel();
            if(bridge){LandmarkBridge b=g.passages.bridges[0];g.layout=Layout.focused(width,height,b.x,b.y,1.7f,width*.5f,height*.65f);}
            else {float[] a=new float[2];TrainingYardCrew.position(TrainingYardCrew.count()-4,a);g.layout=Layout.focused(width,height,a[0],a[1],2.2f,width*.5f,height*.58f);}
            RECEIVERS.put(root,Boolean.TRUE);return;
        }
        if(name.equals("seawall-audio")){
            root.configureCanvas(width,height);root.resetPracticeYard();
            root.tug.x=-1600;root.tug.y=TrainingChannel.BASIN_TOP+root.tug.half+root.tug.radius+16;
            root.tug.angle=-(float)Math.PI/2;root.tug.vy=-60;
            root.layout=Layout.focused(width,height,root.tug.x,root.tug.y,1.6f,width*.5f,height*.52f);return;
        }
        CIRCLES.remove(root);RECEIVERS.remove(root);
        root.configureCanvas(width,height);
        if(name.equals("calumet-defense") || name.equals("calumet-bend-salvage") || name.equals("calumet-cut-salvage")){
            // Start partway into the busiest convoy with all production types,
            // both weapons and three staffed cranes in the live survey scene.
            root.startDefense();Game g=root.activeGame();
            if(name.equals("calumet-cut-salvage"))g.changeDefenseMap();
            RiverDefense d=g.defense;
            if(name.endsWith("-salvage")){
                // Sink the lead boat, winch the actual wreck and tow across the reach.
                d.assign(0,-1);d.deploy(g,2,RiverDefense.JET);d.launch(g);
                root.pointerDown(7,DefensePilot.padX(g,true),DefensePilot.padY(g));
                for(int tick=0;tick<1440 && d.salvage.player==null;tick++){
                    root.step();
                    if(d.salvage.order==null && d.salvage.free()>0)d.salvage.seek(g,d.salvage.nearest(g.tug));
                }
                d.pilot.bringIn(g,0);
                for(int tick=0;tick<32;tick++)root.step();
                return;
            }
            d.steel=d.parts=60;d.scrap=2;
            for(int i=0;i<d.docks.length;i++){d.assign(i,-1);d.build(i,RiverDefense.MILL+i);}
            for(int i=0;i<d.guns.length;i++)d.deploy(g,i,i%2==0?RiverDefense.JET:RiverDefense.MORTAR);
            d.wave=d.cleared=RiverDefense.COUNT-1;d.launch(g);
            for(int tick=0;tick<480;tick++)root.step();
            return;
        }
        if(name.startsWith("calumet-") || name.equals("shared-slip-wide")){
            root.challengeId=0;root.reset();
            if(name.equals("shared-slip-wide")){for(Body b:root.cargo)if(b!=null)b.deliveryRecorded=true;root.voyage.step(root);root.tug.x=root.dockX(2);root.tug.y=root.dockY(2)+180;}
            if(name.equals("calumet-offload")){
                Body b=root.cargo[0];for(Body other:root.cargo)if(other!=null && other!=b)other.active=false;
                int dock=b.destination;DockView.Crane c=root.dockCranes[dock];
                b.x=c.pickX;b.y=c.pickY;b.angle=root.voyage.heading(dock);Mooring.attach(b);
                root.tug.x=b.x-root.voyage.normalX(dock)*100;root.tug.y=b.y-root.voyage.normalY(dock)*100;
                root.layout=Layout.focused(width,height,(b.x+c.x)*.5f,(b.y+c.y)*.5f,1.6f,width*.5f,height*.72f);return;
            }
            if(name.equals("calumet-basin")){float[] at=CalumetRiver.ROUTE[CalumetRiver.ROUTE.length-1];root.tug.x=at[0];root.tug.y=at[1];}
            if(name.equals("calumet-bridge") || name.equals("calumet-skyway")){
                LandmarkBridge b=LocationBridges.calumet()[name.equals("calumet-skyway")?5:7];bridgeApproach(root,b,CalumetRiver.ROUTE);
                root.layout=Layout.focused(width,height,b.x,b.y,name.equals("calumet-skyway")?.65f:1.6f,width*.5f,height*.62f);return;
            }
            root.layout=Layout.focused(width,height,root.tug.x,root.tug.y,name.equals("shared-slip-wide")?.65f:1.4f,width*.5f,height*.52f);return;
        }
        if(name.equals("montrose-tow-one") || name.equals("montrose-tow-two")){
            root.selectChallenge(Challenges.MONTROSE);root.reset();root.montroseArrival.clear();root.challengeId=Challenges.RAFT_RESCUE;
            for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;
            root.rescue.setup(root);root.rescue.rafted=false;root.dialogue.close(root);
            root.tug.x=MontroseHarbor.mapX(1100);root.tug.y=MontroseHarbor.mapY(550);root.tug.angle=(float)StrictMath.PI;
            for(int i=0;i<2;i++){Body b=root.cargo[i];b.x=root.tug.x+90;b.y=root.tug.y+(i==0?-30:30);b.angle=root.tug.angle;
                b.tiedX=b.x;b.tiedY=b.y;b.tiedAngle=b.angle;
                if(i==0 || name.endsWith("two")){if(!root.tow.attach(root,b,root.tug))throw new AssertionError("Marina tow fixture failed");}}
            root.layout=Layout.focused(width,height,root.tug.x-70,root.tug.y,2.4f,width*.5f,height*.52f);
            MARINA_TOWS.put(root,true);return;
        }
        if(name.equals("tow-tight-circle")){
            root.selectChallenge(Challenges.INDIANA);root.reset();
            // Open basin isolates turning/tow work from shore and moored-fleet collisions.
            root.tug.x=circleX()+110;root.tug.y=circleY();root.tug.angle=(float)(StrictMath.PI/2);
            Body b=root.cargo[0];b.x=circleX()+110;b.y=circleY()-120;b.angle=root.tug.angle;
            root.layout=Layout.focused(width,height,circleX()+50,circleY()-30,1.4f,width*.5f,height*.52f);
            ReplayInput.down(root,b.x,b.y);ReplayInput.move(root,root.tug.x,root.tug.y);
            ReplayInput.up(root,root.tug.x,root.tug.y);
            for(int i=0;i<90 && !root.tow.connected(b,root.tug);i++)root.step();
            if(!root.tow.connected(b,root.tug))throw new AssertionError("Circle fixture failed to catch tow");
            CIRCLES.put(root,Boolean.TRUE);return;
        }
        if(name.startsWith("chicago-") && (name.endsWith("-study") || name.endsWith("-overview"))){
            root.selectChallenge(Challenges.CHICAGO);root.reset();root.changeLighting(2);
            if(name.equals("chicago-overview")){root.layout=Layout.focused(width,height,ChicagoRiver.north(41.888),ChicagoRiver.east(-87.6185),.16f,width*.5f,height*.6f);return;}
            String landmark=name.contains("marina")?"MARINA CITY 1":name.contains("glass")?"333 WACKER DRIVE":name.contains("stone")?"MERCHANDISE MART":"FAMILY PAVILLION";
            for(int i=0;i<ChicagoCity.COUNT;i++)if(ChicagoCity.name(i).equals(landmark)){
                float[] box=ChicagoCity.bounds(i);float x=(box[0]+box[2])*.5f,y=(box[1]+box[3])*.5f;
                float zoom=name.contains("overview")?.35f:name.contains("marina")?.70f:name.contains("glass")?1.05f:name.contains("stone")?.9f:1.55f;
                float scale=Layout.focused(width,height,x,y,zoom,0,0).camera.scale;
                root.layout=Layout.focused(width,height,x,y,zoom,width*(name.contains("marina")?.43f:.5f),height*.53f+ChicagoCity.height(i)*ArticulatedModel.Z_SCALE*scale*.5f);return;
            }
            throw new IllegalArgumentException("Missing Chicago study landmark "+landmark);
        }
        if(name.startsWith("chicago-")){
            // Navy Pier start (fire, lock approach), downtown towers at Michigan Ave, and the Wolf Point confluence.
            root.selectChallenge(Challenges.CHICAGO);root.reset();
            if(name.equals("chicago-fade-approach")){
                root.tug.x=-68.33948f;root.tug.y=-2466.4463f;root.changeLighting(2);
                root.layout=Layout.focused(width,height,root.tug.x,root.tug.y,.6f,width*.43f,height*.72f);
                for(int tick=0;tick<30;tick++)root.chicago.fades.step(root);return;
            }
            if(name.equals("chicago-downtown")){root.tug.x=ChicagoRiver.north(41.88855);root.tug.y=ChicagoRiver.east(-87.62550);root.tug.angle=(float)(StrictMath.PI/2);}
            if(name.equals("chicago-wolf")){root.tug.x=ChicagoRiver.north(41.88690);root.tug.y=ChicagoRiver.east(-87.63700);root.tug.angle=-(float)(StrictMath.PI/2);}
            root.layout=Layout.focused(width,height,root.tug.x,root.tug.y,Game.TRANSIT_ZOOM,width*.5f,height*.52f);return;
        }
        if(name.startsWith("indiana-")){
            root.selectChallenge(Challenges.INDIANA);root.reset();
            if(name.equals("indiana-bridges")){LandmarkBridge b=LocationBridges.indiana()[1];bridgeApproach(root,b,IndianaHarbor.ROUTE);root.layout=Layout.focused(width,height,b.x,b.y,1.25f,width*.5f,height*.62f);return;}
            if(name.equals("indiana-hick")){float[] at=IndianaHarbor.ROUTE[IndianaHarbor.ROUTE.length/2];root.tug.x=at[0];root.tug.y=at[1];root.cargo[0].x=at[0]+110;root.cargo[0].y=at[1];}
            root.layout=Layout.focused(width,height,root.tug.x,root.tug.y,1.4f,width*.5f,height*.52f);return;
        }
        if(name.equals("splash-impact")){
            root.resetPracticeYard();for(Feeder f:root.feeders){f.phase=Feeder.IDLE;f.load=null;}
            for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;
            root.tug.x=270;root.tug.y=500;root.tug.angle=0;root.tug.vx=65;root.addCargo(0,330,500);root.cargo[0].angle=0;
            for(int tick=0;tick<16;tick++)root.step();
            root.layout=Layout.focused(width,height,300,500,3.2f,width*.5f,height*.58f);
            if(root.splashes.emitted==0)throw new AssertionError("Impact fixture missed contact");return;
        }
        if(name.equals("montrose-chas") || name.equals("montrose-storm-return")){
            root.challengeId=Challenges.MONTROSE;root.reset();root.montroseArrival.clear();root.challengeId=Challenges.RAFT_RESCUE;
            for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;root.rescue.setup(root);root.rescue.distress(root);
            if(name.equals("montrose-storm-return")){root.dialogue.close(root);root.rescue.rafted=false;
                root.weather.eveningTicks=StageWeather.EVENING_TICKS;root.weather.stormTicks=StageWeather.STORM_TICKS;root.weather.towTicks=StageWeather.TOW_TICKS;
                root.tow.attach(root,root.cargo[0],root.tug);}
            root.layout=Layout.focused(width,height,MontroseRescue.RAFT_X-70,MontroseRescue.RAFT_Y+20,2.4f,width*.5f,height*.55f);return;
        }
        if(name.equals("montrose-yacht-dawn")){
            root.challengeId=Challenges.MONTROSE;root.reset();root.montroseArrival.clear();root.challengeId=Challenges.MONTROSE;root.mission.setup(root);root.dialogue.close(root);root.dialogue.clearQueue();
            root.layout=MontroseHarbor.overview(width,height);return;
        }
        if(name.equals("montrose-rescue-dock")){
            prepare(root,"montrose-swimmers",width,height);RescueBarge r=root.rescue.barge;
            Body yacht=new Body(root.nextId++,2,MontroseHarbor.SLIP_X,MontroseHarbor.SLIP_Y,MontroseHarbor.SLIP_ANGLE,true);yacht.deliveryRecorded=true;root.cargo[6]=yacht;r.setup(root);java.util.Arrays.fill(r.phase,0);
            r.towed=true;r.boat.awaitingPickup=false;root.delivered=MontroseRescue.PEOPLE;
            for(int i=0;i<MontroseRescue.PEOPLE;i++){root.rescue.state[i]=4;r.timer[i]=RescueBarge.CLIMB+RescueBarge.CHEER;}r.step(root);
            root.tug.x=r.boat.x;root.tug.y=r.boat.y+110;root.tug.vx=root.tug.vy=0;
            root.layout=Layout.focused(width,height,RescueBarge.DOCK_X,RescueBarge.DOCK_Y-25,2.6f,width*.54f,height*.51f);return;
        }
        if(name.equals("montrose-raft") || name.equals("montrose-swimmers") || name.equals("montrose-swimmers-lit")){
            root.challengeId=Challenges.MONTROSE;root.reset();root.montroseArrival.clear();root.challengeId=name.equals("montrose-raft")?Challenges.RAFT_RESCUE:Challenges.SWIMMER_RESCUE;for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;root.rescue.setup(root);root.dialogue.close(root);
            if(name.startsWith("montrose-swimmers")){
                Body barge=root.rescue.barge.boat;barge.x=MontroseRescue.SEARCH_X;barge.y=MontroseRescue.SEARCH_Y;barge.angle=0;barge.awaitingPickup=false;
                root.tug.x=barge.x-90;root.tug.y=barge.y+100;root.tug.angle=-.9f;root.rescue.barge.towed=true;
                root.spotlight.aim(root,-.9f);
                for(int i=0;i<MontroseRescue.PEOPLE;i++){root.rescue.found[i]=true;
                    if(i<2){root.rescue.state[i]=4;root.rescue.barge.timer[i]=RescueBarge.CLIMB+RescueBarge.CHEER;root.delivered++;}
                    else{root.rescue.x[i]=barge.x+40+(i-2)*16;root.rescue.y[i]=barge.y-100;}}
                root.rescue.barge.step(root);root.rescue.barge.launch(root,root.rescue.x[2],root.rescue.y[2]);
                root.layout=Layout.focused(width,height,barge.x,barge.y-30,2.8f,width*.48f,height*.55f);
            }
            return;
        }
        if(name.equals("montrose-radio-typography")){
            root.selectChallenge(Challenges.HAULOUT);root.reset();root.montroseArrival.clear();root.dialogue.close(root);root.mode=Game.PLAY;
            root.tug.x=MontroseHaulout.X;root.tug.y=MontroseHaulout.Y+140;
            root.layout=Layout.focused(width,height,root.tug.x,root.tug.y,2,width*.5f,height*.65f);
            root.radio.reply("TRAVEL LIFT, REQUESTING THE STRAPS DOWN.");root.portrait.step(root);
            root.dialogue.showFrom(root,RadioAudio.DOCKMASTER,"TRAVEL LIFT / MONTROSE","HOLD. AREA NOT CLEAR.","MOVE ALL BOATS OUT OF THE WELL AND CALL AGAIN.","COPY. CLEARING THE AREA.");
            for(int i=0;i<60;i++){root.dialogue.step();root.portrait.step(root);}return;
        }
        if(name.startsWith("montrose-wake-")){
            root.selectChallenge(Challenges.MONTROSE);root.reset();root.montroseArrival.clear();root.challengeId=Challenges.WAKE_PATROL;
            for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;
            root.job=MontroseJob.create(Challenges.WAKE_PATROL);root.job.setup(root);root.dialogue.close(root);
            if(name.endsWith("callouts")){
                WakePatrolJob j=(WakePatrolJob)root.job;Body b=j.speeders[0];
                b.x=WakePatrolJob.RING_X;b.y=WakePatrolJob.RING_Y;b.vx=b.vy=0;j.ticketed[0]=true;root.cargo[0]=b;
                j.shout[0]="CAN WE TALK ABOUT THIS?";j.shoutTicks[0]=90;
                root.tug.x=b.x+80;root.tug.y=b.y-50;
                root.layout=Layout.focused(width,height,b.x,b.y,2.2f,width*.5f,height*.56f);return;
            }
            if(name.endsWith("pen-full")){
                WakePatrolJob j=(WakePatrolJob)root.job;
                for(int i=0;i<WakePatrolJob.SPEEDERS;i++){Body b=j.speeders[i];b.x=b.tiedX=PoliceQuay.X[i];b.y=b.tiedY=PoliceQuay.Y[i];b.angle=b.tiedAngle=PoliceQuay.ANGLE[i];b.vx=b.vy=b.spin=0;
                    b.awaitingPickup=b.deliveryRecorded=true;j.ticketed[i]=j.impounded[i]=true;j.slot[i]=i;root.cargo[i]=b;}
                j.slotsUsed=root.delivered=6;root.tug.x=WakePatrolJob.RING_X;root.tug.y=WakePatrolJob.RING_Y+80;
                root.layout=Layout.focused(width,height,WakePatrolJob.RING_X,PoliceQuay.Y[2],.95f,width*.5f,height*.56f);return;
            }
            boolean pen=name.endsWith("pen");float x=pen?WakePatrolJob.RING_X:1650,y=pen?WakePatrolJob.SLOT_Y[2]:-2270;
            root.tug.x=pen?x-90:1500;root.tug.y=pen?y+80:-2650;
            for(int i=0;i<120;i++){root.visualTicks++;root.job.motion(root);root.water.step(root);}
            root.layout=Layout.focused(width,height,x,y,pen?.9f:1.0f,width*.5f,height*.56f);
            return;
        }
        if(name.startsWith("montrose-police")){
            root.selectChallenge(Challenges.MONTROSE);root.reset();root.montroseArrival.clear();root.challengeId=Challenges.WAKE_PATROL;
            for(int i=0;i<root.cargo.length;i++)root.cargo[i]=null;
            root.job=MontroseJob.create(Challenges.WAKE_PATROL);root.job.setup(root);root.dialogue.close(root);
            Body b=((WakePatrolJob)root.job).police;root.tug.x=b.x-65;root.tug.y=b.y+65;
            root.changeLighting(2);root.layout=Layout.focused(width,height,b.x,b.y,3,width*.5f,height*.56f);
            if(name.endsWith("radio")){WakePatrolJob job=(WakePatrolJob)root.job;job.radio.lassoed(0);for(int i=0;i<24;i++){root.radio.step();job.radio.step(root);}}
            return;
        }
        if(name.startsWith("montrose-")){
            root.selectChallenge(Challenges.MONTROSE);root.reset();
            if(name.equals("montrose-arrival"))return;
            root.montroseArrival.clear();root.mission.setup(root);
            if(name.equals("montrose-dispatch")){MontroseDockmaster.dispatch(root);for(int i=0;i<24;i++)root.step();return;}
            root.dialogue.close(root);
            if(name.equals("montrose-racer")){Body b=root.cargo[0];root.tug.x=b.x-50;root.tug.y=b.y+70;
                root.layout=Layout.focused(width,height,b.x,b.y,3.5f,width*.5f,height*.55f);return;}
            if(name.startsWith("montrose-moorings-")){
                root.tug.x=MontroseHarbor.mapX(350);root.tug.y=MontroseHarbor.mapY(650);
                root.changeLighting(name.endsWith("day")?1:name.endsWith("lit")?3:2);
                root.layout=Layout.focused(width,height,MontroseHarbor.mapX(285),MontroseHarbor.mapY(565),2.1f,width*.5f,height*.52f);
                if(name.endsWith("lit")){float[] m=MontroseHarbor.MOORINGS[8];root.tug.x=m[0]+35;root.tug.y=m[1]+35;RECEIVERS.put(root,true);
                    root.layout=Layout.focused(width,height,m[0],m[1],4,width*.5f,height*.42f);}
                return;
            }
            if(name.startsWith("montrose-bimini-")){
                root.changeLighting(name.endsWith("day")?1:name.endsWith("night")?3:2);
                root.layout=Layout.focused(width,height,MontroseHarbor.mapX(1080),MontroseHarbor.mapY(920),2.6f,width*.5f,height*.52f);return;
            }
            if(name.equals("montrose-dock-i")){
                root.layout=Layout.focused(width,height,MontroseHarbor.mapX(1642),MontroseHarbor.mapY(240),2.3f,width*.5f,height*.58f);return;
            }
            if(name.equals("montrose-haulout") || name.startsWith("montrose-lift-")){
                if(name.startsWith("montrose-lift-")){
                    for(int i=0;i<150 && !root.haulout.requested;i++){ReplayInput.work(root);root.step();}
                    if(name.equals("montrose-lift-water"))while(root.haulout.liftTicks<175)root.step();
                    if(name.equals("montrose-lift-carry")){
                        root.dialogue.close(root);root.haulout.liftTicks=MontroseHaulout.LOWER_TICKS;root.haulout.rig.update(1);
                        Body boat=root.cargo[0];boat.x=boat.tiedX=MontroseHaulout.X;boat.y=boat.tiedY=MontroseHaulout.Y;boat.angle=boat.tiedAngle=MontroseHaulout.ANGLE;boat.vx=boat.vy=boat.spin=0;
                        root.haulout.towed=root.haulout.pushed=root.haulout.warping=true;root.haulout.settled=59;root.haulout.lineCrew.start(boat);root.haulout.lineCrew.age=DockLineCrew.CATCH;root.haulout.step(root);
                        for(int i=0;i<MontroseHaulout.HOIST_TICKS;i++)root.haulout.step(root);root.step();root.dialogue.close(root);
                    }
                }
                root.layout=Layout.focused(width,height,MontroseHaulout.X,MontroseHarbor.mapY(240),2.4f,width*.5f,height*.56f);return;
            }
            root.challengeId=Challenges.MONTROSE;root.mission.setup(root);
            if(name.equals("montrose-lights")){
                root.tug.x=MontroseHarbor.mapX(500);root.tug.y=MontroseHarbor.mapY(1320);root.visualTicks=15;
                root.layout=Layout.focused(width,height,MontroseHarbor.mapX(458),MontroseHarbor.mapY(1274),1.4f,width*.5f,height*.52f);return;
            }
            if(name.equals("montrose-docks")){
                for(int tick=0;tick<18000;tick++){
                    if(Physics.length(root.tug.x-MontroseHarbor.SLIP_X,root.tug.y-MontroseHarbor.SLIP_Y)<200)break;
                    ReplayInput.work(root);root.step();
                }
            }else for(int tick=0;tick<120;tick++)root.step();
            if(name.equals("montrose-beach") || name.equals("montrose-beacon")){
                boolean beacon=name.equals("montrose-beacon");float mx=beacon?2200:1600,my=beacon?-1380:-600;
                root.tug.x=MontroseHarbor.mapX(beacon?2400:1700);root.tug.y=MontroseHarbor.mapY(beacon?-1400:-850);
                root.layout=Layout.focused(width,height,MontroseHarbor.mapX(mx),MontroseHarbor.mapY(my),beacon?1.1f:.55f,width*.5f,height*.52f);return;
            }
            if(name.equals("montrose-overview") || name.equals("montrose-marina"))root.layout=MontroseHarbor.overview(width,height,!name.equals("montrose-marina"));
            if(name.equals("montrose-green-shore"))root.layout=Layout.focused(width,height,MontroseHarbor.mapX(275),MontroseHarbor.mapY(1250),2.4f,width*.5f,height*.53f);
            return;
        }
        root.startTutorial();Game g=root.activeGame();
        if(name.equals("training-spotlight")){
            g.tutorial.lesson=Tutorial.MOVE;g.tutorial.setup(g);g.tutorial.entering=false;g.dialogue.close(g);
            g.tug.x=-1500;g.tug.y=600;g.tug.angle=(float)Math.PI;g.spotlight.aim(g,g.tug.angle);
            g.layout=Layout.focused(width,height,g.tug.x,g.tug.y,2.4f,width*.56f,height*.36f);
            g.abilities.reveal(g,g.tug);for(int i=0;i<20;i++)g.abilities.step(g);return;
        }

        if(name.equals("tutorial-six-fires")){
            // Worst case for the extinguish phase: all six fires burning while the monitor sprays,
            // with the tow moved north between the east and north quays so the live camera frames
            // four burning piles and every group's red wash and smoke column reaches the screen.
            prepare(root,"tutorial-firefight",width,height);g=root.activeGame();
            Body barge=g.cargo[3];float dy=-1300-barge.y;
            barge.y+=dy;barge.tiedY+=dy;g.tug.y+=dy;g.fitTutorialCamera();return;
        }
        if(name.equals("tutorial-fireworks") || name.equals("tutorial-firefight") || name.equals("barge-abilities")){
            boolean spray=name.equals("tutorial-firefight") || name.equals("barge-abilities");
            g.tutorial.lesson=spray?Tutorial.EXTINGUISH:Tutorial.SHOW;g.tutorial.setup(g);
            for(int i=0;i<100;i++)g.step();
            for(int i=0;i<(spray?80:90);i++){ReplayInput.abilityLesson(root);root.step();}
            return;
        }
        if(name.startsWith("instructor-")){
            for(int i=0;i<3000 && !g.tutorial.instructorRadio.teach;i++){ReplayInput.tutorial(root);root.step();}
            if(!g.tutorial.instructorRadio.teach)throw new IllegalStateException("Radio teaching not reached");
            for(int i=0;i<90;i++)root.step();
            if(name.equals("instructor-teach"))return;
            InstructorRadio radio=g.tutorial.instructorRadio;ReplayInput.tap(root,radio.x(g),radio.y(g));
            for(int i=0;i<(name.equals("instructor-call")?35:100);i++)root.step();return;
        }
        if(name.startsWith("training-construction-")){
            int site=name.endsWith("loader")?2:name.endsWith("tanker")?3:0;float[] at=ConstructionSites.PLOTS[site];
            g.tutorial.lesson=Tutorial.HOLD;g.tutorial.setup(g);g.changeLighting(LightingProfile.DUSK.id);
            for(int i=0;i<(site==0?380:1300);i++)g.constructionYard.step();CONSTRUCTION.put(root,at);
            g.layout=Layout.focused(width,height,at[0]+96,at[1]+96,2.1f,width*.5f,height*.55f);return;
        }
        if(name.equals("tutorial-first-tow")){
            g.tutorial.lesson=Tutorial.CONNECT;g.tutorial.setup(g);g.tug.x=599;g.tug.y=410;g.fitTutorialCamera();
            root.settings.developerTools=true;root.settings.showFps=true;
            for(int i=0;i<60;i++)g.tutorial.instructionPanel.step(TutorialView.instructionContent(g));
            return;
        }
        if(name.equals("tutorial-yard")){
            g.tutorial.lesson=Tutorial.HOLD;g.tutorial.setup(g);g.visualTicks=180;
            g.layout=Layout.focused(width,height,-800,160,1.4f,width*.5f,height*.65f);return;
        }
        if(name.equals("tutorial-entrance"))return;
        if(name.equals("towing-challenge") || name.equals("towing-challenge-wide")){
            // Twenty seconds into a real run: public lasso/tow/tie gestures, ten barges in the basin.
            g.tutorial.lesson=Tutorial.CHALLENGE;g.tutorial.setup(g);g.dialogue.close(g);
            for(int i=0;i<3000 && g.tutorial.challenge.remaining>TowingChallenge.TICKS-20*60;i++){ReplayInput.tutorial(root);root.step();}
            if(!g.tutorial.challenge.running())throw new IllegalStateException("Towing challenge fixture not reached");
            // Wide: every challenge barge, both quays and the far berths in one view.
            if(name.equals("towing-challenge-wide"))g.layout=TrainingScenery.constrain(Layout.focused(width,height,
                    (TowingChallenge.SPAWN_X+TowingChallenge.BERTH_X)*.5f,(TowingChallenge.rowY(0)+TowingChallenge.rowY(TowingChallenge.BARGES-1))*.5f,.65f,width*.5f,height*.52f));
            return;
        }
        if(name.equals("canal-radio") || name.equals("canal-operator") || name.equals("canal-opening") || name.equals("canal-follow") || name.equals("canal-milestone")){
            g.tutorial.lesson=Tutorial.CHANNEL;g.tutorial.setup(g);
            for(int i=0;i<90;i++)root.step();
            if(name.equals("canal-radio"))return;
            TutorialCanalBridge b=g.tutorial.canal;ReplayInput.tap(root,b.houseX(g),b.houseY(g));
            for(int i=0;i<140;i++)root.step();
            if(name.equals("canal-operator"))return;
            Layout.Box choice=g.dialogue.choiceBox(g,0);ReplayInput.tap(root,choice.centerX(),choice.centerY());
            for(int i=0;i<1400;i++){
                root.step();
                if(name.equals("canal-opening") && g.passages.position[0]==150)return;
                if(name.equals("canal-follow") && b.escort.leading && b.escort.radioTicks==150)return;
                if(name.equals("canal-milestone") && b.escort.waiting){for(int j=0;j<90;j++)root.step();return;}
            }
            throw new IllegalStateException("Canal radio fixture not reached: "+name);
        }
        if(name.equals("seawall-corner")){
            g.tutorial.entering=false;g.tutorial.lesson=Tutorial.CHANNEL;g.tutorial.channelGate=1;
            g.tug.x=-1118;g.tug.y=437;g.tug.angle=0;
            g.layout=Layout.focused(width,height,g.tug.x,g.tug.y,2.2f,width*.52f,height*.56f);return;
        }
        int channelTicks=0;
        for(int tick=0;tick<27000;tick++) {
            int lesson=g.tutorial.lesson;
            if(lesson==Tutorial.CHANNEL)channelTicks++;
            if(name.equals("buoy-complete") && g.tutorial.driveMarker==1 && g.tutorial.buoyClearTicks[0]>0 && g.tutorial.buoyClearTicks[0]<=84
                    || name.equals("basin-entry")
                    || name.equals("canal-entry") && channelTicks==1
                    || name.equals("canal-middle") && channelTicks==700
                    || name.equals("barge-arrival") && lesson==Tutorial.HOLD
                    || name.equals("barge-push") && lesson==Tutorial.HOLD && g.pushing && g.manualSteering && Physics.touching(g.tug,g.cargo[0],5)
                    || name.equals("harbor-close") && lesson==Tutorial.STEER
                    || name.equals("barge-tow") && lesson==Tutorial.PULL
                    || name.equals("barge-bridge") && lesson==Tutorial.BRIDGE)return;
            ReplayInput.tutorial(root);root.step();
        }
        throw new IllegalStateException("Profile fixture not reached: "+name);
    }
    private static void showcase(Game root){
        Game g=root.activeGame();IslandMissions m=g.arena.islands;g.hull=100;
        if(g.arena.finished){prepare(root,"islands-race",root.layout.width,root.layout.height);return;}
        int k=m.gate(m.progress);float tx=m.gx(k)+m.legX(m.progress)*60,ty=m.gy(k)+m.legY(m.progress)*60;
        ReplayInput.throttle(root,(tx-g.tug.x)*4,(ty-g.tug.y)*4);root.step();
        Body t=g.tug;float c=(float)StrictMath.cos(t.angle),s=(float)StrictMath.sin(t.angle);
        if(g.ticks%300==100)g.splashes.contact(t,null,t.x+c*(t.half+t.radius),t.y+s*(t.half+t.radius),c*70,s*70,0,0,70);
        if(g.ticks%300==250)g.bursts.goal(t.x-s*60,t.y+c*60);
    }
    public static void replayTick(Game root) {
        Game g=root.activeGame();
        if(CONSTRUCTION.containsKey(root)){Layout camera=g.layout;root.step();g.layout=camera;return;}
        if(RECEIVERS.containsKey(root)){root.step();return;}
        if(SHOWCASE.containsKey(root)){showcase(root);return;}
        if(MARINA_TOWS.containsKey(root)){ReplayInput.throttle(root,-70,0);root.step();return;}
        if(CIRCLES.containsKey(root)){
            // Look ahead on a 110-world-unit circle; the real steering and tow solver
            // determine motion. Never reposition bodies or prescribe their angles here.
            double angle=StrictMath.atan2(g.tug.y-circleY(),g.tug.x-circleX())+.65;
            float dx=circleX()+110*(float)StrictMath.cos(angle)-g.tug.x;
            float dy=circleY()+110*(float)StrictMath.sin(angle)-g.tug.y;
            float len=Math.max(1,Physics.length(dx,dy));
            ReplayInput.throttle(root,dx/len*90,dy/len*90);
        }else if(g.tutorial!=null && g.tutorial.lesson<Tutorial.DONE)ReplayInput.tutorial(root);
        else if(g.montroseStage())ReplayInput.work(g);
        root.step();
    }
}
