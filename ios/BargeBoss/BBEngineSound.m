#import "BBEngineSound.h"
#import <AVFoundation/AVFoundation.h>
#import "com/bargeboss/game/EngineAudio.h"
#import "com/bargeboss/game/Game.h"
#import "com/bargeboss/game/SoundEffects.h"
#import "com/bargeboss/game/MusicAudio.h"
#import "com/bargeboss/game/AmbienceAudio.h"

@implementation BBEngineSound {
    AVAudioEngine *_engine;
    NSArray<AVAudioPlayerNode *> *_players;
    NSArray<AVAudioUnitVarispeed *> *_rates;
    NSArray<AVAudioPCMBuffer *> *_buffers;
    NSArray<AVAudioPlayer *> *_radio;
    BBGame *_radioGame;
    jint _radioSequence;
    AVAudioPlayer *_music,*_ambience;
    NSString *_ambienceAsset,*_ambienceLoaded;
    BOOL _ambienceLoading;
    float _ambienceGain;
    BOOL _playing,_interrupted,_failed,_sessionActive;
}
- (instancetype)init {
    if((self=[super init])) {
        _engine=[[AVAudioEngine alloc] init];
        NSMutableArray *players=[NSMutableArray array],*rates=[NSMutableArray array],*buffers=[NSMutableArray array];
        for(int i=0;i<BBEngineAudio_LAYERS;i++) {
            NSString *path=[@"assets/" stringByAppendingString:[BBEngineAudio assetWithInt:i]];
            NSURL *url=[NSBundle.mainBundle.resourceURL URLByAppendingPathComponent:path];
            NSError *error=nil;
            AVAudioFile *file=[[AVAudioFile alloc] initForReading:url error:&error];
            if(!file){NSLog(@"Engine sound unavailable: %@",error);_failed=YES;break;}
            AVAudioPCMBuffer *buffer=[[AVAudioPCMBuffer alloc] initWithPCMFormat:file.processingFormat frameCapacity:(AVAudioFrameCount)file.length];
            if(![file readIntoBuffer:buffer error:&error]){NSLog(@"Engine sound decode failed: %@",error);_failed=YES;break;}
            AVAudioPlayerNode *player=[[AVAudioPlayerNode alloc] init];
            AVAudioUnitVarispeed *rate=[[AVAudioUnitVarispeed alloc] init];
            [_engine attachNode:player];[_engine attachNode:rate];
            [_engine connect:player to:rate format:buffer.format];
            [_engine connect:rate to:_engine.mainMixerNode format:buffer.format];
            [players addObject:player];[rates addObject:rate];[buffers addObject:buffer];
        }
        NSMutableArray *radio=[NSMutableArray array];
        for(int cue=0;cue<BBSoundEffects_COUNT;cue++){
            NSURL *url=[NSBundle.mainBundle.resourceURL URLByAppendingPathComponent:[@"assets/" stringByAppendingString:[BBSoundEffects assetWithInt:cue]]];
            AVAudioPlayer *clip=[[AVAudioPlayer alloc] initWithContentsOfURL:url error:nil];
            if(clip){clip.volume=.85f;[clip prepareToPlay];[radio addObject:clip];}
        }
        if([BBMusicAudio available]){
            NSURL *musicURL=[NSBundle.mainBundle.resourceURL URLByAppendingPathComponent:[@"assets/" stringByAppendingString:[BBMusicAudio asset]]];
            _music=[[AVAudioPlayer alloc] initWithContentsOfURL:musicURL error:nil];
            _music.numberOfLoops=-1;[_music prepareToPlay];
        }
        _radio=radio;
        _players=players;_rates=rates;_buffers=buffers;[_engine prepare];
        [NSNotificationCenter.defaultCenter addObserver:self selector:@selector(interruption:) name:AVAudioSessionInterruptionNotification object:nil];
    }
    return self;
}
- (void)interruption:(NSNotification *)notification {
    if([notification.userInfo[AVAudioSessionInterruptionTypeKey] integerValue]==AVAudioSessionInterruptionTypeBegan){_interrupted=YES;[self stop];}
    else _interrupted=([notification.userInfo[AVAudioSessionInterruptionOptionKey] unsignedIntegerValue]&AVAudioSessionInterruptionOptionShouldResume)==0;
}
// At most one file prepares off-thread. Rapid level changes coalesce to the latest asset.
- (void)updateAmbience:(BBGame *)game {
    NSString *asset=[BBAmbienceAudio assetWithBBGame:game];
    _ambienceGain=[BBAmbienceAudio gainWithBBGame:game];
    if(![_ambienceAsset isEqualToString:asset]){[_ambience stop];_ambience=nil;_ambienceLoaded=nil;_ambienceAsset=asset;}
    if(!_ambienceLoading && ![_ambienceLoaded isEqualToString:asset] && _ambienceGain>0){
        _ambienceLoading=YES;
        NSURL *url=[NSBundle.mainBundle.resourceURL URLByAppendingPathComponent:[@"assets/" stringByAppendingString:asset]];
        __weak BBEngineSound *owner=self;
        dispatch_async(dispatch_get_global_queue(QOS_CLASS_UTILITY,0), ^{
            NSError *error=nil;
            AVAudioPlayer *prepared=[[AVAudioPlayer alloc] initWithContentsOfURL:url error:&error];
            prepared.numberOfLoops=-1;prepared.volume=0;[prepared prepareToPlay];
            if(!prepared)NSLog(@"Ambience unavailable: %@",error);
            dispatch_async(dispatch_get_main_queue(), ^{
                BBEngineSound *s=owner;if(!s)return;
                s->_ambienceLoading=NO;
                if([s->_ambienceAsset isEqualToString:asset]){s->_ambienceLoaded=asset;s->_ambience=prepared;}
            });
        });
    }
    _ambience.volume=_ambienceGain;
    if(_ambienceGain>0){if(!_ambience.playing)[_ambience play];}else [_ambience pause];
}
- (void)update:(BBGame *)game {
    BBGame *active=[game activeGame];
    if(active!=_radioGame){[self silence];_radioGame=active;_radioSequence=0;}
    if(_interrupted){_radioSequence=[BBSoundEffects sequenceWithBBGame:game];return;}
    BOOL enginesAudible=[BBEngineAudio audibleWithBBGame:game];
    BOOL effectsAudible=(enginesAudible || [BBSoundEffects titleEffectsActiveWithBBGame:game]) && !_failed;
    float musicGain=[BBMusicAudio gainWithBBGame:game];
    if(!effectsAudible && (musicGain<=0 || !_music)){_radioSequence=[BBSoundEffects sequenceWithBBGame:game];[self stop];return;}
    NSError *error=nil;
    if(!_sessionActive){
        AVAudioSession *session=AVAudioSession.sharedInstance;
        if(![session setCategory:AVAudioSessionCategoryAmbient error:&error] || ![session setActive:YES error:&error]){NSLog(@"Audio session failed: %@",error);return;}
        _sessionActive=YES;
    }
    [self updateAmbience:game];
    _music.volume=musicGain;
    if(musicGain>0){if(!_music.playing){
        BOOL started=[_music play];
#if BB_IOS_PROFILE
        NSLog(@"BargeBossMusic started=%d gain=%.3f position=%.3f duration=%.3f",started,musicGain,_music.currentTime,_music.duration);
#endif
    }}else [_music pause];
    if(!effectsAudible){_radioSequence=[BBSoundEffects sequenceWithBBGame:game];[self silence];return;}
    if(_playing && !enginesAudible){for(AVAudioPlayerNode *player in _players)[player stop];[_engine pause];_playing=NO;}
    if(enginesAudible && !_playing){
        if(![_engine startAndReturnError:&error]){NSLog(@"Engine audio start failed: %@",error);_failed=YES;return;}
        for(int i=0;i<BBEngineAudio_LAYERS;i++){
            _players[i].volume=[BBEngineAudio gainWithBBGame:game withInt:i];
            _rates[i].rate=[BBEngineAudio rateWithBBGame:game withInt:i];
            [_players[i] scheduleBuffer:_buffers[i] atTime:nil options:AVAudioPlayerNodeBufferLoops completionHandler:nil];
            [_players[i] play];
        }
        _playing=YES;
    }
    for(AVAudioPlayer *clip in _radio)clip.volume=[BBSoundEffects gainWithBBGame:game];
    jint sequence=[BBSoundEffects sequenceWithBBGame:game];
    if(sequence!=_radioSequence){
        _radioSequence=sequence;
        if(_radio.count==BBSoundEffects_COUNT && [BBSoundEffects audibleWithBBGame:game]){
            jint cue=[BBSoundEffects cueWithBBGame:game];
            for(jint i=0;i<_radio.count;i++)if([BBSoundEffects interruptsWithBBGame:game withInt:cue withInt:i])[_radio[i] stop];
            AVAudioPlayer *clip=_radio[cue];clip.currentTime=0;[clip play];
        }
    }
    for(int i=0;i<BBEngineAudio_LAYERS;i++){_players[i].volume=[BBEngineAudio gainWithBBGame:game withInt:i];_rates[i].rate=[BBEngineAudio rateWithBBGame:game withInt:i];}
}
- (void)silence {
    for(AVAudioPlayer *clip in _radio)[clip stop];
    if(!_playing)return;
    for(AVAudioPlayerNode *player in _players)[player stop];
    [_engine pause];_playing=NO;
}
- (void)stop {
    [self silence];[_music pause];_ambienceGain=0;[_ambience pause];
    if(_sessionActive)[AVAudioSession.sharedInstance setActive:NO withOptions:AVAudioSessionSetActiveOptionNotifyOthersOnDeactivation error:nil];
    _sessionActive=NO;
}
- (void)dealloc {[NSNotificationCenter.defaultCenter removeObserver:self];[self stop];}
@end
