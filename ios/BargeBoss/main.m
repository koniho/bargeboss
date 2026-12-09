#import <UIKit/UIKit.h>
#import <QuartzCore/QuartzCore.h>
#import "BBPainter.h"
#import "BBEngineSound.h"
#import "BBEngineRumble.h"
#import "BBMetalPainter.h"
#if BB_IOS_PROFILE
#import "com/bargeboss/game/ProfileScenario.h"
#endif
#import "com/bargeboss/game/Game.h"
#import "com/bargeboss/game/GameSettings.h"
#import "com/bargeboss/game/LevelAssets.h"
#import "com/bargeboss/game/LightingProfile.h"
#import "com/bargeboss/game/FrameGate.h"
#import "com/bargeboss/game/Viewport.h"
#import "IOSClass.h"
#import "NSString+JavaString.h"

@interface BBGameView : UIView
@property(nonatomic,strong) BBGame *game;
@property(nonatomic,strong) UIScreen *brightnessScreen;
@property(nonatomic) CGFloat savedBrightness;
@property(nonatomic) BOOL brightnessHeld;
@property(nonatomic,strong) BBLevelAssets_Plan *preparedPlan;
@property(nonatomic,strong) BBEngineSound *audio;
@property(nonatomic,strong) BBEngineRumble *rumble;
@property(nonatomic,strong) BBFrameGate *frames;
@property(nonatomic,strong) BBViewport *viewport;
@property(nonatomic,strong) id<BBPainter> painter;
@property(nonatomic,strong) CADisplayLink *displayLink;
@property(nonatomic,strong) NSMutableArray<UITouch *> *touches;
@property(nonatomic,strong) NSMutableArray<NSNumber *> *touchIDs;
@property(nonatomic) jint nextTouchID;
@property(nonatomic) BOOL automation;
@property(nonatomic,strong) UISelectionFeedbackGenerator *selection;
@property(nonatomic,strong) UIImpactFeedbackGenerator *contact;
@property(nonatomic,strong) UIImpactFeedbackGenerator *impact;
@property(nonatomic,strong) UINotificationFeedbackGenerator *delivery;
@property(nonatomic) CFTimeInterval lastTime;
@property(nonatomic) jint savedProgressVersion;
@property(nonatomic) jint attemptedProgressVersion;
@property(nonatomic) BOOL profiling;
@property(nonatomic) BOOL liveScene;
@property(nonatomic) NSInteger profileDraws;
@property(nonatomic) CFTimeInterval profileLastDraw;
@property(nonatomic) double profileLastCost;
@property(nonatomic) NSInteger profileWarmup,profileSamples;
@property(nonatomic) BOOL profileReplay,profileConfigured;
@property(nonatomic) float profileZoom;
@property(nonatomic,strong) NSString *profileScene;
@property(nonatomic,strong) NSMutableData *profileIntervals;
- (void)updatePlayBrightness;
- (void)releasePlayBrightness;
- (void)suspend;
- (void)resume;
- (void)saveProgress:(BOOL)flush;
- (void)requestRedraw;
@end

