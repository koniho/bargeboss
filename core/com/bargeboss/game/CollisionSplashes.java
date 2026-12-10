package com.bargeboss.game;

/** Fixed-size, detached spray, impact flashes and heavy-hit sparks shared by every watercraft contact. */
public final class CollisionSplashes {
    public static final int CAPACITY=24,STAMPS=6,LIFE=72,COOLDOWN=14;
    private final Watercraft[] first=new Watercraft[CAPACITY],second=new Watercraft[CAPACITY];
    final int[] age=new int[CAPACITY];
    final float[] originX=new float[CAPACITY],originY=new float[CAPACITY],direction=new float[CAPACITY],power=new float[CAPACITY],closing=new float[CAPACITY];
    final float[] x=new float[CAPACITY*STAMPS],y=new float[CAPACITY*STAMPS],z=new float[CAPACITY*STAMPS],
            vx=new float[CAPACITY*STAMPS],vy=new float[CAPACITY*STAMPS],vz=new float[CAPACITY*STAMPS];
    private final boolean[] metalContact=new boolean[CAPACITY];
    private int cursor;
    public int emitted;
    /** Draw-only camera punch and rattle fed by new impacts. */
    final ImpactShake shake=new ImpactShake();
    /** Ticks of the bright contact flash and the water shock ring. */
    static final int FLASH=7,RING=22,SHOCK=30,BURST=18,SPARKS=24,SECTOR=26;
    public CollisionSplashes(){for(int i=0;i<CAPACITY;i++)age[i]=LIFE;}
    /** Contact velocities include angular motion and are captured BEFORE the collision impulse.
     * Use the faster incoming participant as striker so solver argument order cannot reverse spray. */
    public void contact(Watercraft a,Watercraft b,float px,float py,float ax,float ay,float bx,float by,float closing){
        contact(a,b,px,py,ax,ay,bx,by,closing,ContactMaterial.of(b));
    }
    /** Static machinery supplies its physical material explicitly; null shores stay nonmetal. */
    public void contact(Watercraft a,Watercraft b,float px,float py,float ax,float ay,float bx,float by,float closing,ContactMaterial other){
        if(closing<3 || !Float.isFinite(closing) || !Float.isFinite(px) || !Float.isFinite(py))return;
        for(int i=0;i<CAPACITY;i++)if(age[i]<COOLDOWN && (first[i]==a && second[i]==b || first[i]==b && second[i]==a))return;
        float aa=ax*ax+ay*ay,bb=bx*bx+by*by;
        boolean reverse=b!=null && (bb>aa || bb==aa && (b.waterX()<a.waterX() || b.waterX()==a.waterX() && b.waterY()<a.waterY()));
        float dx=reverse?bx-ax:ax-bx,dy=reverse?by-ay:ay-by,len=Physics.length(dx,dy);
        if(len<.001f || !Float.isFinite(len))return;
        int i=cursor;cursor=(cursor+1)%CAPACITY;first[i]=a;second[i]=b;age[i]=0;emitted++;
        metalContact[i]=ContactMaterial.of(a)==ContactMaterial.METAL && other==ContactMaterial.METAL;
        originX[i]=px;originY[i]=py;direction[i]=(float)StrictMath.atan2(dy,dx);
        power[i]=Physics.clamp(closing/70,.12f,1);this.closing[i]=closing;
        float spread=.16f+.48f*Physics.clamp(closing/len,0,1);
        for(int k=0;k<STAMPS;k++){
            int j=i*STAMPS+k;float fan=(k-(STAMPS-1)*.5f)/((STAMPS-1)*.5f);
            float angle=direction[i]+fan*spread,speed=(9+power[i]*35)*(.65f+.35f*((k*3+1)%7)/6f);
            x[j]=px;y[j]=py;z[j]=.3f+k*.12f;
            vx[j]=(float)StrictMath.cos(angle)*speed;vy[j]=(float)StrictMath.sin(angle)*speed;
            vz[j]=(23+power[i]*48)*(.65f+.35f*((k*5+2)%7)/6f);
        }
    }
    private static boolean mooringBall(Watercraft w){return w instanceof Buoys.Buoy && ((Buoys.Buoy)w).yielding;}
    static boolean involvesPlayer(Game g,Watercraft w){
        return w!=null && (w==g.tug || w instanceof Body && ((Body)w).lineAttached);
    }
    /** The world layout for this frame: shaken while an impact is ringing, else the live one. */
    Layout shaken(Game g){return shake.active()?g.layout.shifted(shake.offsetX(),shake.offsetY()):g.layout;}
    float impactOn(Watercraft craft){
        float peak=0;for(int i=0;i<CAPACITY;i++)if(age[i]==0 && (first[i]==craft || second[i]==craft))peak=Math.max(peak,power[i]*70);return peak;
    }
    /** Age at 60 real ticks, independent of the two motion/collision substeps and visibility. */
    public void step(Game g){
        // Only visible or player-involved contacts contribute material-specific Foley.
        shake.step();
        RiverCamera c=g.layout.camera;
        for(int i=0;i<CAPACITY;i++)if(age[i]==0 && first[i]!=null){
            HullDamage.contact(g,first[i],second[i],closing[i]);
            boolean player=involvesPlayer(g,first[i]) || involvesPlayer(g,second[i]);
            if(!player && !visible(g,originX[i],originY[i],0,40))continue;
            if(mooringBall(first[i]) || mooringBall(second[i]))g.sounds.mooringImpact(closing[i]);
            else if(metalContact[i])g.sounds.metalImpact(closing[i]);else g.sounds.otherImpact(closing[i]);
            // Punch along the striker's projected travel: the view is shoved the way the hit went.
            float dx=(float)StrictMath.cos(direction[i]),dy=(float)StrictMath.sin(direction[i]);
            shake.hit(power[i],c.screenX(dx,dy)-c.screenX(0,0),c.screenY(dx,dy)-c.screenY(0,0),player);
        }
        for(int i=0;i<CAPACITY;i++)if(age[i]<LIFE){
            age[i]++;
            if(age[i]>=LIFE){first[i]=second[i]=null;continue;}
            for(int k=0;k<STAMPS;k++){
                int j=i*STAMPS+k;if(z[j]<0)continue;
                float xx=x[j]+vx[j]*Physics.DT,yy=y[j]+vy[j]*Physics.DT;
                if(WaterEffectsPainter.contains(g,xx,yy)){x[j]=xx;y[j]=yy;}
                else {vx[j]*=.35f;vy[j]*=.35f;}
                vz[j]-=85*Physics.DT;z[j]+=vz[j]*Physics.DT;vx[j]*=.985f;vy[j]*=.985f;
            }
        }
        // Spray landings are visual only: delayed noise bursts sounded like late collisions.
    }
    /** Low spreading foam stays on the water underneath all hulls. Irregular expanding splash residue. */
    public void water(Game g,Painter p){
        if(!(p instanceof RiverPainter))return;
        RiverPainter river=(RiverPainter)p;Painter canvas=river.canvas();RiverCamera c=river.camera;
        for(int i=0;i<CAPACITY;i++)if(age[i]<LIFE){
            float t=age[i]/(float)LIFE,alpha=(.45f+.5f*power[i])*Math.min(1,(age[i]+1)/4f)*(1-t)*(1-t);
            float length=16+power[i]*26+t*38,width=10+power[i]*16+t*20;
            float dx=(float)StrictMath.cos(direction[i]),dy=(float)StrictMath.sin(direction[i]);
            float xx=originX[i]+dx*(2+t*7),yy=originY[i]+dy*(2+t*7);
            if(!visible(g,xx,yy,0,length+width))continue;
            canvas.pushClipOutside(ShoreOcclusion.region(g,c,xx-length-width,yy-length-width,xx+length+width,yy+length+width,Float.NEGATIVE_INFINITY));
            try{
                p.spriteAffine(SpriteAtlas.SPLASH,i%4,xx,yy,dx*length,dy*length,-dy*width,dx*width,alpha*.55f);
                // Broken foam fronts share the same painted texture as vessel displacement.
                // Their asymmetric footprint follows the impact direction instead of a perfect halo.
                // Arcade shockwave on the water plane: IMPACT style, flattened by the projection.
                if(age[i]<SHOCK && power[i]>=.2f){
                    float radius=14+power[i]*30;
                    WavePatch.material(g,p,originX[i],originY[i],radius*2,0,0,radius*2,ArcadeFx.SHOCKWAVE,0,ArcadeFx.progress(age[i],SHOCK),
                        SoftCue.alpha(EffectStyle.primary(EffectStyle.IMPACT),.55f+.45f*power[i]));
                }
                if(age[i]<SECTOR && power[i]>=.35f){
                    // Dashed IMPACT sector fanning out along the impact direction (apex at the contact).
                    float reach=26+power[i]*46;
                    WavePatch.material(g,p,originX[i]+dx*reach*.5f,originY[i]+dy*reach*.5f,dx*reach,dy*reach,-dy*reach,dx*reach,ArcadeFx.SECTOR,.55f,
                        ArcadeFx.progress(age[i],SECTOR),SoftCue.alpha(EffectStyle.primary(EffectStyle.IMPACT),.6f+.4f*power[i]));
                }
                if(age[i]<RING && power[i]>=.2f){
                    float u=age[i]/(float)RING,ease=1-(1-u)*(1-u),radius=(8+power[i]*30)*(.25f+ease*1.4f);
                    WavePatch.sprite(g,p,SpriteAtlas.RIPPLES,i%4,originX[i],originY[i],
                        dx*radius*2.2f,dy*radius*2.2f,-dy*radius*1.75f,dx*radius*1.75f,(1-u)*(1-u)*(.24f+.35f*power[i]));
                    if(power[i]>=.5f && age[i]>=3){
                        float u2=(age[i]-3)/(float)RING,r2=(6+power[i]*22)*(.25f+(1-(1-u2)*(1-u2))*1.5f);
                        WavePatch.sprite(g,p,SpriteAtlas.RIPPLES,(i+1)%4,originX[i],originY[i],dx*r2*2,dy*r2*2,-dy*r2*1.6f,dx*r2*1.6f,(1-u2)*(1-u2)*.22f*power[i]);
                    }
                }
            }
            finally{canvas.popClip();}
        }
    }
    private static boolean visible(Game g,float x,float y,float z,float extent){
        RiverCamera c=g.layout.camera;float sx=c.screenX(x,y),sy=c.screenY(x,y)-z*c.scale,pad=extent*c.scale;
        return sx+pad>=0 && sx-pad<=g.layout.width && sy+pad>=0 && sy-pad<=g.layout.height;
    }
    public float depth(Game g,int j){return g.layout.camera.screenY(x[j],y[j]);}
    public int[] ordered(Game g){
        int[] order=new int[CAPACITY*STAMPS];int n=0;
        for(int j=0;j<order.length;j++)if(age[j/STAMPS]<LIFE && z[j]>=0 && visible(g,x[j],y[j],z[j],48)){
            int at=n++;while(at>0 && depth(g,order[at-1])>depth(g,j)){order[at]=order[at-1];at--;}order[at]=j;
        }
        int[] result=new int[n];System.arraycopy(order,0,result,0,n);return result;
    }
    /** Hot spark streaking along the stamp's projected ballistic motion; metal-on-metal throws more. */
    private void spark(Game g,Painter canvas,int i,int j){
        if(!metalContact[i] && j%2!=0)return;
        RiverCamera c=g.layout.camera;float sx=c.screenX(x[j],y[j]),sy=c.screenY(x[j],y[j])-z[j]*c.scale;
        float mx=c.screenX(x[j]+vx[j],y[j]+vy[j])-sx,my=c.screenY(x[j]+vx[j],y[j]+vy[j])-c.screenY(x[j],y[j])-vz[j]*c.scale;
        float len=Physics.length(mx,my);if(len<.001f)return;mx/=len;my/=len;
        float fade=1-age[i]/(float)SPARKS,size=(8+power[i]*14)*c.scale*(.6f+.4f*fade),width=(2.2f+power[i]*1.6f)*c.scale;
        int color=EffectStyle.primary(EffectStyle.IMPACT);
        canvas.material(sx-mx*size*.35f,sy-my*size*.35f,mx*size,my*size,-my*width,mx*width,ArcadeFx.SPARK,0,1,
            SoftCue.alpha(j%3==1?EffectStyle.accent(EffectStyle.IMPACT):color,fade));
    }
    /** A textured spray cluster oriented along projected travel, lifted ballistically above water. */
    public void draw(Game g,Painter canvas,int j){
        int i=j/STAMPS;float t=age[i]/(float)LIFE;
        if(power[i]>=.3f && age[i]<SPARKS && z[j]>=0)spark(g,canvas,i,j);
        if(j%2!=0)return; // Three distinct textured clusters, rather than a cloud of individual particles.
        float alpha=(.55f+.45f*power[i])*Math.min(1,(age[i]+1)/3f)*(1-t);
        float lifeFade=Physics.clamp(z[j]/1.5f,0,1);if(vz[j]<0)alpha*=lifeFade;
        if(z[j]<0 || alpha<.01f)return;
        RiverCamera c=g.layout.camera;float dx=RiverCamera.Q*((float)StrictMath.cos(direction[i])+(float)StrictMath.sin(direction[i])),dy=RiverCamera.Q*RiverCamera.DEPTH*((float)StrictMath.sin(direction[i])-(float)StrictMath.cos(direction[i]))-1.3f;
        float len=Math.max(.001f,Physics.length(dx,dy));dx/=len;dy/=len;float tilt=(j%STAMPS-2)*.12f,co=(float)StrictMath.cos(tilt),si=(float)StrictMath.sin(tilt),old=dx;dx=dx*co-dy*si;dy=old*si+dy*co;
        float variation=.7f+(j%STAMPS)*.07f;
        float length=(18+power[i]*32)*(1+t*.25f)*c.scale*variation,width=(12+power[i]*22)*(1+t*.45f)*c.scale*variation;
        float sx=c.screenX(x[j],y[j]),sy=c.screenY(x[j],y[j])-z[j]*c.scale;
        float extent=64+z[j]*2;
        canvas.pushClipOutside(ShoreOcclusion.region(g,c,x[j]-extent,y[j]-extent,x[j]+extent,y[j]+extent,depth(g,j)));
        try{
            // Stable frame/orientation for the packet's lifetime: no atlas flicker or apex flip.
            canvas.spriteAffine(SpriteAtlas.SPLASH,(i+j/2)%4,sx,sy,dx*length,dy*length,-dy*width,dx*width,alpha*.85f);
        }
        finally{canvas.popClip();}
        // Arcade impact burst at hull height, over the spray and unclipped by the shore it hit:
        // IMPACT style, rays spun by the impact direction.
        if(j%STAMPS==STAMPS-2 && age[i]<BURST && power[i]>=.2f){
            float ox=c.screenX(originX[i],originY[i]),oy=c.screenY(originX[i],originY[i])-6*c.scale;
            float size=(26+46*power[i])*c.scale,ca=(float)StrictMath.cos(direction[i])*size,sa=(float)StrictMath.sin(direction[i])*size;
            canvas.material(ox,oy,ca,sa*.8f,-sa,ca*.8f,ArcadeFx.BURST,power[i]>=.6f?10:8,ArcadeFx.progress(age[i],BURST),
                EffectStyle.primary(EffectStyle.IMPACT));
        }
    }
}
