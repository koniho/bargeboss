// Arcade effect materials (ArcadeFx kinds 42..49), drawn as flat holographic highlights: a signed-distance
// shape with a translucent fill in its source colour, a bright lightened edge and a soft glow that reaches
// zero inside the quad; premultiplied output. ArcadeFx.shade is the exact Java reference: keep both in step.
// Shared by Metal, Vulkan GLSL and AGSL: float literals only, no reversed smoothstep (undefined), no atan.
float axStep(float a,float b,float x){float t=clamp((x-a)/(b-a),0.0,1.0);return t*t*(3.0-2.0*t);}
float axHash(float px,float py){
    float x=fract(px*0.1031),y=fract(py*0.1031),z=fract(px*0.1031);
    float d=x*(y+33.33)+y*(z+33.33)+z*(x+33.33);
    x+=d;y+=d;z+=d;
    return fract((x+y)*z);
}
float axNoise(float px,float py){
    float ix=floor(px),iy=floor(py),fx=px-ix,fy=py-iy;
    fx=fx*fx*(3.0-2.0*fx);fy=fy*fy*(3.0-2.0*fy);
    return mix(mix(axHash(ix,iy),axHash(ix+1.0,iy),fx),mix(axHash(ix,iy+1.0),axHash(ix+1.0,iy+1.0),fx),fy);
}
float axAngle(float qx,float qy){
    float r=max(sqrt(qx*qx+qy*qy),0.00001);
    float a=acos(clamp(qx/r,-1.0,1.0));
    return qy<0.0?6.283185307-a:a;
}
// Wake crest ribbons keep the hot-core compose.
float4 axCompose(float3 c,float body,float heat,float rim,float glow){
    float w=axStep(0.55,1.0,heat),bo=clamp(body,0.0,1.0),ri=clamp(rim,0.0,1.0)*(1.0-bo),gl=max(glow,0.0)*(1.0-bo);
    float3 hot=mix(c*1.25,float3(1.0),w);
    float3 rgb=min(hot*bo+c*c*0.3*ri*0.8+c*gl,float3(1.0));
    return float4(rgb,bo+ri*0.8);
}
float4 axHud(float3 c,float d,float fill,float edge,float glow){
    float inside=axStep(0.012,-0.012,d),rim=inside*axStep(-edge,-edge*0.35,d)*(1.0-fill);
    float halo=exp(-max(d,0.0)*14.0)*glow*(1.0-inside),base=inside*fill;
    float3 l=mix(c,float3(1.0),0.6);
    return float4(min(c*base+l*rim+c*halo,float3(1.0)),base+rim);
}
float axSegments(float qx,float qy,float R,float th,float n,float gap,float rot){
    float rad=sqrt(qx*qx+qy*qy),dr=abs(rad-R)-th;
    float seg=fract(axAngle(qx,qy)*n/6.283185307+rot),e=((1.0-gap)*0.5-abs(seg-0.5))*6.283185307*R/n;
    return max(dr,-e);
}
float axChevron(float x,float y,float off,float w,float h){
    return max((abs(x-off+abs(y))-w)*0.7071,abs(y)-h);
}
float4 arcadeShade(float2 uv,float kind,float phase,float detail,float4 tint){
    float3 c=tint.rgb/max(tint.a,0.0001);
    float u=uv.x,v=uv.y,qx=(u-0.5)*2.0,qy=(v-0.5)*2.0,rad=sqrt(qx*qx+qy*qy);
    float fade=1.0,window=1.0-axStep(0.72,0.98,rad);
    float4 o=float4(0.0);
    if(kind<42.5){
        float t=clamp(phase,0.0,1.0),e=1.0-(1.0-t)*(1.0-t),n=max(detail,3.0);
        float sector=axAngle(qx,qy)*n/6.283185307,wave=abs(fract(sector)-0.5)*2.0;
        float len=(0.34+0.62*e)*(fract(abs(floor(sector))*0.5)>0.25?1.0:0.64);
        float hw=(0.2*(1.0-t)+0.03)*max(0.0,1.0-rad/len);
        float ray=max(wave*(3.14159265/n)*rad-hw,rad-len),core=rad-(0.16+0.16*e)*(1.0-t);
        o=axHud(c,min(ray,core),0.82,0.05,0.5*(1.0-t)*window);fade=1.0-axStep(0.6,1.0,t);
    }else if(kind<43.5){
        float t=clamp(phase,0.0,1.0),e=1.0-(1.0-t)*(1.0-t)*(1.0-t);
        float d=axSegments(qx,qy,0.12+0.78*e,0.1*(1.0-t)+0.035,detail>0.5?detail:10.0,0.28,t*0.15);
        o=axHud(c,d,0.55,0.05,0.6*window);fade=(1.0-t)*(1.0-t*0.3);
    }else if(kind<44.5){
        float x=clamp(u,0.0,1.0),hw=0.95*axStep(0.0,0.7,x)*axStep(1.0,0.7,x);
        o=axHud(c,(abs(v-0.5)*2.0-hw)*0.25,0.88,0.04,0.4*axStep(1.0,0.6,abs(v-0.5)*2.0)*axStep(0.0,0.2,x)*axStep(1.0,0.8,x));
    }else if(kind<45.5){
        float t=clamp(phase,0.0,1.0),e=1.0-(1.0-t)*(1.0-t),A=detail>0.05?detail:0.6;
        float x=u*2.0,y=(v-0.5)*2.0,pr=sqrt(x*x+y*y),a=acos(clamp(x/max(pr,0.00001),-1.0,1.0));
        float R=0.25+1.7*e,d=max((a-A)*pr,pr-R);
        float inside=axStep(0.012,-0.012,d),edge=axStep(0.03,0.012,abs(d));
        float arcs=0.0;
        for(int k=0;k<3;k++){
            float rr=R*(k==0?0.5:(k==1?0.75:1.0)),reach=k==2?A+0.45:A+0.3;
            float dash=axStep(0.38,0.3,abs(fract(a*rr*4.5)-0.5))*axStep(reach,reach-0.08,a)*(k==2?axStep(A-0.02,A+0.02,a):1.0);
            arcs=max(arcs,axStep(0.028,0.012,abs(pr-rr))*dash);
        }
        float lit=max(edge,arcs)*0.95,base=inside*0.32*(1.0-lit),halo=exp(-max(d,0.0)*30.0)*0.25*(1.0-inside)*(1.0-axStep(1.6,1.98,pr));
        o=float4(min(c*base+mix(c,float3(1.0),0.45)*lit+c*halo,float3(1.0)),base+lit);
        fade=1.0-axStep(0.55,1.0,t);
    }else if(kind<46.5){
        float d=min(axChevron(qx,qy,-0.36,0.17,0.56),axChevron(qx*1.08,qy*1.08,0.32,0.19,0.66)/1.08);
        float k=axStep(-0.7,0.7,qy);
        o=axHud(float3(min(1.0,c.r*1.06),c.g*mix(1.06,0.7,k),c.b*mix(1.2,0.3,k)),d,0.9,0.06,0.5*window);
    }else if(kind<47.5){
        float s2=detail+u,t=phase,d=v-0.4;
        float br=axStep(0.3,0.55,axNoise(s2*2.2,t*0.7)*0.6+axNoise(s2*6.5,t*1.6)*0.4);
        float lace=axStep(0.45,0.75,axNoise(s2*9.0,v*7.0-t*1.2));
        float crest=axStep(0.09,0.025,abs(d));
        float wash=axStep(0.6,0.06,d)*axStep(-0.01,0.06,d)*lace;
        o=axCompose(c,max(crest*br,wash*0.35*br),crest*(0.85+0.3*br)+wash*0.3,
                axStep(-0.24,-0.1,d)*axStep(-0.02,-0.1,d)*0.45*br,crest*br*0.35);
    }else if(kind<48.5){
        float t=phase,k=clamp(detail,0.0,1.0),pulse=0.75+0.25*sin(t*5.0);
        o=axHud(c,axSegments(qx,qy,0.82,0.075,8.0,0.3,t*0.08),0.55,0.05,0.6*window);fade=k*pulse;
    }else{
        float texture=floor(detail),age=detail-texture,t=phase;
        if(texture>1.5){
            // Prop whirl (shape as of ace77b43), soft and translucent: twisted domain, alternate whirls spin opposite ways.
            float spin=(fract(texture*0.5)>0.25?1.0:-1.0)*((1.0-clamp(rad,0.0,1.0))*1.3+t*0.5);
            float cs=cos(spin),sn=sin(spin),x=qx*cs-qy*sn,y=qx*sn+qy*cs;
            float env=axStep(1.0,0.35,rad);
            float n=axNoise(x*2.6+texture*7.3-t*0.35,y*2.6+texture*3.1)*0.6+axNoise(x*6.2+t*0.6,y*6.2-texture*5.7)*0.4;
            float cut=0.47+age*0.16+(1.0-env)*0.22,lace=axStep(cut-0.05,cut+0.13,n);
            return axCompose(c,lace*(0.55+0.45*env)*0.6,axStep(cut+0.1,cut+0.3,n)*0.55+0.15,
                    axStep(cut-0.16,cut-0.02,n)*(1.0-lace)*env*0.4,lace*env*0.16*window)*tint.a;
        }
        float edge=axNoise(qx*2.3+texture*7.1,qy*2.3-t*0.3);
        float env=axStep(0.8,0.3,rad+(edge-0.5)*0.3);
        float wx=qx*2.2+axNoise(qx*1.7+t*0.2+texture*3.3,qy*1.7)*1.6,wy=qy*2.2+axNoise(qx*1.7-5.2,qy*1.7+t*0.25+texture*1.9)*1.6;
        float ridge=1.0-abs(2.0*axNoise(wx*1.6-t*0.15,wy*1.6)-1.0),fine=1.0-abs(2.0*axNoise(wx*4.1+t*0.3,wy*4.1)-1.0);
        float lace=axStep(0.7+age*0.14,0.9+age*0.06,ridge),speck=axStep(0.86,0.97,fine)*0.55;
        float core=axStep(0.55,0.1,rad)*(1.0-age)*0.4;
        float a=min(1.0,max(lace,speck)+core*ridge)*env*0.92,hot=lace*env;
        o=float4(mix(c,float3(1.0),0.7*hot)*a,a);
    }
    return o*(fade*tint.a);
}
