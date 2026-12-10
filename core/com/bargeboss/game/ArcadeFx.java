package com.bargeboss.game;

/** Arcade effect materials: one look for every effect source. A white-hot core, a saturated body in the
 * source colour (EffectStyle), a dark contrast rim and an additive halo, all premultiplied.
 *
 * shade() is the exact reference of assets/shaders/arcade.inc (same constants, same order of operations);
 * GPU hosts run the shader (Vulkan/Metal patch kinds 61..68, never 60: that is the grade composite; AGSL 200..207),
 * the desktop rasterizes shade() per pixel, and reference painters use fallback().
 * Shared code owns geometry and timing: phase is supplied from simulation ticks, never from a host clock.
 * Amounts must be positive (hosts skip amount<=0): use progress() and seconds().
 * Painter.material kinds; uv spans the affine patch with u along (ax,ay) and v along (bx,by). */
public final class ArcadeFx {
    private ArcadeFx(){}
    /** phase=progress 0..1; detail=ray count. */
    public static final int BURST=42;
    /** phase=progress 0..1. */
    public static final int SHOCKWAVE=43;
    /** u from tail to head; phase unused (alpha fades); detail unused. */
    public static final int SPARK=44;
    /** Four-point twinkle; phase=spin 0..1. */
    public static final int STAR=45;
    /** One spray puff of a rooster-tail chain (TransitEffects.rooster); phase=seconds; detail=position along the plume 0..1. */
    public static final int ROOSTER=46;
    /** Wake crest ribbon: u along the segment, v across (crest near .45); phase=seconds; detail=segment index. */
    public static final int RIBBON=47;
    /** Electric aura ellipse around a hull; phase=seconds; detail=strength 0..1. */
    public static final int AURA=48;
    /** Churned wake foam (VesselFoam): u along the stamp's motion axis; phase=seconds;
     * detail=foam texture (0,1 shoulder wash; 2,3 prop whirl) plus age fraction 0..0.99. */
    public static final int WAKE=49;
    public static final int FIRST=BURST,LAST=WAKE;
    /** Hosts skip materials with amount<=0, so every arcade amount stays positive. */
    static float progress(int age,int life){return (age+.5f)/life;}
    /** Shader time in seconds for animated kinds; offset so tick 0 is still positive. */
    static float seconds(int ticks){return 1+ticks*Physics.DT;}
    public static boolean arcade(int kind){return kind>=FIRST && kind<=LAST;}