@implementation BBGameView
- (instancetype)initWithFrame:(CGRect)frame {
    if((self=[super initWithFrame:frame])) {
        self.backgroundColor=[UIColor colorWithRed:16/255.0 green:30/255.0 blue:37/255.0 alpha:1];
        self.layer.contentsFormat=kCAContentsFormatRGBA8Uint;
        self.multipleTouchEnabled=YES;
        self.isAccessibilityElement=YES; self.accessibilityIdentifier=@"river-stage";
        self.accessibilityLabel=@"Barge Boss river game";
        self.audio=[[BBEngineSound alloc] init];self.rumble=[[BBEngineRumble alloc] init]; self.game=[[BBGame alloc] init]; self.frames=[[BBFrameGate alloc] init]; self.painter=[self createPainter];
        #if BB_IOS_PROFILE
        self.game->settings_->developerTools_=YES;
        #endif
        @try {
            NSUserDefaults *defaults=NSUserDefaults.standardUserDefaults;
            // CI isolation only; normal launches never remove saved progress.
            NSArray<NSString *> *arguments=NSProcessInfo.processInfo.arguments;
            self.profiling=[arguments containsObject:@"--ios-profile"];
            self.profileWarmup=30;self.profileSamples=120;
            self.profileReplay=[arguments containsObject:@"--ios-replay"];
            for(NSString *arg in arguments) {
                if([arg hasPrefix:@"--ios-lighting="]) [self.game selectLightingWithInt:[[arg substringFromIndex:15] intValue]];
                if([arg hasPrefix:@"--ios-zoom="]) self.profileZoom=[[arg substringFromIndex:11] floatValue];
                if([arg hasPrefix:@"--ios-scene="]) self.profileScene=[arg substringFromIndex:12];
#if BB_IOS_PROFILE
                if([arg hasPrefix:@"--ios-live-scene="]) {
                    self.liveScene=YES;
                    self.profileScene=[arg substringFromIndex:17];
                }
#endif
                if([arg hasPrefix:@"--ios-warmup="]) self.profileWarmup=MAX(0,MIN(1800,[[arg substringFromIndex:13] integerValue]));
                if([arg hasPrefix:@"--ios-frames="]) self.profileSamples=MAX(30,MIN(3600,[[arg substringFromIndex:13] integerValue]));
            }
            if(self.profiling && [arguments containsObject:@"--ios-tutorial"]) [self.game startTutorial];
            if(self.profiling) self.profileIntervals=[NSMutableData dataWithCapacity:120*sizeof(double)];
            self.automation=[arguments containsObject:@"--reset-progress-for-ui-tests"] || [arguments containsObject:@"--automation-status-for-ui-tests"];
            if([arguments containsObject:@"--reset-progress-for-ui-tests"]) {
                [defaults removeObjectForKey:@"captain-progress"]; [defaults synchronize];
            }
            if(!self.profiling && !self.liveScene) [self.game restoreProgressWithNSString:[defaults stringForKey:@"captain-progress"]];
            NSUInteger fixture=[arguments indexOfObject:@"--progress-fixture-for-ui-tests"];
            if(fixture!=NSNotFound && fixture+1<arguments.count)
                [self.game restoreProgressWithNSString:arguments[fixture+1]];
        } @catch(NSException *exception) { NSLog(@"Could not read captain progress: %@",exception); }
        // Explicit smoke-test fixture: native gestures still exercise shared gameplay.
        // Surveyed location entry no longer spawns practice-yard feeder traffic.
        if(self.automation && [NSProcessInfo.processInfo.arguments containsObject:@"--practice-yard-for-ui-tests"])
            [self.game resetPracticeYard];
        self.savedProgressVersion=self.attemptedProgressVersion=[self.game progressVersion];
        self.touches=[NSMutableArray array]; self.touchIDs=[NSMutableArray array];
        UIScreenEdgePanGestureRecognizer *back=[[UIScreenEdgePanGestureRecognizer alloc] initWithTarget:self action:@selector(edgeBack:)];
        back.edges=UIRectEdgeLeft;[self addGestureRecognizer:back];
        self.selection=[[UISelectionFeedbackGenerator alloc] init];
        self.contact=[[UIImpactFeedbackGenerator alloc] initWithStyle:UIImpactFeedbackStyleLight];
        self.impact=[[UIImpactFeedbackGenerator alloc] initWithStyle:UIImpactFeedbackStyleMedium];
        self.delivery=[[UINotificationFeedbackGenerator alloc] init];
        self.viewport=[[BBViewport alloc] initWithFloat:960 withFloat:600];
        self.displayLink=[CADisplayLink displayLinkWithTarget:self selector:@selector(frame:)];
        self.displayLink.preferredFramesPerSecond=60;
        [self.displayLink addToRunLoop:NSRunLoop.mainRunLoop forMode:NSRunLoopCommonModes];
    }
    return self;
}
- (id<BBPainter>)createPainter {return [[BBNativePainter alloc] init];}
- (void)layoutSubviews {
    [super layoutSubviews]; UIEdgeInsets insets=self.safeAreaInsets;
    self.viewport=[[BBViewport alloc] initWithFloat:(jfloat)(self.bounds.size.width-insets.left-insets.right)
                                        withFloat:(jfloat)(self.bounds.size.height-insets.top-insets.bottom)];
    [self.game configureCanvasWithFloat:[self.viewport logicalWidth] withFloat:[self.viewport logicalHeight]];
#if BB_IOS_PROFILE
    if((self.profiling || self.liveScene) && self.profileScene && !self.profileConfigured) {
        [BBProfileScenario prepareWithBBGame:self.game withNSString:self.profileScene withFloat:[self.viewport logicalWidth] withFloat:[self.viewport logicalHeight]];
        if(self.profileZoom>0) [BBProfileScenario cameraZoomWithBBGame:self.game withFloat:[self.viewport logicalWidth] withFloat:[self.viewport logicalHeight] withFloat:self.profileZoom];
        for(NSString *arg in NSProcessInfo.processInfo.arguments) {
            if([arg hasPrefix:@"--ios-water-detail="]) self.game->settings_->waterDetail_=MAX(0,MIN(2,[[arg substringFromIndex:19] intValue]));
            // Fixtures can choose their own ambience; explicit review overrides apply afterward.
            if([arg hasPrefix:@"--ios-lighting="]) [[self.game activeGame] changeLightingWithInt:MAX(0,MIN(3,[[arg substringFromIndex:15] intValue]))];
        }
        self.game->settings_->waterCaustics_=[NSProcessInfo.processInfo.arguments containsObject:@"--ios-water-caustics"];
        self.game->settings_->waterCausticsLegacy_=[NSProcessInfo.processInfo.arguments containsObject:@"--ios-water-caustics-legacy"];
        self.game->settings_->waterCausticsUncoupled_=[NSProcessInfo.processInfo.arguments containsObject:@"--ios-water-uncoupled"];
        self.profileConfigured=YES;
    }
#endif
    [self.game cancelInputs]; [self.touches removeAllObjects]; [self.touchIDs removeAllObjects];
    [self requestRedraw];
}
- (void)prepareLighting {
    BBLightingProfile *profile=[[self.game activeGame] lighting];
    BBLevelAssets_Plan *plan=[BBLevelAssets upcomingWithBBGame:self.game];
    if([self.painter lighting]!=profile || self.preparedPlan!=plan){
        self.preparedPlan=plan;
        [self.painter prepareSceneWithBBLightingProfile:profile withIntArray:[plan preparationAtlases]];
        [self.painter prepareResidentLayersWithBBStaticLayerArray:[plan residentLayers]];
        self.lastTime=0;
    }
}
// UIKit brightness is screen-wide, unlike Android's window override. Restore
// explicitly on every exit; otherwise UIKit retains it after the app closes.
- (void)updatePlayBrightness {
    BOOL playing=self.window && UIApplication.sharedApplication.applicationState==UIApplicationStateActive && [self.game holdDisplayBrightness];
    if(!playing){[self releasePlayBrightness];return;}
    if(self.brightnessHeld)return;
    UIScreen *screen=self.window.screen;
    self.savedBrightness=screen.brightness;
    self.brightnessScreen=screen;self.brightnessHeld=YES;
    screen.brightness=self.savedBrightness;
}
- (void)releasePlayBrightness {
    if(!self.brightnessHeld)return;
    self.brightnessScreen.brightness=self.savedBrightness;
    self.brightnessHeld=NO;self.brightnessScreen=nil;
}
- (void)didMoveToWindow {
    [super didMoveToWindow];
    if(self.window)[self becomeFirstResponder];else [self releasePlayBrightness];
}
- (void)dealloc { [self releasePlayBrightness]; }
- (void)frame:(CADisplayLink *)link {
    [self prepareLighting];
    // Opt-in frozen-scene measurement: no saved progress, simulation or input.
    // Draw-start intervals include deferred Core Graphics playback after drawRect.
    if(self.profiling) {[self setNeedsDisplay];return;}
    if(self.lastTime>0) [self.game advanceWithDouble:link.timestamp-self.lastTime];
    [self updatePlayBrightness];
    [self.audio update:self.game];
    jint event=[self.game pollHaptic];
    [self.rumble update:self.game feedback:event!=0];
    switch(event) {
        case 1: [self.selection selectionChanged]; break;
        case 2: [self.contact impactOccurred]; break;
        case 3: [self.impact impactOccurred]; break;
        case 4: [self.delivery notificationOccurred:UINotificationFeedbackTypeSuccess]; break;
        default: break;
    }
    [self saveProgress:NO]; self.lastTime=self.lastTime>0?link.timestamp:CACurrentMediaTime();
    if([self.frames needsFrameWithBBGame:self.game]) [self setNeedsDisplay];
}
// iOS has no system Back button; the standard left-edge gesture transports
// the same shared action as Android Back and desktop Escape.
- (void)edgeBack:(UIScreenEdgePanGestureRecognizer *)gesture {
    if(gesture.state==UIGestureRecognizerStateBegan)[self navigateBack];
}
- (void)navigateBack {
    [self.game back];[self.touches removeAllObjects];[self.touchIDs removeAllObjects];
    self.lastTime=0;[self requestRedraw];
}
- (BOOL)canBecomeFirstResponder {return YES;}
- (NSArray<UIKeyCommand *> *)keyCommands {
    return @[[UIKeyCommand keyCommandWithInput:UIKeyInputEscape modifierFlags:0 action:@selector(navigateBack)]];
}
- (void)requestRedraw { [self.frames markDirty]; [self setNeedsDisplay]; }
- (void)saveProgress:(BOOL)flush {
    if(self.profiling || self.liveScene) return;
    jint version=[self.game progressVersion];
    if(version==self.savedProgressVersion || (!flush && version==self.attemptedProgressVersion)) return;
    self.attemptedProgressVersion=version;
    @try {
        NSUserDefaults *defaults=NSUserDefaults.standardUserDefaults;
        [defaults setObject:[self.game saveProgress] forKey:@"captain-progress"];
        if([defaults synchronize]) self.savedProgressVersion=version;
        else NSLog(@"Could not save captain progress");
    } @catch(NSException *exception) { NSLog(@"Could not save captain progress: %@",exception); }
}
- (void)suspend { [self releasePlayBrightness];[self.rumble stop];[self.audio stop]; [self.game background]; [self saveProgress:YES]; self.accessibilityValue=self.automation?[self.game automationStatus]:[self.game status]; [self.touches removeAllObjects]; [self.touchIDs removeAllObjects]; self.lastTime=0; self.displayLink.paused=YES; [self requestRedraw]; }
- (void)resume { self.lastTime=0; self.displayLink.paused=NO; [self requestRedraw]; }
- (void)recordProfileFrame {
    if(self.profiling) {
        CFTimeInterval now=CACurrentMediaTime();
        if(self.profileDraws>self.profileWarmup && self.profileDraws<=self.profileWarmup+self.profileSamples) {
            double interval=(now-self.profileLastDraw)*1000;
            double gpu=[self.painter isKindOfClass:BBMetalPainter.class]?((BBMetalPainter *)self.painter).gpuMilliseconds:0;
            double row[]={interval,self.profileLastCost,gpu};
            [self.profileIntervals appendBytes:row length:sizeof(row)];
        }
        self.profileLastDraw=now;self.profileDraws++;
        if(self.profileDraws==self.profileWarmup+self.profileSamples+1) {
            self.displayLink.paused=YES;
            NSData *intervals=[self.profileIntervals copy];
            NSMutableDictionary *diagnostics=[([self.painter isKindOfClass:BBMetalPainter.class]?[(BBMetalPainter *)self.painter diagnostics]:@{}) mutableCopy];
            diagnostics[@"waterCaustics"]=@(self.game->settings_->waterCaustics_);
            diagnostics[@"waterCausticsUncoupled"]=@(self.game->settings_->waterCausticsUncoupled_);
            diagnostics[@"waterCausticsLegacy"]=@(self.game->settings_->waterCausticsLegacy_);
            dispatch_async(dispatch_get_global_queue(QOS_CLASS_UTILITY,0), ^{
                NSMutableString *csv=[NSMutableString stringWithString:@"interval_ms,draw_ms,gpu_ms\n"];
                const double *values=intervals.bytes;
                for(NSUInteger i=0;i<intervals.length/sizeof(double);i+=3) [csv appendFormat:@"%.4f,%.4f,%.4f\n",values[i],values[i+1],values[i+2]];
                NSURL *directory=[NSFileManager.defaultManager URLsForDirectory:NSDocumentDirectory inDomains:NSUserDomainMask].firstObject;
                [NSFileManager.defaultManager createDirectoryAtURL:directory withIntermediateDirectories:YES attributes:nil error:nil];
                [[NSJSONSerialization dataWithJSONObject:diagnostics options:NSJSONWritingPrettyPrinted error:nil] writeToURL:[directory URLByAppendingPathComponent:@"ios-profile-metadata.json"] atomically:YES];
                [csv writeToURL:[directory URLByAppendingPathComponent:@"ios-profile.csv"] atomically:YES encoding:NSUTF8StringEncoding error:nil];
            });
        }
        if(self.profileReplay) {
#if BB_IOS_PROFILE
            if(self.profileScene) [BBProfileScenario replayTickWithBBGame:self.game];
            else
#endif
                [self.game advanceWithDouble:1.0/60];
        }
    }
}
- (void)drawRect:(CGRect)rect {
    [self prepareLighting];
    CFTimeInterval renderStart=self.profiling?CACurrentMediaTime():0;
    [self recordProfileFrame];
    CGContextRef ctx=UIGraphicsGetCurrentContext(); if(!ctx) return;
    UIEdgeInsets insets=self.safeAreaInsets;
    CGContextSaveGState(ctx);
    CGContextTranslateCTM(ctx,insets.left+[self.viewport offsetX],insets.top+[self.viewport offsetY]);
    CGContextScaleCTM(ctx,[self.viewport zoomFactor],[self.viewport zoomFactor]);
    CGContextClipToRect(ctx,CGRectMake(0,0,[self.viewport logicalWidth],[self.viewport logicalHeight])); ((BBNativePainter *)self.painter).context=ctx;
    [self.game renderWithBBPainter:self.painter]; ((BBNativePainter *)self.painter).context=NULL;
    CGContextRestoreGState(ctx);
    self.accessibilityValue=self.automation?[self.game automationStatus]:[self.game status];
    [self.frames renderedWithBBGame:self.game];
    [self.game framePresentedWithDouble:CACurrentMediaTime()];
    if(self.profiling) self.profileLastCost=(CACurrentMediaTime()-renderStart)*1000;
}
- (CGPoint)position:(UITouch *)touch {
    CGPoint point=[touch locationInView:self]; UIEdgeInsets insets=self.safeAreaInsets;
    return CGPointMake([self.viewport worldXWithFloat:(jfloat)(point.x-insets.left)],
                       [self.viewport worldYWithFloat:(jfloat)(point.y-insets.top)]);
}
- (CGRect)accessibilityFrame {
    UIEdgeInsets insets=self.safeAreaInsets; CGFloat scale=[self.viewport zoomFactor];
    CGRect stage=CGRectMake(insets.left+[self.viewport offsetX],insets.top+[self.viewport offsetY],[self.viewport logicalWidth]*scale,[self.viewport logicalHeight]*scale);
    return UIAccessibilityConvertFrameToScreenCoordinates(stage,self);
}
- (void)touchesBegan:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    if(self.profiling) return;
    [self.selection prepare]; [self.contact prepare]; [self.impact prepare]; [self.delivery prepare];
    for(UITouch *touch in touches) {
        jint identifier=self.nextTouchID++;
        [self.touches addObject:touch]; [self.touchIDs addObject:@(identifier)];
        CGPoint p=[self position:touch];
        [self.game pointerDownWithInt:identifier withFloat:(jfloat)p.x withFloat:(jfloat)p.y];
    }
    [self requestRedraw];
}
- (void)touchesMoved:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    for(UITouch *touch in touches) {
        NSUInteger index=[self.touches indexOfObjectIdenticalTo:touch]; if(index==NSNotFound) continue;
        CGPoint p=[self position:touch];
        [self.game pointerMoveWithInt:self.touchIDs[index].intValue withFloat:(jfloat)p.x withFloat:(jfloat)p.y];
    }
    [self requestRedraw];
}
- (void)touchesEnded:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    for(UITouch *touch in touches) {
        NSUInteger index=[self.touches indexOfObjectIdenticalTo:touch]; if(index==NSNotFound) continue;
        CGPoint p=[self position:touch];
        [self.game pointerUpWithInt:self.touchIDs[index].intValue withFloat:(jfloat)p.x withFloat:(jfloat)p.y];
        [self.touches removeObjectAtIndex:index]; [self.touchIDs removeObjectAtIndex:index];
    }
    [self requestRedraw];
}
- (void)touchesCancelled:(NSSet<UITouch *> *)touches withEvent:(UIEvent *)event {
    for(UITouch *touch in touches) {
        NSUInteger index=[self.touches indexOfObjectIdenticalTo:touch]; if(index==NSNotFound) continue;
        [self.game pointerCancelWithInt:self.touchIDs[index].intValue];
        [self.touches removeObjectAtIndex:index]; [self.touchIDs removeObjectAtIndex:index];
    }
    [self requestRedraw];
}

