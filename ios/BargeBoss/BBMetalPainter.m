#import "BBMetalPainter.h"
#import "com/bargeboss/game/WorldGrade.h"
#import "com/bargeboss/game/LightingProfile.h"
#import "com/bargeboss/game/SceneLighting.h"
#import "com/bargeboss/game/SurfaceMaterial.h"
#import "BBPainter.h"
#import "IOSPrimitiveArray.h"
#import "IOSObjectArray.h"
#import "com/bargeboss/game/SpriteAtlas.h"
#import "com/bargeboss/game/StaticLayer.h"
#import "com/bargeboss/game/WaterFoam.h"
#import "com/bargeboss/game/WaterReflection.h"
#import "com/bargeboss/game/SmokePuff.h"
#import <simd/simd.h>

typedef struct { vector_float2 position,uv; vector_float4 color; uint32_t kind; float phase,detail; vector_float4 light; } BBVertex;
@interface BBMetalBatch : NSObject
@property(nonatomic,strong) id<MTLTexture> texture;
@property(nonatomic) NSUInteger start,count,mode;
@end
@implementation BBMetalBatch
@end

@interface BBMetalPainter () {
    BBVertex *_vertices;
    NSUInteger _count,_capacity,_slot;
    id<MTLBuffer> _buffers[3];
    dispatch_semaphore_t _available;
}
@property(nonatomic,strong) BBLightingProfile *lightingProfile;
@property(atomic) NSUInteger lightingGeneration;
@property(nonatomic) double lightingPreparationMs;
@property(nonatomic,strong) id<MTLDevice> device;
@property(nonatomic,strong) id<MTLCommandQueue> queue;
@property(nonatomic,strong) id<MTLRenderPipelineState> pipeline,maskPipeline;
@property(nonatomic,strong) id<MTLDepthStencilState> normalStencil,pushStencil,popStencil;
@property(nonatomic,strong) id<MTLTexture> white,stencil,gradeSnapshot,gradeLut;
@property(nonatomic,strong) id<CAMetalDrawable> drawable;
@property(nonatomic,strong) BBNativePainter *resources,*preparationResources;
@property(nonatomic,strong) NSMutableSet<NSString *> *pending;
@property(nonatomic,strong) NSMutableSet<NSString *> *visiblePending,*residentKeys;
@property(nonatomic,strong) NSMutableSet<NSNumber *> *residentLayerIds;
@property(nonatomic) NSUInteger residentBytes,residentFallbacks,promotedPreparations;
@property(nonatomic,strong) dispatch_queue_t preparationQueue;
@property(nonatomic) NSUInteger directLayerFallbacks;
@property(nonatomic) BOOL waterShaders;
@property(nonatomic) NSUInteger waterFoamPatches,waterReflectionPatches,smokePatches,ropePatches,materialPatches,surfacePatches;
@property(nonatomic,strong) NSMutableDictionary<NSString *,id<MTLTexture>> *textures;
@property(nonatomic,strong) NSMutableOrderedSet<NSString *> *textureOrder;
@property(nonatomic,strong) NSMutableArray<BBMetalBatch *> *batches;
@property(nonatomic,strong) NSMutableArray<NSData *> *clips;
@property(nonatomic) NSUInteger textureBytes;
@property(nonatomic) NSUInteger textureBudget,textureUploads,textureEvictions,frameTextureBytes,peakFrameTextureBytes;
@property(nonatomic,strong) NSMutableSet<NSString *> *frameTextureKeys;
@property(nonatomic) vector_float4 transform;
@property(nonatomic) CGRect visibleBounds;
@property(nonatomic) MTLScissorRect scissor;
@property(atomic) double gpuMilliseconds;
@end

@implementation BBMetalPainter
- (BBLightingProfile *)lighting {return self.lightingProfile;}
- (void)lightingWithBBLightingProfile:(BBLightingProfile *)profile {
    if(self.lightingProfile==profile)return;
    self.lightingProfile=profile;self.lightingGeneration++;
    dispatch_async(self.preparationQueue, ^{[self.preparationResources lightingWithBBLightingProfile:profile];});
    [self.resources lightingWithBBLightingProfile:profile];
    [self.textures removeAllObjects];[self.textureOrder removeAllObjects];self.textureBytes=0;
    [self.pending removeAllObjects];[self.visiblePending removeAllObjects];[self.residentKeys removeAllObjects];[self.residentLayerIds removeAllObjects];self.residentBytes=0;[self.frameTextureKeys removeAllObjects];self.frameTextureBytes=0;
}
- (void)prepareSceneWithBBLightingProfile:(BBLightingProfile *)profile withIntArray:(IOSIntArray *)atlases {
    CFTimeInterval started=CACurrentMediaTime();
    [self lightingWithBBLightingProfile:profile];
    for(int i=0;i<atlases->size_;i++)for(int f=0;f<[BBSpriteAtlas countWithInt:IOSIntArray_Get(atlases,i)];f++){
        int atlas=IOSIntArray_Get(atlases,i);
        NSString *key=[NSString stringWithFormat:@"sprite:%@:%d:%d",[profile key],atlas,f];
        [self storeTexture:[self makeTexture:[self.resources frame:f atlas:atlas]] key:key mayEvict:YES];
    }
    self.lightingPreparationMs=(CACurrentMediaTime()-started)*1000;
}

// The shared stage manifest owns which kernels are required. Keep both native
// density buckets under a 1 MiB reservation inside (not beyond) the texture budget.
- (void)prepareResidentLayersWithBBStaticLayerArray:(IOSObjectArray *)layers {
    [self.residentKeys removeAllObjects];[self.residentLayerIds removeAllObjects];self.residentBytes=0;
    NSUInteger required=0;
    for(int i=0;i<layers->size_;i++){
        BBStaticLayer *layer=IOSObjectArray_Get(layers,i);
        for(int scale=1;scale<=2;scale++){float d=[BBStaticLayer rasterScaleWithFloat:scale];required+=(NSUInteger)ceil([layer width]*d)*(NSUInteger)ceil([layer height]*d)*4;}
    }
    if(required>1024*1024)return;
    for(int i=0;i<layers->size_;i++){
        BBStaticLayer *layer=IOSObjectArray_Get(layers,i);[self.residentLayerIds addObject:@([layer key])];
        for(int scale=1;scale<=2;scale++){
            NSString *key=[NSString stringWithFormat:@"layer:%@:%d:%g",[self.lightingProfile key],[layer key],[BBStaticLayer rasterScaleWithFloat:scale]];
            [self.residentKeys addObject:key];
            if(!self.textures[key])[self storeTexture:[self makeTexture:[self.resources imageForLayer:layer scale:scale]] key:key mayEvict:YES];
            id<MTLTexture> texture=self.textures[key];self.residentBytes+=texture.width*texture.height*4;
        }
    }
}