    static float fract(float x){return x-(float)Math.floor(x);}
    static float clamp(float x,float a,float b){return x<a?a:x>b?b:x;}
    static float mix(float a,float b,float t){return a+(b-a)*t;}
    static float smoothstep(float a,float b,float x){float t=clamp((x-a)/(b-a),0,1);return t*t*(3-2*t);}
    static float hash(float px,float py){
        float x=fract(px*.1031f),y=fract(py*.1031f),z=fract(px*.1031f);
        float d=x*(y+33.33f)+y*(z+33.33f)+z*(x+33.33f);
        x+=d;y+=d;z+=d;
        return fract((x+y)*z);
    }
    static float noise(float px,float py){
        float ix=(float)Math.floor(px),iy=(float)Math.floor(py),fx=px-ix,fy=py-iy;
        fx=fx*fx*(3-2*fx);fy=fy*fy*(3-2*fy);
        return mix(mix(hash(ix,iy),hash(ix+1,iy),fx),mix(hash(ix,iy+1),hash(ix+1,iy+1),fx),fy);
    }
    static float angle(float qx,float qy){
        float r=Math.max((float)Math.sqrt(qx*qx+qy*qy),.00001f);
        float a=(float)Math.acos(clamp(qx/r,-1,1));
        return qy<0?6.283185307f-a:a;
    }
    /** Writes premultiplied r,g,b,a into out; rgb may exceed a (additive halo). */
    static void compose(float r,float g,float b,float body,float heat,float rim,float glow,float[] out){
        float w=smoothstep(.55f,1,heat),bo=clamp(body,0,1),ri=clamp(rim,0,1)*(1-bo),gl=Math.max(glow,0)*(1-bo);
        float hr=mix(r*1.25f,1,w),hg=mix(g*1.25f,1,w),hb=mix(b*1.25f,1,w);
        out[0]=Math.min(1,hr*bo+r*r*.3f*ri*.8f+r*gl);
        out[1]=Math.min(1,hg*bo+g*g*.3f*ri*.8f+g*gl);
        out[2]=Math.min(1,hb*bo+b*b*.3f*ri*.8f+b*gl);
        out[3]=bo+ri*.8f;
    }
    /** Reference shading for one uv sample; r,g,b is the straight (unpremultiplied) source colour. */
    public static void shade(float u,float v,int kind,float phase,float detail,float r,float g,float b,float[] out){
        float qx=(u-.5f)*2,qy=(v-.5f)*2,rad=(float)Math.sqrt(qx*qx+qy*qy);
        float body=0,heat=0,rim=0,glow=0,fade=1;
        if(kind==BURST){
            float t=clamp(phase,0,1),e=1-(1-t)*(1-t),n=Math.max(detail,3);
            float flashR=.18f+.3f*e,flash=(1-smoothstep(flashR*.35f,flashR,rad))*(1-t)*(1-t);
            float sector=angle(qx,qy)*n/6.283185307f,wave=Math.abs(fract(sector)-.5f)*2;
            float lengthScale=fract(Math.abs((float)Math.floor(sector))*.5f)>.25f?1:.62f;
            float len=(.3f+.68f*e)*lengthScale,w=.22f*(1-t)*(1-t*.5f)+.012f*(1-t);
            float hw=w*Math.max(0,1-rad/len),d=wave*(3.14159265f/n)*rad;
            float ray=rad<len?smoothstep(hw+.015f,hw-.005f,d):0;
            float rayRim=rad<len+.05f?smoothstep(hw+.07f,hw+.02f,d):0;
            body=Math.max(ray,flash*1.4f);heat=Math.max(flash*1.6f,(1-rad/len)*.9f+t*.5f);
            rim=Math.max(rayRim,smoothstep(flashR+.08f,flashR,rad)*(1-t))*.9f*(1-t);
            glow=(float)Math.exp(-rad*3)*(1-t)*.55f;fade=1-smoothstep(.65f,1,t);
        }else if(kind==SHOCKWAVE){
            float t=clamp(phase,0,1),e=1-(1-t)*(1-t)*(1-t);
            float ring=.08f+.84f*e,th=.2f*(1-t)+.025f,d=rad-ring;
            float jag=.8f+.2f*noise(angle(qx,qy)*5,t*7);
            body=(1-smoothstep(th*.5f*jag,th*.5f*jag+.025f,Math.abs(d)));
            heat=smoothstep(-th*.5f,th*.4f,d)*1.1f;
            rim=smoothstep(-th*.5f-.1f,-th*.5f,d)*(1-smoothstep(-th*.5f,-th*.5f+.02f,d));
            glow=(float)Math.exp(-Math.abs(d)*11)*.8f;fade=(1-t)*(1-t*.4f);
        }else if(kind==SPARK){
            float x=clamp(u,0,1),d=Math.abs(v-.5f)*2,hw=.18f+.7f*x;
            float ends=smoothstep(0,.25f,x)*smoothstep(1,.86f,x);
            body=smoothstep(hw,hw-.18f,d)*ends;heat=x*x*1.2f+(1-d/Math.max(hw,.01f))*.35f;
            rim=smoothstep(hw+.3f,hw+.02f,d)*ends;glow=(float)Math.exp(-d*2.5f)*x*.45f*smoothstep(1,.55f,d)*ends;
        }else if(kind==STAR){
            float s=phase*1.5707963f,c=(float)Math.cos(s),sn=(float)Math.sin(s);
            float x=qx*c-qy*sn,y=qx*sn+qy*c;
            float shape=(float)Math.sqrt(Math.abs(x))+(float)Math.sqrt(Math.abs(y));
            body=smoothstep(1,.86f,shape);heat=(1-shape)*1.6f+.2f;
            rim=smoothstep(1.3f,1.02f,shape);glow=(float)Math.exp(-rad*3.5f)*.6f;
        }else if(kind==ROOSTER){
            // One spray puff of a rooster-tail chain; detail = position along the plume (0 stern .. 1 tail).
            float x=clamp(detail,0,1),t=phase;
            float n=noise(qx*2.6f+t*4+x*9,qy*2.6f-t*6)*.65f+noise(qx*6.5f-t*9,qy*6.5f+x*13)*.35f;
            float edge=.76f-.24f*x,shape=rad+(n-.5f)*(.55f+.7f*x);
            float cx=qx*4+t*3+x*17,cy=qy*4-t*5,fx=fract(cx)-.5f,fy=fract(cy)-.5f,cell=hash((float)Math.floor(cx),(float)Math.floor(cy));
            float drops=smoothstep(.6f-.3f*x,.68f-.3f*x,cell)*smoothstep(.3f,.16f,(float)Math.sqrt(fx*fx+fy*fy))*smoothstep(1.05f,.5f,rad)*smoothstep(.05f,.4f,x);
            body=Math.max(smoothstep(edge,edge-.22f,shape),drops);
            heat=.1f+.85f*smoothstep(.2f,-.8f,qy)+n*.3f-x*.3f;
            rim=smoothstep(edge+.12f,edge,shape)*smoothstep(.1f,.7f,qy)*.3f;
            glow=0;
        }else if(kind==RIBBON){
            float s2=detail+u,t=phase,d=v-.4f;
            float br=smoothstep(.3f,.55f,noise(s2*2.2f,t*.7f)*.6f+noise(s2*6.5f,t*1.6f)*.4f);
            float lace=smoothstep(.45f,.75f,noise(s2*9,v*7-t*1.2f));
            float crest=smoothstep(.09f,.025f,Math.abs(d));
            float wash=smoothstep(.6f,.06f,d)*smoothstep(-.01f,.06f,d)*lace;
            body=Math.max(crest*br,wash*.35f*br);heat=crest*(.85f+.3f*br)+wash*.3f;
            rim=smoothstep(-.24f,-.1f,d)*smoothstep(-.02f,-.1f,d)*.45f*br;glow=crest*br*.35f;
        }else if(kind==AURA){
            float t=phase,k=clamp(detail,0,1),a=angle(qx,qy);
            float n=noise(a*4+t*5,t*7),flick=noise(a*11-t*13,t*3);
            float ring=.82f+.07f*n,d=Math.abs(rad-ring),th=.025f+.045f*flick;
            body=smoothstep(th,th*.3f,d)*(.35f+.65f*smoothstep(.2f,.8f,flick))*k;heat=.75f+.4f*flick;
            glow=((float)Math.exp(-d*9)*.5f+smoothstep(1,.2f,rad)*.18f)*k;
        }else if(kind==WAKE){
            float texture=(float)Math.floor(detail),age=detail-texture,t=phase,x=qx,y=qy;
            if(texture>1.5f){
                // Prop whirl: twist the domain about the centre, alternate whirls spin opposite ways.
                float spin=(fract(texture*.5f)>.25f?1:-1)*((1-clamp(rad,0,1))*1.3f+t*.5f);
                float cs=(float)Math.cos(spin),sn=(float)Math.sin(spin);x=qx*cs-qy*sn;y=qx*sn+qy*cs;
            }
            float env=smoothstep(1,.35f,rad);
            float n=noise(x*2.6f+texture*7.3f-t*.35f,y*2.6f+texture*3.1f)*.6f+noise(x*6.2f+t*.6f,y*6.2f-texture*5.7f)*.4f;
            float cut=.47f+age*.16f+(1-env)*.22f;
            float lace=smoothstep(cut,cut+.05f,n);
            body=lace*(.55f+.45f*env);heat=smoothstep(cut+.08f,cut+.22f,n)*1.1f+.25f;
            rim=smoothstep(cut-.12f,cut-.02f,n)*(1-lace)*env*.6f;glow=lace*env*.2f;
        }
        // The additive halo must reach zero inside the quad, or its edge shows as a lit box on dark water.
        if(kind!=SPARK && kind!=RIBBON)glow*=1-smoothstep(.72f,.98f,rad);
        compose(r,g,b,body,heat,rim,glow,out);
        out[0]*=fade;out[1]*=fade;out[2]*=fade;out[3]*=fade;
    }

