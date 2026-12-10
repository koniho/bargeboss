package com.bargeboss.game;

/** Bounded world-space surface decals. Released foam never follows its source vessel. */
public final class VesselFoam {
    static final int CAPACITY=160;
    final float[] x=new float[CAPACITY],y=new float[CAPACITY],vx=new float[CAPACITY],vy=new float[CAPACITY],
            angle=new float[CAPACITY],width=new float[CAPACITY],length=new float[CAPACITY],strength=new float[CAPACITY];
    final int[] age=new int[CAPACITY],life=new int[CAPACITY],kind=new int[CAPACITY];
    private int cursor;
    int emitted,propEmitted;
    /** Moving frame: foam left on the water shifts with it (see WaterSurface.carry). */
    void carry(float dx,float dy){for(int i=0;i<CAPACITY;i++)if(age[i]<life[i]){x[i]+=dx;y[i]+=dy;}}
    public void step() {
        for(int i=0;i<CAPACITY;i++)if(age[i]<life[i]) {
            age[i]++;x[i]+=vx[i];y[i]+=vy[i];vx[i]*=.982f;vy[i]*=.982f;
            if(kind[i]==2 || kind[i]==3)angle[i]+=(i%2==0?1:-1)*.006f;
        }
    }
    public void emit(Game g,Body b) {
        float speed=b.speed(),c=(float)StrictMath.cos(b.angle),s=(float)StrictMath.sin(b.angle);
        if(speed>4 && Math.floorMod(g.visualTicks+b.id*7,8)==0) {
            float dx=b.vx/speed,dy=b.vy/speed,motion=Math.min(1,speed/65);
            float along=dx*c+dy*s;
            boolean shedding=b.vx*c+b.vy*s>=WaterFoam.SHED_SPEED;
            float end=b.half*Physics.clamp(along/.3f,-1,1)+(shedding && !b.yacht && b.berth>=0?7:0);
            float shoulder=b.radius+(1-Math.min(1,Math.abs(along)/.3f))*b.half;
            // Shoulders of the leading end of the capsule, including stern-first travel and drift.
            for(int side=-1;side<=1;side+=2) {
                float xx=b.x+c*end+b.radius*dx*.62f-shoulder*dy*side*.8f;
                float yy=b.y+s*end+b.radius*dy*.62f+shoulder*dx*side*.8f;
                float outward=shedding?.16f:.09f;
                add(xx,yy,b.vx*.0015f-dy*side*outward,b.vy*.0015f+dx*side*outward,
                        (float)StrictMath.atan2(dy,dx),(shedding?18+motion*12:32+motion*24)*(1+(b.wakeScale-1)*.5f),
                        (shedding?10+motion*8:18+motion*18)*(1+(b.wakeScale-1)*.5f),.32f+motion*.65f,shedding?72:90,(shedding?4:0)+(side<0?0:1));
            }
        }
        float load=Physics.clamp((b.engineLoad-.12f)/.88f,0,1);
        if(b.berth>=0 || load<=.02f || Math.floorMod(g.visualTicks+b.id*3,10)!=0)return;
        boolean astern=b==g.tug && g.reversing;float direction=astern?1:-1;
        for(int side=-1;side<=1;side+=2) {
            float xx=b.x-c*(b.half+b.radius*.7f)-s*side*b.radius*.35f;
            float yy=b.y-s*(b.half+b.radius*.7f)+c*side*b.radius*.35f;
            float swirl=side*(.1f+load*.1f)+(float)StrictMath.sin(g.visualTicks*.17+b.id)*.12f;
            add(xx,yy,c*direction*(.13f+load*.35f)-s*swirl,s*direction*(.13f+load*.35f)+c*swirl,
                    b.angle,30+load*25,24+load*26,.28f+load*.68f,150,2);propEmitted++;
        }
    }
    private void add(float xx,float yy,float dx,float dy,float a,float l,float w,float power,int duration,int texture) {
        int i=cursor;cursor=(cursor+1)%CAPACITY;age[i]=0;life[i]=duration;kind[i]=texture;
        x[i]=xx;y[i]=yy;vx[i]=dx;vy[i]=dy;angle[i]=a;length[i]=l;width[i]=w;strength[i]=power;emitted++;
    }
    public void draw(Game g,Painter p) {
        if(!(p instanceof RiverPainter))return;
        RiverPainter river=(RiverPainter)p;RiverCamera c=river.camera;Painter canvas=river.canvas();
        // All decals in this pass lie on the same water plane. A single solid-shore
        // mask keeps native clipping state stable between adjacent foam textures.
        float left=Float.MAX_VALUE,top=left,right=-left,bottom=-left;
        for(int i=0;i<CAPACITY;i++) {
            if(age[i]>=life[i])continue;
            float t=age[i]/(float)life[i],alpha=strength[i]*Math.min(1,age[i]/6f)*(1-t)*(1-t*.4f);
            alpha*=SceneDetail.foam(c.scale,length[i],width[i],i,t);
            if(alpha<.008f)continue;
            float extent=length[i]*(1+t*.8f)+width[i]*(1+t*1.5f);
            float sx=c.screenX(x[i],y[i]),sy=c.screenY(x[i],y[i]),bound=extent*c.scale;
            if(sx+bound<0 || sy+bound<0 || sx-bound>g.layout.width || sy-bound>g.layout.height)continue;
            left=Math.min(left,x[i]-extent);right=Math.max(right,x[i]+extent);
            top=Math.min(top,y[i]-extent);bottom=Math.max(bottom,y[i]+extent);
        }
        if(left==Float.MAX_VALUE)return;
        float[] clip=ShoreOcclusion.region(g,c,left,top,right,bottom,Float.NEGATIVE_INFINITY,canvas.supportsUnionClips());
        if(clip.length>0)canvas.pushClipOutside(clip);
        try {
            for(int n=0;n<CAPACITY;n++) {
                int i=(cursor+n)%CAPACITY;if(age[i]>=life[i])continue;
                float t=age[i]/(float)life[i],alpha=strength[i]*Math.min(1,age[i]/6f)*(1-t)*(1-t*.4f);
                alpha*=SceneDetail.foam(c.scale,length[i],width[i],i,t);
                if(alpha<.008f)continue;
                float l=length[i]*(1+t*.8f),w=width[i]*(1+t*1.5f);
                float sx=c.screenX(x[i],y[i]),sy=c.screenY(x[i],y[i]),bound=(l+w)*c.scale;
                if(sx+bound<0 || sy+bound<0 || sx-bound>g.layout.width || sy-bound>g.layout.height)continue;
                int texture=kind[i];
                if(texture>=4){
                    if(age[i]>=BowShed.FLIGHT)BowShed.stamp(p,i,x[i],y[i],angle[i],l,w,age[i],alpha*.75f);
                    continue;
                }
                // Shader foam: shoulder wash is lace; prop wash spins, alternating whirl direction by slot.
                int variant=texture==2?2+(i&1):texture;
                wake(p,variant,x[i],y[i],angle[i],l,w,alpha,ArcadeFx.seconds(g.visualTicks)+(i%17)*.37f,t);
            }
        } finally {if(clip.length>0)canvas.popClip();}
    }

