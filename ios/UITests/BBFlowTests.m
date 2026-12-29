#import <XCTest/XCTest.h>
#import <math.h>

// The first tutorial lesson; later lessons are exercised headlessly by the shared Java tests.
static NSString *const BBFirstLesson=@"lesson 0;";

@interface BBFlowTests : XCTestCase
@end
@implementation BBFlowTests
- (void)setUp {
    [super setUp]; self.continueAfterFailure=NO;
    XCUIDevice.sharedDevice.orientation=UIDeviceOrientationLandscapeLeft;
}
- (void)waitFor:(NSString *)value on:(XCUIElement *)stage after:(NSTimeInterval)delay {
    NSLog(@"Barge Boss wait: expected '%@'; initial status: %@",value,stage.value);
    NSTimeInterval earliest=NSDate.timeIntervalSinceReferenceDate+delay;
    NSPredicate *predicate=[NSPredicate predicateWithBlock:^BOOL(id object,NSDictionary *bindings) {
        return NSDate.timeIntervalSinceReferenceDate>=earliest && [[(XCUIElement *)object value] containsString:value];
    }];
    XCTNSPredicateExpectation *expectation=[[XCTNSPredicateExpectation alloc] initWithPredicate:predicate object:stage];
    XCTWaiterResult result=[XCTWaiter waitForExpectations:@[expectation] timeout:18];
    NSString *actual=(NSString *)stage.value;
    NSLog(@"Barge Boss wait result %ld: expected '%@'; actual status: %@",(long)result,value,actual);
    if(result!=XCTWaiterResultCompleted) {
        XCTAttachment *image=[XCTAttachment attachmentWithScreenshot:stage.screenshot];
        image.name=[NSString stringWithFormat:@"failed-wait-%@",value];
        image.lifetime=XCTAttachmentLifetimeKeepAlways;[self addAttachment:image];
    }
    XCTAssertEqual(result,XCTWaiterResultCompleted,@"Expected '%@'; actual status: %@",value,actual);
}
- (void)waitFor:(NSString *)value on:(XCUIElement *)stage { [self waitFor:value on:stage after:0]; }
// --ios-live-scene exists only in BARGEBOSS_IOS_PROFILE=1 builds, never in release builds.
- (void)requireLiveScenes {
    if([NSProcessInfo.processInfo.environment[@"BB_LIVE_SCENES"] isEqualToString:@"1"]) return;
    XCTSkip(@"Live scenes need BARGEBOSS_IOS_PROFILE=1");
}
// Mirror the small shared Viewport/Layout contract, not fixed device dimensions.
- (CGSize)logicalSize:(XCUIElement *)stage {
    CGSize pixels=stage.frame.size; double scale=fmin(pixels.width/960,pixels.height/600);
    return CGSizeMake(fmax(960,pixels.width/scale),fmax(600,pixels.height/scale));
}
- (XCUICoordinate *)point:(XCUIElement *)stage x:(double)x y:(double)y {
    CGSize size=[self logicalSize:stage];
    return [stage coordinateWithNormalizedOffset:CGVectorMake(x/size.width,y/size.height)];
}
- (XCUICoordinate *)river:(XCUIElement *)stage x:(double)x y:(double)y {
    return [self river:stage x:x y:y status:(NSString *)stage.value];
}
- (XCUICoordinate *)river:(XCUIElement *)stage x:(double)x y:(double)y status:(NSString *)status {
    CGSize size=[self logicalSize:stage];
    double q=0.70710678,depth=0.57735027;
    double scale=fmin(size.width/(1008*q),(size.height-104)/(1008*q*depth));
    double left=(size.width-1008*q*scale)/2,top=(size.height-1008*q*depth*scale)/2;
    double worldTop=148,worldRight=460;
    NSArray<NSString *> *sections=[status componentsSeparatedByString:@"; camera "];
    if(sections.count==2) {
        NSArray<NSString *> *values=[sections[1] componentsSeparatedByString:@","];
        if(values.count==5) { left=values[0].doubleValue;top=values[1].doubleValue;scale=values[2].doubleValue;worldTop=values[3].doubleValue;worldRight=values[4].doubleValue; }
    }
    return [self point:stage x:left+q*((x-worldRight)+(y-worldTop)+320)*scale y:top+q*depth*((y-worldTop)-(x-worldRight))*scale];
}
- (void)tapMenu:(XCUIElement *)stage x:(double)x y:(double)y {
    CGSize size=[self logicalSize:stage];
    [[self point:stage x:x+(size.width-960)/2 y:y+(size.height-600)/2] tap];
}
- (void)tapTitle:(XCUIElement *)stage x:(double)x y:(double)y {
    CGSize size=[self logicalSize:stage];
    [[self point:stage x:x+size.width-960 y:y+(size.height-600)/2] tap];
}
- (void)tapPause:(XCUIElement *)stage {
    // river-stage excludes the safe-area inset; Back starts at the window edge.
    XCUIElement *window=[[XCUIApplication alloc] init].windows.firstMatch;
    [[window coordinateWithNormalizedOffset:CGVectorMake(0.001,0.5)] pressForDuration:0.05
        thenDragToCoordinate:[window coordinateWithNormalizedOffset:CGVectorMake(0.2,0.5)]];
}
- (void)throwLine:(XCUIElement *)stage toX:(double)x toY:(double)y {
    NSString *status=(NSString *)stage.value;
    CGPoint barge=[self worldPositionInStatus:status tag:@"cargo"];
    [[self river:stage x:barge.x y:barge.y status:status] pressForDuration:0.15
            thenDragToCoordinate:[self river:stage x:x y:y status:status]
            withVelocity:300 thenHoldForDuration:0.1];
}
- (void)throwLineToBollard:(XCUIElement *)stage {
    NSString *status=(NSString *)stage.value;
    [self castFrom:[self worldPositionInStatus:status tag:@"cargo"]
                to:[self worldPositionInStatus:status tag:@"bollard"] stage:stage status:status];
}
- (XCUIElement *)startAndDockFirstLoad:(XCUIApplication *)app {
    app.launchArguments=@[@"--reset-progress-for-ui-tests",@"--practice-yard-for-ui-tests"]; [app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    XCTAssertGreaterThan(stage.frame.size.width,stage.frame.size.height);
    [self waitFor:@"Working;" on:stage];
    // Accessibility snapshots can arrive after more than one feeder drop.
    // Wait for an available load, not a transient exact counter value.
    NSPredicate *loaded=[NSPredicate predicateWithBlock:^BOOL(id object,NSDictionary *bindings) {
        NSString *status=(NSString *)[(XCUIElement *)object value];
        return [self integerInStatus:status tag:@"feeder drops"]>=1
                && [self integerInStatus:status tag:@"cargo id"]>=0;
    }];
    XCTNSPredicateExpectation *arrival=[[XCTNSPredicateExpectation alloc] initWithPredicate:loaded object:stage];
    XCTAssertEqual([XCTWaiter waitForExpectations:@[arrival] timeout:18],XCTWaiterResultCompleted);
    [[self river:stage x:260 y:730] pressForDuration:15];
    [self waitFor:@"ready to tie 2" on:stage];
    return stage;
}
- (void)testRemovedCircuitMigratesToIslands {
    XCUIApplication *app=[[XCUIApplication alloc] init];
    NSMutableString *save=[NSMutableString stringWithString:@"BB1|17"];
    for(int i=0;i<27;i++)[save appendString:i==17?@"|3,450":@"|0,0"];
    app.launchArguments=@[@"--automation-status-for-ui-tests",@"--progress-fixture-for-ui-tests",save];[app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:20]);
    [self waitFor:@"challenge 19;" on:stage];
    [self tapTitle:stage x:770 y:302];[self waitFor:@"Challenges;" on:stage];
    [self tapMenu:stage x:790 y:302];
    XCTAssertTrue([(NSString *)stage.value containsString:@"challenge 19;"]);
    [self tapMenu:stage x:180 y:302];[self waitFor:@"challenge 9;" on:stage];
    [self tapMenu:stage x:490 y:302];[self waitFor:@"challenge 19;" on:stage];
    XCTAttachment *image=[XCTAttachment attachmentWithScreenshot:stage.screenshot];
    image.name=@"locations-without-tag-circuit";image.lifetime=XCTAttachmentLifetimeKeepAlways;[self addAttachment:image];
    [self tapMenu:stage x:790 y:544];[self waitFor:@"Working;" on:stage];
    // The migrated Islands card opens Barge Brawl. The organizer radio
    // belongs to the race fixture exercised by testIslandOrganizerStartsRace.
    [self waitFor:@"THOUSAND ISLANDS / BARGE BRAWL" on:stage];
    XCTAssertTrue([(NSString *)stage.value containsString:@"challenge 27;"]);
    XCTAssertTrue([(NSString *)stage.value containsString:@"career stars 3;"]);
}
- (void)testIslandOrganizerStartsRace {
    [self requireLiveScenes];
    XCUIApplication *app=[[XCUIApplication alloc] init];
    app.launchArguments=@[@"--ios-live-scene=islands-race-radio",@"--automation-status-for-ui-tests"];[app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:20]);
    [self waitFor:@"; dialogue 1;" on:stage after:1];
    XCTAttachment *radio=[XCTAttachment attachmentWithScreenshot:stage.screenshot];
    radio.name=@"islands-organizer-radio";radio.lifetime=XCTAttachmentLifetimeKeepAlways;[self addAttachment:radio];
    CGSize size=[self logicalSize:stage];
    [[self point:stage x:18+(size.width-52)*0.25 y:size.height-69] tap];
    [self waitFor:@"; dialogue 0;" on:stage after:4];
    XCTAssertTrue([(NSString *)stage.value containsString:@"Working;"]);
    XCTAttachment *race=[XCTAttachment attachmentWithScreenshot:stage.screenshot];
    race.name=@"islands-start-line";race.lifetime=XCTAttachmentLifetimeKeepAlways;[self addAttachment:race];
    [self tapPause:stage];[self waitFor:@"Paused;" on:stage];
}
- (void)testFlotsamBoomSweepsPatch {
    [self requireLiveScenes];
    XCUIApplication *app=[[XCUIApplication alloc] init];
    app.launchArguments=@[@"--ios-live-scene=islands-sweep",@"--automation-status-for-ui-tests"];[app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:20]);
    [self waitFor:@"FLOTSAM SWEEP" on:stage];
    CGPoint before=[self worldPositionInStatus:(NSString *)stage.value tag:@"tug"];
    CGSize size=[self logicalSize:stage];double x=113,y=size.height-171;
    [[self point:stage x:x y:y] pressForDuration:0.1 thenDragToCoordinate:[self point:stage x:x+54.6 y:y-31.5] withVelocity:150 thenHoldForDuration:5.5];
    CGPoint after=[self worldPositionInStatus:(NSString *)stage.value tag:@"tug"];
    XCTAssertGreaterThan(after.x,before.x+100);
    XCTAttachment *sweep=[XCTAttachment attachmentWithScreenshot:stage.screenshot];
    sweep.name=@"islands-boom-after-native-throttle";sweep.lifetime=XCTAttachmentLifetimeKeepAlways;[self addAttachment:sweep];
    [self tapPause:stage];[self waitFor:@"Paused;" on:stage];
}
- (void)testNativeMissRetractsWithoutScoring {
    XCUIApplication *app=[[XCUIApplication alloc] init];
    XCUIElement *stage=[self startAndDockFirstLoad:app];
    [self throwLine:stage toX:310 toY:350];
    [self waitFor:@"Working; delivered 0;" on:stage after:1];
    NSString *status=(NSString *)stage.value;
    XCTAssertFalse([status containsString:@"rope "],@"Missed line finishes retracting");
    XCTAssertFalse([status containsString:@"securing load"] || [status containsString:@"drawing alongside"] || [status containsString:@"unloading"],@"A miss cannot secure or unload cargo");
}
- (void)testNativeLassoUnloadingAndLifecycle {
    XCUIApplication *app=[[XCUIApplication alloc] init];
    // Each outcome gets its own real feeder/push sequence. A previous miss must
    // not leave this test aiming at stale coordinates as unmoored cargo coasts.
    XCUIElement *stage=[self startAndDockFirstLoad:app];
    [self throwLineToBollard:stage];
    [self waitFor:@"unloading" on:stage];
    XCTAttachment *image=[XCTAttachment attachmentWithScreenshot:app.screenshot];
    image.name=@"native-landscape-crew-unloading"; image.lifetime=XCTAttachmentLifetimeKeepAlways; [self addAttachment:image];
    [self waitFor:@"delivered 1;" on:stage];
    [self tapPause:stage];
    [self waitFor:@"Paused; delivered 1;" on:stage];
    [self tapMenu:stage x:480 y:290]; // Center of Layout.RESUME.
    [self waitFor:@"Working; delivered 1;" on:stage];
    [XCUIDevice.sharedDevice pressButton:XCUIDeviceButtonHome]; [app activate];
    [self waitFor:@"Paused; delivered 1;" on:stage];
}
- (CGPoint)worldPositionInStatus:(NSString *)status tag:(NSString *)tag {
    NSString *prefix=[tag stringByAppendingString:@" "];
    for(NSString *field in [status componentsSeparatedByString:@"; "]) {
        if(![field hasPrefix:prefix]) continue;
        NSArray<NSString *> *pair=[[field substringFromIndex:prefix.length] componentsSeparatedByString:@","];
        // "cargo id" and "cargo leader" share the prefix but are not positions.
        if(pair.count==2) return CGPointMake(pair[0].doubleValue,pair[1].doubleValue);
    }
    XCTFail(@"Missing coordinate '%@' in status: %@",tag,status);return CGPointZero;
}
// Match one whole "tag value" field: "tow bridge" must not match "tow bridge phase 1".
- (NSString *)scalarInStatus:(NSString *)status tag:(NSString *)tag {
    NSString *prefix=[tag stringByAppendingString:@" "];NSString *found=nil;NSUInteger matches=0;
    for(NSString *field in [status componentsSeparatedByString:@"; "]) {
        if(![field hasPrefix:prefix]) continue;
        NSString *value=[field substringFromIndex:prefix.length];
        if([value rangeOfString:@" "].location!=NSNotFound) continue;
        found=value;matches++;
    }
    XCTAssertEqual(matches,1,@"Missing '%@' in status: %@",tag,status);
    return found;
}
- (NSInteger)integerInStatus:(NSString *)status tag:(NSString *)tag {
    return [[self scalarInStatus:status tag:tag] integerValue];
}
- (double)numberInStatus:(NSString *)status tag:(NSString *)tag {
    return [[self scalarInStatus:status tag:tag] doubleValue];
}
- (void)joystickDrive:(XCUIElement *)stage to:(CGPoint)target status:(NSString *)status {
    [self joystickDrive:stage to:target status:status minimumTravel:0 hold:0];
}
- (void)joystickDrive:(XCUIElement *)stage to:(CGPoint)target status:(NSString *)status minimumTravel:(double)minimum hold:(double)hold {
    CGPoint tug=[self worldPositionInStatus:status tag:@"tug"];
    double dx=target.x-tug.x,dy=target.y-tug.y,distance=hypot(dx,dy);
    double sx=dx+dy,sy=(dy-dx)*0.57735027,length=fmax(1,hypot(sx,sy));
    CGSize size=[self logicalSize:stage];
    NSInteger side=[self integerInStatus:status tag:@"joystick side"];
    XCTAssertTrue(side==1 || side==2,@"Native joystick must be enabled on LEFT or RIGHT: %@",status);
    double x=side==2?size.width-113:113,y=size.height-171;
    double travel=fmax(minimum,distance<20?0:distance<60?30:42);
    [[self point:stage x:x y:y] pressForDuration:0.05
        thenDragToCoordinate:[self point:stage x:x+sx/length*travel y:y+sy/length*travel]
        withVelocity:500 thenHoldForDuration:hold>0?hold:(distance<80?0.6:1.3)];
}
- (void)castFrom:(CGPoint)source to:(CGPoint)target stage:(XCUIElement *)stage status:(NSString *)status {
    [[self river:stage x:source.x y:source.y status:status] pressForDuration:0.05
        thenDragToCoordinate:[self river:stage x:target.x y:target.y status:status]
        withVelocity:300 thenHoldForDuration:0.1];
}
- (void)testNativeJoystickHelm {
    // The full tutorial is played headlessly by ContinuousTutorialTest/TutorialTowCourseTest.
    // Here: native entry to the first lesson, then three short joystick gestures.
    XCUIApplication *app=[[XCUIApplication alloc] init];
    app.launchArguments=@[@"--reset-progress-for-ui-tests"]; [app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    [self tapTitle:stage x:770 y:362]; [self waitFor:@"Captains;" on:stage];
    [self tapMenu:stage x:480 y:300]; [self tapMenu:stage x:770 y:544];
    [self waitFor:BBFirstLesson on:stage];
    [self waitFor:@"; dialogue 3;" on:stage after:0.5];
    CGSize size=[self logicalSize:stage];double choiceWidth=fmin(440,(size.width-64)/2);
    [[self point:stage x:size.width/2-choiceWidth/2-8 y:size.height-131] tap];
    [self waitFor:@"; arrival 0;" on:stage];
    // Forward: the tug advances along its bow.
    NSString *status=[self clearRadio:stage];
    CGPoint start=[self worldPositionInStatus:status tag:@"tug"];double heading=[self numberInStatus:status tag:@"heading"];
    [self joystickDrive:stage to:CGPointMake(start.x+150*cos(heading),start.y+150*sin(heading)) status:status minimumTravel:55 hold:1.5];
    status=[self clearRadio:stage];CGPoint moved=[self worldPositionInStatus:status tag:@"tug"];
    double along=(moved.x-start.x)*cos(heading)+(moved.y-start.y)*sin(heading);
    XCTAssertGreaterThan(along,40,@"Forward joystick drives ahead: %@",status);
    // Turn: a sideways gesture swings the bow.
    heading=[self numberInStatus:status tag:@"heading"];double side=heading+1.2;
    [self joystickDrive:stage to:CGPointMake(moved.x+150*cos(side),moved.y+150*sin(side)) status:status minimumTravel:55 hold:1.2];
    status=[self clearRadio:stage];double turned=[self numberInStatus:status tag:@"heading"];
    XCTAssertGreaterThan(fabs(atan2(sin(turned-heading),cos(turned-heading))),0.3,@"Sideways joystick turns the bow: %@",status);
    // Astern: a fresh gesture straight back from the bow selects reverse.
    [NSThread sleepForTimeInterval:1];status=[self clearRadio:stage];
    start=[self worldPositionInStatus:status tag:@"tug"];heading=[self numberInStatus:status tag:@"heading"];
    [self joystickDrive:stage to:CGPointMake(start.x-150*cos(heading),start.y-150*sin(heading)) status:status minimumTravel:55 hold:1.5];
    status=[self clearRadio:stage];moved=[self worldPositionInStatus:status tag:@"tug"];
    along=(moved.x-start.x)*cos(heading)+(moved.y-start.y)*sin(heading);
    XCTAssertLessThan(along,-15,@"Joystick straight back goes astern: %@",status);
}
/** Answer any instructor prompt so a gesture reaches the helm; returns the fresh status. */
- (NSString *)clearRadio:(XCUIElement *)stage {
    for(int attempt=0;attempt<8;attempt++){
        NSString *status=(NSString *)stage.value;
        if([self integerInStatus:status tag:@"instructor teach"]==1){
            CGPoint radio=[self worldPositionInStatus:status tag:@"instructor radio"];[[self point:stage x:radio.x y:radio.y] tap];
        }else if([self integerInStatus:status tag:@"dialogue"]>0){
            CGSize size=[self logicalSize:stage];[[self point:stage x:size.width*.5-fmin(440,(size.width-64)/2)*.5-8 y:size.height-69] tap];
        }else return status;
        [NSThread sleepForTimeInterval:0.5];
    }
    return (NSString *)stage.value;
}
- (void)testRiverDefensePlacementAndExit {
    XCUIApplication *app=[[XCUIApplication alloc] init];
    app.launchArguments=@[@"--reset-progress-for-ui-tests"]; [app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    [self waitFor:@"Ready;" on:stage];
    [self tapTitle:stage x:770 y:131];
    [self waitFor:@"RIVER DEFENSE / WAVE 1 / 5" on:stage];

    CGSize size=[self logicalSize:stage];
    double cx=size.width/2,cy=size.height/2;
    double right=cx+fmin((size.width-32)/2,560),trayY=size.height-53;
    double width=fmin(size.width-288,1120),edge=cx+width*.5-11,scale=fmin(width/672,1.2);
    double map=fmin(size.width/1140,(size.height-144)/476);
    // Mill Bend. The two thumb pads flank the responsive action tray.
    [[self point:stage x:cx-47*map y:cy+2+131*map] tap];
    [[self point:stage x:edge-260*scale-12 y:trayY] tap];
    [self waitFor:@"4 steel / 2 parts" on:stage];
    [[self point:stage x:cx+96*map y:cy+2-61*map] tap];
    [[self point:stage x:edge-132*scale-6 y:trayY] tap];
    [self waitFor:@" / 1 crews / 0 factories / planning" on:stage after:.3];
    [[self point:stage x:edge-71*scale y:trayY] tap];
    [self waitFor:@" / convoy" on:stage];
    XCTAttachment *scene=[XCTAttachment attachmentWithScreenshot:stage.screenshot];
    scene.name=@"calumet-defense";scene.lifetime=XCTAttachmentLifetimeKeepAlways;[self addAttachment:scene];
    [[self point:stage x:right-28 y:37] tap];
    [self tapMenu:stage x:604 y:370];
    [self waitFor:@"Ready;" on:stage];
    [self tapTitle:stage x:770 y:362];
    [self waitFor:@"Captains;" on:stage];
}
- (void)testCaptainIntroAndHudPortrait {
    XCUIApplication *app=[[XCUIApplication alloc] init];
    app.launchArguments=@[@"--reset-progress-for-ui-tests"]; [app launch];
    XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    [self waitFor:@"Ready;" on:stage];
    // First Start opens the captain intro; a card only highlights until START TRAINING.
    [self tapTitle:stage x:770 y:362]; [self waitFor:@"Captains;" on:stage];
    [self tapMenu:stage x:770 y:300]; [NSThread sleepForTimeInterval:1.5];
    [self tapMenu:stage x:770 y:544]; [self waitFor:BBFirstLesson on:stage];
    // The instructor's question: answering transmits as the captain (talking portrait).
    [self waitFor:@"; dialogue 3;" on:stage after:1.5];
    CGSize radioSize=[self logicalSize:stage];
    double choiceWidth=fmin(440,(radioSize.width-64)/2);
    [[self point:stage x:radioSize.width/2-choiceWidth/2-8 y:radioSize.height-131] tap];
    [NSThread sleepForTimeInterval:8];
    // The chosen captain is saved: a plain relaunch shows Dot on the title shortcut.
    [app terminate]; app.launchArguments=@[]; [app launch];
    stage=app.otherElements[@"river-stage"]; XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    [self waitFor:@"Ready;" on:stage]; [NSThread sleepForTimeInterval:2];
    // Practice yard (default captain after the progress reset): ram the bank for the mad face.
    [app terminate];
    app.launchArguments=@[@"--reset-progress-for-ui-tests",@"--practice-yard-for-ui-tests"];
    [app launch]; stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:10]); [self waitFor:@"Working;" on:stage];
    CGSize size=[self logicalSize:stage];
    double cx=113,cy=size.height-171;
    [[self point:stage x:cx y:cy] pressForDuration:0.1 thenDragToCoordinate:[self point:stage x:cx-42 y:cy+42]
        withVelocity:600 thenHoldForDuration:2.5];
    [NSThread sleepForTimeInterval:2];
}
- (void)testChallengeBoardAndSavedCaptainProgress {
    XCUIApplication *app=[[XCUIApplication alloc] init];
    app.launchArguments=@[@"--reset-progress-for-ui-tests",@"--progress-fixture-for-ui-tests",@"BB1|0|3,1200|0,0|0,0"];
    [app launch]; XCUIElement *stage=app.otherElements[@"river-stage"];
    XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    [self waitFor:@"rank WAKE WRANGLER" on:stage];
    XCTAssertTrue([(NSString *)stage.value containsString:@"career stars 3;"]);
    XCTAssertTrue([(NSString *)stage.value containsString:@"stripes 2"]);
    [self tapTitle:stage x:770 y:302]; [self waitFor:@"Challenges;" on:stage];
    // Locations are all selectable; old job IDs remain only for career rewards.
    [self tapMenu:stage x:790 y:302];
    [self waitFor:@"challenge 5;" on:stage];
    [self tapMenu:stage x:490 y:302]; [self waitFor:@"challenge 4;" on:stage];
    // The frame publishes status only after the native version-change save has run.
    [app terminate]; app.launchArguments=@[]; [app launch];
    stage=app.otherElements[@"river-stage"]; XCTAssertTrue([stage waitForExistenceWithTimeout:10]);
    [self waitFor:@"Ready;" on:stage];
    XCTAssertTrue([(NSString *)stage.value containsString:@"challenge 4;"]);
    XCTAssertTrue([(NSString *)stage.value containsString:@"rank WAKE WRANGLER;"]);
    XCTAssertTrue([(NSString *)stage.value containsString:@"career stars 3;"]);
    XCTAssertTrue([(NSString *)stage.value containsString:@"stripes 2"]);
    [self tapTitle:stage x:770 y:302]; [self waitFor:@"Challenges;" on:stage];
    XCTAttachment *image=[XCTAttachment attachmentWithScreenshot:app.screenshot];
    image.name=@"native-saved-captain-challenges"; image.lifetime=XCTAttachmentLifetimeKeepAlways; [self addAttachment:image];
    [self tapMenu:stage x:150 y:544]; [self waitFor:@"Ready;" on:stage];
    [self tapTitle:stage x:770 y:302]; [self waitFor:@"Challenges;" on:stage];
    [self tapMenu:stage x:790 y:544]; [self waitFor:@"Working;" on:stage];
    // The saved Montrose card (4) starts its first job, Haulout Call (8).
    [self waitFor:@"MONTROSE HARBOR / HAULOUT CALL" on:stage];
    XCTAssertTrue([(NSString *)stage.value containsString:@"challenge 8;"]);
    XCTAssertTrue([(NSString *)stage.value containsString:@"career stars 3;"]);
}
@end