- (instancetype)init {
    if((self=[super init])) {
        self.lightingProfile=[BBLightingProfile presetWithInt:2];
        self.device=MTLCreateSystemDefaultDevice();
        if(!self.device) return nil;
        self.queue=[self.device newCommandQueue];
        self.waterShaders=![NSProcessInfo.processInfo.arguments containsObject:@"--ios-water-textures"];
        self.resources=[[BBNativePainter alloc] init];
        self.preparationResources=[[BBNativePainter alloc] init];
        self.preparationQueue=dispatch_queue_create("com.bargeboss.metal.prepare",dispatch_queue_attr_make_with_qos_class(DISPATCH_QUEUE_SERIAL,QOS_CLASS_USER_INITIATED,0));
        self.pending=[NSMutableSet set];self.visiblePending=[NSMutableSet set];self.residentKeys=[NSMutableSet set];self.residentLayerIds=[NSMutableSet set];
        self.textures=[NSMutableDictionary dictionary];self.textureOrder=[NSMutableOrderedSet orderedSet];
        self.textureBudget=160*1024*1024;self.frameTextureKeys=[NSMutableSet set];
        for(NSString *arg in NSProcessInfo.processInfo.arguments) if([arg hasPrefix:@"--ios-texture-mib="])
            self.textureBudget=MAX(16,MIN(192,[[arg substringFromIndex:18] integerValue]))*1024*1024;
        self.batches=[NSMutableArray array];self.clips=[NSMutableArray array];
        _available=dispatch_semaphore_create(3);_slot=2;
        NSError *error=nil;
        id<MTLLibrary> library=[self.device newDefaultLibrary];
        if(!library) [NSException raise:@"MetalLibrary" format:@"%@",error];
        MTLRenderPipelineDescriptor *descriptor=[MTLRenderPipelineDescriptor new];
        descriptor.vertexFunction=[library newFunctionWithName:@"bbVertex"];
        descriptor.fragmentFunction=[library newFunctionWithName:@"bbFragment"];
        descriptor.colorAttachments[0].pixelFormat=MTLPixelFormatBGRA8Unorm;
        descriptor.stencilAttachmentPixelFormat=MTLPixelFormatStencil8;
        descriptor.colorAttachments[0].blendingEnabled=YES;
        descriptor.colorAttachments[0].sourceRGBBlendFactor=MTLBlendFactorOne;
        descriptor.colorAttachments[0].sourceAlphaBlendFactor=MTLBlendFactorOne;
        descriptor.colorAttachments[0].destinationRGBBlendFactor=MTLBlendFactorOneMinusSourceAlpha;
        descriptor.colorAttachments[0].destinationAlphaBlendFactor=MTLBlendFactorOneMinusSourceAlpha;
        self.pipeline=[self.device newRenderPipelineStateWithDescriptor:descriptor error:&error];
        if(!self.pipeline) [NSException raise:@"MetalPipeline" format:@"Color pipeline: %@",error];
        descriptor.colorAttachments[0].writeMask=MTLColorWriteMaskNone;
        self.maskPipeline=[self.device newRenderPipelineStateWithDescriptor:descriptor error:&error];
        if(!self.maskPipeline) [NSException raise:@"MetalPipeline" format:@"Mask pipeline: %@",error];
        self.normalStencil=[self stencilState:MTLStencilOperationKeep compare:MTLCompareFunctionEqual];
        self.pushStencil=[self stencilState:MTLStencilOperationIncrementClamp compare:MTLCompareFunctionAlways];
        self.popStencil=[self stencilState:MTLStencilOperationDecrementClamp compare:MTLCompareFunctionAlways];
        MTLTextureDescriptor *white=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:MTLPixelFormatBGRA8Unorm width:1 height:1 mipmapped:NO];
        self.white=[self.device newTextureWithDescriptor:white];uint32_t pixel=0xffffffff;
        [self.white replaceRegion:MTLRegionMake2D(0,0,1,1) mipmapLevel:0 withBytes:&pixel bytesPerRow:4];
    }
    return self;
}
- (void)dealloc {free(_vertices);}
- (id<MTLDepthStencilState>)stencilState:(MTLStencilOperation)operation compare:(MTLCompareFunction)compare {
    MTLStencilDescriptor *stencil=[MTLStencilDescriptor new];stencil.stencilCompareFunction=compare;
    stencil.depthStencilPassOperation=operation;stencil.readMask=255;stencil.writeMask=operation==MTLStencilOperationKeep?0:255;
    MTLDepthStencilDescriptor *descriptor=[MTLDepthStencilDescriptor new];descriptor.frontFaceStencil=stencil;descriptor.backFaceStencil=stencil;
    return [self.device newDepthStencilStateWithDescriptor:descriptor];
}
- (BOOL)startLayer:(CAMetalLayer *)layer scale:(float)scale offset:(CGPoint)offset bounds:(CGSize)bounds {
    if(dispatch_semaphore_wait(_available,DISPATCH_TIME_NOW)) return NO;
    layer.framebufferOnly=NO;
    self.drawable=[layer nextDrawable];
    if(!self.drawable) {dispatch_semaphore_signal(_available);return NO;}
    _slot=(_slot+1)%3;_count=0;[self.batches removeAllObjects];[self.clips removeAllObjects];
    NSUInteger width=self.drawable.texture.width,height=self.drawable.texture.height;
    if(!self.stencil || self.stencil.width!=width || self.stencil.height!=height) {
        MTLTextureDescriptor *d=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:MTLPixelFormatStencil8 width:width height:height mipmapped:NO];
        d.storageMode=MTLStorageModePrivate;d.usage=MTLTextureUsageRenderTarget;
        self.stencil=[self.device newTextureWithDescriptor:d];
    }
    self.transform=(vector_float4){2*scale/width,-2*scale/height,2*offset.x/width-1,1-2*offset.y/height};
    self.visibleBounds=CGRectMake(0,0,bounds.width,bounds.height);
    NSUInteger x=MIN(width,(NSUInteger)MAX(0,ceil(offset.x))),y=MIN(height,(NSUInteger)MAX(0,ceil(offset.y)));
    self.scissor=(MTLScissorRect){x,y,MIN(width-x,(NSUInteger)MAX(0,floor(bounds.width*scale))),MIN(height-y,(NSUInteger)MAX(0,floor(bounds.height*scale)))};
    return YES;
}
- (void)present {
    NSUInteger bytes=_count*sizeof(BBVertex);
    if(!_buffers[_slot] || _buffers[_slot].length<bytes) _buffers[_slot]=[self.device newBufferWithLength:MAX(bytes,256*1024) options:MTLResourceStorageModeShared];
    memcpy(_buffers[_slot].contents,_vertices,bytes);
    id<MTLCommandBuffer> command=[self.queue commandBuffer];
    MTLRenderPassDescriptor *pass=[MTLRenderPassDescriptor renderPassDescriptor];
    pass.colorAttachments[0].texture=self.drawable.texture;pass.colorAttachments[0].loadAction=MTLLoadActionClear;
    pass.colorAttachments[0].storeAction=MTLStoreActionStore;pass.colorAttachments[0].clearColor=MTLClearColorMake(16/255.0,30/255.0,37/255.0,1);
    pass.stencilAttachment.texture=self.stencil;pass.stencilAttachment.loadAction=MTLLoadActionClear;pass.stencilAttachment.storeAction=MTLStoreActionDontCare;
    id<MTLRenderCommandEncoder> encoder=[command renderCommandEncoderWithDescriptor:pass];
    [encoder setVertexBuffer:_buffers[_slot] offset:0 atIndex:0];vector_float4 transform=self.transform;
    [encoder setVertexBytes:&transform length:sizeof(transform) atIndex:1];
    [encoder setFragmentTexture:self.white atIndex:1];
    [encoder setStencilReferenceValue:0];[encoder setScissorRect:self.scissor];
    NSUInteger mode=NSUIntegerMax;id<MTLTexture> texture=nil;
    for(BBMetalBatch *batch in self.batches) {
        if(batch.mode==3){
            [encoder endEncoding];
            if(!self.gradeSnapshot || self.gradeSnapshot.width!=self.drawable.texture.width || self.gradeSnapshot.height!=self.drawable.texture.height){
                MTLTextureDescriptor *d=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:self.drawable.texture.pixelFormat width:self.drawable.texture.width height:self.drawable.texture.height mipmapped:NO];d.storageMode=MTLStorageModePrivate;d.usage=MTLTextureUsageShaderRead;self.gradeSnapshot=[self.device newTextureWithDescriptor:d];
            }
            id<MTLBlitCommandEncoder> blit=[command blitCommandEncoder];
            [blit copyFromTexture:self.drawable.texture sourceSlice:0 sourceLevel:0 sourceOrigin:MTLOriginMake(0,0,0) sourceSize:MTLSizeMake(self.drawable.texture.width,self.drawable.texture.height,1) toTexture:self.gradeSnapshot destinationSlice:0 destinationLevel:0 destinationOrigin:MTLOriginMake(0,0,0)];[blit endEncoding];
            encoder=[command renderCommandEncoderWithDescriptor:pass];
            [encoder setVertexBuffer:_buffers[_slot] offset:0 atIndex:0];[encoder setVertexBytes:&transform length:sizeof(transform) atIndex:1];
            [encoder setStencilReferenceValue:0];[encoder setScissorRect:self.scissor];[encoder setRenderPipelineState:self.pipeline];[encoder setDepthStencilState:self.normalStencil];
            [encoder setFragmentTexture:self.gradeSnapshot atIndex:0];[encoder setFragmentTexture:batch.texture atIndex:1];
            [encoder drawPrimitives:MTLPrimitiveTypeTriangle vertexStart:batch.start vertexCount:batch.count];mode=NSUIntegerMax;texture=nil;continue;
        }
        if(mode!=batch.mode) {
            mode=batch.mode;[encoder setRenderPipelineState:mode?self.maskPipeline:self.pipeline];
            [encoder setDepthStencilState:mode==1?self.pushStencil:mode==2?self.popStencil:self.normalStencil];
        }
        if(texture!=batch.texture) {texture=batch.texture;[encoder setFragmentTexture:texture atIndex:0];}
        [encoder drawPrimitives:MTLPrimitiveTypeTriangle vertexStart:batch.start vertexCount:batch.count];
    }
    [encoder endEncoding];[command presentDrawable:self.drawable];
    dispatch_semaphore_t available=_available;__weak BBMetalPainter *owner=self;
    [command addCompletedHandler:^(id<MTLCommandBuffer> completed) {
        owner.gpuMilliseconds=(completed.GPUEndTime-completed.GPUStartTime)*1000;
        dispatch_semaphore_signal(available);
    }];
    [command commit];self.drawable=nil;
}
- (void)append:(const BBVertex *)vertices count:(NSUInteger)count texture:(id<MTLTexture>)texture mode:(NSUInteger)mode {
    if(_count+count>_capacity) {_capacity=MAX(_count+count,MAX(8192,_capacity*2));_vertices=realloc(_vertices,_capacity*sizeof(BBVertex));}
    memcpy(_vertices+_count,vertices,count*sizeof(BBVertex));
    BBMetalBatch *batch=self.batches.lastObject;
    if(!batch || batch.texture!=texture || batch.mode!=mode) {
        batch=[BBMetalBatch new];batch.texture=texture;batch.start=_count;batch.mode=mode;[self.batches addObject:batch];
    }
    batch.count+=count;_count+=count;
}
static vector_float4 BBColor(jint argb) {
    uint32_t c=(uint32_t)argb;float a=(c>>24)/255.f;
    return (vector_float4){((c>>16)&255)/255.f*a,((c>>8)&255)/255.f*a,(c&255)/255.f*a,a};
}
- (void)triangle:(vector_float2)a b:(vector_float2)b c:(vector_float2)c color:(vector_float4)color mode:(NSUInteger)mode {
    BBVertex v[]={{a,{0,0},color},{b,{0,0},color},{c,{0,0},color}};[self append:v count:3 texture:self.white mode:mode];
}
- (id<MTLTexture>)cached:(NSString *)key {
    id<MTLTexture> result=self.textures[key];
    if(result) {[self.textureOrder removeObject:key];[self.textureOrder addObject:key];[self reference:key texture:result];}return result;
}
- (void)reference:(NSString *)key texture:(id<MTLTexture>)texture {
    if(![self.frameTextureKeys containsObject:key]) {
        [self.frameTextureKeys addObject:key];self.frameTextureBytes+=texture.width*texture.height*4;
        self.peakFrameTextureBytes=MAX(self.peakFrameTextureBytes,self.frameTextureBytes);
    }
}
- (NSDictionary *)diagnostics {return @{@"resident_layer_bytes":@(self.residentBytes),@"resident_layer_textures":@(self.residentKeys.count),@"resident_layer_fallbacks":@(self.residentFallbacks),@"promoted_layer_preparations":@(self.promotedPreparations),@"lighting_profile":[self.lightingProfile key],@"lighting_preparation_ms":@(self.lightingPreparationMs),@"surface_patches":@(self.surfacePatches),@"material_patches":@(self.materialPatches),@"rope_patches":@(self.ropePatches),@"smoke_patches":@(self.smokePatches),@"water_foam_patches":@(self.waterFoamPatches),@"water_reflection_patches":@(self.waterReflectionPatches),@"water_shaders":@(self.waterShaders),@"texture_bytes":@(self.textureBytes),@"texture_budget":@(self.textureBudget),@"uploads":@(self.textureUploads),@"evictions":@(self.textureEvictions),@"peak_frame_texture_bytes":@(self.peakFrameTextureBytes),@"vertex_capacity_bytes":@(_capacity*sizeof(BBVertex)),@"direct_layer_fallbacks":@(self.directLayerFallbacks),@"pending_preparations":@(self.pending.count)};}
- (id<MTLTexture>)makeTexture:(UIImage *)image {
    if(!image) return self.white;
    size_t width=CGImageGetWidth(image.CGImage),height=CGImageGetHeight(image.CGImage);
    CGColorSpaceRef space=CGColorSpaceCreateWithName(kCGColorSpaceSRGB);
    CGContextRef ctx=CGBitmapContextCreate(NULL,width,height,8,width*4,space,kCGBitmapByteOrder32Little|kCGImageAlphaPremultipliedFirst);CGColorSpaceRelease(space);
    if(!ctx) return self.white;
    CGContextSetBlendMode(ctx,kCGBlendModeCopy);CGContextDrawImage(ctx,CGRectMake(0,0,width,height),image.CGImage);
    MTLTextureDescriptor *d=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:MTLPixelFormatBGRA8Unorm width:width height:height mipmapped:NO];
    d.usage=MTLTextureUsageShaderRead;
    id<MTLTexture> texture=[self.device newTextureWithDescriptor:d];
    [texture replaceRegion:MTLRegionMake2D(0,0,width,height) mipmapLevel:0 withBytes:CGBitmapContextGetData(ctx) bytesPerRow:width*4];CGContextRelease(ctx);
    return texture;
}
- (void)storeTexture:(id<MTLTexture>)texture key:(NSString *)key mayEvict:(BOOL)evict {
    if(self.textures[key] || !texture) return;
    NSUInteger bytes=texture.width*texture.height*4;
    const NSUInteger budget=self.textureBudget;
    if(bytes>budget || (!evict && self.textureBytes+bytes>budget))return;
    self.textureUploads++;
    while(self.textureBytes+bytes>budget && self.textureOrder.count) {
        NSUInteger index=0;while(index<self.textureOrder.count && [self.residentKeys containsObject:self.textureOrder[index]])index++;
        if(index==self.textureOrder.count)return;
        NSString *oldKey=self.textureOrder[index];id<MTLTexture> old=self.textures[oldKey];self.textureBytes-=old.width*old.height*4;
        [self.textures removeObjectForKey:oldKey];[self.textureOrder removeObjectAtIndex:index];
        self.textureEvictions++;
    }
    if(bytes<=budget) {self.textures[key]=texture;[self.textureOrder addObject:key];self.textureBytes+=bytes;}
 }
