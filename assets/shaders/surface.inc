// Shared Metal / AGSL opaque surface RGB modulation, anchored in model units.
// No clocks or scene reads. Coarse features remain readable at distant camera scales.
float surfaceHash(float2 p) {
    float3 q=fract(float3(p.x,p.y,p.x)*0.1031);
    q+=dot(q,q.yzx+33.33);
    return fract((q.x+q.y)*q.z);
}
float surfaceNoise(float2 p) {
    float2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);
    return mix(mix(surfaceHash(i),surfaceHash(i+float2(1,0)),f.x),
        mix(surfaceHash(i+float2(0,1)),surfaceHash(i+float2(1,1)),f.x),f.y);
}
// Earth: two independently scaled/offset coherent fields, thresholded into soft patches.
// Integer-valued float hash is mirrored by EarthSurface for cached/reference ground.
float earthHash(float2 p) {
    p-=floor(p/1021.0)*1021.0;
    float h=p.x*37.0+p.y*97.0;h-=floor(h/1021.0)*1021.0;
    return fract(h*(h+23.0)/1021.0);
}
float earthNoise(float2 p) {
    float2 i=floor(p),f=fract(p);f=f*f*(3.0-2.0*f);
    return mix(mix(earthHash(i),earthHash(i+float2(1,0)),f.x),
        mix(earthHash(i+float2(0,1)),earthHash(i+float2(1,1)),f.x),f.y);
}
float3 earthShade(float2 uv) {
    float cool=smoothstep(0.32,0.72,earthNoise(uv*0.0065+float2(31.7,19.3)));
    float dry=smoothstep(0.32,0.72,earthNoise(uv*0.018+float2(-8.1,47.2)))*0.64;
    return mix(mix(float3(1.02,1.035,0.96),float3(0.78,0.94,0.89),cool),float3(1.13,1.045,0.78),dry);
}
float3 surfaceShade(float2 uv,float material,float wetness) {
    // Painted vehicle panels: neutral grain, no orange corrosion or panel grid.
    if(material>8.5) {
        float broad=surfaceNoise(uv*0.065),grain=surfaceNoise(uv*1.4);
        return float3(1.0,0.995,0.985)*(0.94+0.06*broad+0.02*grain)
            *mix(float3(1.0),float3(0.90,0.92,0.91),clamp(wetness,0.0,1.0));
    }
    if(material>5.5) {
        float broad=surfaceNoise(uv*0.055);
        float3 natural;
        if(material<6.5) {
            float blade=surfaceNoise(uv*float2(0.42,1.6));
            natural=earthShade(uv)*(0.985+0.03*blade);
        } else if(material<7.5) {
            float leaf=surfaceNoise(uv*float2(0.7,0.9));
            natural=mix(float3(0.89,0.94,0.88),float3(1.08,1.07,0.99),leaf)*(0.97+0.06*broad);
        } else {
            float mineral=surfaceNoise(uv*1.8);
            natural=float3(0.94,0.96,0.95)*(0.94+0.11*broad+0.06*mineral);
        }
        return natural*mix(float3(1.0),float3(0.72,0.80,0.77),clamp(wetness,0.0,1.0));
    }
    // Concrete aggregate is fine model-space grain, separate from slab dimensions.
    float grainScale=(material>0.5 && material<1.5)?2.6:0.65;
    float broad=surfaceNoise(uv*0.17),grain=surfaceNoise(uv*grainScale);
    float seam=1.0-smoothstep(0.0,0.28,min(abs(fract(uv.x/24.0)-0.5)*24.0,abs(fract(uv.y/18.0)-0.5)*18.0));
    float3 shade=float3(0.82+0.24*broad+0.05*grain);
    if(material<0.5) {
        float rust=smoothstep(0.32,0.70,broad*0.8+grain*0.2);
        shade=mix(float3(0.70,0.68,0.65),float3(1.28,0.91,0.70),rust);
        float2 rivet=float2(fract(uv.x/9.0)*9.0-4.5,fract(uv.y/9.0)*9.0-4.5);
        float bolt=1.0-smoothstep(0.45,0.80,length(rivet));
        shade*=1.0-seam*0.20;shade+=bolt*0.17;
    } else if(material<1.5) {
        shade=float3(0.88,0.90,0.86)*(0.955+broad*0.045+grain*0.045);
        shade*=1.0-seam*0.06;
    } else if(material<2.5) {
        float chip=smoothstep(0.68,0.82,broad*0.6+grain*0.4);
        shade=mix(float3(1.12,1.06,0.89),float3(0.34,0.31,0.28),chip);
        shade*=0.90+grain*0.14;
    } else if(material>3.5 && material<4.5) {
        float timber=surfaceNoise(uv*float2(0.08,0.75));
        float join=1.0-smoothstep(0.08,0.30,abs(fract(uv.y/6.0)-0.5)*6.0);
        shade=float3(1.04,0.95,0.81)*(0.78+timber*0.30)*(1.0-join*0.30);
    } else {
        shade=mix(float3(0.83,0.91,0.95),float3(1.23,0.82,0.63),smoothstep(0.62,0.78,broad));
        shade*=1.0-seam*0.18;
        if(material>4.5)shade*=0.83+0.17*cos(uv.x*1.570796327);
    }
    float wet=clamp(wetness,0.0,1.0);
    return shade*mix(float3(1.0),float3(0.66,0.76,0.72),wet);
}
