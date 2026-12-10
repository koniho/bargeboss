package com.bargeboss.game;

/** Arcade effect materials, drawn as flat holographic highlights: each shape is a signed distance with a
 * translucent fill in its source colour (EffectStyle), a bright lightened edge and a soft glow that reaches
 * zero inside the quad. Segmented rings, chevrons and dashed sectors share one look across sources.
 *
 * shade() is the exact reference of assets/shaders/arcade.inc (same constants, same order of operations).
 * GPU hosts run the shader (Vulkan/Metal patch kinds 61..68, never 60: that is the grade composite; AGSL 200..207),
 * the desktop rasterizes shade() per pixel, and reference painters use fallback().
 * Shared code owns geometry and timing: phase is supplied from simulation ticks, never from a host clock.
 * Amounts must be positive (hosts skip amount<=0): use progress() and seconds().
 * Painter.material kinds; uv spans the affine patch with u along (ax,ay) and v along (bx,by). */
public final class ArcadeFx {
    private ArcadeFx(){}
    /** Flat starburst with a round core; phase=progress 0..1; detail=ray count. */
    public static final int BURST=42;
    /** Expanding segmented ring on the water; phase=progress 0..1; detail=segment count (0: 10). */
    public static final int SHOCKWAVE=43;
    /** Flat shard from tail (u=0) to head (u=1); phase unused (alpha fades). */
    public static final int SPARK=44;
    /** Dashed sector fanning from its apex at u=0, v=.5 along +u; phase=progress 0..1; detail=half angle (radians). */
    public static final int SECTOR=45;
    /** Double chevron pointing along +u, lit top (v=0) to deep bottom; phase unused. */
    public static final int CHEVRON=46;
    /** Wake crest ribbon: u along the segment, v across (crest near .4); phase=seconds; detail=segment index. */
    public static final int RIBBON=47;
    /** Segmented ring around a hull, slowly turning; phase=seconds; detail=strength 0..1. */
    public static final int AURA=48;
    /** Curling foam lace with a ragged soft edge (VesselFoam): u along the stamp's motion axis; phase=seconds;
     * detail=foam texture (0,1 shoulder wash lace; 2,3 spinning prop whirls) plus age fraction 0..0.99. */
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
    /** Writes premultiplied r,g,b,a into out; rgb may exceed a (additive halo). Wake crest ribbons only. */
    static void compose(float r,float g,float b,float body,float heat,float rim,float glow,float[] out){
        float w=smoothstep(.55f,1,heat),bo=clamp(body,0,1),ri=clamp(rim,0,1)*(1-bo),gl=Math.max(glow,0)*(1-bo);
        float hr=mix(r*1.25f,1,w),hg=mix(g*1.25f,1,w),hb=mix(b*1.25f,1,w);
        out[0]=Math.min(1,hr*bo+r*r*.3f*ri*.8f+r*gl);
        out[1]=Math.min(1,hg*bo+g*g*.3f*ri*.8f+g*gl);
        out[2]=Math.min(1,hb*bo+b*b*.3f*ri*.8f+b*gl);
        out[3]=bo+ri*.8f;
    }
    /** The flat highlight look: translucent fill (opacity fill), bright lightened inner edge of width edge,
     * soft outer glow that the caller windows to the quad. d is a signed distance in quad units (<0 inside). */
    static void hud(float r,float g,float b,float d,float fill,float edge,float glow,float[] out){
        float inside=smoothstep(.012f,-.012f,d),rim=inside*smoothstep(-edge,-edge*.35f,d)*(1-fill);
        float halo=(float)Math.exp(-Math.max(d,0)*14)*glow*(1-inside),base=inside*fill;
        float lr=mix(r,1,.6f),lg=mix(g,1,.6f),lb=mix(b,1,.6f);
        out[0]=Math.min(1,r*base+lr*rim+r*halo);out[1]=Math.min(1,g*base+lg*rim+g*halo);out[2]=Math.min(1,b*base+lb*rim+b*halo);
        out[3]=base+rim;
    }
    /** Distance to a ring of n segments (radius R, half thickness th, gap fraction, turned by rot turns). */
    static float segments(float qx,float qy,float R,float th,float n,float gap,float rot){
        float rad=(float)Math.sqrt(qx*qx+qy*qy),dr=Math.abs(rad-R)-th;
        float seg=fract(angle(qx,qy)*n/6.283185307f+rot),e=((1-gap)*.5f-Math.abs(seg-.5f))*6.283185307f*R/n;
        return Math.max(dr,-e);
    }
    static float chevron(float x,float y,float off,float w,float h){
        return Math.max((Math.abs(x-off+Math.abs(y))-w)*.7071f,Math.abs(y)-h);
    }
    /** Reference shading for one uv sample; r,g,b is the straight (unpremultiplied) source colour. */
    public static void shade(float u,float v,int kind,float phase,float detail,float r,float g,float b,float[] out){
        float qx=(u-.5f)*2,qy=(v-.5f)*2,rad=(float)Math.sqrt(qx*qx+qy*qy);
        float fade=1,window=1-smoothstep(.72f,.98f,rad);
        if(kind==BURST){
            float t=clamp(phase,0,1),e=1-(1-t)*(1-t),n=Math.max(detail,3);
            float sector=angle(qx,qy)*n/6.283185307f,wave=Math.abs(fract(sector)-.5f)*2;
            float len=(.34f+.62f*e)*(fract(Math.abs((float)Math.floor(sector))*.5f)>.25f?1:.64f);
            float hw=(.2f*(1-t)+.03f)*Math.max(0,1-rad/len);
            float ray=Math.max(wave*(3.14159265f/n)*rad-hw,rad-len),core=rad-(.16f+.16f*e)*(1-t);
            hud(r,g,b,Math.min(ray,core),.82f,.05f,.5f*(1-t)*window,out);fade=1-smoothstep(.6f,1,t);
        }else if(kind==SHOCKWAVE){
            float t=clamp(phase,0,1),e=1-(1-t)*(1-t)*(1-t);
            float d=segments(qx,qy,.12f+.78f*e,.1f*(1-t)+.035f,detail>.5f?detail:10,.28f,t*.15f);
            hud(r,g,b,d,.55f,.05f,.6f*window,out);fade=(1-t)*(1-t*.3f);
        }else if(kind==SPARK){
            float x=clamp(u,0,1),hw=.95f*smoothstep(0,.7f,x)*smoothstep(1,.7f,x);
            hud(r,g,b,(Math.abs(v-.5f)*2-hw)*.25f,.88f,.04f,.4f*smoothstep(1,.6f,Math.abs(v-.5f)*2)*smoothstep(0,.2f,x)*smoothstep(1,.8f,x),out);
        }else if(kind==SECTOR){
            float t=clamp(phase,0,1),e=1-(1-t)*(1-t),A=detail>.05f?detail:.6f;
            float x=u*2,y=(v-.5f)*2,pr=(float)Math.sqrt(x*x+y*y),a=(float)Math.acos(clamp(x/Math.max(pr,.00001f),-1,1));
            float R=.25f+1.7f*e,d=Math.max((a-A)*pr,pr-R);
            float inside=smoothstep(.012f,-.012f,d),edge=smoothstep(.03f,.012f,Math.abs(d));
            float arcs=0;
            for(int k=0;k<3;k++){
                float rr=R*(k==0?.5f:k==1?.75f:1),reach=k==2?A+.45f:A+.3f;
                float dash=smoothstep(.38f,.3f,Math.abs(fract(a*rr*4.5f)-.5f))*smoothstep(reach,reach-.08f,a)*(k==2?smoothstep(A-.02f,A+.02f,a):1);
                arcs=Math.max(arcs,smoothstep(.028f,.012f,Math.abs(pr-rr))*dash);
            }
            float lit=Math.max(edge,arcs)*.95f,base=inside*.32f*(1-lit),halo=(float)Math.exp(-Math.max(d,0)*30)*.25f*(1-inside)*(1-smoothstep(1.6f,1.98f,pr));
            float lr=mix(r,1,.45f),lg=mix(g,1,.45f),lb=mix(b,1,.45f);
            out[0]=Math.min(1,r*base+lr*lit+r*halo);out[1]=Math.min(1,g*base+lg*lit+g*halo);out[2]=Math.min(1,b*base+lb*lit+b*halo);out[3]=base+lit;
            fade=1-smoothstep(.55f,1,t);
        }else if(kind==CHEVRON){
            float d=Math.min(chevron(qx,qy,-.36f,.17f,.56f),chevron(qx*1.08f,qy*1.08f,.32f,.19f,.66f)/1.08f);
            float k=smoothstep(-.7f,.7f,qy);
            hud(Math.min(1,r*1.06f),g*mix(1.06f,.7f,k),b*mix(1.2f,.3f,k),d,.9f,.06f,.5f*window,out);
        }else if(kind==RIBBON){
            float s2=detail+u,t=phase,d=v-.4f;
            float br=smoothstep(.3f,.55f,noise(s2*2.2f,t*.7f)*.6f+noise(s2*6.5f,t*1.6f)*.4f);
            float lace=smoothstep(.45f,.75f,noise(s2*9,v*7-t*1.2f));
            float crest=smoothstep(.09f,.025f,Math.abs(d));
            float wash=smoothstep(.6f,.06f,d)*smoothstep(-.01f,.06f,d)*lace;
            compose(r,g,b,Math.max(crest*br,wash*.35f*br),crest*(.85f+.3f*br)+wash*.3f,
                    smoothstep(-.24f,-.1f,d)*smoothstep(-.02f,-.1f,d)*.45f*br,crest*br*.35f,out);
        }else if(kind==AURA){
            float t=phase,k=clamp(detail,0,1),pulse=.75f+.25f*(float)Math.sin(t*5);
            hud(r,g,b,segments(qx,qy,.82f,.075f,8,.3f,t*.08f),.55f,.05f,.6f*window,out);fade=k*pulse;
        }else if(kind==WAKE){
            // Foam lace: ridged, domain-warped noise makes a curling web, densest near the centre, inside a
            // ragged soft edge that reaches zero before the quad border. It thins as the foam ages.
            float texture=(float)Math.floor(detail),age=detail-texture,t=phase;
            if(texture>1.5f){
                // Prop whirl (shape as of ace77b43): twist the domain about the centre, alternate whirls spin opposite ways.
                float spin=(fract(texture*.5f)>.25f?1:-1)*((1-clamp(rad,0,1))*1.3f+t*.5f);
                float cs=(float)Math.cos(spin),sn=(float)Math.sin(spin),x=qx*cs-qy*sn,y=qx*sn+qy*cs;
                float env=smoothstep(1,.35f,rad);
                float n=noise(x*2.6f+texture*7.3f-t*.35f,y*2.6f+texture*3.1f)*.6f+noise(x*6.2f+t*.6f,y*6.2f-texture*5.7f)*.4f;
                // Soft-edged and translucent: a wide lace edge, ~60% body and only a faint white-hot core.
                float cut=.47f+age*.16f+(1-env)*.22f,lace=smoothstep(cut-.05f,cut+.13f,n);
                compose(r,g,b,lace*(.55f+.45f*env)*.6f,smoothstep(cut+.1f,cut+.3f,n)*.55f+.15f,
                        smoothstep(cut-.16f,cut-.02f,n)*(1-lace)*env*.4f,lace*env*.16f*window,out);
                return;
            }
            float edge=noise(qx*2.3f+texture*7.1f,qy*2.3f-t*.3f);
            float env=smoothstep(.8f,.3f,rad+(edge-.5f)*.3f);
            float wx=qx*2.2f+noise(qx*1.7f+t*.2f+texture*3.3f,qy*1.7f)*1.6f,wy=qy*2.2f+noise(qx*1.7f-5.2f,qy*1.7f+t*.25f+texture*1.9f)*1.6f;
            float ridge=1-Math.abs(2*noise(wx*1.6f-t*.15f,wy*1.6f)-1),fine=1-Math.abs(2*noise(wx*4.1f+t*.3f,wy*4.1f)-1);
            float lace=smoothstep(.7f+age*.14f,.9f+age*.06f,ridge),speck=smoothstep(.86f,.97f,fine)*.55f;
            float core=smoothstep(.55f,.1f,rad)*(1-age)*.4f;
            float a=Math.min(1,Math.max(lace,speck)+core*ridge)*env*.92f,hot=lace*env;
            float lr=mix(r,1,.7f*hot),lg=mix(g,1,.7f*hot),lb=mix(b,1,.7f*hot);
            out[0]=lr*a;out[1]=lg*a;out[2]=lb*a;out[3]=a;
        }else{out[0]=out[1]=out[2]=out[3]=0;}
        out[0]*=fade;out[1]*=fade;out[2]*=fade;out[3]*=fade;
    }