    /** Reference-host approximation from polygons and lines (no per-pixel shading). */
    static void fallback(Painter p,float x,float y,float ax,float ay,float bx,float by,int kind,float detail,float amount,int color){
        if((color>>>24)==0)return;
        int white=0xffffffff|(color&0xff000000),dark=SoftCue.alpha(0xff000000|darken(color),(color>>>24)/255f*.8f);
        if(kind==WAKE){
            // Reference hosts keep the textured foam stamp this material replaces.
            float texture=(float)Math.floor(detail);p.waterFoam(x,y,ax,ay,bx,by,amount,(int)texture,(color>>>24)/255f);return;
        }
        if(kind==BURST || kind==STAR){
            float t=kind==BURST?clamp(amount,0,1):0,e=1-(1-t)*(1-t);int n=kind==BURST?Math.max(3,(int)detail):4;
            float fade=kind==BURST?1-smoothstep(.65f,1,t):1,len=kind==BURST?(.3f+.68f*e)*.5f:.5f,w=kind==BURST?(.2f*(1-t)+.035f)*.5f:.12f;
            for(int layer=0;layer<2;layer++){
                float[] q=new float[n*4];
                for(int i=0;i<n*2;i++){
                    double a=i*StrictMath.PI/n+(kind==STAR?amount*StrictMath.PI/2:0);
                    float rr=i%2==0?len*(kind==BURST && (i/2)%2==1?.62f:1)+(layer==0?.03f:0):w+(layer==0?.03f:0);
                    float u=(float)StrictMath.cos(a)*rr,v=(float)StrictMath.sin(a)*rr;
                    q[i*2]=x+ax*u+bx*v;q[i*2+1]=y+ay*u+by*v;
                }
                p.poly(q,layer==0?SoftCue.alpha(dark,fade):SoftCue.alpha(color,fade));
            }
            EffectMaterial.fallback(p,x,y,ax*.4f,ay*.4f,bx*.4f,by*.4f,EffectMaterial.DOT,0,fade,white);
        }else if(kind==SHOCKWAVE){
            float t=clamp(amount,0,1),e=1-(1-t)*(1-t)*(1-t),ring=.08f+.84f*e,th=.2f*(1-t)+.025f,fade=(1-t)*(1-t*.4f);
            ring(p,x,y,ax,ay,bx,by,ring*.5f-th*.3f,th*.25f,SoftCue.alpha(dark,fade));
            ring(p,x,y,ax,ay,bx,by,ring*.5f,th*.25f,SoftCue.alpha(color,fade));
            ring(p,x,y,ax,ay,bx,by,ring*.5f+th*.12f,th*.1f,SoftCue.alpha(white,fade));
        }else if(kind==SPARK){
            float hx=x+ax*.4f,hy=y+ay*.4f,tx=x-ax*.4f,ty=y-ay*.4f,wn=Physics.length(bx,by)*.35f;
            p.line(tx,ty,hx,hy,wn*1.6f,dark);p.line(tx,ty,hx,hy,wn,color);p.line(x,y,hx,hy,wn*.5f,white);
        }else if(kind==ROOSTER){
            float u=clamp(detail,0,1);
            EffectMaterial.fallback(p,x,y,ax*.9f,ay*.9f,bx*.9f,by*.9f,EffectMaterial.GLOW,0,1,SoftCue.alpha(color,1-.5f*u));
            EffectMaterial.fallback(p,x,y-Physics.length(bx,by)*.12f,ax*.45f,ay*.45f,bx*.45f,by*.45f,EffectMaterial.GLOW,0,1-u*.6f,white);
        }else if(kind==RIBBON){
            float hx=x+ax*.5f,hy=y+ay*.5f,tx=x-ax*.5f,ty=y-ay*.5f,wn=Physics.length(bx,by);
            p.line(tx-bx*.1f,ty-by*.1f,hx-bx*.1f,hy-by*.1f,wn*.12f,dark);
            p.line(tx+bx*.15f,ty+by*.15f,hx+bx*.15f,hy+by*.15f,wn*.35f,SoftCue.alpha(color,.45f));
            p.line(tx-bx*.05f,ty-by*.05f,hx-bx*.05f,hy-by*.05f,wn*.12f,white);
        }else if(kind==AURA){
            EffectMaterial.fallback(p,x,y,ax,ay,bx,by,EffectMaterial.GLOW,0,clamp(detail,0,1)*.6f,color);
            EffectMaterial.fallback(p,x,y,ax*.82f,ay*.82f,bx*.82f,by*.82f,EffectMaterial.RING,.06f,1,SoftCue.alpha(white,clamp(detail,0,1)*.5f));
        }
    }
    private static void ring(Painter p,float x,float y,float ax,float ay,float bx,float by,float radius,float width,int color){
        int n=40;float wn=width*(Physics.length(ax,ay)+Physics.length(bx,by));
        for(int i=0;i<n;i++){
            double a=i*StrictMath.PI*2/n,b=(i+1)*StrictMath.PI*2/n;
            float u=(float)StrictMath.cos(a)*radius,v=(float)StrictMath.sin(a)*radius,uu=(float)StrictMath.cos(b)*radius,vv=(float)StrictMath.sin(b)*radius;
            p.line(x+ax*u+bx*v,y+ay*u+by*v,x+ax*uu+bx*vv,y+ay*uu+by*vv,wn,color);
        }
    }
    static int darken(int color){
        int r=(color>>16)&255,g=(color>>8)&255,b=color&255;
        return (r*r*77/65025)<<16|(g*g*77/65025)<<8|(b*b*77/65025);
    }
}
