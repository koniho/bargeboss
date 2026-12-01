package com.bargeboss.game;

/** Work-cycle contracts: deterministic schedules, physical routes, resource ownership and draw purity. */
public final class ConstructionNpcTest {
    private static int checks;
    private static void check(boolean value,String why){checks++;if(!value)throw new AssertionError(why);}
    public static void run(){
        ConstructionYard a=new ConstructionYard(),b=new ConstructionYard();
        check(a.world.actors.length==6,"six workers replace repeated road shuttles");
        float[] previous=new float[a.world.actors.length*3];boolean[] moving=new boolean[6],working=new boolean[6];
        for(int i=0;i<6;i++){NpcWorld.Actor actor=a.world.actors[i];previous[i*3]=actor.x;previous[i*3+1]=actor.y;previous[i*3+2]=actor.yaw;}
        for(int tick=0;tick<18000;tick++){
            a.step();b.step();
            for(int i=0;i<6;i++){
                NpcWorld.Actor actor=a.world.actors[i],other=b.world.actors[i];
                check(actor.x==other.x && actor.y==other.y && actor.yaw==other.yaw && actor.step==other.step,"repeatable fixed-step script");
                float distance=Physics.length(actor.x-previous[i*3],actor.y-previous[i*3+1]);
                check(distance<=.39f,"no route teleport or excessive travel speed");
                float turn=(float)StrictMath.atan2(StrictMath.sin(actor.yaw-previous[i*3+2]),StrictMath.cos(actor.yaw-previous[i*3+2]));
                check(Math.abs(turn)<.04f,"continuous heading through route boundaries and reverse gear");
                check(!TrainingChannel.contains(actor.x,actor.y),"NPC stays on dry land");
                for(int j=0;j<4;j++)check(actor.pose[j]==other.pose[j] && Float.isFinite(actor.pose[j]),"finite repeatable machinery channels");
                moving[i]|=distance>.01f;working[i]|=actor.task.contains("BUCKET") || actor.task.contains("BED") || actor.task.contains("TRANSFER");
                previous[i*3]=actor.x;previous[i*3+1]=actor.y;previous[i*3+2]=actor.yaw;
            }
            if(tick%30==0)for(EquipmentRig.Part part:a.parts)if(part.visible){
                float[] box=part.mesh.bounds;
                for(int j=0;j<8;j++)check(!TrainingChannel.contains(part.pointX(box[(j&1)==0?0:3],box[(j&2)==0?1:4],box[(j&4)==0?2:5]),part.pointY(box[(j&1)==0?0:3],box[(j&2)==0?1:4],box[(j&4)==0?2:5])),"whole equipment footprint stays out of water");
            }
        }
        for(int i=0;i<6;i++){check(a.world.actors[i].cycles>=4 && working[i],"each NPC completes useful work repeatedly");if(a.world.actors[i].kind!=ConstructionModels.EXCAVATOR)check(moving[i],"mobile machines travel between tasks");}
        for(int f=0;f<TrainingChannelView.FACTORY_PLACEMENTS;f++){
            int frame=TrainingChannelView.factoryCell(f);float w=FactoryArt.footprintX(frame),h=FactoryArt.footprintY(frame);
            check(!ConstructionSites.overlaps(TrainingChannelView.factoryX(f)-w,TrainingChannelView.factoryY(f)-h,w*2,h*2),"factory respects reserved work plots");
        }
        NpcScript job=new NpcScript(NpcScript.claim(0),NpcScript.waitFor("WORK",4),NpcScript.release(0),NpcScript.waitFor("CLEAR",1));
        NpcWorld jobs=new NpcWorld(new NpcWorld.Actor(1,0,0,0,0,0,0,job),new NpcWorld.Actor(2,0,0,0,0,0,0,job));
        jobs.step();check(jobs.owner(0)==1 && jobs.actors[1].ticks==0,"second worker waits for occupied bay");
        for(int i=0;i<4;i++)jobs.step();check(jobs.owner(0)==2,"released bay transfers to waiting worker");
        Game root=new Game();root.startTutorial();Game g=root.activeGame();ConstructionYard yard=g.constructionYard;
        g.mode=Game.PAUSE;int before=yard.world.ticks;g.step();check(yard.world.ticks==before,"pause freezes NPC simulation");
        g.mode=Game.PLAY;g.step();check(yard.world.ticks==before+1,"game fixed step advances NPC exactly once");
        Parity painter=new Parity();YardActivity.draw(g,painter);YardActivity.draw(g,painter);check(yard.world.ticks==before+1,"rendering never advances machinery");
        g.resetPracticeYard();check(g.constructionYard!=yard && g.constructionYard.world.ticks==0,"fresh run owns fresh script state");
        check(b.world.ticks==18000,"other game instances remain independent");
        System.out.println(checks+" scripted construction, full-cycle clearance, determinism and ownership assertions passed");
    }
    public static void main(String[] args){run();}
}