    /** Reference-host approximation from polygons and lines (no per-pixel shading). */
    static void fallback(Painter p,float x,float y,float ax,float ay,float bx,float by,int kind,float detail,float amount,int color){
        if((color>>>24)==0)return;
        int white=0xffffffff|(color&0xff000000);
        if(kind==WAKE){
            // Reference hosts keep the textured foam stamp this material replaces.
            float texture=(float)Math.floor(detail);p.waterFoam(x,y,ax,ay,bx,by,amount,(int)texture,(color>>>24)/255f);return;
        }
        if(kind==BURST){
            float t=clamp(amount,0,1),e=1-(1-t)*(1-t);int n=Math.max(3,(int)detail);
            float fade=1-smoothstep(.6f,1,t),len=(.34f+.62f*e)*.5f,w=(.2f*(1-t)+.03f)*.5f;
            float[] q=new float[n*4];
            for(int i=0;i<n*2;i++){
                double a=i*StrictMath.PI/n;float rr=i%2==0?len*((i/2)%2==1?.64f:1):w;
                float u=(float)StrictMath.cos(a)*rr,v=(float)StrictMath.sin(a)*rr;
                q[i*2]=x+ax*u+bx*v;q[i*2+1]=y+ay*u+by*v;
            }
            p.poly(q,SoftCue.alpha(color,fade*.85f));
            EffectMaterial.fallback(p,x,y,ax*.3f,ay*.3f,bx*.3f,by*.3f,EffectMaterial.DOT,0,fade,white);
        }else if(kind==SHOCKWAVE || kind==AURA){
            float t=kind==SHOCKWAVE?clamp(amount,0,1):0,e=1-(1-t)*(1-t)*(1-t);
            float radius=kind==SHOCKWAVE?(.12f+.8f*e)*.5f:.42f,fade=kind==SHOCKWAVE?(1-t)*(1-t*.3f):clamp(detail,0,1);
            int n=kind==SHOCKWAVE?(detail>.5f?(int)detail:10):8;float turn=kind==SHOCKWAVE?t*.15f:amount*.08f;
            float wn=(kind==SHOCKWAVE?.07f*(1-t)+.02f:.05f)*(Physics.length(ax,ay)+Physics.length(bx,by))*.5f;
            for(int i=0;i<n;i++){
                for(int k=0;k<4;k++){
                    double a=(i+turn+.15+k*.175)*StrictMath.PI*2/n,b=(i+turn+.15+(k+1)*.175)*StrictMath.PI*2/n;
                    float u=(float)StrictMath.cos(a)*radius,v=(float)StrictMath.sin(a)*radius,uu=(float)StrictMath.cos(b)*radius,vv=(float)StrictMath.sin(b)*radius;
                    p.line(x+ax*u+bx*v,y+ay*u+by*v,x+ax*uu+bx*vv,y+ay*uu+by*vv,wn,SoftCue.alpha(color,fade));
                }
            }
        }else if(kind==SPARK){
            float hx=x+ax*.4f,hy=y+ay*.4f,tx=x-ax*.4f,ty=y-ay*.4f,wn=Physics.length(bx,by)*.45f;
            p.line(tx,ty,hx,hy,wn,color);p.line(x,y,hx,hy,wn*.4f,white);
        }else if(kind==SECTOR){
            float t=clamp(amount,0,1),e=1-(1-t)*(1-t),A=detail>.05f?detail:.6f,R=(.25f+1.7f*e)*.5f,fade=1-smoothstep(.55f,1,t);
            float ox=x-ax*.5f,oy=y-ay*.5f;int n=10;float[] q=new float[(n+2)*2];q[0]=ox;q[1]=oy;
            for(int i=0;i<=n;i++){double a=-A+2*A*i/n;float u=(float)StrictMath.cos(a)*R,v=(float)StrictMath.sin(a)*R;q[2+i*2]=ox+ax*u+bx*v;q[3+i*2]=oy+ay*u+by*v;}
            p.poly(q,SoftCue.alpha(color,fade*.32f));
            for(int i=0;i<n;i++)p.line(q[2+i*2],q[3+i*2],q[4+i*2],q[5+i*2],Physics.length(bx,by)*.02f,SoftCue.alpha(color,fade));
        }else if(kind==CHEVRON){
            for(int c=0;c<2;c++){
                float off=c==0?-.18f:.16f,h=c==0?.28f:.33f,w=.12f;
                float[] q={-w,-h,w,-h,w+h,0,w,h,-w,h,-w+h,0};
                for(int i=0;i<12;i+=2){float u=q[i]+off,v=q[i+1];q[i]=x+ax*u+bx*v;q[i+1]=y+ay*u+by*v;}
                p.poly(q,color);
            }
        }else if(kind==RIBBON){
            float hx=x+ax*.5f,hy=y+ay*.5f,tx=x-ax*.5f,ty=y-ay*.5f,wn=Physics.length(bx,by);
            p.line(tx+bx*.15f,ty+by*.15f,hx+bx*.15f,hy+by*.15f,wn*.35f,SoftCue.alpha(color,.45f));
            p.line(tx-bx*.05f,ty-by*.05f,hx-bx*.05f,hy-by*.05f,wn*.12f,white);
        }
    }
}
