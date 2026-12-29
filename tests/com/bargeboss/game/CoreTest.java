package com.bargeboss.game;

public final class CoreTest {
    /** Strict gameplay replay hash, and the advisory draw-command hash (see Parity). */
    static final String STATE_BASELINE="state=bec08c57:2:1350",DRAW_BASELINE="d761f496";
    private static int assertions;
    private static void check(boolean condition,String message) {
        assertions++; if(!condition) throw new AssertionError(message);
    }
    private static Game playing() { Game g=new Game(); ReplayInput.controlFixture(g); return g; }
    private static void steps(Game g,int n) { for(int i=0;i<n;i++) g.step(); }
    private static void tap(Game g,Layout.Box box) { ReplayInput.tap(g,box); }
    public static void main(String[] args) {
        TypographyTest.run();
        ArcadeRoutingTest.run();
        LutLightingTest.run();
        TrafficLightsTest.run();
        ChangingNumberTextTest.run();
        LocationCatalogTest.run();
        LocationVoyageTest.run();
        HarborPolygonGeometryTest.run();
        SurveyedLocationTest.run();
        OverviewMapTest.run();
        GeographicShoreLightTest.run();
        PolygonClipFastTest.run();
        SceneDetailTest.run();WaveDistanceTest.run();
        RenderExclusionsTest.run();
        PinchZoomTest.run();
        CameraCoverageTest.run();
        EngineAudioTest.run();
        AudioSettingsTest.run();
        AmbienceAudioTest.run();
        MenuFeedbackTest.run();TugSelectionTest.run();TitleHandoffTest.run();
        SoundEffectsTest.run();
        FireAudioVisualTest.run();
        FlameArtTest.run();
        FireArtTest.run();
        ShoreReactionTest.run();
        InstructorRadioTest.run();
        DockCraneTest.run();
        CargoTransferTest.run();
        Game g=ReplayInput.veteran(new Game()); tap(g,Layout.START); check(g.mode==Game.PLAY,"start button");

        g.resetPracticeYard(); ReplayInput.throttle(g,0,-100); steps(g,60);
        check(g.navigating && g.tug.y<650,"drag drives tug in finger direction");
        g.background(); int ticks=g.ticks; g.advance(1); check(g.ticks==ticks,"background freezes shift");
        check(!g.pointer && !g.pushing,"background cancels gesture"); tap(g,Layout.RESUME); check(g.mode==Game.PLAY,"resume button");
        ticks=g.ticks; tap(g,Layout.HELP); check(g.mode==Game.PLAY,"mission HUD has no help button"); g.mode=Game.HELP;
        g.advance(.1); check(g.ticks==ticks,"help freezes shift"); tap(g,Layout.START);
        check(g.mode==Game.PLAY && g.ticks==ticks,"help resumes existing shift without reset");
        g=playing(); g.down(g.cargo[0].x,g.cargo[0].y); steps(g,11); check(!g.pushing,"hold threshold avoids accidental push");
        steps(g,1); check(g.pushing,"hold engages"); g.cancel(); check(!g.pushing && !g.pointer,"cancel releases push");
        g.down(g.cargo[0].x,g.cargo[0].y); g.down(100,100);
        check(g.downX==g.cargo[0].x,"second pointer cannot replace owned gesture"); g.cancel();
        Game coast=playing(), drag=playing();
        coast.down(coast.cargo[0].x,coast.cargo[0].y); drag.down(drag.cargo[0].x,drag.cargo[0].y);
        drag.move(drag.cargo[0].x,drag.cargo[0].y-120); steps(coast,150); steps(drag,150);
        check(Physics.length(coast.tug.x-drag.tug.x,coast.tug.y-drag.tug.y)>15,"drag overrides assisted direction");
        g=playing(); g.tug.x=300;g.tug.y=560;g.tug.angle=0;g.tug.vx=60;
        ReplayInput.throttle(g,-90,0);steps(g,25);
        check(g.reversing && g.tug.vx<20,"astern thrust slows forward motion");
        g=playing(); for(int i=0;i<1200;i++) { ReplayInput.work(g); g.step(); }
        check(g.delivered>=1,"assisted first delivery within 20 seconds: tug="+g.tug.x+","+g.tug.y+" cargo="+g.cargo[0].x+","+g.cargo[0].y);
        check(g.score>0,"delivery scores"); int score=g.score; steps(g,10); check(g.score==score,"delivery scores only once");
        g=playing(); Body b=g.cargo[0]; b.x=g.dockX(1); b.y=g.dockY(1);
        check(!g.inDock(b),"wrong berth does not accept cargo"); b.x=g.dockX(2); b.y=g.dockY(2);
        check(g.inDock(b),"whole hull fits correct berth"); b.x+=40; check(!g.inDock(b),"center alone insufficient for delivery");
        g=playing(); b=g.cargo[0]; b.x=g.dockX(2); b.y=g.dockY(2); b.vx=60; steps(g,1);
        check(b.dockTime==0,"must slow down to moor");
        Body a=new Body(0,-1,300,500,0), c=new Body(1,0,342,500,0); a.vx=70;
        float momentum=a.vx*a.mass+c.vx*c.mass; Physics.collide(a,c);
        check(c.vx>0,"physical collision transfers motion");
        check(Math.abs(a.vx*a.mass+c.vx*c.mass-momentum)<.001,"collision conserves linear momentum");
        g=playing(); steps(g,Game.SHIFT_TICKS); check(g.mode==Game.PLAY,"goals have no overall deadline");
        check(g.lost==0,"waiting cargo never expires"); g.reset(); check(g.lost==0 && g.ticks==0 && g.hull==100,"restart clears state");
        g.down(300,700); g.move(360,700); g.cancel(); check(!g.pointer,"cancelled drag cannot stick");
        Viewport v=new Viewport(1200,1000); check(Math.abs(v.worldX(v.x+300*v.scale)-300)<.001,"letterboxed coordinate mapping");
        g=playing(); g.down(-3000,500); check(!g.pointer,"letterbox tap ignored");
        g=playing(); g.tug.x=415; g.tug.y=500; g.tug.vx=100; steps(g,1); check(g.hull<100 && g.hull==100-g.lastHit && g.lastHit>=HullDamage.percent(78,HullDamage.TUG_HP),"hard bank collision damages hull once");int afterHit=g.hull;
        steps(g,1); check(g.hull==afterHit,"impact cooldown avoids multiple charges");
        g=playing(); g.ticks=1200; steps(g,1);
        check(!g.trafficActive(),"berth puzzles retain clear navigation rather than unrelated crossing traffic");
        Game low=playing(), high=playing(); ReplayInput.throttle(low,0,-100);
        ReplayInput.throttle(high,0,-100);
        for(int i=0;i<300;i++) low.advance(1.0/30); for(int i=0;i<1440;i++) high.advance(1.0/144);
        check(low.ticks==high.ticks && low.tug.x==high.tug.x && low.tug.y==high.tug.y && low.tug.heave==high.tug.heave && low.tug.engineLoad==high.tug.engineLoad && low.water.emitted==high.water.emitted && low.layout.camera.zoom==high.layout.camera.zoom && low.layout.camera.worldTop==high.layout.camera.worldTop && low.layout.camera.worldRight==high.layout.camera.worldRight,"30 and 144 Hz identical physics, exhaust load and water state");
        g=playing(); g.advance(Double.NaN); check(g.ticks==0,"invalid frame delta ignored");
        g.advance(10); check(g.ticks==15,"long stall has bounded catch-up");
        // A bounded player exercises arrivals and the introductory berth using the public touch contract.
        g=new Game(); g.resetPracticeYard();
        for(int i=0;i<Game.SHIFT_TICKS && g.mode==Game.PLAY;i++) {
            ReplayInput.work(g);
            g.step();
            check(Float.isFinite(g.tug.x) && Float.isFinite(g.tug.y),"finite tug state");
            check(g.tug.x>=Physics.LEFT && g.tug.x<=Physics.RIGHT && g.tug.y>=Physics.TOP && g.tug.y<=Physics.BOTTOM,"tug remains navigable");
        }
        check(g.delivered>=Game.QUOTA,"bounded drag/rope player can meet quota: "+g.delivered+" delivered, "+g.lost+" expired, hull "+g.hull+", ticks "+g.ticks);
        float tx=g.tug.x, ty=g.tug.y; ticks=g.ticks; score=g.score;
        Renderer.draw(g,new Parity()); Renderer.draw(g,new Parity());
        check(g.tug.x==tx && g.tug.y==ty && g.ticks==ticks && g.score==score,"rendering cannot advance or mutate game");
        MooringAccessTest.run();
        SlipMooringTest.run();
        ControlsTest.run();
        JoystickTest.run();
        DriveDirectionTest.run();
        JoystickReverseTest.run();
        HelmPracticeTest.run();
        ReverseTutorialTest.run();
        NavigationPracticeTest.run();
        TutorialEntranceTest.run();
        CanalRadioTest.run();
        CanalLeadTest.run();LessonCoachingTest.run();
        TutorialEscortTest.run();
        BuoyOrbitTest.run();
        BuoyArtTest.run();
        BuoyPhysicsTest.run();
        MontroseBuoyContactTest.run();
        CollisionSplashTest.run();
        NavigationLightsTest.run();
        TutorialHoldTest.run();
        ChannelTest.run();
        ContinuousTutorialTest.run();
        LassoFeedbackTest.run();
        BridgeModelTest.run();
        LocationBridgeTest.run();
        TowTest.run();
        TowTrainTest.run();
        TutorialTowCourseTest.run();
        TutorialTowBridgesTest.run();TutorialEquipmentTimingTest.run();BargeAbilitiesTest.run();
        AbilityPanelTest.run();HoseImpactTest.run();HullDamageTest.run();HarborTrafficTest.run();MontroseJobsTest.run();IslandArenaTest.run();HudConsistencyTest.run();TugDeathTest.run();MontroseTransitTest.run();PracticeMooringTest.run();WeatherCoverageTest.run();InstructorIdleWakeTest.run();
        FireworksLessonTest.run();
        FireWashTest.run();
        FireRescueRadioTest.run();
        TowReleaseTest.run();
        CargoGestureTest.run();TowPriorityTest.run();
        ThrottleTest.run();
        MooringEngineTest.run();
        VesselSmokeTest.run();
        SceneCueTest.run();
        ShoreOcclusionTest.run();
        VesselWaterlineTest.run();
        WaterFoamTest.run();
        WaterCausticsTest.run();
        ShorelineRefinementTest.run();
        SurfaceMaterialTest.run();
        FoamBatchTest.run();
        SceneLightingTest.run();LightingProfileTest.run();WorldGradeTest.run();
        WaterEnergyBoundsTest.run();WaterClipTest.run();SeaWaveZoomTest.run();WeatherTest.run();
        UnionClipTest.run();
        ShorelineMaterialTest.run();
        ShorelineViewTest.run();
        RopeMaterialTest.run();
        BuildingFadeAnimationTest.run();
        AnimationTest.run();
        TitleLayoutTest.run();
        FrameGateTest.run();
        SpriteGradeTest.run();
        VesselLightingTest.run();
        SurfaceLightingTest.run();
        LevelAssetsTest.run();
        TravelLiftTest.run();TravelLiftCycleTest.run();HauloutCaptureTest.run();DockLineCrewTest.run();SpotlightTest.run();SpotlightWaterTest.run();MontroseHauloutTest.run();MontroseTest.run();
        MontroseRescueTest.run();MontroseCrewTest.run();ChasRadioTest.run();PushFeedbackTest.run();StageWeatherTest.run();WaterFlowTest.run();RacingBoatTest.run();
        SwimmerModelTest.run();
        MarinaReceiverTest.run();SceneryReceiverTest.run();
        DeveloperPanelTest.run();
        MontroseGeometryTest.run();
        MontroseShoreTest.run();
        MontroseBoatHoistTest.run();
        MontroseEntranceShoreTest.run();
        MontroseWaterIndexTest.run();
        MontroseBeachTest.run();
        RiverDefenseTest.run();
        DefenseSalvageTest.run();
        IslandMissionsTest.run();BargeBrawlTest.run();FlotsamSweepTest.run();WaterUnificationTest.run();IslandSceneryTest.run();EffectsStyleTest.run();
        MontroseBeaconTest.run();
        CalumetMapTest.run();
        IndianaHarborTest.run();
        ChicagoRiverTest.run();ChicagoTrafficTest.run();
        LevelContractTest.run();
        MarinaArtTest.run();
        MarinaLayerPreparationTest.run();
        MarinaPedestalsTest.run();
        VesselNavigationLightsTest.run();
        VesselHighlightTest.run();
        RotationTest.run();
        WatercraftPoseTest.run();
        TugAtlasTest.run();
        BargeAtlasTest.run();
        CargoDepthTest.run();
        ResponsiveTest.run();
        CareerTest.run();
        CaptainTest.run();
        DisplayPolicyTest.run();
        PlayerTransmissionTest.run();
        DialogueLifecycleTest.run();
        EventDialogueTest.run();
        FeederTest.run();
        SceneryTest.run();
        SceneryOcclusionTest.run();
        BuildingOcclusionTest.run();
        FactoryPlacementTest.run();
        IndustrialTruckRoadTest.run();
        DockWorkersTest.run();
        RenderBudgetTest.run();
        TrainingGroundTest.run();
        StaticTerrainTest.run();
        WaterPhysicsTest.run();
        WaterEffectsTest.run();
        WaterBatchTest.run();
        OverlayTextTest.run();
        SceneryEffectsTest.run();
        FactoryActivityTest.run();
        ShadowActivityTest.run();
        ConstructionNpcTest.run();
        VehicleCatalogTest.run();
        StageCameraTest.run();SpriteBoatRoutingTest.run();MontroseArrivalTest.run();MooringActivityTest.run();BoatMaterialTest.run();
        LockTest.run();
        LockDoorCollisionTest.run();
        LockCurrentTest.run();
        PersistentBargeTest.run();
        PhysicalBerthsTest.run();
        TowingChallengeTest.run();
        // Chicago River appended as job 9 / location 4: star totals, the selector's second page
        // and Indiana's next-harbor text change. Bisected: without that entry the prior
        // baseline 310d2a08 is exact, so existing simulation/input are unchanged. The selector's
        // NEXT button then moved 30 units left to leave a gap before SET SAIL (draw/hit box only).
        // Rigid faces are now culled per face when off screen or under 1.5 px in both axes
        // (draw commands only). Bisected: with both culls disabled cb5ec116 is exact.
        // SurveyLevel unification (#26): Calumet now preclips wave crests under the shared shore
        // mask like Indiana/Chicago (draw commands only). Bisected: excluding Calumet from that
        // preclip restores 21c79fb2 exactly; ground, landmarks and physics are unchanged.
        // Whole-view shore masks for painters without union clips (iOS, this Parity painter) now
        // come from cached unit-space tiles (draw commands only; repeat calls are identical).
        // Bisected: routing the non-union view mask back to per-frame buildShore restores
        // f74bb9ae exactly; the spread spatial hash keys do not change output.
        // Towing challenge (lesson 21, DONE renumbered 22) and its permanent basin. Bisected against
        // 289ac27e (exact on main): basin geometry alone gives 6f06a5df (training water, procedural
        // roads/workshops, chart scale; draw only). Without the basin or the challenge transition the
        // remaining tutorial diff is only the hashed DONE id (21->22) on the final tick, the lesson
        // progress-bar fraction and the BBG3 save string. worldTouch/channelTop widening is neutral.
        // Delivered/score (2:1350) never change; the practice-yard replay plays identically.
        // Captain portraits from user sheets plus the Whitney/Wesley rename. Bisected against
        // ae32a7f8: new pixels and PortraitRegistration X offsets under the old file names and
        // HUD labels reproduce ae32a7f8 exactly; the hashed atlas file names and the HUD name
        // label text are the only inputs that move (old files + new labels: b32cd182).
        // Shift-free captain frames (expressions composited onto neutral, equal X offsets) leave
        // ecc8a070 unchanged: atlas pixels and portrait pivots are not hashed. Bisected: the only
        // input that moves is PlayerPortrait breathing now running in every state (c127893d).
        // Since 2026-11-26 the replay hash is split (see Parity): the gameplay STATE hash is a strict gate;
        // the DRAW hash is advisory, so visual-only work just updates DRAW_BASELINE when intended.
        // 2026-11-30: tutorial camera apron and whole-hull instruction clearance.
        // Restoring Game.java and TrainingScenery.java from 265da2e6 reproduces
        // e7575caf exactly. The trace includes camera.worldRight and screen-driven
        // tutorial interactions; this intentional framing change affects both.
        // Bounded delivery remains 2:1350; camera/gesture/lesson checks pass.
        // Location harbor-master welcome plates and named radio portraits add UI draws only.
        // 2026-12-02: six faster swimmers, close ring aim, tug avoidance and rainy night rescue.
        // HEAD reproduces 73dbbb31 / aff27d45. Omitting only rescue(p) from both versions
        // reproduces identical state ad6f723b and draw f774c6fa, isolating the intentional
        // rescue lifecycle change. All six board and the next job starts; native parity passes.
        // Merging ambient-radio suppression from 417d891c changes draw to 74c7bbb7; state is unchanged.
        // Ring landing/slow spin, full-body 150-tick boarding and mission max waves: rescue-only change.
        // Excluding rescue(p), before/after both give ad6f723b / 80154b94. Six survivors still board.
        // Boarding cheer now holds final rescue handoff for 90 ticks, with no score text overlay.
        // Rescue now starts at Dock N and requires a public dock-line catch after all aboard.
        // Excluding rescue(p), old/new remain exactly ad6f723b / 80154b94.
        // 2026-12-03 long-player branch: 79.75-unit player hull changes physical replay.
        // Restoring only compact Body dimensions, main Game/CanalEscort and ReplayInput
        // in a separate class directory reproduces main state=12d12900:2:1350 with
        // the new artwork still selected. Larger hull/clearance changes produce
        // 3e7bf4ed:2:1350; bounded delivery remains two loads and 1350 points.
        String signature=Parity.signature(),state=signature.substring(0,signature.indexOf(' ')),draw=signature.substring(signature.indexOf("draw=")+5);
        // 2026-12-04: metal-pair collision Foley and boost revs intentionally change audio events.
        // Disabling only the two new emission sites in isolated class overrides reproduces
        // 3e7bf4ed:2:1350 / de8515bd exactly. Physics and drawing remain unchanged.
        // Additional pitched Foley for other materials changes only contact audio events.
        // Restoring the prior CollisionSplashes emission site in an isolated class directory
        // reproduces ec838496:2:1350 / de8515bd exactly with the new sound catalog retained.
        // 2026-12-04 tug selection: BBG5 save payload and removal of teacher RGB grading
        // affect two values hashed as state. Isolated Game/SpriteGrade overrides restoring
        // only BBG4 serialization and the old grade reproduce b91dc514:2:1350 exactly.
        // Mooring balls now emit a quiet thud. Restoring only CollisionSplashes audio
        // dispatch in isolated classes reproduces 3830751e:2:1350 with identical drawing.
        // Lighthouse navigation lights now share their inset pier anchors. Restoring only
        // NavigationLights to 55bcc235 reproduces the previous draw 7b0d00cc; state is unchanged.
        // 2026-12-09: six appended island events expand BB1 saves from 21 to 27 slots.
        // An isolated Career.save override serializing only the original 21 entries
        // reproduces state=44c71046:2:1350 exactly. New catalog/menu copy changes draw
        // to 160ad3fd; the bounded delivery still finishes two loads for 1350 points.
        // 5097df3 / state 529ae157: wave push and the sea-plus-bounded-wake mix apply on every stage (training hulls
        // drift gently with the sheltered swell). Deliveries and score unchanged, 2026-12-09.
        // b595d964 / state 3609e8bd: one heave model for every watercraft (training hulls used a damped variant;
        // heave timing drives wake pulses). Deliveries and score unchanged, 2026-12-09.
        // 47fd874e: foam and water decals ride wave height on every stage, not only Montrose.
        // c4ade43d: the parity swimmer replay now hands off to the dawn yacht (MontroseDay), 2026-12-09.
        // 82acb4a9: the title convoy floats, wakes and sheds foam on the shared WaterSurface (moving frame,
        // perspective-flattened); parity's opening title frames change. State unchanged, 2026-12-09.
        // b7d0a5a6: arcade effect materials (ArcadeFx): collision bursts/shockwaves/sparks, wake crest ribbons,
        // pickup/goal bursts, boost aura and rooster tail, restyled rope. State unchanged, 2026-12-09.
        // effa3cd3: arcade WAKE foam replaces textured stern wash/whirls; rooster puffs screen-aligned curtains
        // drawn inside the world grade; materials lift by open sea only. State unchanged, 2026-12-09.
        // 2f6a4647: bursts age during play; arcade glow fades to zero inside each quad. State unchanged, 2026-12-09.
        // d5b13f3d: flat holographic effect style (segmented rings, chevrons, dashed sectors, wake streaks);
        // boost chevron trail replaces the rooster tail. State unchanged, 2026-12-09.
        // 14584979: wake foam is curling lace with a ragged soft edge; title crest rings and water patches
        // foreshorten about their own source. State unchanged, 2026-12-09.
        // 85afba8a: 3D mission bollards with GOAL rings; boost keeps only stern chevrons; NPC running lights at dusk
        // and night; ungraded spotlight pass over night grades. State unchanged, 2026-12-09.
        // 644450e8: radio panel body wraps at one size, no reply prompt line, near-opaque panel. State unchanged, 2026-12-10.
        // f66e0aa0: title convoy barges no longer draw a stray quay fitting at the selected location's berth. State unchanged, 2026-12-10.
        // bec08c57: Barge Brawl appends save slot 27 (careers serialize 28 slots). The same tree with the 27-slot
        // catalog reproduces state=529ae157:2:1350 and draw f66e0aa0 exactly; deliveries and score unchanged, 2026-12-13.
        // Main already drew 7d3b08dd before the island route rework (CI parity, 2026-12-09);
        // the island weave/boost changes leave both replay hashes unchanged.
        check(state.equals(STATE_BASELINE),"gameplay replay changed; bisect and document before updating STATE_BASELINE: "+state);
        if(!draw.equals(DRAW_BASELINE))System.out.println("NOTE: draw hash changed "+DRAW_BASELINE+" -> "+draw+" (visual-only; update DRAW_BASELINE if intended)");
        System.out.println(assertions+" assertions passed; bounded player delivered "+g.delivered+", score "+g.score+", hull "+g.hull);
        System.out.println("Replay signature: "+signature);
    }
}