@end

@interface BBMetalGameView : BBGameView
@end
@implementation BBMetalGameView
+ (Class)layerClass {return CAMetalLayer.class;}
- (id<BBPainter>)createPainter {
    BBMetalPainter *painter=[[BBMetalPainter alloc] init];
    CAMetalLayer *layer=(CAMetalLayer *)self.layer;
    layer.device=painter.device;layer.pixelFormat=MTLPixelFormatBGRA8Unorm;layer.framebufferOnly=YES;
    layer.maximumDrawableCount=3;
    return painter;
}
- (void)layoutSubviews {
    [super layoutSubviews];
    ((CAMetalLayer *)self.layer).drawableSize=CGSizeMake(self.bounds.size.width*self.contentScaleFactor,self.bounds.size.height*self.contentScaleFactor);
}
- (void)displayLayer:(CALayer *)layer {
    BBMetalPainter *painter=(BBMetalPainter *)self.painter;
    UIEdgeInsets insets=self.safeAreaInsets;CGFloat density=self.contentScaleFactor;
    CGPoint offset=CGPointMake((insets.left+[self.viewport offsetX])*density,(insets.top+[self.viewport offsetY])*density);
    [self prepareLighting];
    CFTimeInterval start=self.profiling?CACurrentMediaTime():0;
    if(![painter startLayer:(CAMetalLayer *)layer scale:[self.viewport zoomFactor]*density offset:offset
                      bounds:CGSizeMake([self.viewport logicalWidth],[self.viewport logicalHeight])]) return;
    [self recordProfileFrame];
    [self.game renderWithBBPainter:painter];[painter present];
    self.accessibilityValue=self.automation?[self.game automationStatus]:[self.game status];
    [self.frames renderedWithBBGame:self.game];
    [self.game framePresentedWithDouble:CACurrentMediaTime()];
    if(self.profiling) self.profileLastCost=(CACurrentMediaTime()-start)*1000;
}
@end

