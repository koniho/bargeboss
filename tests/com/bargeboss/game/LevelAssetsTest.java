package com.bargeboss.game;

/** Preparation covers future deliveries/effects without requesting unrelated cargo. */
final class LevelAssetsTest {
    private static int checks;
    private static void check(boolean value,String message){checks++;if(!value)throw new AssertionError(message);}
    private static boolean includes(LevelAssets.Plan plan,int atlas){for(int id:plan.rotationAtlases())if(id==atlas)return true;return false;}
    static void run() {
        Game defense=new Game();
        ReplayInput.tap(defense,Layout.DEFENSE);
        LevelAssets.Plan run=LevelAssets.upcoming(defense);
        for(int atlas:new int[]{SpriteAtlas.TEACHER_TUG,SpriteAtlas.BARGE,SpriteAtlas.STEEL,
                SpriteAtlas.BULK,SpriteAtlas.CONTAINER,SpriteAtlas.FIRE_BARGE,SpriteAtlas.FIREWORKS})
            check(includes(run,atlas),"River Defense prepares every load and weapon");
        boolean factory=false;for(int atlas:run.sceneryAtlases())factory|=atlas==SpriteAtlas.FACTORY;
        check(!factory && run.sceneryAtlases().length==0 && run==LevelAssets.upcoming(defense.activeGame()),"Defense scenery uses only live geometry");
        LevelAssets.Plan tutorial=LevelAssets.tutorial();
        check(tutorial.rotationFrames()==2720 && includes(tutorial,SpriteAtlas.TEACHER_TUG),"Tutorial prepares cargo, teacher livery and both complete equipment families");
        check(!includes(tutorial,SpriteAtlas.STEEL) && !includes(tutorial,SpriteAtlas.CONTAINER),"Tutorial excludes unused cargo");
        check(!includes(tutorial,SurfaceLightArt.forSource(SpriteAtlas.STEEL)),"Unused cargo effects excluded too");
        for(int id=0;id<Challenges.COUNT;id++) {
            if(Challenges.retired(id))continue;
            LevelAssets.Plan plan=LevelAssets.challenge(id);
            int[] scenery=plan.sceneryAtlases(),preparation=plan.preparationAtlases();
            boolean marina=Challenges.kind(id)==Challenges.MONTROSE || Challenges.kind(id)==Challenges.ISLAND_TAG;
            check(scenery.length==(marina?13:0),"Level prepares its permanent scenery family");
            int baseCount=plan.rotationAtlases().length+scenery.length+PlayerPortrait.COUNT+4+(HarborMasters.newPortrait(HarborMasters.atlas(id))?1:0);
            check(preparation.length>=baseCount && preparation.length<=baseCount+DialogueScript.SPEAKERS.length,"Complete preparation includes world art, captains and bounded authored portraits");
            String location=DialogueBook.LOCATIONS[Challenges.locationIndex(id)];
            for(int i=baseCount-4;i<preparation.length-4;i++)check(DialogueBook.requiredPortrait(preparation[i],location),"Only enabled location dialogue adds portrait assets");
            for(DialogueBook.Speaker actor:DialogueScript.SPEAKERS)if(DialogueBook.requiredPortrait(actor.atlas,location)){boolean found=false;for(int atlas:preparation)if(atlas==actor.atlas)found=true;check(found,"Authored speaker is prepared before its event");}
            for(int c=0;c<PlayerPortrait.COUNT;c++)check(preparation[plan.rotationAtlases().length+scenery.length+c]==SpriteAtlas.WHITNEY_PORTRAIT+c,"Every stage prepares the always-visible captain portraits");
            check(preparation[preparation.length-4]==SpriteAtlas.FLAME,"Every stage prepares shared flames for burning vessels");
            check(preparation[preparation.length-3]==SpriteAtlas.FOAM,"Cyclic foam is prepared before active draws");
            for(int receiver:scenery){int atlas=SpotlightArt.source(receiver);check(marina?((Challenges.kind(id)==Challenges.ISLAND_TAG && (atlas==SpriteAtlas.ISLAND_GROUND||atlas==SpriteAtlas.ISLAND_WOODLAND))||atlas==SpriteAtlas.POLICE_PORTRAIT||atlas==SpriteAtlas.POLICE_SHADOW||atlas==SpriteAtlas.RACING_SHADOW||atlas==SpriteAtlas.CHAS_PORTRAIT||atlas==SpriteAtlas.ALEX_PORTRAIT||atlas==SpriteAtlas.GAVIN_PORTRAIT||atlas==SpriteAtlas.MOORED_BIMINI||atlas==SpriteAtlas.MARINA||atlas==SpriteAtlas.MOORED_BOATS||atlas==SpriteAtlas.MOORED_NORMALS||atlas==SpriteAtlas.STATIC_HARBOR):atlas==SpriteAtlas.SHORE_BOLLARDS||atlas==SpriteAtlas.SHORE_LOADING||atlas==SpriteAtlas.SHORE_TRUCKS||atlas==SpriteAtlas.STEELWORKS||atlas==SpriteAtlas.FACTORY,"Scenery stays level-specific");}
            Game game=new Game();game.challengeId=id;game.reset();
            check(LevelAssets.upcoming(game)==LevelAssets.challenge(id==Challenges.ISLAND_TAG?Challenges.ISLAND_BRAWL:Challenges.kind(id)==Challenges.ISLAND_TAG?id:Challenges.stageEntry(id)),"Gameplay manifest matches selected level");
            game.mode=Game.CHALLENGES;
            check(LevelAssets.upcoming(game)==LevelAssets.menu(),"Menu keeps stable title assets across selections");
            if(id==Challenges.RAFT_RESCUE || id==Challenges.SWIMMER_RESCUE){
                check(includes(plan,SpriteAtlas.TUG) && includes(plan,SpriteAtlas.YACHT),"Rescue retains yacht rotations from earlier job");
                if(id==Challenges.SWIMMER_RESCUE)check(java.util.Arrays.stream(preparation).noneMatch(a -> a==SpriteAtlas.SWIMMERS),"3D swimmers need no legacy atlas");
                continue;
            }
            if(id==Challenges.ISLAND_BRAWL){
                for(int atlas:new int[]{SpriteAtlas.TUG,SpriteAtlas.TEACHER_TUG,SpriteAtlas.BARGE,SpriteAtlas.STEEL,SpriteAtlas.BULK,SpriteAtlas.CONTAINER,SpriteAtlas.FIREWORKS,SpriteAtlas.FIRE_BARGE})check(includes(plan,atlas),"Barge Brawl prepares rival tugs, every cargo family and both equipment decks: "+atlas);
                continue;
            }
            if(Challenges.kind(id)==Challenges.ISLAND_TAG){check(includes(plan,SpriteAtlas.TUG) && !includes(plan,SpriteAtlas.BULK),"Thousand Islands prepares the tug and the marina boat sprites, no cargo");continue;}
            if(Challenges.kind(id)==Challenges.MONTROSE){
                check(plan.rotationFrames()==2336,"Montrose prepares complete tug, yacht and fireworks-deck families");
                check(includes(plan,SpriteAtlas.YACHT) && includes(plan,SpriteAtlas.YACHT_GOLD) && includes(plan,SpriteAtlas.YACHT_MINT) && includes(plan,ShadowArt.forSource(SpriteAtlas.YACHT)) && includes(plan,SurfaceLightArt.forSource(SpriteAtlas.YACHT)),"Yacht hull and every effect prepared");
                check(includes(plan,SpriteAtlas.BARGE) && !includes(plan,SpriteAtlas.BULK),"Marina prepares rescue hull but excludes industrial cargo");continue;
            }
            check(includes(plan,SpriteAtlas.TUG) && includes(plan,SpriteAtlas.BARGE),"Player, feeder and empty hulls prepared");
            check(includes(plan,SpriteAtlas.TUG_GOLD) && includes(plan,SpriteAtlas.BARGE_GOLD) && includes(plan,SpriteAtlas.BARGE_MINT),"Glow states prepared");
            check(includes(plan,ShadowArt.forSource(SpriteAtlas.TUG)) && includes(plan,ShadowArt.forSource(SpriteAtlas.BARGE)),"Both shadow styles prepared");
            for(int delivery=0;delivery<Challenges.quota(id);delivery++) {
                int berth=Challenges.feedBerth(id,delivery),atlas=berth==0?SpriteAtlas.STEEL:berth==2?SpriteAtlas.BULK:SpriteAtlas.CONTAINER;
                check(includes(plan,atlas) && includes(plan,SurfaceLightArt.forSource(atlas)),"Future cargo and every lighting direction included");
            }
            for(int a:plan.rotationAtlases()) {
                check(SpriteAtlas.rotationAtlas(a),"Preparation contains only directional families");
                check(SpriteAtlas.count(a)%32==0,"Complete 32-heading sets, not adjacent headings");
            }
            game.startTutorial();check(LevelAssets.upcoming(game)==tutorial,"Practice has its own manifest");
            game.activeGame().tutorial.lesson=Tutorial.TRAIN;
            check(LevelAssets.upcoming(game)==tutorial,"Later train lesson retains the complete tutorial manifest");
        }
        check(LevelAssets.challenge(0).rotationFrames()==2080 && LevelAssets.challenge(2).rotationFrames()==2080,"Calumet prepares cargo for every contiguous job");
        check(LevelAssets.challenge(1).rotationFrames()==2080 && LevelAssets.challenge(3).rotationFrames()==2080,"Ordering levels include all three cargo kinds");
        int[] copy=tutorial.rotationAtlases();copy[0]=999;
        check(!includes(tutorial,999),"Callers cannot mutate manifest");
        check(SpriteAtlas.rotationAtlases(SpriteAtlas.TUG,SpriteAtlas.TUG).length==8,"Duplicate sources expand once");
        check(SpriteAtlas.rotationAtlases(new int[0]).length==0,"Empty plan supported");
        StaticLayer[] resident=LevelAssets.challenge(Challenges.MONTROSE).residentLayers();
        check(resident.length==2,"Marina declares its pool and halo kernels");
        long bytes=0;
        for(StaticLayer layer:resident){check(layer.backgroundSafe(),"Resident kernels are immutable worker inputs");for(int density:new int[]{2,3})bytes+=(long)layer.width()*(long)layer.height()*density*density*4;}
        check(bytes==402688,"Both kernel density families remain below 400 KiB");
        resident[0]=null;
        check(LevelAssets.challenge(Challenges.MONTROSE).residentLayers()[0]!=null,"Resident manifest is defensively copied");
        check(LevelAssets.tutorial().residentLayers().length==1 && LevelAssets.tutorial().residentLayers()[0]==SteamPuff.LAYER,"Non-marina stages release marina residency");
        System.out.println(checks+" upcoming-level asset, future cargo, rotation/effect and manifest isolation assertions passed");
    }
}
