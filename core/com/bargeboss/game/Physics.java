package com.bargeboss.game;

public final class Physics {
    private Physics() {}
    static final float TUG_ACCELERATION=82;
    static float navigationAcceleration(float load){return TUG_ACCELERATION/(1+.05f*load);}
    public static final float DT = 1f / 60f;
    public static final float LEFT=170, RIGHT=430, TOP=215, BOTTOM=817;
    public static float clamp(float v, float low, float high) { return Math.max(low, Math.min(high, v)); }
    public static float length(float x, float y) { return (float) StrictMath.sqrt(x*x + y*y); }
    public static float angle(float a) {
        while (a > Math.PI) a -= (float) (2 * Math.PI);
        while (a < -Math.PI) a += (float) (2 * Math.PI);
        return a;
    }
    public static void integrate(Body b) { integrate(b,0,0); }
    public static void integrate(Body b,float waterX,float waterY) {
        b.vx-=waterX;b.vy-=waterY;
        float c = (float) StrictMath.cos(b.angle), s = (float) StrictMath.sin(b.angle);
        float forward = b.vx * c + b.vy * s;
        float side = -b.vx * s + b.vy * c;
        // Displacement barges glide along their keel but present a broad face to lateral flow.
        boolean barge=b.berth>=0;
        float forwardDrag=barge?.16f+.0025f*Math.abs(forward):.22f;
        float sideDrag=barge?1.2f+.03f*Math.abs(side):1.5f;
        forward/=1+forwardDrag*DT;
        side/=1+sideDrag*DT;
        b.vx = forward * c - side * s;
        b.vy = forward * s + side * c + .9f * DT;
        if(barge) {
            float flow=(float)StrictMath.atan2(side,forward);
            if(flow>Math.PI/2) flow-=(float)Math.PI;
            if(flow<-Math.PI/2) flow+=(float)Math.PI;
            b.spin+=flow*Math.min(1,b.speed()/35)*.28f*DT;
        }
        b.spin/=1+(barge?.8f+.015f*Math.abs(forward):2.6f)*DT;
        b.vx+=waterX;b.vy+=waterY;
        b.x += b.vx * DT; b.y += b.vy * DT;
        b.angle = angle(b.angle + b.spin * DT);
    }
    public static float collide(Body a,Body b){return collide(a,b,null);}
    public static float collide(Body a, Body b,CollisionSplashes splashes) {
        if (!a.active || !b.active || Math.abs(a.x-b.x)>100 || Math.abs(a.y-b.y)>100) return 0;
        float impact = 0;
        for (int i=0; i<3; i++) for (int j=0; j<3; j++) {
            float ax=a.discX(i), ay=a.discY(i), bx=b.discX(j), by=b.discY(j);
            float dx=bx-ax, dy=by-ay, distance=length(dx,dy), reach=a.radius+b.radius;
            if (distance >= reach) continue;
            float nx=distance>.001f?dx/distance:1, ny=distance>.001f?dy/distance:0;
            if(splashes!=null){
                float avx=a.vx-a.spin*(ay-a.y),avy=a.vy+a.spin*(ax-a.x);
                float bvx=b.vx-b.spin*(by-b.y),bvy=b.vy+b.spin*(bx-b.x);
                splashes.contact(a,b,(ax+nx*a.radius+bx-nx*b.radius)*.5f,(ay+ny*a.radius+by-ny*b.radius)*.5f,
                        avx,avy,bvx,bvy,(avx-bvx)*nx+(avy-bvy)*ny);
            }
            float invA=1/a.mass, invB=1/b.mass;
            float correction=Math.max(0,reach-distance-.15f)*.45f/(invA+invB);
            a.x-=nx*correction*invA; a.y-=ny*correction*invA;
            b.x+=nx*correction*invB; b.y+=ny*correction*invB;
            float arx=ax-a.x, ary=ay-a.y, brx=bx-b.x, bry=by-b.y;
            float relative=(b.vx-b.spin*bry-a.vx+a.spin*ary)*nx
                    +(b.vy+b.spin*brx-a.vy-a.spin*arx)*ny;
            if (relative>=0) continue;
            impact=Math.max(impact,-relative);
            float ca=arx*ny-ary*nx, cb=brx*ny-bry*nx;
            float impulse=-(1.08f)*relative/(invA+invB+ca*ca/a.inertia+cb*cb/b.inertia);
            a.vx-=impulse*nx*invA; a.vy-=impulse*ny*invA; a.spin-=ca*impulse/a.inertia;
            b.vx+=impulse*nx*invB; b.vy+=impulse*ny*invB; b.spin+=cb*impulse/b.inertia;
        }
        return impact;
    }
    /** Inward normal belongs to the water side; spray uses the incoming contact velocity. */
    static void wallSplash(CollisionSplashes splashes,Body b,float px,float py,float nx,float ny,float hx,float hy){
        if(splashes==null)return;
        float vx=b.vx-b.spin*(hy-b.y),vy=b.vy+b.spin*(hx-b.x);
        splashes.contact(b,null,px,py,vx,vy,0,0,-vx*nx-vy*ny);
    }
    public static boolean touching(Body a,Body b,float padding) {
        float reach=a.radius+b.radius+padding;
        for(int i=0;i<3;i++) for(int j=0;j<3;j++)
            if(length(a.discX(i)-b.discX(j),a.discY(i)-b.discY(j))<=reach) return true;
        return false;
    }
    public static float banks(Body b) { return banks(b,TOP,BOTTOM); }
    public static float banks(Body b,float top,float bottom) { return banks(b,top,bottom,true); }
    public static float banks(Body b,float top,float bottom,boolean piers){return banks(b,top,bottom,piers,null);}
    public static float banks(Body b,float top,float bottom,boolean piers,CollisionSplashes splashes) {
        float impact=0;
        // A rotating tip can still overlap the bank while the hull pulls away.
        // Correct penetration, but only rebound velocity directed into the bank.
        for(int i=0;i<3;i++) {
            float x=b.discX(i), y=b.discY(i), r=b.radius;
            if(x-r<LEFT) { wallSplash(splashes,b,LEFT+.75f,y,1,0,x,y); impact=Math.max(impact,-b.vx); b.x+=LEFT-x+r; if(b.vx<0) b.vx=-b.vx*.2f; b.spin*=.8f; }
            if(x+r>RIGHT) { wallSplash(splashes,b,RIGHT-.75f,y,-1,0,x,y); impact=Math.max(impact,b.vx); b.x-=x+r-RIGHT; if(b.vx>0) b.vx=-b.vx*.2f; b.spin*=.8f; }
            if(y-r<top) { wallSplash(splashes,b,x,top+.75f,0,1,x,y); impact=Math.max(impact,-b.vy); b.y+=top-y+r; if(b.vy<0) b.vy=-b.vy*.2f; }
            if(y+r>bottom) { wallSplash(splashes,b,x,bottom-.75f,0,-1,x,y); impact=Math.max(impact,b.vy); b.y-=y+r-bottom; if(b.vy>0) b.vy=-b.vy*.2f; }
        }
        return Math.max(impact,piers?HarborGeometry.collide(b,HarborGeometry.PIERS,splashes):0);
    }
}