@interface BBController : UIViewController
@end
@implementation BBController
- (void)loadView {
    NSArray *args=NSProcessInfo.processInfo.arguments;
    Class viewClass=![args containsObject:@"--ios-coregraphics"] && MTLCreateSystemDefaultDevice()?BBMetalGameView.class:BBGameView.class;
    self.view=[[viewClass alloc] initWithFrame:UIScreen.mainScreen.bounds];
}
- (BOOL)prefersStatusBarHidden { return YES; }
- (UIInterfaceOrientationMask)supportedInterfaceOrientations { return UIInterfaceOrientationMaskLandscape; }
@end

@interface BBAppDelegate : UIResponder <UIApplicationDelegate>
@property(nonatomic,strong) UIWindow *window;
@end
@implementation BBAppDelegate
- (BOOL)application:(UIApplication *)application didFinishLaunchingWithOptions:(NSDictionary *)options {
    self.window=[[UIWindow alloc] initWithFrame:UIScreen.mainScreen.bounds];
    self.window.rootViewController=[[BBController alloc] init]; [self.window makeKeyAndVisible]; return YES;
}
- (void)applicationWillResignActive:(UIApplication *)application { [(BBGameView *)self.window.rootViewController.view suspend]; }
- (void)applicationWillTerminate:(UIApplication *)application { [(BBGameView *)self.window.rootViewController.view releasePlayBrightness]; }
- (void)applicationDidBecomeActive:(UIApplication *)application { [(BBGameView *)self.window.rootViewController.view resume]; }
@end

int main(int argc,char *argv[]) {
    @autoreleasepool { IOSClass_initialize(); NSString_class_(); return UIApplicationMain(argc,argv,nil,NSStringFromClass(BBAppDelegate.class)); }
}
