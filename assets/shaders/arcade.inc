// Arcade effect materials (ArcadeFx kinds 42..48): white-hot core, saturated source body, dark contrast rim,
// additive halo; premultiplied output. ArcadeFx.shade is the exact Java reference: keep both in step.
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
float4 axCompose(float3 c,float body,float heat,float rim,float glow){
    float w=axStep(0.55,1.0,heat),bo=clamp(body,0.0,1.0),ri=clamp(rim,0.0,1.0)*(1.0-bo),gl=max(glow,0.0)*(1.0-bo);
    float3 hot=mix(c*1.25,float3(1.0),w);
    float3 rgb=min(hot*bo+c*c*0.3*ri*0.8+c*gl,float3(1.0));
    return float4(rgb,bo+ri*0.8);
}
float4 arcadeShade(float2 uv,float kind,float phase,float detail,float4 tint){
    float3 c=tint.rgb/max(tint.a,0.0001);
    float u=uv.x,v=uv.y,qx=(u-0.5)*2.0,qy=(v-0.5)*2.0,rad=sqrt(qx*qx+qy*qy);
    float body=0.0,heat=0.0,rim=0.0,glow=0.0,fade=1.0;
    if(kind<42.5){
        float t=clamp(phase,0.0,1.0),e=1.0-(1.0-t)*(1.0-t),n=max(detail,3.0);
        float flashR=0.18+0.3*e,flash=(1.0-axStep(flashR*0.35,flashR,rad))*(1.0-t)*(1.0-t);
        float sector=axAngle(qx,qy)*n/6.283185307,wave=abs(fract(sector)-0.5)*2.0;
        float lengthScale=fract(abs(floor(sector))*0.5)>0.25?1.0:0.62;
        float len=(0.3+0.68*e)*lengthScale,w=0.22*(1.0-t)*(1.0-t*0.5)+0.012*(1.0-t);
        float hw=w*max(0.0,1.0-rad/len),d=wave*(3.14159265/n)*rad;
        float ray=rad<len?axStep(hw+0.015,hw-0.005,d):0.0;
        float rayRim=rad<len+0.05?axStep(hw+0.07,hw+0.02,d):0.0;
        body=max(ray,flash*1.4);heat=max(flash*1.6,(1.0-rad/len)*0.9+t*0.5);
        rim=max(rayRim,axStep(flashR+0.08,flashR,rad)*(1.0-t))*0.9*(1.0-t);
        glow=exp(-rad*3.0)*(1.0-t)*0.55;fade=1.0-axStep(0.65,1.0,t);
    }else if(kind<43.5){
        float t=clamp(phase,0.0,1.0),e=1.0-(1.0-t)*(1.0-t)*(1.0-t);
        float ring=0.08+0.84*e,th=0.2*(1.0-t)+0.025,d=rad-ring;
        float jag=0.8+0.2*axNoise(axAngle(qx,qy)*5.0,t*7.0);
        body=1.0-axStep(th*0.5*jag,th*0.5*jag+0.025,abs(d));
        heat=axStep(-th*0.5,th*0.4,d)*1.1;
        rim=axStep(-th*0.5-0.1,-th*0.5,d)*(1.0-axStep(-th*0.5,-th*0.5+0.02,d));
        glow=exp(-abs(d)*11.0)*0.8;fade=(1.0-t)*(1.0-t*0.4);
    }else if(kind<44.5){
        float x=clamp(u,0.0,1.0),d=abs(v-0.5)*2.0,hw=0.18+0.7*x;
        float ends=axStep(0.0,0.25,x)*axStep(1.0,0.86,x);
        body=axStep(hw,hw-0.18,d)*ends;heat=x*x*1.2+(1.0-d/max(hw,0.01))*0.35;
        rim=axStep(hw+0.3,hw+0.02,d)*ends;glow=exp(-d*2.5)*x*0.45*axStep(1.0,0.55,d)*ends;
    }else if(kind<45.5){
        float s=phase*1.5707963,cs=cos(s),sn=sin(s);
        float x=qx*cs-qy*sn,y=qx*sn+qy*cs;
        float shape=sqrt(abs(x))+sqrt(abs(y));
        body=axStep(1.0,0.86,shape);heat=(1.0-shape)*1.6+0.2;
        rim=axStep(1.3,1.02,shape);glow=exp(-rad*3.5)*0.6;
    }else if(kind<46.5){
        float x=clamp(detail,0.0,1.0),t=phase;
        float n=axNoise(qx*2.6+t*4.0+x*9.0,qy*2.6-t*6.0)*0.65+axNoise(qx*6.5-t*9.0,qy*6.5+x*13.0)*0.35;
        float edge=0.76-0.24*x,shape=rad+(n-0.5)*(0.55+0.7*x);
        float cx=qx*4.0+t*3.0+x*17.0,cy=qy*4.0-t*5.0,fx=fract(cx)-0.5,fy=fract(cy)-0.5,cell=axHash(floor(cx),floor(cy));
        float drops=axStep(0.6-0.3*x,0.68-0.3*x,cell)*axStep(0.3,0.16,sqrt(fx*fx+fy*fy))*axStep(1.05,0.5,rad)*axStep(0.05,0.4,x);
        body=max(axStep(edge,edge-0.22,shape),drops);
        heat=0.1+0.85*axStep(0.2,-0.8,qy)+n*0.3-x*0.3;
        rim=axStep(edge+0.12,edge,shape)*axStep(0.1,0.7,qy)*0.3;
    }else if(kind<47.5){
        float s2=detail+u,t=phase,d=v-0.4;
        float br=axStep(0.3,0.55,axNoise(s2*2.2,t*0.7)*0.6+axNoise(s2*6.5,t*1.6)*0.4);
        float lace=axStep(0.45,0.75,axNoise(s2*9.0,v*7.0-t*1.2));
        float crest=axStep(0.09,0.025,abs(d));
        float wash=axStep(0.6,0.06,d)*axStep(-0.01,0.06,d)*lace;
        body=max(crest*br,wash*0.35*br);heat=crest*(0.85+0.3*br)+wash*0.3;
        rim=axStep(-0.24,-0.1,d)*axStep(-0.02,-0.1,d)*0.45*br;glow=crest*br*0.35;
    }else if(kind<48.5){
        float t=phase,k=clamp(detail,0.0,1.0),a=axAngle(qx,qy);
        float n=axNoise(a*4.0+t*5.0,t*7.0),flick=axNoise(a*11.0-t*13.0,t*3.0);
        float ring=0.82+0.07*n,d=abs(rad-ring),th=0.025+0.045*flick;
        body=axStep(th,th*0.3,d)*(0.35+0.65*axStep(0.2,0.8,flick))*k;heat=0.75+0.4*flick;
        glow=(exp(-d*9.0)*0.5+axStep(1.0,0.2,rad)*0.18)*k;
    }else{
        float texture=floor(detail),age=detail-texture,t=phase,x=qx,y=qy;
        if(texture>1.5){
            float spin=(fract(texture*0.5)>0.25?1.0:-1.0)*((1.0-clamp(rad,0.0,1.0))*1.3+t*0.5);
            float cs=cos(spin),sn=sin(spin);x=qx*cs-qy*sn;y=qx*sn+qy*cs;
        }
        float env=axStep(1.0,0.35,rad);
        float n=axNoise(x*2.6+texture*7.3-t*0.35,y*2.6+texture*3.1)*0.6+axNoise(x*6.2+t*0.6,y*6.2-texture*5.7)*0.4;
        float cut=0.47+age*0.16+(1.0-env)*0.22;
        float lace=axStep(cut,cut+0.05,n);
        body=lace*(0.55+0.45*env);heat=axStep(cut+0.08,cut+0.22,n)*1.1+0.25;
        rim=axStep(cut-0.12,cut-0.02,n)*(1.0-lace)*env*0.6;glow=lace*env*0.2;
    }
    if(kind<43.5 || kind>44.5 && kind<46.5 || kind>47.5)glow*=1.0-axStep(0.72,0.98,rad);
    return axCompose(c,body,heat,rim,glow)*(fade*tint.a);
}