    boolean airborne(int i){return kind[i]>=4 && age[i]<life[i] && age[i]<BowShed.FLIGHT;}
    float depth(Game g,int i){return g.layout.camera.screenY(x[i],y[i]);}
    void drawAir(Game g,Painter canvas,int i){drawAir(g,canvas,g.layout.camera,i);}
    void drawAir(Game g,Painter canvas,RiverCamera c,int i){
        float t=age[i]/(float)life[i],alpha=strength[i]*Math.min(1,age[i]/4f)*(1-t)*(1-t*.4f);
        float extent=length[i]+width[i]+12,sx=c.screenX(x[i],y[i]),sy=c.screenY(x[i],y[i]);
        if(alpha<.008f || sx+extent*c.scale<0 || sx-extent*c.scale>g.layout.width || sy+extent*c.scale<0 || sy-extent*c.scale>g.layout.height)return;
        float[] clip=ShoreOcclusion.region(g,c,x[i]-extent,y[i]-extent,x[i]+extent,y[i]+extent,depth(g,i));
        if(clip.length>0)canvas.pushClipOutside(clip);
        try{BowShed.stamp(new RiverPainter(canvas,c),i,x[i],y[i],angle[i],length[i]*(1+t*.8f),width[i]*(1+t*1.5f),age[i],alpha*.75f);}
        finally{if(clip.length>0)canvas.popClip();}
    }

    /** Arcade wake foam (ArcadeFx.WAKE) for shoulder wash and prop whirls, in the WATER source colour. */
    static void wake(Painter p,int texture,float x,float y,float angle,float length,float width,float alpha,float seconds,float age) {
        alpha*=texture>=2?1.05f:1.3f;
        if(alpha<=.005f)return;
        float c=(float)StrictMath.cos(angle),s=(float)StrictMath.sin(angle);
        p.material(x,y,c*length,s*length,-s*width,c*width,ArcadeFx.WAKE,texture+Math.min(.99f,age),seconds,
                SoftCue.alpha(EffectStyle.primary(EffectStyle.WATER),Math.min(1,alpha)));
    }
    static void patch(Painter p,int frame,float x,float y,float angle,float length,float width,float alpha) {
        patch(p,frame,x,y,angle,length,width,alpha,0);
    }
    static void patch(Painter p,int frame,float x,float y,float angle,float length,float width,float alpha,float phase) {
        // Keep the rotating prop-wash whirls translucent beneath the brighter crests.
        if(frame==2 || frame==3)alpha*=.70f;
        if(alpha<=.005f)return;
        float c=(float)StrictMath.cos(angle),s=(float)StrictMath.sin(angle);
        p.waterFoam(x,y,c*length,s*length,-s*width,c*width,phase,frame,alpha);
    }
}
