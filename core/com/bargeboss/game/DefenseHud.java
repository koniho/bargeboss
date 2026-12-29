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
        tray(g,p,d);
        if(d.controls.guide)guide(g,p);
    }
    private static void counters(Game g,Painter p,RiverDefense d){
        Layout.Box pause=d.controls.box(g,PAUSE);
        float left=Math.max(g.settings.developerTools?184:0,(g.layout.width-width(g))*.5f);
        float w=pause.x-left-8;
        panel(p,left,10,w,54,0xf5101c30);
        float wave=left+17,steel=left+w*.23f,parts=left+w*.42f,crew=left+w*.61f,gate=left+w*.80f;
        Lettering.heading(p,"WAVE "+(d.wave+1)+" / "+COUNT,wave,20,15,AMBER);
        String traffic=d.running?(d.total()-d.stopped)+" remaining":d.total()+" incoming";
        Lettering.changingNumbers(p,traffic,wave,42,12,TEXT);
        stock(p,steel,"STEEL",""+d.steel,0);
        stock(p,parts,"PARTS",""+d.parts,1);
        stock(p,crew,"CREWS",d.crewCount()+" / "+d.docks.length,2);
        int ink=d.escaped>0?WARN:TEXT;
        Lettering.draw(p,"ESCAPES",gate,20,12,ink);
        Lettering.changingNumbers(p,d.escaped+" / "+LIMIT,gate+75,20,12,ink);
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
    private static String output(int type){
        return type==MILL?"+1 steel every 5.5s":type==SHOP?"+1 part every 7s":"25% shorter reloads";
    }
    private static void tray(Game g,Painter p,RiverDefense d){
        DefenseControls ui=d.controls;
        if(ui.guide)return;
        float x=(g.layout.width-width(g))*.5f,y=top(g);
        panel(p,x,y,width(g),82,0xf5101c30);
        int[] actions=ui.actions(d);
        float span=ui.box(g,actions[0]).x-x-34;
        String title,detail;
        if(ui.transfer>=0){
            title="REASSIGN CREW";detail="Tap a gold hard hat to move this crew for free.";
        }else if(ui.kind==BERTH){
            Battery gun=d.guns[ui.site];
            if(gun==null){
                title="DEPLOY A BARGE";
                detail="Jets slow one ship. Mortars hit groups at longer range.";
            }else{
                title=NAMES[gun.weapon]+"  /  LEVEL "+gun.level;
                detail=gun.level<MAX_LEVEL?"Upgrade damage and range.":"At maximum damage and range.";
                if(!d.running)detail+=" Recall for a full refund.";
            }
        }else if(ui.kind==CREW){
            Dock dock=d.docks[ui.site];
            title="CRANE "+(ui.site+1)+(dock.load!=null?"  /  UNLOADING":dock.staffed?"  /  READY":"  /  UNSTAFFED");
            detail=dock.load!=null?"This crew can take another load after the hook returns.":
                    "A crew captures one load at a time inside the gold ring.";
        }else if(ui.kind==LOT){
            Plant plant=d.plants[ui.site];
            title=plant==null?"BUILD A FACTORY":NAMES[plant.type];
            detail=plant==null?"Make steel, parts or shorten reloads.":output(plant.type)+" during waves.";
        }else if(d.gunCount()==0){
            title="DEPLOY A BARGE";
            detail=d.wave==0?"Tap a blue + on the river. Try the flashing berth first.":"Choose a new blue berth to redeploy.";
        }else if(d.crewCount()==0){
            title="ASSIGN YOUR FREE CREW";
            detail="Tap a gold hard hat near your barge to capture cargo.";
        }else if(d.running && d.priority!=null && !d.hold){
            int kind=d.priority.berth;
            title="TARGET   /   "+LOAD_NAMES[kind];
            detail="Capture "+reward(kind)+". Tap again to release.";
        }else if(d.running && d.hold){
            title="HOLDING FIRE";
            detail="Resume when a gold check marks a catch.";
        }else if(d.running){
            title=d.stopped==d.total()?"CLEARING THE CHANNEL":d.captured+" CAPTURED    "+d.sunk+" SUNK";
            detail="Tap to target. Gold checks mean a crane is ready.";
        }else{
            title=d.wave==0?"HOLD THE CALUMET":"WAVE "+d.cleared+" CLEAR    /    "+d.captured+" CAPTURED";
            detail=d.wave==0?"Stop five waves. Five ships past the red line end the run.":
                    d.plantCount()==0?"Tap a white factory icon to put captured materials to work.":
                    "Upgrade your barges or move crews before the next convoy.";
        }
        float size=Math.min(18,span/Lettering.headingWidth(title,1));
        Lettering.heading(p,title,x+20,y+17,size,AMBER);
        Lettering.draw(p,detail,x+20,y+49,Math.min(14,span/Lettering.width(detail,1)),TEXT);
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
        else if(a==FIRE_ORDER)text=d.hold?"OPEN FIRE":"HOLD FIRE";
        else if(a==HORN){
            text=d.horn>0?"HORN ACTIVE":"TUG HORN";
            sub=d.cooldown>0?"Ready in "+((d.cooldown+59)/60)+"s":"Slow ships for 4s";
        }else if(a==GUIDE)text="GUIDE";
        else if(a==ASSIGN){text="ASSIGN CREW";sub="Free";}
        else if(a==MOVE)text="MOVE CREW";
        else if(a==RECALL){
            Battery gun=d.guns[d.controls.site];
            text="RECALL";sub="+"+gun.spent(STEEL)+" steel  +"+parts(gun.spent(PARTS));
        }else if(a==CLOSE)text="CLOSE";
        else{
            text=NAMES[a];
            if(a>=MILL && a<=POWER && d.has(a)){sub="Built";ink=info=MUTED;}
            else{
                sub=cost(a);
                if(!d.afford(a))info=WARN;
            }
        }
        button(p,b.x,b.y,b.w,b.h,gold);
        float size=Math.min(15,(b.w-16)/Lettering.headingWidth(text,1));
        boolean plant=a>=MILL && a<=POWER && !d.has(a);
        Lettering.centerHeading(p,text,b.centerX(),b.y+(sub.isEmpty()?22:plant?5:11),size,ink);
        if(plant)Lettering.center(p,output(a),b.centerX(),b.y+24,11,MUTED);
        if(!sub.isEmpty())Lettering.center(p,sub,b.centerX(),b.y+(plant?41:35),Math.min(13,(b.w-12)/Lettering.width(sub,1)),info);
    }
    private static void guide(Game g,Painter p){
        p=ScreenView.menu(g,p);
        panel(p,80,64,800,472,0xfc101c30);
        Lettering.heading(p,"CALUMET RIVER DEFENSE",118,95,25,AMBER);
        Lettering.draw(p,"Hold five waves. You lose if five loaded ships cross the red line.",118,137,15,TEXT);
        for(int i=0;i<4;i++){
            float y=182+i*64;
            p.line(118,y-12,842,y-12,1,LINE);
            if(i==0){p.rect(120,y+16,20,4,STEEL_INK);p.rect(128,y+8,4,20,STEEL_INK);}
            else if(i==1)DefenseView.helmet(p,130,y+18,AMBER);
            else if(i==2)DefenseView.factory(p,130,y+18,TEXT);
            else PilotGlass.chevron(p,130,y+18,-1,WARN);
            String title=i==0?"MOOR BARGES AT BLUE BERTHS":i==1?"POST CREWS AT CRANES":
                    i==2?"BUILD FACTORIES FOR 100 POINTS EACH PER WAVE":"CONTROL THE CONVOY";
            String detail=i==0?"Jets slow ships. Mortars hit groups. Tap a barge to upgrade it or recall it between waves.":
                    i==1?"Stop ships with a gold check for steel and parts. Other ships sink for just 1 steel.":
                    i==2?"Mills make steel. Workshops make parts. Power cuts reload time by 25%. Build one of each.":
                    "Tap a ship to focus fire. Hold fire to wait for a crane. The tug horn slows both lanes.";
            Lettering.heading(p,title,162,y,14,AMBER);
            Lettering.draw(p,detail,162,y+24,Math.min(14,675/Lettering.width(detail,1)),TEXT);
        }
        ScreenView.button(g,p,342,440,276,60,"GOT IT",true);
    }
    private static void finish(Game g,Painter p,RiverDefense d){
        p=ScreenView.menu(g,p);
        panel(p,38,74,884,464,0xfa101c30);
        Lettering.heading(p,"CALUMET  /  RIVER DEFENSE",78,104,16,TEXT);
        Lettering.heading(p,d.won()?"BLOCKADE HELD":"BLOCKADE BROKEN",78,148,34,d.won()?AMBER:WARN);
        Lettering.draw(p,d.won()?"The last convoy has cleared the basin.":"Five loaded ships slipped past the red line.",78,207,17,TEXT);
        p.line(78,248,880,248,1,LINE);
        for(int i=0;i<4;i++){
            float x=78+i*204;
            String label=i==0?"WAVES HELD":i==1?"CAPTURED":i==2?"SUNK":"ESCAPED";
            String value=i==0?d.cleared+" / "+COUNT:i==1?""+d.captured:i==2?""+d.sunk:""+d.escaped;
            Lettering.draw(p,label,x,269,14,MUTED);
            Lettering.heading(p,value,x,301,26,i==3 && d.failed()?WARN:TEXT);
        }
        p.line(78,355,880,355,1,LINE);
        Lettering.heading(p,d.earnedSteel+" STEEL     "+d.earnedParts+" PARTS     "+d.plantCount()+(d.plantCount()==1?" FACTORY":" FACTORIES"),78,385,15,AMBER);
        Lettering.heading(p,"SCORE "+g.score,654,385,15,TEXT);
        ScreenView.button(g,p,Layout.FINISH_CHALLENGES,"BACK TO TITLE",false);
        ScreenView.button(g,p,Layout.AGAIN,"REPLAY",true);
    }
}
