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
        if(boosted)chevrons(g,p,t,boostTicks);
    }
    /** Boost streak strength: grows as a boosted hull nears its boosted full-ahead speed (Body.cruise). */
    static float speedAmount(Body t,int boostTicks){
        if(boostTicks<=0 || t.cruise<=1)return 0;
        float r=Physics.clamp((t.speed()/t.cruise-.6f)/.32f,0,1);
        return r*r*(3-2*r)*Math.min(1,boostTicks/18f);
    }
    static final int CHEVRONS=3,CHEVRON_CYCLE=27;
    /** DIRECTION-gold double chevrons on the water behind a boosted hull, pointing along its heading: each
     * appears at the stern, slides back along the track and fades, brighter as the hull nears top speed. */
    static void chevrons(Game g,Painter p,Body t,int boostTicks){
        float fade=Math.min(1,boostTicks/18f),k=.6f+.4f*speedAmount(t,boostTicks);if(fade<=0)return;
        float c=(float)StrictMath.cos(t.angle),s=(float)StrictMath.sin(t.angle),size=(t.half+t.radius)*1.15f;
        float stern=t.half+t.radius*1.2f;RiverPainter river=new RiverPainter(p,g.layout.camera);
        for(int i=0;i<CHEVRONS;i++){
            float u=((g.visualTicks+i*CHEVRON_CYCLE/(float)CHEVRONS)%CHEVRON_CYCLE)/CHEVRON_CYCLE;
            float back=stern*.7f+u*size*2.2f,alpha=fade*k*(float)StrictMath.sin(StrictMath.PI*Math.min(1,u*1.25f))*(1-u*.35f);
            if(alpha<=.02f)continue;
            float x=t.x-c*back,y=t.y-s*back,l=size*(1-.18f*u),w=size*1.05f*(1-.18f*u);
            WavePatch.material(g,river,x,y,c*l,s*l,-s*w,c*w,ArcadeFx.CHEVRON,0,1,SoftCue.alpha(EffectStyle.primary(EffectStyle.DIRECTION),Math.min(1,alpha)));
        }
    }
    /** POWER aura on the water around a boosted hull: electric rim, brightest as the burst starts. */
    static void aura(Game g,Painter p,Body t,int boostTicks){
        // A round segmented ring on the water plane (the projection flattens it), turning slowly.
        float fade=Math.min(1,boostTicks/18f),d=(t.half+t.radius)*2.5f;
        WavePatch.material(g,new RiverPainter(p,g.layout.camera),t.x,t.y,d,0,0,d,ArcadeFx.AURA,fade,ArcadeFx.seconds(g.visualTicks),EffectStyle.primary(EffectStyle.POWER));
    }
}