- (id<MTLTexture>)upload:(UIImage *)image key:(NSString *)key {
    id<MTLTexture> texture=[self makeTexture:image];[self storeTexture:texture key:key mayEvict:YES];
    [self reference:key texture:texture];return texture;
}
- (void)prefetchAtlas:(jint)atlas frame:(jint)frame {
    NSString *key=[NSString stringWithFormat:@"sprite:%@:%d:%d",[self.lightingProfile key],atlas,frame];
    if(self.textures[key] || [self.pending containsObject:key] || self.pending.count>=8
            || self.textureBytes+4*1024*1024>self.textureBudget)return;
    [self.pending addObject:key];
    BBLightingProfile *snapshot=self.lightingProfile;NSUInteger generation=self.lightingGeneration;
    dispatch_async(self.preparationQueue, ^{ @autoreleasepool {
        if(self.lightingGeneration!=generation)return;
        [self.preparationResources lightingWithBBLightingProfile:snapshot];
        id<MTLTexture> texture=[self makeTexture:[self.preparationResources frame:frame atlas:atlas]];
        dispatch_async(dispatch_get_main_queue(), ^{if(self.lightingGeneration!=generation)return;[self.pending removeObject:key];[self storeTexture:texture key:key mayEvict:NO];});
    }});
}
- (id<MTLTexture>)texture:(jint)atlas frame:(jint)frame {
    NSString *key=[NSString stringWithFormat:@"sprite:%@:%d:%d",[self.lightingProfile key],atlas,frame];
    id<MTLTexture> texture=[self cached:key]?:[self upload:[self.resources frame:frame atlas:atlas] key:key];
    int count=[BBSpriteAtlas countWithInt:atlas];
    if(count==32 || count==64) {[self prefetchAtlas:atlas frame:(frame+1)%count];[self prefetchAtlas:atlas frame:(frame+count-1)%count];}
    return texture;
}
- (void)quad:(vector_float2)p a:(vector_float2)a b:(vector_float2)b texture:(id<MTLTexture>)texture alpha:(float)alpha {
    vector_float4 color={alpha,alpha,alpha,alpha};
    BBVertex v[]={{p,{0,0},color},{p+a,{1,0},color},{p+b,{0,1},color},
        {p+a,{1,0},color},{p+a+b,{1,1},color},{p+b,{0,1},color}};
    [self append:v count:6 texture:texture mode:0];
}
- (void)ropeSegmentWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)xx withFloat:(jfloat)yy withFloat:(jfloat)width withFloat:(jfloat)from withFloat:(jfloat)to withInt:(jint)argb {
    float dx=xx-x,dy=yy-y,len=hypotf(dx,dy);if(len<.001f || width<=0)return;
    vector_float2 n={-dy/len*width*.5f,dx/len*width*.5f},a={x,y},b={xx,yy};
    vector_float4 color=BBColor(argb);self.ropePatches++;
    BBVertex v[]={{a-n,{from,0},color,10,0},{b-n,{to,0},color,10,0},{a+n,{from,1},color,10,0},
        {b-n,{to,0},color,10,0},{b+n,{to,1},color,10,0},{a+n,{from,1},color,10,0}};
    [self append:v count:6 texture:self.white mode:0];
}
- (void)shorelineWithFloatArray:(IOSFloatArray *)xy withFloatArray:(IOSFloatArray *)uv withFloat:(jfloat)phase withFloat:(jfloat)energy withInt:(jint)kind withInt:(jint)argb {
    int n=xy->size_/2;vector_float4 color=BBColor(argb);
    if(n<3 || xy->size_!=uv->size_ || color.w<=0)return;self.materialPatches++;
    for(int i=1;i<n-1;i++) {
        int indices[3]={0,i,i+1};BBVertex v[3];
        for(int j=0;j<3;j++){int k=indices[j]*2;v[j]=(BBVertex){{xy->buffer_[k],xy->buffer_[k+1]},{uv->buffer_[k],uv->buffer_[k+1]},color,(uint32_t)(20+kind),phase,energy};}
        [self append:v count:3 texture:self.white mode:0];
    }
}
- (void)surfacePolygonWithFloatArray:(IOSFloatArray *)xy withFloatArray:(IOSFloatArray *)uv withInt:(jint)material withInt:(jint)argb withFloat:(jfloat)wetness {
    if(material==BBSurfaceMaterial_EMISSIVE){[self polyWithFloatArray:xy withInt:argb];return;}
    int n=xy->size_/2;vector_float4 color=BBColor([self.lightingProfile surfaceWithInt:argb withInt:material]);
    if(n<3 || xy->size_!=uv->size_ || color.w<=0)return;self.surfacePatches++;
    uint32_t kind=[BBSurfaceMaterial shaderKindWithInt:material];
    // BSP fragments and shore faces are convex, with matching stable UV vertices.
    for(int i=1;i<n-1;i++) {
        int indices[3]={0,i,i+1};BBVertex v[3];
        for(int j=0;j<3;j++){int k=indices[j]*2;v[j]=(BBVertex){{xy->buffer_[k],xy->buffer_[k+1]},{uv->buffer_[k],uv->buffer_[k+1]},color,kind,wetness,0};}
        [self append:v count:3 texture:self.white mode:0];
    }
}
- (void)materialWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)ax withFloat:(jfloat)ay withFloat:(jfloat)bx withFloat:(jfloat)by withInt:(jint)kind withFloat:(jfloat)detail withFloat:(jfloat)amount withInt:(jint)argb {
    vector_float4 color=BBColor(argb);if(color.w<=0 || amount<=0)return;self.materialPatches++;
    vector_float2 a={ax,ay},b={bx,by},p=(vector_float2){x,y}-(a+b)*.5f;uint32_t mode=kind>=42 && kind<=49?kind+19:11+kind; // arcade kinds 61..68 (60 is the world-grade composite)
    BBVertex v[]={{p,{0,0},color,mode,amount,detail},{p+a,{1,0},color,mode,amount,detail},{p+b,{0,1},color,mode,amount,detail},
        {p+a,{1,0},color,mode,amount,detail},{p+a+b,{1,1},color,mode,amount,detail},{p+b,{0,1},color,mode,amount,detail}};
    [self append:v count:6 texture:self.white mode:0];
}
- (void)smokePuffWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)radius withFloat:(jfloat)phase withInt:(jint)argb {
    if(!self.waterShaders) {[BBSmokePuff fallbackWithBBPainter:self withFloat:x withFloat:y withFloat:radius withInt:argb];return;}
    vector_float4 color=BBColor(argb);if(radius<=0 || color.w<=0)return;self.smokePatches++;
    vector_float2 a={radius*2,0},b={0,radius*2},p={x-radius,y-radius};
    BBVertex v[]={{p,{0,0},color,9,phase},{p+a,{1,0},color,9,phase},{p+b,{0,1},color,9,phase},
        {p+a,{1,0},color,9,phase},{p+a+b,{1,1},color,9,phase},{p+b,{0,1},color,9,phase}};
    [self append:v count:6 texture:self.white mode:0];
}
- (void)waterFoamWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)ax withFloat:(jfloat)ay withFloat:(jfloat)bx withFloat:(jfloat)by withFloat:(jfloat)phase withInt:(jint)kind withFloat:(jfloat)alpha {
    if(alpha<=.005f)return;
    if(!self.waterShaders) {
        if(kind<4)[self spriteAffineWithInt:BBSpriteAtlas_FOAM withInt:kind withFloat:x withFloat:y withFloat:ax withFloat:ay withFloat:bx withFloat:by withFloat:alpha];
        else [BBWaterFoam fallbackWithBBPainter:self withFloat:x withFloat:y withFloat:ax withFloat:ay withFloat:bx withFloat:by withFloat:phase withInt:kind withFloat:alpha];
        return;
    }
    vector_float2 a={ax,ay},b={bx,by},p=(vector_float2){x,y}-(a+b)*.5f;
    self.waterFoamPatches++;
    vector_float4 color={.90f*alpha,.99f*alpha,.97f*alpha,alpha};uint32_t mode=kind>=8?24+kind:2+kind;
    BBVertex v[]={{p,{0,0},color,mode,phase},{p+a,{1,0},color,mode,phase},{p+b,{0,1},color,mode,phase},
        {p+a,{1,0},color,mode,phase},{p+a+b,{1,1},color,mode,phase},{p+b,{0,1},color,mode,phase}};
    [self append:v count:6 texture:self.white mode:0];
}
- (void)waterReflectionWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)ax withFloat:(jfloat)ay withFloat:(jfloat)bx withFloat:(jfloat)by withFloat:(jfloat)phase withInt:(jint)argb {
    if(!self.waterShaders) {
        [BBWaterReflection fallbackWithBBPainter:self withFloat:x withFloat:y withFloat:ax withFloat:ay withFloat:bx withFloat:by withFloat:phase withInt:argb];return;
    }
    vector_float4 color=BBColor(argb);if(color.w<=0)return;self.waterReflectionPatches++;
    vector_float2 a={ax,ay},b={bx,by},p=(vector_float2){x,y}-(a+b)*.5f;
    BBVertex v[]={{p,{0,0},color,8,phase},{p+a,{1,0},color,8,phase},{p+b,{0,1},color,8,phase},
        {p+a,{1,0},color,8,phase},{p+a+b,{1,1},color,8,phase},{p+b,{0,1},color,8,phase}};
    [self append:v count:6 texture:self.white mode:0];
}
// Metal already coalesces adjacent triangles; shared polygon batches are expanded below.
- (jboolean)prefersPolygonBatches {return NO;}
// Java interface defaults are not inherited by handwritten Objective-C hosts.
- (jboolean)retainedSurfacesWithBBStaticLayer:(BBStaticLayer *)layer withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)scale {return NO;}
- (jboolean)preparesLayers {return YES;}
- (void)prepareLayerWithBBStaticLayer:(BBStaticLayer *)layer withFloat:(jfloat)scale {
    [self prepareLayer:layer scale:scale visible:NO];
}
- (void)prepareLayer:(BBStaticLayer *)layer scale:(float)scale visible:(BOOL)visible {
    if(![layer backgroundSafe])return;
    NSString *key=[NSString stringWithFormat:@"layer:%@:%d:%g",[self.lightingProfile key],[layer key],[BBStaticLayer rasterScaleWithFloat:scale]];
    if(self.textures[key])return;
    if([self.pending containsObject:key]){
        if(visible && ![self.visiblePending containsObject:key]){[self.visiblePending addObject:key];self.promotedPreparations++;}
        return;
    }
    if(self.pending.count>=(visible?12:4))return;
    [self.pending addObject:key];if(visible)[self.visiblePending addObject:key];
    BBLightingProfile *snapshot=self.lightingProfile;NSUInteger generation=self.lightingGeneration;
    dispatch_async(self.preparationQueue, ^{ @autoreleasepool {
        if(self.lightingGeneration!=generation)return;
        [self.preparationResources lightingWithBBLightingProfile:snapshot];
        id<MTLTexture> texture=[self makeTexture:[self.preparationResources imageForLayer:layer scale:scale]];
        dispatch_async(dispatch_get_main_queue(), ^{
            if(self.lightingGeneration!=generation)return;
            BOOL admit=[self.visiblePending containsObject:key];
            [self.pending removeObject:key];[self.visiblePending removeObject:key];
            [self storeTexture:texture key:key mayEvict:admit];
        });
    }});
}
- (jboolean)supportsWorldGrade {return YES;}
- (jboolean)fastWorldGrade {return YES;}
- (void)beginWorldGradeWithFloat:(jfloat)width withFloat:(jfloat)height {}
- (void)endWorldGradeWithFloat:(jfloat)time {
    NSAssert(self.clips.count==0,@"Grade inside stencil scope");
    if(!self.gradeLut){
        IOSIntArray *pixels=[BBWorldGrade pixels];NSMutableData *bytes=[NSMutableData dataWithLength:289*68*4];uint8_t *p=bytes.mutableBytes;
        for(int i=0;i<pixels->size_;i++){uint32_t c=IOSIntArray_Get(pixels,i);p[i*4]=c>>16;p[i*4+1]=c>>8;p[i*4+2]=c;p[i*4+3]=255;}
        MTLTextureDescriptor *d=[MTLTextureDescriptor texture2DDescriptorWithPixelFormat:MTLPixelFormatRGBA8Unorm width:289 height:68 mipmapped:NO];d.usage=MTLTextureUsageShaderRead;self.gradeLut=[self.device newTextureWithDescriptor:d];[self.gradeLut replaceRegion:MTLRegionMake2D(0,0,289,68) mipmapLevel:0 withBytes:p bytesPerRow:289*4];
    }
    BBVertex v[6]={0};int corners[]={0,1,2,1,3,2};for(int k=0;k<6;k++){int c=corners[k];v[k].position=(vector_float2){(c&1)*self.visibleBounds.size.width,(c>>1)*self.visibleBounds.size.height};v[k].color=(vector_float4){1,1,1,1};v[k].kind=60;v[k].phase=[BBWorldGrade timeWithFloat:time];}
    [self append:v count:6 texture:self.gradeLut mode:3];
}
- (void)beginFrame {self.surfacePatches=0;self.materialPatches=0;self.waterFoamPatches=0;self.waterReflectionPatches=0;self.smokePatches=0;self.ropePatches=0;[self.resources beginFrame];[self.frameTextureKeys removeAllObjects];self.frameTextureBytes=0;}
- (void)layerWithBBStaticLayer:(BBStaticLayer *)layer withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)scale withFloat:(jfloat)alpha {
    float w=[layer width]*scale,h=[layer height]*scale;
    if(alpha<=0 || !CGRectIntersectsRect(self.visibleBounds,CGRectMake(x,y,w,h)))return;
    NSString *key=[NSString stringWithFormat:@"layer:%@:%d:%g",[self.lightingProfile key],[layer key],[BBStaticLayer rasterScaleWithFloat:scale]];
    id<MTLTexture> texture=[self cached:key];
    if(!texture && [layer backgroundSafe]) {
        [self prepareLayer:layer scale:scale visible:YES];self.directLayerFallbacks++;
        if([self.residentLayerIds containsObject:@([layer key])])self.residentFallbacks++;
        float width=self.visibleBounds.size.width,height=self.visibleBounds.size.height;
        float left=fmaxf(0,x),right=fminf(width,x+w),top=fmaxf(0,y),bottom=fminf(height,y+h);
        float rectangles[][4]={{0,0,left,height},{right,0,width,height},{left,0,right,top},{left,bottom,right,height}};
        IOSFloatArray *outside=[IOSFloatArray arrayWithLength:48];
        for(int i=0;i<4;i++){float *r=rectangles[i],*v=outside->buffer_+i*12;
            float points[]={r[0],r[1],r[2],r[1],r[0],r[3],r[2],r[1],r[2],r[3],r[0],r[3]};memcpy(v,points,sizeof(points));}
        [self pushClipOutsideWithFloatArray:outside];
        @try {[layer drawWithBBPainter:self withFloat:x withFloat:y withFloat:scale withFloat:alpha];}
        @finally {[self popClip];}
        return;
    }
    if(!texture) texture=[self upload:[self.resources imageForLayer:layer scale:scale] key:key];
    [self quad:(vector_float2){x,y} a:(vector_float2){w,0} b:(vector_float2){0,h} texture:texture alpha:alpha];
}
- (void)normalSpriteWithInt:(jint)frame withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)w withFloat:(jfloat)h withFloat:(jfloat)nx withFloat:(jfloat)ny withFloat:(jfloat)nz withFloat:(jfloat)radius withInt:(jint)argb withFloat:(jfloat)alpha {
    if(alpha<=.001f)return;
    vector_float2 p={x-w*.5f,y-h*.7f},a={w,0},b={0,h};
    vector_float4 color={((argb>>16)&255)/255.f*alpha,((argb>>8)&255)/255.f*alpha,(argb&255)/255.f*alpha,alpha},light={nx,ny,nz,radius};
    BBVertex v[]={{p,{0,0},color,30,0,0,light},{p+a,{1,0},color,30,0,0,light},{p+b,{0,1},color,30,0,0,light},
        {p+a,{1,0},color,30,0,0,light},{p+a+b,{1,1},color,30,0,0,light},{p+b,{0,1},color,30,0,0,light}};
    [self append:v count:6 texture:[self texture:BBSpriteAtlas_MOORED_NORMALS frame:frame] mode:0];
}
- (void)spriteWithInt:(jint)atlas withInt:(jint)frame withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)width withFloat:(jfloat)height withFloat:(jfloat)rotation withFloat:(jfloat)alpha {
    if(alpha<=0)return;
    width*=[BBSpriteAtlas widthScaleWithInt:atlas withInt:frame];height*=[BBSpriteAtlas heightScaleWithInt:atlas withInt:frame];
    float c=cosf(rotation),s=sinf(rotation),px=[BBSpriteAtlas pivotXWithInt:atlas withInt:frame],py=[BBSpriteAtlas pivotYWithInt:atlas withInt:frame];
    vector_float2 a={width*c,width*s},b={-height*s,height*c},p=(vector_float2){x,y}-a*px-b*py;
    float left=fminf(fminf(p.x,p.x+a.x),fminf(p.x+b.x,p.x+a.x+b.x));
    float top=fminf(fminf(p.y,p.y+a.y),fminf(p.y+b.y,p.y+a.y+b.y));
    if(!CGRectIntersectsRect(self.visibleBounds,CGRectMake(left,top,fabsf(a.x)+fabsf(b.x),fabsf(a.y)+fabsf(b.y)))) return;
    [self quad:p a:a b:b texture:[self texture:atlas frame:frame] alpha:alpha];
}
- (void)spriteTintWithInt:(jint)atlas withInt:(jint)frame withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)w withFloat:(jfloat)h withFloat:(jfloat)rotation withFloat:(jfloat)alpha withInt:(jint)tint {
    if(alpha<=0)return;w*=[BBSpriteAtlas widthScaleWithInt:atlas withInt:frame];h*=[BBSpriteAtlas heightScaleWithInt:atlas withInt:frame];
    float c=cosf(rotation),s=sinf(rotation);vector_float2 a={w*c,w*s},b={-h*s,h*c},p=(vector_float2){x,y}-a*[BBSpriteAtlas pivotXWithInt:atlas withInt:frame]-b*[BBSpriteAtlas pivotYWithInt:atlas withInt:frame];
    vector_float4 color=BBColor(tint)*alpha;
    BBVertex v[]={{p,{0,0},color},{p+a,{1,0},color},{p+b,{0,1},color},{p+a,{1,0},color},{p+a+b,{1,1},color},{p+b,{0,1},color}};
    [self append:v count:6 texture:[self texture:atlas frame:frame] mode:0];
}
- (void)spriteAffineWithInt:(jint)atlas withInt:(jint)frame withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)ax withFloat:(jfloat)ay withFloat:(jfloat)bx withFloat:(jfloat)by withFloat:(jfloat)alpha {
    if(alpha<=0)return;
    vector_float2 a={ax,ay},b={bx,by},p=(vector_float2){x,y}-a*[BBSpriteAtlas pivotXWithInt:atlas withInt:frame]-b*[BBSpriteAtlas pivotYWithInt:atlas withInt:frame];
    [self quad:p a:a b:b texture:[self texture:atlas frame:frame] alpha:alpha];
}
- (void)spriteBlendWithInt:(jint)atlas withInt:(jint)a withInt:(jint)b withFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)w withFloat:(jfloat)h withFloat:(jfloat)rotation withFloat:(jfloat)blend withFloat:(jfloat)alpha {
    blend=fmaxf(0,fminf(1,blend));
    if(a==b || blend==0 || blend==1) {[self spriteWithInt:atlas withInt:blend==1?b:a withFloat:x withFloat:y withFloat:w withFloat:h withFloat:rotation withFloat:alpha];return;}
    // Initial fast path: source-over crossfade. Exact premultiplied group blending
    // remains on the CG reference path until a dedicated two-texture shader lands.
    [self spriteWithInt:atlas withInt:a withFloat:x withFloat:y withFloat:w withFloat:h withFloat:rotation withFloat:alpha*(1-blend)];
    [self spriteWithInt:atlas withInt:b withFloat:x withFloat:y withFloat:w withFloat:h withFloat:rotation withFloat:alpha*blend];
}
- (void)rectWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)w withFloat:(jfloat)h withInt:(jint)c {
    vector_float4 color=BBColor(c);if(color.w<=0)return;
    [self triangle:(vector_float2){x,y} b:(vector_float2){x+w,y} c:(vector_float2){x,y+h} color:color mode:0];
    [self triangle:(vector_float2){x+w,y} b:(vector_float2){x+w,y+h} c:(vector_float2){x,y+h} color:color mode:0];
}
- (void)circleWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)r withInt:(jint)c {
    vector_float4 color=BBColor(c);if(color.w<=0 || r<=0)return;
    BBVertex v[]={{{x-r,y-r},{0,0},color,1},{{x+r,y-r},{1,0},color,1},{{x-r,y+r},{0,1},color,1},
        {{x+r,y-r},{1,0},color,1},{{x+r,y+r},{1,1},color,1},{{x-r,y+r},{0,1},color,1}};
    [self append:v count:6 texture:self.white mode:0];
}
- (void)lineWithFloat:(jfloat)x withFloat:(jfloat)y withFloat:(jfloat)xx withFloat:(jfloat)yy withFloat:(jfloat)width withInt:(jint)c {
    float dx=xx-x,dy=yy-y,length=hypotf(dx,dy);if(length<=0)return;
    float nx=-dy/length*width/2,ny=dx/length*width/2;vector_float4 color=BBColor(c);if(color.w<=0)return;
    [self triangle:(vector_float2){x+nx,y+ny} b:(vector_float2){xx+nx,yy+ny} c:(vector_float2){x-nx,y-ny} color:color mode:0];
    [self triangle:(vector_float2){xx+nx,yy+ny} b:(vector_float2){xx-nx,yy-ny} c:(vector_float2){x-nx,y-ny} color:color mode:0];
    [self circleWithFloat:x withFloat:y withFloat:width/2 withInt:c];[self circleWithFloat:xx withFloat:yy withFloat:width/2 withInt:c];
}
- (void)shadedTriangleWithFloat:(jfloat)ax withFloat:(jfloat)ay withInt:(jint)ac withFloat:(jfloat)bx withFloat:(jfloat)by withInt:(jint)bc withFloat:(jfloat)cx withFloat:(jfloat)cy withInt:(jint)cc {
    BBVertex vertices[]={{{ax,ay},{0,0},BBColor(ac)},{{bx,by},{0,0},BBColor(bc)},{{cx,cy},{0,0},BBColor(cc)}};
    [self append:vertices count:3 texture:self.white mode:0];
}
- (void)convexQuadWithFloat:(jfloat)ax withFloat:(jfloat)ay withFloat:(jfloat)bx withFloat:(jfloat)by withFloat:(jfloat)cx withFloat:(jfloat)cy withFloat:(jfloat)dx withFloat:(jfloat)dy withInt:(jint)argb {
    vector_float4 color=BBColor(argb);if(color.w<=0)return;
    vector_float2 a={ax,ay},b={bx,by},c={cx,cy},d={dx,dy};
    BBVertex vertices[]={{d,{0,0},color},{a,{0,0},color},{b,{0,0},color},
                         {d,{0,0},color},{b,{0,0},color},{c,{0,0},color}};
    [self append:vertices count:6 texture:self.white mode:0];
}
- (void)polyWithFloatArray:(IOSFloatArray *)xy withInt:(jint)c {
    vector_float4 color=BBColor(c);if(color.w<=0)return;
    // Shared painter polygons are emitted as simple contours; ear clipping also
    // handles the concave machinery/shore shapes without changing their order.
    int n=xy->size_/2;if(n<3)return;
    int indices[n];float area=0;for(int i=0;i<n;i++){indices[i]=i;int j=(i+1)%n;area+=xy->buffer_[i*2]*xy->buffer_[j*2+1]-xy->buffer_[j*2]*xy->buffer_[i*2+1];}
    float sign=area<0?-1:1;
    int remaining=n,guard=n*n;
    while(remaining>=3 && guard-->0) {
        BOOL found=NO;
        for(int i=0;i<remaining;i++) {
            int ia=indices[(i+remaining-1)%remaining],ib=indices[i],ic=indices[(i+1)%remaining];
            vector_float2 a={xy->buffer_[ia*2],xy->buffer_[ia*2+1]},b={xy->buffer_[ib*2],xy->buffer_[ib*2+1]},d={xy->buffer_[ic*2],xy->buffer_[ic*2+1]};
            float cross=(b.x-a.x)*(d.y-a.y)-(b.y-a.y)*(d.x-a.x);if(cross*sign<=0)continue;
            BOOL inside=NO;
            for(int j=0;j<remaining;j++) {int k=indices[j];if(k==ia || k==ib || k==ic)continue;float x=xy->buffer_[k*2],y=xy->buffer_[k*2+1];
                if(((b.x-a.x)*(y-a.y)-(b.y-a.y)*(x-a.x))*sign>=0 && ((d.x-b.x)*(y-b.y)-(d.y-b.y)*(x-b.x))*sign>=0 && ((a.x-d.x)*(y-d.y)-(a.y-d.y)*(x-d.x))*sign>=0){inside=YES;break;}}
            if(inside)continue;
            [self triangle:a b:b c:d color:color mode:0];memmove(indices+i,indices+i+1,(remaining-i-1)*sizeof(int));remaining--;found=YES;break;
        }
        if(!found)break;
    }
}
- (void)polygonsWithFloatArray2:(IOSObjectArray *)xy withInt:(jint)count withInt:(jint)c {
    for(jint i=0;i<count;i++) [self polyWithFloatArray:(IOSFloatArray *)IOSObjectArray_Get(xy,i) withInt:c];
}
- (void)clipData:(NSData *)data mode:(NSUInteger)mode {
    const float *xy=data.bytes;
    for(NSUInteger i=0;i+5<data.length/sizeof(float);i+=6) [self triangle:(vector_float2){xy[i],xy[i+1]} b:(vector_float2){xy[i+2],xy[i+3]} c:(vector_float2){xy[i+4],xy[i+5]} color:(vector_float4){1,1,1,1} mode:mode];
}
- (jboolean)supportsUnionClips {return NO;}
- (void)beginSurfaceBatch {}
- (void)endSurfaceBatch {}
- (void)beginWaterFoamBatch {}
- (void)endWaterFoamBatch {}
- (void)pushClipOutsideWithFloatArray:(IOSFloatArray *)triangles {
    NSData *data=[NSData dataWithBytes:triangles->buffer_ length:triangles->size_*sizeof(float)];[self.clips addObject:data];[self clipData:data mode:1];
}
- (void)popClip {NSData *data=self.clips.lastObject;if(data){[self clipData:data mode:2];[self.clips removeLastObject];}}
@end
