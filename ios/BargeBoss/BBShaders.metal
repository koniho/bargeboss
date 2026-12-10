#include <metal_stdlib>
using namespace metal;
#include "../../assets/shaders/water-foam.inc"
#include "../../assets/shaders/rope.inc"
#include "../../assets/shaders/effects.inc"
#include "../../assets/shaders/arcade.inc"
#include "../../assets/shaders/surface.inc"
#include "../../assets/shaders/shoreline.inc"
#include "../../assets/shaders/boat-surface-light.inc"
struct Vertex { float2 position; float2 uv; float4 color; uint kind; float phase; float detail; float4 light; };
struct Raster { float4 position [[position]]; float2 uv; float4 color; uint kind [[flat]]; float phase [[flat]]; float detail [[flat]]; float4 light [[flat]]; };
vertex Raster bbVertex(uint index [[vertex_id]], const device Vertex *vertices [[buffer(0)]], constant float4 &transform [[buffer(1)]]) {
    Vertex v=vertices[index];
    return {float4(v.position*transform.xy+transform.zw,0,1),v.uv,v.color,v.kind,v.phase,v.detail,v.light};
}
float3 bbGradeSlice(texture2d<float> lut,float3 rgb,float time){
    constexpr sampler s(coord::normalized,address::clamp_to_edge,filter::linear);
    float3 q=clamp(rgb,0.f,1.f)*16;float b=floor(q.b),next=min(16.f,b+1);
    float2 a=float2(b*17+q.r+.5,time*17+q.g+.5)/float2(289,68),c=float2(next*17+q.r+.5,time*17+q.g+.5)/float2(289,68);
    return mix(lut.sample(s,a).rgb,lut.sample(s,c).rgb,q.b-b);
}
fragment float4 bbFragment(Raster v [[stage_in]], texture2d<float> image [[texture(0)]],texture2d<float> lut [[texture(1)]]) {
    constexpr sampler sampling(coord::normalized,address::clamp_to_edge,filter::linear);
    if(v.kind==60){float4 c=image.sample(sampling,v.position.xy/float2(image.get_width(),image.get_height()));float t=floor(v.phase);return float4(mix(bbGradeSlice(lut,c.rgb,t),bbGradeSlice(lut,c.rgb,fmod(t+1,4.f)),v.phase-t),c.a);}
    // Keep one material call site; separate calls triggered M5 GPU compiler failures.
    if((v.kind>=14 && v.kind<=19) || (v.kind>=44 && v.kind<=52))
        return float4(min(v.color.rgb*surfaceShade(v.uv,float(v.kind>=44?v.kind-38:v.kind-14),v.phase),float3(v.color.a)),v.color.a);
    if(v.kind>=61 && v.kind<=68) return arcadeShade(v.uv,float(v.kind-19),v.phase,v.detail,v.color);
    if(v.kind>=32) return v.color*foamCoverage(v.uv,v.phase,float(v.kind-24));
    if(v.kind==30) { float4 t=image.sample(sampling,v.uv); return v.color*t.a*boatSurfaceLight(t.rgb/max(t.a,.001f),v.uv,v.light.xyz,v.light.w); }
    if(v.kind>=20) return v.color*shorelineCoverage(v.uv,v.phase,v.detail,float(v.kind-20));
    if(v.kind>=11) return v.color*effectCoverage(v.uv,float(v.kind-11),v.detail,v.phase);
    if(v.kind==10) return v.color*ropeShade(v.uv);
    if(v.kind>=2) return v.color*foamCoverage(v.uv,v.phase,float(v.kind-2));
    if(v.kind==1) {
        float distance=length(v.uv*2-1);
        float coverage=1-smoothstep(1-fwidth(distance),1,distance);
        return v.color*coverage;
    }
    return image.sample(sampling,v.uv)*v.color;
}
