package com.bargeboss.game;

/** Shared, simulation-timed boost spray. Six ballistic packets and two foamy prop lanes;
 * no emitters, accumulated particle storage or additional atlases. */
final class TransitEffects {
    private TransitEffects(){}
    /** boostTicks: the active burst's remaining ticks (0 when not boosted), from the caller's boost owner. */
    static void bow(Game g,Painter p,int boostTicks){bow(g,p,g.tug,boostTicks);}
    /** Any watercraft: the same boost look for the tug and every boosted rival. */
    static void bow(Game g,Painter p,Body t,int boostTicks){
        boolean boosted=boostTicks>0;
        if(boosted)aura(g,p,t,boostTicks);
        float speed=t.speed();if(speed<=55)return;
        RiverCamera c=g.layout.camera;float s=c.scale,k=Math.min(1,(speed-55)/50f),strength=k*(boosted?1.25f:1);
        float ca=(float)StrictMath.cos(t.angle),sa=(float)StrictMath.sin(t.angle);
        p.pushClipOutside(ShoreOcclusion.region(g,c,t.x-150,t.y-150,t.x+150,t.y+150,Float.NEGATIVE_INFINITY,p.supportsUnionClips()));
        try{
            if(boosted){Painter water=new RiverPainter(p,c);
                float fade=Math.min(1,boostTicks/18f)*k;
                for(int side=-1;side<=1;side+=2){
                    float x=t.x-ca*(t.half+24)-sa*side*7,y=t.y-sa*(t.half+24)+ca*side*7;
                    WavePatch.sprite(g,water,SpriteAtlas.FOAM,side<0?2:3,x,y,ca*75,sa*75,-sa*19,ca*19,.32f*fade);
                    // Broken water-bright seams taper into the textured wash, never solid rails.
                    for(int j=0;j<3;j++){
                        float u=Math.floorMod(g.visualTicks+j*9,28)/28f;
                        float cx=x-ca*u*45,cy=y-sa*u*45,alpha=(1-u)*fade;
                        water.line(cx,cy,cx-ca*(5+u*7),cy-sa*(5+u*7),2.2f*(1-u)+.4f,SoftCue.alpha(0xffc9f5ee,.45f*alpha));
                    }
                }
            }
            for(int j=0;j<6;j++){
                float u=Math.floorMod(g.visualTicks+j*7,32)/32f,side=j%2==0?1:-1;
                float along=t.half+3-u*(28+speed*.12f),across=side*(7+u*(18+strength*9));
                float x=t.x+ca*along-sa*across,y=t.y+sa*along+ca*across;
                float height=4+32*u*(1-u)*strength,size=(5+u*9)*s*strength;
                float dx=RiverCamera.Q*(-ca-sa)+side*RiverCamera.Q*(ca-sa)*.6f;
                float dy=RiverCamera.Q*RiverCamera.DEPTH*(ca-sa)+side*RiverCamera.Q*RiverCamera.DEPTH*(ca+sa)*.6f-(1-2*u)*.65f;
                float length=Physics.length(dx,dy);dx/=length;dy/=length;
                float alpha=(float)StrictMath.sin(u*StrictMath.PI)*(1-u)*.85f*Math.min(1,strength);
                p.spriteAffine(SpriteAtlas.SPLASH,j%4,c.screenX(x,y),c.screenY(x,y)-height*s,dx*size*1.7f,dy*size*1.7f,-dy*size,dx*size,alpha);
            }
        }finally{p.popClip();}
        if(boosted)rooster(g,p,t,boostTicks,false);
    }
    /** Rooster-tail strength: grows as a boosted hull nears its boosted full-ahead speed (Body.cruise). */
    static float roosterAmount(Body t,int boostTicks){
        if(boostTicks<=0 || t.cruise<=1)return 0;
        float r=Physics.clamp((t.speed()/t.cruise-.74f)/.22f,0,1);
        return r*r*(3-2*r)*Math.min(1,boostTicks/18f);
    }
    static final int PUFFS=12;
    /** Puff position along the plume, packed toward the stern so the column rises from the water. */
    static float puff(int i){float u=i/(float)(PUFFS-1);return (float)StrictMath.pow(u,1.5);}
    /** A WATER-style plume thrown up from the stern: a chain of spray puffs along a ballistic arc back over
     * the track, widening into a fan and breaking into droplets. Puffs span the hull's lateral axis, so the
     * plume keeps its volume from any heading; drawn far-to-near so nearer spray covers the rest. */
    /** front=false draws the puffs behind the hull (water pass); front=true the puffs nearer the camera (overlay). */
    static void rooster(Game g,Painter p,Body t,int boostTicks,boolean front){
        float k=roosterAmount(t,boostTicks);if(k<=.01f)return;
        RiverCamera c=g.layout.camera;float s=c.scale,size=(t.half+t.radius)/45;
        float speed=Math.max(1,t.speed()),bx=-t.vx/speed,by=-t.vy/speed,lx=-by,ly=bx;
        float stern=t.half+t.radius*.6f,sx=t.x-(float)StrictMath.cos(t.angle)*stern,sy=t.y-(float)StrictMath.sin(t.angle)*stern;
        float length=(30+34*k)*size,height=(18+20*k)*size;
        float[] curtain=new float[PUFFS],px=new float[PUFFS],py=new float[PUFFS],ux=new float[PUFFS],uy=new float[PUFFS],r=new float[PUFFS];int[] order=new int[PUFFS];
        for(int i=0;i<PUFFS;i++){
            float u=puff(i),wx=sx+bx*u*length,wy=sy+by*u*length;
            float rise=(float)StrictMath.sin(Math.PI*StrictMath.pow(u,.62))*(1-.3f*u)*height;
            float width=(7+16*u)*size*(.6f+.4f*k);
            // Each puff hangs as a curtain from its arc point most of the way to the water: a solid fan, not a hollow arch.
            curtain[i]=rise*s*.8f*(1-u)*(1-u);px[i]=c.screenX(wx,wy);py[i]=c.screenY(wx,wy)-rise*s+curtain[i]*.5f;
            ux[i]=c.screenX(wx+lx*width,wy+ly*width)-c.screenX(wx,wy);uy[i]=c.screenY(wx+lx*width,wy+ly*width)-c.screenY(wx,wy);
            r[i]=(11+7*u)*size*s*(.7f+.3f*k);
            int at=i;while(at>0 && c.screenY(sx+bx*puff(order[at-1])*length,sy+by*puff(order[at-1])*length)>c.screenY(wx,wy)){order[at]=order[at-1];at--;}order[at]=i;
        }
        p.pushClipOutside(ShoreOcclusion.region(g,c,sx-length-40,sy-length-40,sx+length+40,sy+length+40,Float.NEGATIVE_INFINITY,p.supportsUnionClips()));
        float hull=c.screenY(t.x,t.y);
        try{
            float time=ArcadeFx.seconds(g.visualTicks);
            for(int n=0;n<PUFFS;n++){
                int i=order[n];float u=puff(i);
                float ground=c.screenY(sx+bx*u*length,sy+by*u*length);if(ground>hull!=front)continue;
                // Screen-aligned footprint covering the lateral fan: a puff stays round from every heading
                // (a lateral axis projected near-vertical would otherwise collapse the quad onto its rise axis).
                float w=Math.max(r[i]*2,Math.abs(ux[i])*2+r[i]),h=r[i]*2+Math.abs(uy[i])*2+curtain[i];
                int color=SoftCue.alpha(EffectStyle.primary(EffectStyle.WATER),k*(1-.6f*u*u));
                p.material(px[i],py[i],w,0,0,h,ArcadeFx.ROOSTER,u,time+i*.13f,color);
            }
        }finally{p.popClip();}
    }
    /** POWER aura on the water around a boosted hull: electric rim, brightest as the burst starts. */
    static void aura(Game g,Painter p,Body t,int boostTicks){
        float fade=Math.min(1,boostTicks/18f),c=(float)StrictMath.cos(t.angle),s=(float)StrictMath.sin(t.angle);
        float l=(t.half+t.radius)*2.25f,w=t.radius*3.6f;
        WavePatch.material(g,new RiverPainter(p,g.layout.camera),t.x,t.y,c*l,s*l,-s*w,c*w,ArcadeFx.AURA,fade,ArcadeFx.seconds(g.visualTicks),EffectStyle.primary(EffectStyle.POWER));
    }
}
