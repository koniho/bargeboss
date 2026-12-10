// Native drawing transport only. Java owns all geometry, order, time and gameplay.
#define VK_USE_PLATFORM_ANDROID_KHR
#include <vulkan/vulkan.h>
#include <android/native_window_jni.h>
#include <android/asset_manager_jni.h>
#include <android/bitmap.h>
#include <jni.h>
#include <vector>
#include <unordered_map>
#include <stdexcept>
#include <cstring>
#include <algorithm>
#include <string>
#include <chrono>
#include <cmath>
#include <thread>
#include <mutex>
#include <condition_variable>
#include <time.h>
#include <android/log.h>

static void check(VkResult r,const char* what){if(r!=VK_SUCCESS)throw std::runtime_error(std::string(what)+": "+std::to_string(r));}
struct Buffer {VkBuffer handle=VK_NULL_HANDLE;VkDeviceMemory memory=VK_NULL_HANDLE;void* mapped=nullptr;VkDeviceSize size=0;};
struct Texture {VkImage image=VK_NULL_HANDLE;VkDeviceMemory memory=VK_NULL_HANDLE;VkImageView view=VK_NULL_HANDLE;};
// first is a float offset; count is vertices. Mode 5 uses six floats, all others sixteen.
struct Batch {int first,count,a,b,mode;};
struct Frame {std::vector<float> cachedVertices;std::vector<VkCommandBuffer> cachedCommands;std::vector<bool> validCommands;std::vector<Batch> cachedBatches;size_t cachedBytes=0;uint64_t cacheGeneration=0;float cachedTransform[5]{};bool timed=false;VkCommandBuffer command=VK_NULL_HANDLE;VkFence fence=VK_NULL_HANDLE;VkSemaphore acquired=VK_NULL_HANDLE;Buffer vertices;std::vector<Buffer> uploads;std::vector<VkCommandBuffer> uploadCommands;};
class Renderer {
public:
 static double now(){return std::chrono::duration<double,std::milli>(std::chrono::steady_clock::now().time_since_epoch()).count();}
 static double cpuNow(){timespec t{};clock_gettime(CLOCK_THREAD_CPUTIME_ID,&t);return t.tv_sec*1000.0+t.tv_nsec/1e6;}
 double waitTotal=0,encodeTotal=0,presentTotal=0,gpuTotal=0,presentCpuTotal=0;unsigned measured=0,gpuMeasured=0;VkQueryPool timingPool=VK_NULL_HANDLE;uint32_t timestampBits=0;float timestampPeriod=0;
 VkInstance instance=VK_NULL_HANDLE;VkSurfaceKHR surface=VK_NULL_HANDLE;VkPhysicalDevice physical=VK_NULL_HANDLE;VkDevice device=VK_NULL_HANDLE;VkQueue queue=VK_NULL_HANDLE;uint32_t family=0;
 ANativeWindow* window=nullptr;VkSwapchainKHR swapchain=VK_NULL_HANDLE;VkExtent2D extent{};VkFormat format=VK_FORMAT_UNDEFINED;
 VkRenderPass pass=VK_NULL_HANDLE;VkDescriptorSetLayout descriptorLayout=VK_NULL_HANDLE;VkDescriptorPool descriptors=VK_NULL_HANDLE;
 VkPipelineLayout layout=VK_NULL_HANDLE;VkPipeline pipelines[13]{};VkSampler sampler=VK_NULL_HANDLE;VkCommandPool pool=VK_NULL_HANDLE;
 Texture stencil,colorMsaa;VkSampleCountFlagBits samples=VK_SAMPLE_COUNT_1_BIT;
 size_t pendingUploadBytes=0;std::vector<Buffer> pendingUploads;std::vector<VkCommandBuffer> pendingCommands;
 VkFormat stencilFormat=VK_FORMAT_S8_UINT;
 std::vector<VkImage> images;std::vector<VkImageView> views;std::vector<VkFramebuffer> targets;std::vector<VkSemaphore> presented;
 Frame frames[2];uint32_t frame=0;std::unordered_map<int,Texture> textures;std::unordered_map<uint64_t,VkDescriptorSet> sets;
 std::vector<uint32_t> vertexCode,fragmentCode,flatVertexCode;
 struct Packet {std::vector<float> vertices;std::vector<Batch> batches;float w,h,scale,x,y;int state=0;};
 Packet packets[2];int pending=-1;bool stopping=false;std::string workerError;
 std::mutex packetMutex,renderMutex;std::condition_variable packetReady;std::thread worker;
 unsigned submitted=0,replaced=0,completed=0;
 VkSurfaceTransformFlagBitsKHR surfaceTransform=VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR;unsigned swapchainBuilds=0;
 int experimentFlags=0;uint64_t resourceGeneration=1;unsigned commandHits=0,commandMisses=0;
 void startWorker(){worker=std::thread([this]{
  for(;;){
   {std::unique_lock<std::mutex> lock(packetMutex);packetReady.wait(lock,[this]{return stopping||pending>=0;});if(stopping)return;}
   // All Vulkan queue/resource access is serialized; only drawing packets cross threads.
   std::lock_guard<std::mutex> rendering(renderMutex);int index;
   {std::lock_guard<std::mutex> lock(packetMutex);if(stopping)return;if(pending<0)continue;index=pending;pending=-1;packets[index].state=2;}
   Packet& p=packets[index];
   try{draw(p.vertices.data(),p.vertices.size()*sizeof(float),p.batches.data(),int(p.batches.size()),p.w,p.h,p.scale,p.x,p.y);}
   catch(const std::exception& e){std::lock_guard<std::mutex> lock(packetMutex);workerError=e.what();stopping=true;return;}
   {std::lock_guard<std::mutex> lock(packetMutex);p.state=0;completed++;if(completed%120==0)__android_log_print(ANDROID_LOG_INFO,"BargeBossVulkan","frames submitted=%u completed=%u replaced=%u",submitted,completed,replaced);}
  }
 });}
 void enqueue(const void* vertices,size_t bytes,const Batch* batches,int count,float w,float h,float scale,float x,float y){
  if(bytes>32*1024*1024||bytes%4||count<0||count>65536)throw std::runtime_error("Frame packet exceeds budget");
  std::lock_guard<std::mutex> lock(packetMutex);if(!workerError.empty())throw std::runtime_error(workerError);if(stopping)throw std::runtime_error("Renderer stopped");
  int index=pending;if(index>=0)replaced++;else index=packets[0].state==0?0:1;
  Packet& p=packets[index];if(p.state==2)throw std::runtime_error("No packet slot");
  p.vertices.resize(bytes/sizeof(float));memcpy(p.vertices.data(),vertices,bytes);p.batches.assign(batches,batches+count);p.w=w;p.h=h;p.scale=scale;p.x=x;p.y=y;p.state=1;pending=index;submitted++;packetReady.notify_one();
 }
 void discardQueued(){std::lock_guard<std::mutex> lock(packetMutex);if(pending>=0){packets[pending].state=0;pending=-1;replaced++;}}
 void stopWorker(){ {std::lock_guard<std::mutex> lock(packetMutex);stopping=true;packetReady.notify_all();}if(worker.joinable())worker.join();}

