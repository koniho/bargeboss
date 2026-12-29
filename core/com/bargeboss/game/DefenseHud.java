package com.bargeboss.game;

import static com.bargeboss.game.DefenseControls.*;
import static com.bargeboss.game.RiverDefense.*;
import static com.bargeboss.game.PilotGlass.*;

/** The blockade HUD is attached to the viewport, outside camera shake and world lighting. */
final class DefenseHud {
    private DefenseHud(){}
    private static final int WARN=0xffff846c,STEEL_INK=0xff8bdeed;

    static void draw(Game g,Painter p){
        RiverDefense d=g.defense;
        if(g.mode==Game.FINISH){finish(g,p,d);return;}
        counters(g,p,d);
        if(d.controls.guide){guide(g,p);return;}
        tray(g,p,d);
        pad(g,p,false);pad(g,p,true);
    }
    private static void pad(Game g,Painter p,boolean jet){
        float x=DefensePilot.padX(g,jet),y=DefensePilot.padY(g);
        DefensePilot pilot=g.defense.pilot;
        int ink=jet?SoftCue.CYAN:AMBER;
        boolean active=jet?pilot.firing():pilot.steering();
        float dx=jet?pilot.stickX:g.joystick.x/Joystick.TRAVEL,dy=jet?pilot.stickY:g.joystick.y/Joystick.TRAVEL;
        float cx=x+(active?dx*28:0),cy=y+(active?dy*28:0);
        p.circle(x,y,DefensePilot.PAD+1,0xe50b1525);
        if(jet && pilot.pumping)ink=WARN;
        float charge=jet?(float)pilot.pressure/DefensePilot.PRESSURE:1;
        p.material(x,y,104,0,0,104,EffectMaterial.RING,.029f,1,0xff405169);
        p.material(x,y,104,0,0,104,EffectMaterial.RING,jet?.06f:.035f,charge,SoftCue.alpha(ink,active?.98f:.71f));
        for(int i=-1;i<=1;i+=2){
            p.line(x+i*39,y,x+i*48,y,2.6f,ink);p.line(x,y+i*39,x,y+i*48,2.6f,ink);
        }
        p.circle(cx,cy,28,active?ink:0xff253a4e);
        p.material(cx,cy,56,0,0,56,EffectMaterial.RING,.024f,1,ink);
        int fg=active?NAVY:ink;
        if(jet){
            p.line(cx-12,cy-4,cx-2,cy-8,5,fg);
            for(int i=-1;i<=1;i++)p.line(cx,cy-8,cx+11,cy-8+5*i,1.8f,fg);
        }else{
            p.line(cx-8,cy-4,cx,cy-12,2.7f,fg);p.line(cx,cy-12,cx+8,cy-4,2.7f,fg);
            p.line(cx,cy-12,cx,cy-1,2.7f,fg);
        }
        Lettering.centerHeading(p,jet?(pilot.pumping?"PUMP":"JET"):"HELM",cx,cy+4,11,active?NAVY:TEXT);
    }
    private static void counters(Game g,Painter p,RiverDefense d){
        Layout.Box pause=d.controls.box(g,PAUSE);
        float left=Math.max(g.settings.developerTools?184:0,(g.layout.width-width(g))*.5f);
        float w=pause.x-left-8;
        panel(p,left,10,w,54,0xf5101c30);
        float wave=left+17,steel=left+w*.204f,parts=left+w*.353f,crew=left+w*.502f,wreck=left+w*.654f,gate=left+w*.82f;
        Lettering.heading(p,"WAVE "+(d.wave+1)+" / "+COUNT,wave,20,15,AMBER);
        String traffic=d.cleanup()?"Salvage":d.running?(d.total()-d.stopped)+" remaining":d.basin.name;
        Lettering.changingNumbers(p,traffic,wave,42,12,TEXT);
        stock(p,steel,"STEEL",""+d.steel,0);
        stock(p,parts,"PARTS",""+d.parts,1);
        stock(p,crew,"CREWS",d.crewCount()+" / "+d.docks.length,2);
        p.line(wreck-15,20,wreck-15,54,1,LINE);
        Lettering.draw(p,"SCRAP",wreck,19,11,MUTED);
        Lettering.changingNumbers(p,""+d.scrap,wreck,36,18,TEXT);
        Lettering.changingNumbers(p,d.salvage.free()+(d.salvage.free()==1?" hook":" hooks"),wreck+34,39,12,d.salvage.free()>0?AMBER:MUTED);
        int ink=d.escaped>0?WARN:TEXT;
        Lettering.draw(p,"ESCAPES",gate,20,12,ink);
        Lettering.changingNumbers(p,d.escaped+" / "+LIMIT,gate+73,20,12,ink);
        for(int i=0;i<LIMIT;i++)p.rect(gate+i*21,42,18,9,i<d.escaped?WARN:0xff45576b);
        button(p,pause.x,pause.y,pause.w,pause.h,false);
        p.rect(pause.centerX()-9,28,6,19,TEXT);p.rect(pause.centerX()+3,28,6,19,TEXT);
    }
    private static void stock(Painter p,float x,String label,String count,int index){
        p.line(x-16,20,x-16,54,1,LINE);
        if(index==0){
            p.rect(x,28,21,4,STEEL_INK);p.rect(x+8,32,5,11,STEEL_INK);p.rect(x,43,21,4,STEEL_INK);
        }else if(index==1){
            for(int k=0;k<4;k++){
                float dx=k==0?0:k==1?8:k==2?11:8,dy=k==0?11:k==1?8:k==2?0:-8;
                p.line(x+10-dx,37-dy,x+10+dx,37+dy,4,AMBER);
            }
            p.circle(x+10,37,9,AMBER);p.circle(x+10,37,4,NAVY);
        }else DefenseView.helmet(p,x+10,37,TEXT);
        Lettering.draw(p,label,x+32,19,11,MUTED);
        Lettering.changingNumbers(p,count,x+32,36,18,TEXT);
    }
    private static String cargo(int kind){return kind==0?"COILS":kind==1?"PARTS":"COAL";}
    private static String output(int type){
        return type==MILL?"+1 steel every 5.5s":type==SHOP?"+1 part every 7s":"25% shorter reloads";
    }
    private static void tray(Game g,Painter p,RiverDefense d){
        DefenseControls ui=d.controls;DefenseSalvage salv=d.salvage;
        float x=(g.layout.width-trayWidth(g))*.5f,y=top(g);
        panel(p,x,y,trayWidth(g),82,0xf5101c30);
        int[] actions=ui.actions(d);
        float span=ui.box(g,actions[0]).x-x-30;
        String title,detail;
        if(ui.transfer>=0){
            title="REASSIGN CREW";detail="Tap a free hard hat to move this crew.";
        }else if(ui.kind==BERTH){
            Battery gun=d.guns[ui.site];
            if(gun==null){
                title="DEPLOY A BARGE";detail="Jets slow ships. Mortars hit groups.";
            }else{
                title=NAMES[gun.weapon]+"  /  LEVEL "+gun.level;
                detail=gun.level<MAX_LEVEL?"Upgrade damage and range.":"Maximum damage and range.";
                if(!d.running)detail+=" Full refund on recall.";
            }
        }else if(ui.kind==CREW){
            Dock dock=d.docks[ui.site];
            title="CRANE "+(ui.site+1)+(dock.load!=null?"  /  UNLOADING":dock.staffed?"  /  READY":"  /  UNSTAFFED");
            detail=dock.load!=null?"The next lift starts when the hook returns.":"Stop a ship inside the ring to seize its cargo.";
            if(!d.craneReady(ui.site)){title="CRANE "+(ui.site+1)+" / RUINS";detail="Rebuild to recover cargo here.";}
            else if(d.structures.hp[ui.structure(d)]==1){title="CRANE "+(ui.site+1)+" / DAMAGED";detail="One more hit disables this crane.";}
        }else if(ui.kind==LOT){
            Plant plant=d.plants[ui.site];
            title=plant==null?"BUILD A FACTORY":NAMES[plant.type];
            detail=plant==null?"One of each per run.":output(plant.type)+" during waves.";
            if(plant!=null && d.structures.hp[ui.structure(d)]<DefenseDamage.FULL){
                boolean ruined=d.structures.hp[ui.structure(d)]==0;
                title+=ruined?" / RUINS":" / DAMAGED";
                detail=ruined?"Rebuild to restore production.":"One more hit stops production.";
            }
        }else if(salv.player!=null){
            title="TOW / "+cargo(salv.player.kind);detail=reward(salv.player.kind,true)+"   +1 scrap";
        }else if(salv.order!=null){
            title="WINCH / "+cargo(salv.order.kind);detail=reward(salv.order.kind,true)+"   +1 scrap";
        }else if(d.gunCount()==0){
            title="DEPLOY A BARGE";detail=d.wave==0?"Tap a blue + to place a gun.":"Choose a new blue berth.";
        }else if(d.crewCount()==0){
            title="ASSIGN YOUR FREE CREW";detail="Tap the flashing hard hat to land cargo.";
        }else if(salv.enemy!=null || salv.active() && d.priority==salv.rival){
            title=salv.enemy!=null?"ENEMY TOW":"TARGET / SALVAGER";
            detail=salv.enemy!=null?"Blast the red tug to free its load!":"Hold JET to fire within range.";
        }else if(d.running && d.priority!=null && !d.hold){
            int kind=d.priority.berth;title="TARGET / "+LOAD_NAMES[kind];detail="Capture "+reward(kind,false);
        }else if(d.running && d.hold){
            title="HOLDING FIRE";detail="Open fire at a gold check for a crane catch.";
        }else if(d.running){
            title=d.captured+" SEIZED    "+salv.recovered+" SALVAGED";
            detail=salv.free()>0?"Tap a gold hook before the enemy does.":
                    d.structures.shooter!=null?"Stop the marked ship before it fires.":
                    "Steer with HELM. Hold JET to fire.";
        }else if(d.cleanup()){
            title="BLOCKADE HELD";detail="Keep salvaging or finish the run.";
        }else{
            title=d.wave==0?"HOLD THE CALUMET":"WAVE "+d.cleared+" CLEAR / "+salv.stolen+" STOLEN";
            detail=d.wave==0?"Five escapes end the run. Hold JET to shoot.":
                    salv.free()>0?"Wrecks stay here. The enemy can take them.":
                    d.plantCount()==0?"Tap a white factory to start production.":
                    "Refit barges or move crews before launch.";
        }
        float size=Math.min(18,span/Lettering.headingWidth(title,1));
        Lettering.heading(p,title,x+17,y+17,size,AMBER);
        Lettering.draw(p,detail,x+17,y+49,Math.min(14,span/Lettering.width(detail,1)),TEXT);
        for(int action:actions)action(g,p,d,action);
        if(d.messageTicks>0){
            float w=Lettering.width(d.message,14)+40,c=g.layout.width*.5f;
            panel(p,c-w/2,y-42,w,36,0xf5101c30);
            Lettering.center(p,d.message,c,y-31,14,AMBER);
        }
    }
    private static void action(Game g,Painter p,RiverDefense d,int a){
        Layout.Box b=d.controls.box(g,a);
        boolean gold=primary(d,a);
        String text,sub="";
        int ink=buttonText(gold),info=gold?NAVY:TEXT;
        if(a==LAUNCH){text="START WAVE "+(d.wave+1);sub=MANIFEST[d.wave];}
        else if(a==FIRE_ORDER){text=d.hold?"OPEN FIRE":"HOLD FIRE";sub="Barges";}
        else if(a==CHANGE_MAP){text="SWITCH";sub=d.basin.variant==0?"Foundry Cut":"Mill Bend";}
        else if(a==TOW_IN){text="TOW IN";sub="Auto helm";}
        else if(a==CAST_OFF)text="CAST OFF";
        else if(a==CANCEL)text="CANCEL";
        else if(a==FINISH){text="FINISH";sub="Leave wrecks";}
        else if(a==REPAIR){
            int i=d.controls.structure(d),n=d.repairCost(i);
            text=n==2?"REBUILD":"REPAIR";sub=(2*n)+" steel  "+parts(n);
            if(!gold)info=WARN;
        }
        else if(a==HORN){
            text=d.horn>0?"SLOWED":"HORN";
            sub=d.cooldown>0?"Ready in "+((d.cooldown+59)/60)+"s":"Slow ships for 4s";
        }else if(a==GUIDE)text="GUIDE";
        else if(a==ASSIGN){text="ASSIGN CREW";sub="Free";}
        else if(a==MOVE)text="MOVE CREW";
        else if(a==RECALL){
            Battery gun=d.guns[d.controls.site];
            text="RECALL";sub=gun.spent(SCRAP)>0?"Full refund":"+"+gun.spent(STEEL)+" steel  +"+parts(gun.spent(PARTS));
        }else if(a==CLOSE)text="CLOSE";
        else{
            text=NAMES[a];
            if(a>=MILL && a<=POWER && d.has(a)){sub="Built";ink=info=MUTED;}
            else{
                sub=SCRAP[a]==0?cost(a):STEEL[a]+" steel  "+parts(PARTS[a]);
                if(!d.afford(a))info=WARN;
            }
        }
        button(p,b.x,b.y,b.w,b.h,gold);
        float size=Math.min(15,(b.w-16)/Lettering.headingWidth(text,1));
        boolean plant=a>=MILL && a<=POWER && !d.has(a),needScrap=a==REFIT_2 || a==POWER && !d.has(POWER);
        boolean lines=plant || needScrap;
        Lettering.centerHeading(p,text,b.centerX(),b.y+(sub.isEmpty()?22:lines?5:11),size,ink);
        if(plant && !needScrap)Lettering.center(p,output(a),b.centerX(),b.y+24,Math.min(11,(b.w-10)/Lettering.width(output(a),1)),MUTED);
        if(needScrap)Lettering.center(p,SCRAP[a]+" hull scrap",b.centerX(),b.y+24,12,d.scrap<SCRAP[a]?WARN:gold?NAVY:MUTED);
        if(!sub.isEmpty())Lettering.center(p,sub,b.centerX(),b.y+(lines?41:35),Math.min(13,(b.w-12)/Lettering.width(sub,1)),info);
    }
    private static void guide(Game g,Painter p){
        p=ScreenView.menu(g,p);
        panel(p,55,40,850,520,0xfc101c30);
        Lettering.heading(p,"CALUMET  /  "+g.defense.basin.name,90,64,24,AMBER);
        Lettering.draw(p,"Hold five waves. Five loaded ships past the red line break your blockade.",90,105,15,TEXT);
        for(int i=0;i<5;i++){
            float y=148+i*57;
            p.line(90,y-11,870,y-11,1,LINE);
            if(i==0){p.rect(92,y+14,20,4,STEEL_INK);p.rect(100,y+6,4,20,STEEL_INK);}
            else if(i==1)PilotGlass.chevron(p,102,y+16,1,STEEL_INK);
            else if(i==2)DefenseView.hook(p,102,y+16,AMBER);
            else if(i==3)PilotGlass.chevron(p,102,y+16,-1,WARN);
            else DefenseView.factory(p,102,y+16,TEXT);
            String title=i==0?"SET THE TRAP":i==1?"PILOT YOUR FIRE BARGE":i==2?"WINCH AND TOW":
                    i==3?"FIGHT FOR WRECKS":"PROTECT YOUR YARD";
            String detail=i==0?"Place guns at blue + signs. Staff a crane to seize one load at a time in its ring. Other ships sink.":
                    i==1?"Drag HELM or tap water. Hold JET to fire, drag to aim. Release to refill. Tap a ship to focus your guns.":
                    i==2?"Tap a gold hook. Pull it into a crew ring or tap TOW IN. Earn extra cargo and scrap for power and refits.":
                    i==3?"Wrecks last across waves. Sink red tugs to free their tow. Stolen cargo pays for enemy shells.":
                    "Build on white pads. Stop ships with red sights before they fire. Tap damaged factories or crews to repair.";
            Lettering.heading(p,title,135,y,14,AMBER);
            Lettering.draw(p,detail,135,y+23,Math.min(14,733/Lettering.width(detail,1)),TEXT);
        }
        ScreenView.button(g,p,342,440,276,60,"GOT IT",true);
    }
    private static void finish(Game g,Painter p,RiverDefense d){
        p=ScreenView.menu(g,p);
        panel(p,38,74,884,464,0xfa101c30);
        Lettering.heading(p,"CALUMET  /  "+d.basin.name,78,104,16,TEXT);
        Lettering.heading(p,d.won()?"BLOCKADE HELD":"BLOCKADE BROKEN",78,148,34,d.won()?AMBER:WARN);
        Lettering.draw(p,d.won()?"The last convoy has cleared the basin.":"Five loaded ships slipped past the red line.",78,207,17,TEXT);
        p.line(78,248,880,248,1,LINE);
        for(int i=0;i<6;i++){
            float x=78+i*136;
            String label=i==0?"WAVES HELD":i==1?"SEIZED":i==2?"SUNK":i==3?"SALVAGED":i==4?"STOLEN":"ESCAPED";
            String value=i==0?d.cleared+" / "+COUNT:i==1?""+d.captured:i==2?""+d.sunk:i==3?""+d.salvage.recovered:i==4?""+d.salvage.stolen:""+d.escaped;
            Lettering.draw(p,label,x,269,12,MUTED);
            Lettering.heading(p,value,x,301,26,i==5 && d.failed()?WARN:TEXT);
        }
        p.line(78,355,880,355,1,LINE);
        Lettering.heading(p,d.earnedSteel+" STEEL     "+d.earnedParts+" PARTS     "+d.plantCount()+(d.plantCount()==1?" FACTORY":" FACTORIES"),78,385,15,AMBER);
        Lettering.heading(p,"SCORE "+g.score,654,385,15,TEXT);
        ScreenView.button(g,p,Layout.FINISH_CHALLENGES,"BACK TO TITLE",false);
        ScreenView.button(g,p,Layout.AGAIN,"REPLAY",true);
    }
}