 uint32_t memoryType(uint32_t bits,VkMemoryPropertyFlags flags){VkPhysicalDeviceMemoryProperties p;vkGetPhysicalDeviceMemoryProperties(physical,&p);for(uint32_t i=0;i<p.memoryTypeCount;i++)if((bits&(1u<<i)) && (p.memoryTypes[i].propertyFlags&flags)==flags)return i;throw std::runtime_error("No compatible Vulkan memory");}
 Buffer buffer(VkDeviceSize size,VkBufferUsageFlags usage){Buffer b;b.size=size;VkBufferCreateInfo c{VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO};c.size=size;c.usage=usage;c.sharingMode=VK_SHARING_MODE_EXCLUSIVE;check(vkCreateBuffer(device,&c,nullptr,&b.handle),"buffer");VkMemoryRequirements r;vkGetBufferMemoryRequirements(device,b.handle,&r);VkMemoryAllocateInfo a{VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO};a.allocationSize=r.size;a.memoryTypeIndex=memoryType(r.memoryTypeBits,VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT|VK_MEMORY_PROPERTY_HOST_COHERENT_BIT);check(vkAllocateMemory(device,&a,nullptr,&b.memory),"buffer memory");check(vkBindBufferMemory(device,b.handle,b.memory,0),"bind buffer");check(vkMapMemory(device,b.memory,0,size,0,&b.mapped),"map buffer");return b;}
 void destroy(Buffer& b){if(b.mapped)vkUnmapMemory(device,b.memory);if(b.handle)vkDestroyBuffer(device,b.handle,nullptr);if(b.memory)vkFreeMemory(device,b.memory,nullptr);b={};}
 Texture image(uint32_t w,uint32_t h,VkFormat f,VkImageUsageFlags usage,VkImageAspectFlags aspect,VkSampleCountFlagBits sampleCount=VK_SAMPLE_COUNT_1_BIT){Texture t;VkImageCreateInfo c{VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO};c.imageType=VK_IMAGE_TYPE_2D;c.format=f;c.extent={w,h,1};c.mipLevels=1;c.arrayLayers=1;c.samples=sampleCount;c.tiling=VK_IMAGE_TILING_OPTIMAL;c.usage=usage;c.sharingMode=VK_SHARING_MODE_EXCLUSIVE;check(vkCreateImage(device,&c,nullptr,&t.image),"image");VkMemoryRequirements r;vkGetImageMemoryRequirements(device,t.image,&r);VkMemoryAllocateInfo a{VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO};a.allocationSize=r.size;a.memoryTypeIndex=memoryType(r.memoryTypeBits,VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);if(usage&VK_IMAGE_USAGE_TRANSIENT_ATTACHMENT_BIT){try{a.memoryTypeIndex=memoryType(r.memoryTypeBits,VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT|VK_MEMORY_PROPERTY_LAZILY_ALLOCATED_BIT);}catch(const std::runtime_error&){}}check(vkAllocateMemory(device,&a,nullptr,&t.memory),"image memory");check(vkBindImageMemory(device,t.image,t.memory,0),"bind image");VkImageViewCreateInfo v{VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO};v.image=t.image;v.viewType=VK_IMAGE_VIEW_TYPE_2D;v.format=f;v.subresourceRange={aspect,0,1,0,1};check(vkCreateImageView(device,&v,nullptr,&t.view),"image view");return t;}
 void destroy(Texture& t){if(t.view)vkDestroyImageView(device,t.view,nullptr);if(t.image)vkDestroyImage(device,t.image,nullptr);if(t.memory)vkFreeMemory(device,t.memory,nullptr);t={};}
 std::vector<uint32_t> code(AAssetManager* assets,const char* name){AAsset* a=AAssetManager_open(assets,name,AASSET_MODE_BUFFER);if(!a)throw std::runtime_error(name);size_t n=AAsset_getLength(a);std::vector<uint32_t> result((n+3)/4);if(AAsset_read(a,result.data(),n)!=int(n)){AAsset_close(a);throw std::runtime_error("Shader read failed");}AAsset_close(a);return result;}
 void init(JNIEnv* env,jobject javaSurface,jobject assets,int flags){
  experimentFlags=flags;
  window=ANativeWindow_fromSurface(env,javaSurface);if(!window)throw std::runtime_error("No Android surface");
  const char* extensions[]={VK_KHR_SURFACE_EXTENSION_NAME,VK_KHR_ANDROID_SURFACE_EXTENSION_NAME};VkApplicationInfo app{VK_STRUCTURE_TYPE_APPLICATION_INFO};app.pApplicationName="Barge Boss";app.apiVersion=VK_API_VERSION_1_0;
  VkInstanceCreateInfo ic{VK_STRUCTURE_TYPE_INSTANCE_CREATE_INFO};ic.pApplicationInfo=&app;ic.enabledExtensionCount=2;ic.ppEnabledExtensionNames=extensions;check(vkCreateInstance(&ic,nullptr,&instance),"instance");
  VkAndroidSurfaceCreateInfoKHR sc{VK_STRUCTURE_TYPE_ANDROID_SURFACE_CREATE_INFO_KHR};sc.window=window;check(vkCreateAndroidSurfaceKHR(instance,&sc,nullptr,&surface),"Android surface");
  uint32_t count=0;check(vkEnumeratePhysicalDevices(instance,&count,nullptr),"GPU count");std::vector<VkPhysicalDevice> devices(count);check(vkEnumeratePhysicalDevices(instance,&count,devices.data()),"GPUs");
  for(auto candidate:devices){uint32_t n=0;vkGetPhysicalDeviceQueueFamilyProperties(candidate,&n,nullptr);std::vector<VkQueueFamilyProperties> props(n);vkGetPhysicalDeviceQueueFamilyProperties(candidate,&n,props.data());for(uint32_t i=0;i<n;i++){VkBool32 present=false;check(vkGetPhysicalDeviceSurfaceSupportKHR(candidate,i,surface,&present),"present support");if(present && (props[i].queueFlags&VK_QUEUE_GRAPHICS_BIT)){physical=candidate;family=i;timestampBits=props[i].timestampValidBits;break;}}if(physical)break;}
  if(!physical)throw std::runtime_error("No Vulkan graphics/present queue");
  float priority=1;VkDeviceQueueCreateInfo qc{VK_STRUCTURE_TYPE_DEVICE_QUEUE_CREATE_INFO};qc.queueFamilyIndex=family;qc.queueCount=1;qc.pQueuePriorities=&priority;const char* de[]={VK_KHR_SWAPCHAIN_EXTENSION_NAME};VkDeviceCreateInfo dc{VK_STRUCTURE_TYPE_DEVICE_CREATE_INFO};dc.queueCreateInfoCount=1;dc.pQueueCreateInfos=&qc;dc.enabledExtensionCount=1;dc.ppEnabledExtensionNames=de;check(vkCreateDevice(physical,&dc,nullptr,&device),"device");vkGetDeviceQueue(device,family,0,&queue);
  VkCommandPoolCreateInfo pc{VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO};pc.flags=VK_COMMAND_POOL_CREATE_RESET_COMMAND_BUFFER_BIT;pc.queueFamilyIndex=family;check(vkCreateCommandPool(device,&pc,nullptr,&pool),"command pool");
  VkDescriptorSetLayoutBinding bindings[2]{};for(int i=0;i<2;i++){bindings[i].binding=i;bindings[i].descriptorType=VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;bindings[i].descriptorCount=1;bindings[i].stageFlags=VK_SHADER_STAGE_FRAGMENT_BIT;}
  VkDescriptorSetLayoutCreateInfo dl{VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO};dl.bindingCount=2;dl.pBindings=bindings;check(vkCreateDescriptorSetLayout(device,&dl,nullptr,&descriptorLayout),"descriptor layout");
  VkDescriptorPoolSize ps{VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER,8192};VkDescriptorPoolCreateInfo dp{VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO};dp.flags=VK_DESCRIPTOR_POOL_CREATE_FREE_DESCRIPTOR_SET_BIT;dp.maxSets=4096;dp.poolSizeCount=1;dp.pPoolSizes=&ps;check(vkCreateDescriptorPool(device,&dp,nullptr,&descriptors),"descriptor pool");
  VkPushConstantRange push{VK_SHADER_STAGE_VERTEX_BIT,0,16};VkPipelineLayoutCreateInfo pl{VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO};pl.setLayoutCount=1;pl.pSetLayouts=&descriptorLayout;pl.pushConstantRangeCount=1;pl.pPushConstantRanges=&push;check(vkCreatePipelineLayout(device,&pl,nullptr,&layout),"pipeline layout");
  VkSamplerCreateInfo sm{VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO};sm.magFilter=sm.minFilter=VK_FILTER_LINEAR;sm.mipmapMode=VK_SAMPLER_MIPMAP_MODE_NEAREST;sm.addressModeU=sm.addressModeV=sm.addressModeW=VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE;sm.maxLod=0;check(vkCreateSampler(device,&sm,nullptr,&sampler),"sampler");
  AAssetManager* am=AAssetManager_fromJava(env,assets);vertexCode=code(am,"shaders/scene.vert.spv");fragmentCode=code(am,"shaders/scene.frag.spv");flatVertexCode=code(am,"shaders/flat.vert.spv");
  for(Frame& f:frames){VkCommandBufferAllocateInfo ca{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO};ca.commandPool=pool;ca.level=VK_COMMAND_BUFFER_LEVEL_PRIMARY;ca.commandBufferCount=1;check(vkAllocateCommandBuffers(device,&ca,&f.command),"commands");VkFenceCreateInfo fc{VK_STRUCTURE_TYPE_FENCE_CREATE_INFO};fc.flags=VK_FENCE_CREATE_SIGNALED_BIT;check(vkCreateFence(device,&fc,nullptr,&f.fence),"fence");VkSemaphoreCreateInfo se{VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO};check(vkCreateSemaphore(device,&se,nullptr,&f.acquired),"acquire semaphore");}
  VkPhysicalDeviceProperties properties;vkGetPhysicalDeviceProperties(physical,&properties);timestampPeriod=properties.limits.timestampPeriod;
  if(timestampBits){VkQueryPoolCreateInfo qp{VK_STRUCTURE_TYPE_QUERY_POOL_CREATE_INFO};qp.queryType=VK_QUERY_TYPE_TIMESTAMP;qp.queryCount=4;check(vkCreateQueryPool(device,&qp,nullptr,&timingPool),"timing pool");}if((properties.limits.framebufferColorSampleCounts&properties.limits.framebufferDepthSampleCounts&properties.limits.framebufferStencilSampleCounts)&VK_SAMPLE_COUNT_4_BIT)samples=VK_SAMPLE_COUNT_1_BIT;
  createSwapchain();uint32_t white=0xffffffff;upload(0,1,1,&white,4);
 }
 void destroySwapchain(){resourceGeneration++;
  if(textures.count(-1)){for(auto it=sets.begin();it!=sets.end();){if(int(it->first>>32)==-1){vkFreeDescriptorSets(device,descriptors,1,&it->second);it=sets.erase(it);}else ++it;}destroy(textures[-1]);textures.erase(-1);}
for(auto& f:frames){for(auto cmd:f.cachedCommands)if(cmd)vkFreeCommandBuffers(device,pool,1,&cmd);f.cachedCommands.clear();f.validCommands.clear();f.cachedBatches.clear();f.cachedVertices.clear();f.cachedBytes=0;}for(auto f:targets)vkDestroyFramebuffer(device,f,nullptr);targets.clear();destroy(stencil);destroy(colorMsaa);for(auto v:views)vkDestroyImageView(device,v,nullptr);views.clear();for(auto s:presented)vkDestroySemaphore(device,s,nullptr);presented.clear();for(auto& p:pipelines){if(p)vkDestroyPipeline(device,p,nullptr);p=VK_NULL_HANDLE;}if(pass)vkDestroyRenderPass(device,pass,nullptr);pass=VK_NULL_HANDLE;if(swapchain)vkDestroySwapchainKHR(device,swapchain,nullptr);swapchain=VK_NULL_HANDLE;}
 // SUBOPTIMAL still presents successfully. Rebuilding unchanged surface properties
 // repeats indefinitely when Android prefers a non-identity transform.
 bool surfaceChanged(){VkSurfaceCapabilitiesKHR caps;check(vkGetPhysicalDeviceSurfaceCapabilitiesKHR(physical,surface,&caps),"surface changes");VkExtent2D size=caps.currentExtent;if(size.width==UINT32_MAX)size={uint32_t(ANativeWindow_getWidth(window)),uint32_t(ANativeWindow_getHeight(window))};return size.width!=extent.width||size.height!=extent.height||caps.currentTransform!=surfaceTransform;}
 void createSwapchain(){
  check(vkDeviceWaitIdle(device),"swapchain idle");destroySwapchain();VkSurfaceCapabilitiesKHR caps;check(vkGetPhysicalDeviceSurfaceCapabilitiesKHR(physical,surface,&caps),"surface capabilities");surfaceTransform=caps.currentTransform;swapchainBuilds++;__android_log_print(ANDROID_LOG_INFO,"BargeBossVulkan","swapchain build=%u transform=%u extent=%ux%u",swapchainBuilds,unsigned(surfaceTransform),caps.currentExtent.width,caps.currentExtent.height);uint32_t n;check(vkGetPhysicalDeviceSurfaceFormatsKHR(physical,surface,&n,nullptr),"formats");std::vector<VkSurfaceFormatKHR> formats(n);check(vkGetPhysicalDeviceSurfaceFormatsKHR(physical,surface,&n,formats.data()),"formats");if(formats.empty())throw std::runtime_error("No surface formats");auto selected=formats[0];for(auto f:formats)if(f.format==VK_FORMAT_R8G8B8A8_UNORM || f.format==VK_FORMAT_B8G8R8A8_UNORM){selected=f;break;}if(selected.format==VK_FORMAT_UNDEFINED)selected.format=VK_FORMAT_R8G8B8A8_UNORM;format=selected.format;
  extent=caps.currentExtent;if(extent.width==UINT32_MAX)extent={uint32_t(ANativeWindow_getWidth(window)),uint32_t(ANativeWindow_getHeight(window))};if(!extent.width||!extent.height)throw std::runtime_error("Empty surface");
  VkSwapchainCreateInfoKHR sw{VK_STRUCTURE_TYPE_SWAPCHAIN_CREATE_INFO_KHR};sw.surface=surface;sw.minImageCount=std::max(3u,caps.minImageCount);if(caps.maxImageCount)sw.minImageCount=std::min(sw.minImageCount,caps.maxImageCount);sw.imageFormat=format;sw.imageColorSpace=selected.colorSpace;sw.imageExtent=extent;sw.imageArrayLayers=1;sw.imageUsage=VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT|VK_IMAGE_USAGE_TRANSFER_SRC_BIT;sw.imageSharingMode=VK_SHARING_MODE_EXCLUSIVE;if(!(caps.supportedTransforms&VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR))throw std::runtime_error("Identity surface transform required");sw.preTransform=VK_SURFACE_TRANSFORM_IDENTITY_BIT_KHR;sw.compositeAlpha=VK_COMPOSITE_ALPHA_OPAQUE_BIT_KHR;if(!(caps.supportedCompositeAlpha&sw.compositeAlpha))sw.compositeAlpha=VkCompositeAlphaFlagBitsKHR(caps.supportedCompositeAlpha&(~caps.supportedCompositeAlpha+1));sw.presentMode=VK_PRESENT_MODE_FIFO_KHR;uint32_t modeCount=0;check(vkGetPhysicalDeviceSurfacePresentModesKHR(physical,surface,&modeCount,nullptr),"present modes");std::vector<VkPresentModeKHR> modes(modeCount);check(vkGetPhysicalDeviceSurfacePresentModesKHR(physical,surface,&modeCount,modes.data()),"present modes");for(auto mode:modes)if(mode==VK_PRESENT_MODE_MAILBOX_KHR)sw.presentMode=mode;sw.clipped=VK_TRUE;check(vkCreateSwapchainKHR(device,&sw,nullptr,&swapchain),"swapchain");
  check(vkGetSwapchainImagesKHR(device,swapchain,&n,nullptr),"swap images");images.resize(n);check(vkGetSwapchainImagesKHR(device,swapchain,&n,images.data()),"swap images");
  VkFormatProperties fp;vkGetPhysicalDeviceFormatProperties(physical,stencilFormat,&fp);if(!(fp.optimalTilingFeatures&VK_FORMAT_FEATURE_DEPTH_STENCIL_ATTACHMENT_BIT))stencilFormat=VK_FORMAT_D32_SFLOAT_S8_UINT;
  bool multisample=samples!=VK_SAMPLE_COUNT_1_BIT;uint32_t depthIndex=multisample?2:1;
  VkAttachmentDescription a[3]{};a[0].format=format;a[0].samples=samples;a[0].loadOp=VK_ATTACHMENT_LOAD_OP_CLEAR;a[0].storeOp=multisample?VK_ATTACHMENT_STORE_OP_DONT_CARE:VK_ATTACHMENT_STORE_OP_STORE;a[0].stencilLoadOp=VK_ATTACHMENT_LOAD_OP_DONT_CARE;a[0].stencilStoreOp=VK_ATTACHMENT_STORE_OP_DONT_CARE;a[0].finalLayout=multisample?VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL:VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;
  if(multisample){a[1]=a[0];a[1].samples=VK_SAMPLE_COUNT_1_BIT;a[1].loadOp=VK_ATTACHMENT_LOAD_OP_DONT_CARE;a[1].storeOp=VK_ATTACHMENT_STORE_OP_STORE;a[1].finalLayout=VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;}
  a[depthIndex].format=stencilFormat;a[depthIndex].samples=samples;a[depthIndex].loadOp=VK_ATTACHMENT_LOAD_OP_DONT_CARE;a[depthIndex].storeOp=VK_ATTACHMENT_STORE_OP_DONT_CARE;a[depthIndex].stencilLoadOp=VK_ATTACHMENT_LOAD_OP_CLEAR;a[depthIndex].stencilStoreOp=VK_ATTACHMENT_STORE_OP_DONT_CARE;a[depthIndex].finalLayout=VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL;
  VkAttachmentReference color{0,VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL},resolve{1,VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL},depth{depthIndex,VK_IMAGE_LAYOUT_DEPTH_STENCIL_ATTACHMENT_OPTIMAL};VkSubpassDescription sub{};sub.pipelineBindPoint=VK_PIPELINE_BIND_POINT_GRAPHICS;sub.colorAttachmentCount=1;sub.pColorAttachments=&color;sub.pResolveAttachments=multisample?&resolve:nullptr;sub.pDepthStencilAttachment=&depth;
  VkSubpassDependency dep{};dep.srcSubpass=VK_SUBPASS_EXTERNAL;dep.dstSubpass=0;dep.srcStageMask=VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT|VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT|VK_PIPELINE_STAGE_LATE_FRAGMENT_TESTS_BIT;dep.dstStageMask=VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT|VK_PIPELINE_STAGE_EARLY_FRAGMENT_TESTS_BIT;dep.srcAccessMask=VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT|VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;dep.dstAccessMask=VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT|VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_WRITE_BIT|VK_ACCESS_DEPTH_STENCIL_ATTACHMENT_READ_BIT;
  VkRenderPassCreateInfo rp{VK_STRUCTURE_TYPE_RENDER_PASS_CREATE_INFO};rp.attachmentCount=depthIndex+1;rp.pAttachments=a;rp.subpassCount=1;rp.pSubpasses=&sub;rp.dependencyCount=1;rp.pDependencies=&dep;check(vkCreateRenderPass(device,&rp,nullptr,&pass),"render pass");
  stencil=image(extent.width,extent.height,stencilFormat,VK_IMAGE_USAGE_DEPTH_STENCIL_ATTACHMENT_BIT|VK_IMAGE_USAGE_TRANSIENT_ATTACHMENT_BIT,stencilFormat==VK_FORMAT_S8_UINT?VK_IMAGE_ASPECT_STENCIL_BIT:VK_IMAGE_ASPECT_DEPTH_BIT|VK_IMAGE_ASPECT_STENCIL_BIT,samples);
  if(multisample)colorMsaa=image(extent.width,extent.height,format,VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT|VK_IMAGE_USAGE_TRANSIENT_ATTACHMENT_BIT,VK_IMAGE_ASPECT_COLOR_BIT,samples);
  for(auto im:images){VkImageViewCreateInfo v{VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO};v.image=im;v.viewType=VK_IMAGE_VIEW_TYPE_2D;v.format=format;v.subresourceRange={VK_IMAGE_ASPECT_COLOR_BIT,0,1,0,1};VkImageView view;check(vkCreateImageView(device,&v,nullptr,&view),"swap view");views.push_back(view);VkImageView attachments[]={multisample?colorMsaa.view:view,multisample?view:stencil.view,stencil.view};VkFramebufferCreateInfo fb{VK_STRUCTURE_TYPE_FRAMEBUFFER_CREATE_INFO};fb.renderPass=pass;fb.attachmentCount=depthIndex+1;fb.pAttachments=attachments;fb.width=extent.width;fb.height=extent.height;fb.layers=1;VkFramebuffer target;check(vkCreateFramebuffer(device,&fb,nullptr,&target),"framebuffer");targets.push_back(target);VkSemaphoreCreateInfo se{VK_STRUCTURE_TYPE_SEMAPHORE_CREATE_INFO};VkSemaphore sem;check(vkCreateSemaphore(device,&se,nullptr,&sem),"present semaphore");presented.push_back(sem);}
  makePipelines();
 }
 void makePipelines(){
  VkShaderModule modules[3];auto make=[&](const std::vector<uint32_t>& code,VkShaderModule* module){VkShaderModuleCreateInfo c{VK_STRUCTURE_TYPE_SHADER_MODULE_CREATE_INFO};c.codeSize=code.size()*4;c.pCode=code.data();check(vkCreateShaderModule(device,&c,nullptr,module),"shader");};make(vertexCode,&modules[0]);make(fragmentCode,&modules[1]);make(flatVertexCode,&modules[2]);
  VkPipelineShaderStageCreateInfo stages[2]{};for(int i=0;i<2;i++){stages[i].sType=VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO;stages[i].stage=i?VK_SHADER_STAGE_FRAGMENT_BIT:VK_SHADER_STAGE_VERTEX_BIT;stages[i].module=modules[i];stages[i].pName="main";}
  VkVertexInputBindingDescription binding{0,64,VK_VERTEX_INPUT_RATE_VERTEX};VkVertexInputAttributeDescription attrs[]={{0,0,VK_FORMAT_R32G32_SFLOAT,0},{1,0,VK_FORMAT_R32G32_SFLOAT,8},{2,0,VK_FORMAT_R32G32B32A32_SFLOAT,16},{3,0,VK_FORMAT_R32G32B32A32_SFLOAT,32},{4,0,VK_FORMAT_R32G32B32A32_SFLOAT,48}};
  VkPipelineVertexInputStateCreateInfo vi{VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO};vi.vertexBindingDescriptionCount=1;vi.pVertexBindingDescriptions=&binding;vi.vertexAttributeDescriptionCount=5;vi.pVertexAttributeDescriptions=attrs;VkPipelineInputAssemblyStateCreateInfo ia{VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO};ia.topology=VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST;
  VkPipelineViewportStateCreateInfo vp{VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO};vp.viewportCount=vp.scissorCount=1;VkPipelineRasterizationStateCreateInfo rs{VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO};rs.polygonMode=VK_POLYGON_MODE_FILL;rs.cullMode=VK_CULL_MODE_NONE;rs.frontFace=VK_FRONT_FACE_COUNTER_CLOCKWISE;rs.lineWidth=1;
  VkPipelineMultisampleStateCreateInfo ms{VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO};ms.rasterizationSamples=samples;
  VkPipelineColorBlendAttachmentState blend{};blend.blendEnable=VK_TRUE;blend.srcColorBlendFactor=blend.srcAlphaBlendFactor=VK_BLEND_FACTOR_ONE;blend.dstColorBlendFactor=blend.dstAlphaBlendFactor=VK_BLEND_FACTOR_ONE_MINUS_SRC_ALPHA;blend.colorBlendOp=blend.alphaBlendOp=VK_BLEND_OP_ADD;
  VkPipelineColorBlendStateCreateInfo cb{VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO};cb.attachmentCount=1;cb.pAttachments=&blend;
  VkDynamicState dynamic[]={VK_DYNAMIC_STATE_VIEWPORT,VK_DYNAMIC_STATE_SCISSOR};VkPipelineDynamicStateCreateInfo dy{VK_STRUCTURE_TYPE_PIPELINE_DYNAMIC_STATE_CREATE_INFO};dy.dynamicStateCount=2;dy.pDynamicStates=dynamic;
  VkVertexInputAttributeDescription flatAttrs[]={{0,0,VK_FORMAT_R32G32_SFLOAT,0},{2,0,VK_FORMAT_R32G32B32A32_SFLOAT,8}};
  int families[]={0,2,10,11,14,20,30,32,40,0,0,0,60};VkSpecializationMapEntry entry{0,0,sizeof(int)};VkSpecializationInfo specialization{1,&entry,sizeof(int),nullptr};
  for(int index=0;index<13;index++){bool flat=index==11;int mode=index<9 || flat || index==12?0:index-8;
   stages[0].module=modules[flat?2:0];binding.stride=flat?24:64;vi.vertexAttributeDescriptionCount=flat?2:5;vi.pVertexAttributeDescriptions=flat?flatAttrs:attrs;specialization.pData=&families[index];stages[1].pSpecializationInfo=&specialization;blend.colorWriteMask=mode?0:15;VkPipelineDepthStencilStateCreateInfo ds{VK_STRUCTURE_TYPE_PIPELINE_DEPTH_STENCIL_STATE_CREATE_INFO};ds.stencilTestEnable=VK_TRUE;ds.front.compareOp=mode?VK_COMPARE_OP_ALWAYS:VK_COMPARE_OP_EQUAL;ds.front.failOp=ds.front.depthFailOp=VK_STENCIL_OP_KEEP;ds.front.passOp=mode==1?VK_STENCIL_OP_INCREMENT_AND_CLAMP:mode==2?VK_STENCIL_OP_DECREMENT_AND_CLAMP:VK_STENCIL_OP_KEEP;ds.front.compareMask=255;ds.front.writeMask=mode?255:0;ds.back=ds.front;
   VkGraphicsPipelineCreateInfo p{VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO};p.stageCount=mode?1:2;p.pStages=stages;p.pVertexInputState=&vi;p.pInputAssemblyState=&ia;p.pViewportState=&vp;p.pRasterizationState=&rs;p.pMultisampleState=&ms;p.pDepthStencilState=&ds;p.pColorBlendState=&cb;p.pDynamicState=&dy;p.layout=layout;p.renderPass=pass;check(vkCreateGraphicsPipelines(device,VK_NULL_HANDLE,1,&p,nullptr,&pipelines[index]),"pipeline");}
  for(auto m:modules)vkDestroyShaderModule(device,m,nullptr);
 }
 void upload(int id,uint32_t w,uint32_t h,const void* pixels,uint32_t stride){
  if(textures.count(id))return;if(size_t(w)*h*4>32*1024*1024)throw std::runtime_error("Upload exceeds transient budget");
  // Bound transient transfer storage; drain cold-start bursts in chunks, not per texture.
  if(pendingUploadBytes+size_t(w)*h*4>32*1024*1024){check(vkQueueWaitIdle(queue),"upload budget wait");for(auto& b:pendingUploads)destroy(b);pendingUploads.clear();if(!pendingCommands.empty())vkFreeCommandBuffers(device,pool,pendingCommands.size(),pendingCommands.data());pendingCommands.clear();pendingUploadBytes=0;}
  Buffer staging=buffer(w*h*4,VK_BUFFER_USAGE_TRANSFER_SRC_BIT);for(uint32_t y=0;y<h;y++)memcpy(static_cast<char*>(staging.mapped)+y*w*4,static_cast<const char*>(pixels)+y*stride,w*4);
  Texture t=image(w,h,VK_FORMAT_R8G8B8A8_UNORM,VK_IMAGE_USAGE_TRANSFER_DST_BIT|VK_IMAGE_USAGE_SAMPLED_BIT,VK_IMAGE_ASPECT_COLOR_BIT);
  VkCommandBufferAllocateInfo ca{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO};ca.commandPool=pool;ca.level=VK_COMMAND_BUFFER_LEVEL_PRIMARY;ca.commandBufferCount=1;VkCommandBuffer cmd;check(vkAllocateCommandBuffers(device,&ca,&cmd),"upload command");VkCommandBufferBeginInfo begin{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO};begin.flags=VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;check(vkBeginCommandBuffer(cmd,&begin),"upload begin");
  VkImageMemoryBarrier b{VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER};b.srcQueueFamilyIndex=b.dstQueueFamilyIndex=VK_QUEUE_FAMILY_IGNORED;b.image=t.image;b.subresourceRange={VK_IMAGE_ASPECT_COLOR_BIT,0,1,0,1};b.newLayout=VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;b.dstAccessMask=VK_ACCESS_TRANSFER_WRITE_BIT;vkCmdPipelineBarrier(cmd,VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,VK_PIPELINE_STAGE_TRANSFER_BIT,0,0,nullptr,0,nullptr,1,&b);
  VkBufferImageCopy copy{};copy.imageSubresource={VK_IMAGE_ASPECT_COLOR_BIT,0,0,1};copy.imageExtent={w,h,1};vkCmdCopyBufferToImage(cmd,staging.handle,t.image,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,1,&copy);b.oldLayout=b.newLayout;b.newLayout=VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;b.srcAccessMask=VK_ACCESS_TRANSFER_WRITE_BIT;b.dstAccessMask=VK_ACCESS_SHADER_READ_BIT;vkCmdPipelineBarrier(cmd,VK_PIPELINE_STAGE_TRANSFER_BIT,VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT,0,0,nullptr,0,nullptr,1,&b);check(vkEndCommandBuffer(cmd),"upload end");VkSubmitInfo submit{VK_STRUCTURE_TYPE_SUBMIT_INFO};submit.commandBufferCount=1;submit.pCommandBuffers=&cmd;check(vkQueueSubmit(queue,1,&submit,VK_NULL_HANDLE),"upload submit");pendingUploads.push_back(staging);pendingUploadBytes+=size_t(w)*h*4;pendingCommands.push_back(cmd);textures.emplace(id,t);resourceGeneration++;
 }
 void remove(int id){auto it=textures.find(id);if(it==textures.end())return;check(vkDeviceWaitIdle(device),"texture retirement");for(auto s=sets.begin();s!=sets.end();){if(int(s->first>>32)==id || int(uint32_t(s->first))==id){vkFreeDescriptorSets(device,descriptors,1,&s->second);s=sets.erase(s);}else ++s;}destroy(it->second);textures.erase(it);resourceGeneration++;}
 VkDescriptorSet descriptor(int a,int b){uint64_t key=(uint64_t(uint32_t(a))<<32)|uint32_t(b);auto it=sets.find(key);if(it!=sets.end())return it->second;if(sets.size()>=4096)throw std::runtime_error("Vulkan descriptor budget exceeded");auto ta=textures.find(a),tb=textures.find(b);if(ta==textures.end()||tb==textures.end())throw std::runtime_error("Missing frame texture");VkDescriptorSetAllocateInfo al{VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO};al.descriptorPool=descriptors;al.descriptorSetCount=1;al.pSetLayouts=&descriptorLayout;VkDescriptorSet set;check(vkAllocateDescriptorSets(device,&al,&set),"descriptor");VkDescriptorImageInfo info[]={{sampler,ta->second.view,VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL},{sampler,tb->second.view,VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL}};VkWriteDescriptorSet writes[2]{};for(int i=0;i<2;i++){writes[i].sType=VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET;writes[i].dstSet=set;writes[i].dstBinding=i;writes[i].descriptorCount=1;writes[i].descriptorType=VK_DESCRIPTOR_TYPE_COMBINED_IMAGE_SAMPLER;writes[i].pImageInfo=&info[i];}vkUpdateDescriptorSets(device,2,writes,0,nullptr);sets.emplace(key,set);return set;}
 void draw(const void* vertices,size_t bytes,const Batch* batches,int count,float logicalW,float logicalH,float scale,float ox,float oy){
  double started=now();uint32_t slot=frame++%2;Frame& f=frames[slot];check(vkWaitForFences(device,1,&f.fence,VK_TRUE,UINT64_MAX),"frame wait");if(timingPool && f.timed){uint64_t times[2];if(vkGetQueryPoolResults(device,timingPool,slot*2,2,sizeof(times),times,sizeof(uint64_t),VK_QUERY_RESULT_64_BIT)==VK_SUCCESS){uint64_t mask=timestampBits==64?~uint64_t(0):(uint64_t(1)<<timestampBits)-1;gpuTotal+=((times[1]-times[0])&mask)*timestampPeriod/1e6;gpuMeasured++;}}for(auto& upload:f.uploads)destroy(upload);f.uploads.clear();if(!f.uploadCommands.empty())vkFreeCommandBuffers(device,pool,f.uploadCommands.size(),f.uploadCommands.data());f.uploadCommands.clear();uint32_t index;VkResult acquire=vkAcquireNextImageKHR(device,swapchain,UINT64_MAX,f.acquired,VK_NULL_HANDLE,&index);if(acquire==VK_ERROR_OUT_OF_DATE_KHR){createSwapchain();return;}if(acquire!=VK_SUCCESS && acquire!=VK_SUBOPTIMAL_KHR)check(acquire,"acquire");
  for(int i=0;i<count;i++)if(batches[i].mode==6 && !textures.count(-1)){textures[-1]=image(extent.width,extent.height,format,VK_IMAGE_USAGE_TRANSFER_DST_BIT|VK_IMAGE_USAGE_SAMPLED_BIT,VK_IMAGE_ASPECT_COLOR_BIT);resourceGeneration++;}
  double ready=now();f.uploads.swap(pendingUploads);pendingUploadBytes=0;f.uploadCommands.swap(pendingCommands);
  // Never compare by reading mapped device memory: host-coherent need not be CPU-cached.
  bool reuseEnabled=(experimentFlags&1)!=0 && images.size()<=8;
  float signature[]={logicalW,logicalH,scale,ox,oy};
  bool unchanged=reuseEnabled && f.cachedBytes==bytes && f.cacheGeneration==resourceGeneration && f.cachedBatches.size()==size_t(count) &&
      memcmp(f.cachedTransform,signature,sizeof(signature))==0 && memcmp(f.cachedBatches.data(),batches,count*sizeof(Batch))==0 &&
      f.cachedVertices.size()*sizeof(float)==bytes && memcmp(f.cachedVertices.data(),vertices,bytes)==0;
  if(reuseEnabled && !unchanged){f.validCommands.assign(images.size(),false);f.cachedBatches.assign(batches,batches+count);f.cachedBytes=bytes;f.cachedVertices.assign(static_cast<const float*>(vertices),static_cast<const float*>(vertices)+bytes/sizeof(float));f.cacheGeneration=resourceGeneration;memcpy(f.cachedTransform,signature,sizeof(signature));}
  VkCommandBuffer command=f.command;
  if(reuseEnabled){
   if(f.cachedCommands.size()!=images.size())f.cachedCommands.resize(images.size(),VK_NULL_HANDLE);
   if(!f.cachedCommands[index]){VkCommandBufferAllocateInfo ca{VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO};ca.commandPool=pool;ca.level=VK_COMMAND_BUFFER_LEVEL_PRIMARY;ca.commandBufferCount=1;check(vkAllocateCommandBuffers(device,&ca,&f.cachedCommands[index]),"cached commands");}
   command=f.cachedCommands[index];
  }
  bool cached=reuseEnabled && unchanged && f.validCommands[index];
  if(cached)commandHits++;else commandMisses++;
  if(bytes>32*1024*1024)throw std::runtime_error("Vertex budget exceeded");if(bytes>f.vertices.size){destroy(f.vertices);f.vertices=buffer(std::max<size_t>(bytes,4*1024*1024),VK_BUFFER_USAGE_VERTEX_BUFFER_BIT);}if(!unchanged)memcpy(f.vertices.mapped,vertices,bytes);
  if(!cached){
  check(vkResetCommandBuffer(command,0),"reset commands");VkCommandBufferBeginInfo begin{VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO};begin.flags=reuseEnabled?0:VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT;check(vkBeginCommandBuffer(command,&begin),"begin frame");if(timingPool){vkCmdResetQueryPool(command,timingPool,slot*2,2);vkCmdWriteTimestamp(command,VK_PIPELINE_STAGE_TOP_OF_PIPE_BIT,timingPool,slot*2);}VkClearValue clear[3]{};clear[0].color={{16/255.f,30/255.f,37/255.f,1}};clear[samples==VK_SAMPLE_COUNT_1_BIT?1:2].depthStencil={1,0};VkRenderPassBeginInfo rp{VK_STRUCTURE_TYPE_RENDER_PASS_BEGIN_INFO};rp.renderPass=pass;rp.framebuffer=targets[index];rp.renderArea.extent=extent;rp.clearValueCount=samples==VK_SAMPLE_COUNT_1_BIT?2:3;rp.pClearValues=clear;vkCmdBeginRenderPass(command,&rp,VK_SUBPASS_CONTENTS_INLINE);
  if(!(experimentFlags&2)){
  VkViewport viewport{0,0,float(extent.width),float(extent.height),0,1};vkCmdSetViewport(command,0,1,&viewport);VkRect2D scissor{{std::max(0,int(ox)),std::max(0,int(oy))},{uint32_t(std::max(0.f,std::min(logicalW*scale,float(extent.width)-ox))),uint32_t(std::max(0.f,std::min(logicalH*scale,float(extent.height)-oy)))}};vkCmdSetScissor(command,0,1,&scissor);float transform[]={2*scale/extent.width,2*scale/extent.height,2*ox/extent.width-1,2*oy/extent.height-1};vkCmdPushConstants(command,layout,VK_SHADER_STAGE_VERTEX_BIT,0,16,transform);VkDeviceSize offset=0;vkCmdBindVertexBuffers(command,0,1,&f.vertices.handle,&offset);
  // A clip only needs stencil coverage where enclosed color draws can produce pixels.
  // Scope markers preserve nested masks; precompute conservative local draw bounds.
  struct Bounds {float x0=1e30f,y0=1e30f,x1=-1e30f,y1=-1e30f;};
  std::vector<Bounds> bounds(count);std::vector<int> scopes;
  const float* packed=static_cast<const float*>(vertices);
  for(int i=0;i<count;i++){const Batch& b=batches[i];
   if(b.first<0||b.count<0||(size_t(b.first)+size_t(b.count)*(b.mode==5?6:16))*4>bytes)throw std::runtime_error("Invalid scope geometry");
   if(b.mode==3){scopes.push_back(i);continue;}
   if(b.mode==4){if(scopes.empty())throw std::runtime_error("Scope underflow");scopes.pop_back();continue;}
   if((b.mode!=0 && b.mode!=5)||scopes.empty())continue;
   Bounds box;for(int j=0;j<b.count;j++){int at=b.first+j*(b.mode==5?6:16);float x=packed[at],y=packed[at+1];box.x0=std::min(box.x0,x);box.y0=std::min(box.y0,y);box.x1=std::max(box.x1,x);box.y1=std::max(box.y1,y);}
   for(int index:scopes){Bounds& out=bounds[index];out.x0=std::min(out.x0,box.x0);out.y0=std::min(out.y0,box.y0);out.x1=std::max(out.x1,box.x1);out.y1=std::max(out.y1,box.y1);}
  }
  if(!scopes.empty())throw std::runtime_error("Unbalanced scope");
  int mode=-1;VkDescriptorSet bound=VK_NULL_HANDLE;VkRect2D previousScissor=scissor;for(int i=0;i<count;i++){const Batch& b=batches[i];
   if(b.mode==3){scopes.push_back(i);continue;}
   if(b.mode==4){scopes.pop_back();continue;}
   if(b.mode==6){
    if(!scopes.empty())throw std::runtime_error("Grade inside stencil scope");
    vkCmdEndRenderPass(command);
    VkImageMemoryBarrier barriers[2]{};for(auto& q:barriers){q.sType=VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER;q.srcQueueFamilyIndex=q.dstQueueFamilyIndex=VK_QUEUE_FAMILY_IGNORED;q.subresourceRange={VK_IMAGE_ASPECT_COLOR_BIT,0,1,0,1};}
    barriers[0].image=images[index];barriers[0].oldLayout=VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;barriers[0].newLayout=VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;barriers[0].srcAccessMask=VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;barriers[0].dstAccessMask=VK_ACCESS_TRANSFER_READ_BIT;
    barriers[1].image=textures.at(-1).image;barriers[1].oldLayout=VK_IMAGE_LAYOUT_UNDEFINED;barriers[1].newLayout=VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;barriers[1].srcAccessMask=VK_ACCESS_SHADER_READ_BIT;barriers[1].dstAccessMask=VK_ACCESS_TRANSFER_WRITE_BIT;
    vkCmdPipelineBarrier(command,VK_PIPELINE_STAGE_ALL_COMMANDS_BIT,VK_PIPELINE_STAGE_TRANSFER_BIT,0,0,nullptr,0,nullptr,2,barriers);
    VkImageCopy copy{};copy.srcSubresource=copy.dstSubresource={VK_IMAGE_ASPECT_COLOR_BIT,0,0,1};copy.extent={extent.width,extent.height,1};vkCmdCopyImage(command,images[index],VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,textures.at(-1).image,VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL,1,&copy);
    barriers[0].oldLayout=VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;barriers[0].newLayout=VK_IMAGE_LAYOUT_PRESENT_SRC_KHR;barriers[0].srcAccessMask=VK_ACCESS_TRANSFER_READ_BIT;barriers[0].dstAccessMask=VK_ACCESS_COLOR_ATTACHMENT_WRITE_BIT;
    barriers[1].oldLayout=VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;barriers[1].newLayout=VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;barriers[1].srcAccessMask=VK_ACCESS_TRANSFER_WRITE_BIT;barriers[1].dstAccessMask=VK_ACCESS_SHADER_READ_BIT;
    vkCmdPipelineBarrier(command,VK_PIPELINE_STAGE_TRANSFER_BIT,VK_PIPELINE_STAGE_FRAGMENT_SHADER_BIT|VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT,0,0,nullptr,0,nullptr,2,barriers);
    vkCmdBeginRenderPass(command,&rp,VK_SUBPASS_CONTENTS_INLINE);vkCmdSetViewport(command,0,1,&viewport);vkCmdSetScissor(command,0,1,&scissor);previousScissor=scissor;mode=-1;bound=VK_NULL_HANDLE;continue;
   }
   VkRect2D drawScissor=scissor;
   if((b.mode==1 || b.mode==2) && !scopes.empty()){
    Bounds box=bounds[scopes.back()];if(box.x1<box.x0||box.y1<box.y0)continue;
    int left=std::max(scissor.offset.x,int(std::floor(box.x0*scale+ox))-1),top=std::max(scissor.offset.y,int(std::floor(box.y0*scale+oy))-1);
    int right=std::min(int(scissor.offset.x+scissor.extent.width),int(std::ceil(box.x1*scale+ox))+1),bottom=std::min(int(scissor.offset.y+scissor.extent.height),int(std::ceil(box.y1*scale+oy))+1);
    if(right<=left||bottom<=top)continue;
    drawScissor={{left,top},{uint32_t(right-left),uint32_t(bottom-top)}};
   }
   if(memcmp(&previousScissor,&drawScissor,sizeof(drawScissor))!=0){vkCmdSetScissor(command,0,1,&drawScissor);previousScissor=drawScissor;}
if(b.mode<0||(b.mode>2 && b.mode!=5)||b.first<0||b.count<0||(size_t(b.first)+size_t(b.count)*(b.mode==5?6:16))*4>bytes)throw std::runtime_error("Invalid draw command");int kind=b.mode==5?0:int(packed[b.first+8]);int selected=b.mode==5?11:kind==60?12:b.mode?8+b.mode:kind>=44 && kind<=52?4:kind>=61 && kind<=68?3:kind==40?8:kind>=32?7:kind==30?6:kind>=20?5:kind>=14?4:kind>=11?3:kind==10?2:kind>=2?1:0;if(mode!=selected){mode=selected;vkCmdBindPipeline(command,VK_PIPELINE_BIND_POINT_GRAPHICS,pipelines[mode]);}VkDescriptorSet set=(b.mode==1 || b.mode==2)?bound:descriptor(b.a,b.b);if(set!=bound){vkCmdBindDescriptorSets(command,VK_PIPELINE_BIND_POINT_GRAPHICS,layout,0,1,&set,0,nullptr);bound=set;}VkDeviceSize vertexOffset=VkDeviceSize(b.first)*4;vkCmdBindVertexBuffers(command,0,1,&f.vertices.handle,&vertexOffset);vkCmdDraw(command,b.count,1,0,0);}
  }
  vkCmdEndRenderPass(command);if(timingPool)vkCmdWriteTimestamp(command,VK_PIPELINE_STAGE_BOTTOM_OF_PIPE_BIT,timingPool,slot*2+1);check(vkEndCommandBuffer(command),"end frame");if(reuseEnabled)f.validCommands[index]=true;
  }
  check(vkResetFences(device,1,&f.fence),"reset fence");VkPipelineStageFlags stage=VK_PIPELINE_STAGE_COLOR_ATTACHMENT_OUTPUT_BIT;VkSubmitInfo submit{VK_STRUCTURE_TYPE_SUBMIT_INFO};submit.waitSemaphoreCount=1;submit.pWaitSemaphores=&f.acquired;submit.pWaitDstStageMask=&stage;submit.commandBufferCount=1;submit.pCommandBuffers=&command;submit.signalSemaphoreCount=1;submit.pSignalSemaphores=&presented[index];check(vkQueueSubmit(queue,1,&submit,f.fence),"submit");f.timed=true;VkPresentInfoKHR pi{VK_STRUCTURE_TYPE_PRESENT_INFO_KHR};pi.waitSemaphoreCount=1;pi.pWaitSemaphores=&presented[index];pi.swapchainCount=1;pi.pSwapchains=&swapchain;pi.pImageIndices=&index;double encoded=now(),presentCpu=cpuNow();VkResult result=vkQueuePresentKHR(queue,&pi);if(result==VK_ERROR_OUT_OF_DATE_KHR || (result==VK_SUBOPTIMAL_KHR && surfaceChanged()))createSwapchain();else if(result!=VK_SUBOPTIMAL_KHR)check(result,"present");
  presentCpuTotal+=cpuNow()-presentCpu;waitTotal+=ready-started;encodeTotal+=encoded-ready;presentTotal+=now()-encoded;if(++measured==120){__android_log_print(ANDROID_LOG_INFO,"BargeBossVulkan","mean native ms wait=%.3f encode=%.3f present=%.3f presentCPU=%.3f gpu=%.3f vertexBytes=%zu batches=%d reuse=%u record=%u flags=%d",waitTotal/measured,encodeTotal/measured,presentTotal/measured,presentCpuTotal/measured,gpuMeasured?gpuTotal/gpuMeasured:0,bytes,count,commandHits,commandMisses,experimentFlags);waitTotal=encodeTotal=presentTotal=gpuTotal=presentCpuTotal=0;measured=gpuMeasured=commandHits=commandMisses=0;}
 }
 ~Renderer(){stopWorker();if(device){vkDeviceWaitIdle(device);destroySwapchain();for(auto& t:textures)destroy(t.second);for(auto& b:pendingUploads)destroy(b);for(auto& f:frames){for(auto& b:f.uploads)destroy(b);destroy(f.vertices);if(f.fence)vkDestroyFence(device,f.fence,nullptr);if(f.acquired)vkDestroySemaphore(device,f.acquired,nullptr);}if(timingPool)vkDestroyQueryPool(device,timingPool,nullptr);if(sampler)vkDestroySampler(device,sampler,nullptr);if(descriptors)vkDestroyDescriptorPool(device,descriptors,nullptr);if(layout)vkDestroyPipelineLayout(device,layout,nullptr);if(descriptorLayout)vkDestroyDescriptorSetLayout(device,descriptorLayout,nullptr);if(pool)vkDestroyCommandPool(device,pool,nullptr);vkDestroyDevice(device,nullptr);}if(surface)vkDestroySurfaceKHR(instance,surface,nullptr);if(instance)vkDestroyInstance(instance,nullptr);if(window)ANativeWindow_release(window);}
};
static void error(JNIEnv* env,const std::exception& e){env->ThrowNew(env->FindClass("java/lang/IllegalStateException"),e.what());}
extern "C" JNIEXPORT jlong JNICALL Java_com_bargeboss_game_VulkanPainter_create(JNIEnv* env,jclass,jobject surface,jobject assets,jint flags){Renderer* r=new Renderer();try{r->init(env,surface,assets,flags);r->startWorker();return reinterpret_cast<jlong>(r);}catch(const std::exception& e){delete r;error(env,e);return 0;}}
extern "C" JNIEXPORT void JNICALL Java_com_bargeboss_game_VulkanPainter_destroy(JNIEnv*,jclass,jlong handle){delete reinterpret_cast<Renderer*>(handle);}
extern "C" JNIEXPORT void JNICALL Java_com_bargeboss_game_VulkanPainter_upload(JNIEnv* env,jclass,jlong handle,jint id,jobject bitmap){void* pixels=nullptr;try{AndroidBitmapInfo info{};if(AndroidBitmap_getInfo(env,bitmap,&info)||info.format!=ANDROID_BITMAP_FORMAT_RGBA_8888)throw std::runtime_error("RGBA bitmap required");if(AndroidBitmap_lockPixels(env,bitmap,&pixels))throw std::runtime_error("Bitmap lock failed");Renderer* r=reinterpret_cast<Renderer*>(handle);std::lock_guard<std::mutex> lock(r->renderMutex);r->upload(id,info.width,info.height,pixels,info.stride);AndroidBitmap_unlockPixels(env,bitmap);}catch(const std::exception& e){if(pixels)AndroidBitmap_unlockPixels(env,bitmap);error(env,e);}}
extern "C" JNIEXPORT void JNICALL Java_com_bargeboss_game_VulkanPainter_remove(JNIEnv* env,jclass,jlong handle,jint id){try{Renderer* r=reinterpret_cast<Renderer*>(handle);std::lock_guard<std::mutex> lock(r->renderMutex);r->discardQueued();r->remove(id);}catch(const std::exception& e){error(env,e);}}
extern "C" JNIEXPORT void JNICALL Java_com_bargeboss_game_VulkanPainter_submit(JNIEnv* env,jclass,jlong handle,jobject vertices,jint bytes,jobject batches,jint count,jfloat w,jfloat h,jfloat scale,jfloat x,jfloat y){try{if(bytes<0||count<0||env->GetDirectBufferCapacity(vertices)<bytes||env->GetDirectBufferCapacity(batches)<count*20LL)throw std::runtime_error("Invalid command storage");reinterpret_cast<Renderer*>(handle)->enqueue(env->GetDirectBufferAddress(vertices),bytes,static_cast<Batch*>(env->GetDirectBufferAddress(batches)),count,w,h,scale,x,y);}catch(const std::exception& e){error(env,e);}}
