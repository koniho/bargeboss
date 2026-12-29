package com.bargeboss.game;

import java.util.ArrayList;
import static com.bargeboss.game.SurfaceMaterial.*;

/** Quay machinery and factory shells built in model coordinates. The source
 * paintings inform proportions and materials only. Every view draws 3-D faces. */
final class DefenseIndustry {
    static final int MILL=0,SHOP=1,POWER=2,SMELTER=3,TANKS=4,PIPES=5,BOILER=6,RUIN=7,LAMP=8,BEAM=9,WRECK=10;
    private static final int IRON=0xff525862,RIB=0xff363e48,ZINC=0xff909899,BRICK=0xff9d5240,
            SCALE=0xff743a2c,RUST_RED=0xffa34c33,FOOT=0xff777875,INK=0xff232830,WARNING=0xffe7a336;
    static final class Outlet {
        final String id;final float x,y,z,nx,ny,nz,r;
        final int color;
        Outlet(String id,float x,float y,float z,float nx,float ny,float nz,float r,int color){
            this.id=id;this.x=x;this.y=y;this.z=z;this.nx=nx;this.ny=ny;this.nz=nz;this.r=r;this.color=color;
        }
    }
    static final class Kit {
        final ArticulatedModel.Rigid near,far;
        final Outlet[] outlets;
        Kit(int kind,boolean damaged){
            DefenseIndustry a=new DefenseIndustry(kind,damaged,false),b=new DefenseIndustry(kind,damaged,true);
            near=a.b.build().rigid();far=b.b.build().rigid();
            outlets=b.outlets.toArray(new Outlet[b.outlets.size()]);
        }
        void draw(Game g,Painter p,float x,float y,float rise,float yaw,float pitch,float roll){
            (g.layout.camera.scale*52<85?far:near).drawSolid(g,p,x,y,rise,yaw,pitch,roll);
        }
    }
    private static final Kit[] KITS=new Kit[WRECK+1],BURNT=new Kit[RUIN];
    static synchronized void prepare(){
        for(int i=0;i<KITS.length;i++)if(KITS[i]==null)KITS[i]=new Kit(i,false);
        for(int i=0;i<BURNT.length;i++)if(BURNT[i]==null)BURNT[i]=new Kit(i,true);
    }
    static Kit kit(int kind,int hp){return hp<=0?KITS[RUIN]:hp==1 && kind<RUIN?BURNT[kind]:KITS[kind];}
    private final ArrayList<Outlet> outlets=new ArrayList<Outlet>();
    private final ArticulatedModel.Builder b=new ArticulatedModel.Builder();
    private final int node;
    private final boolean burnt,far;
    private DefenseIndustry(int type,boolean burnt,boolean far){
        this.burnt=burnt;this.far=far;
        node=b.node("works."+type,-1,0,0,0,0,0);
        if(type==LAMP){
            box(0,0,2,6,6,4,RIB,STEEL);box(0,0,12,2.4f,2.4f,20,IRON,STEEL);
            box(0,0,20,5,5,4,0xffffdf87,EMISSIVE);box(0,0,23,6,6,2,INK,STEEL);
            light("quay",0,0,21,0,0,2,0xffffbb53);return;
        }
        if(type==WRECK){
            // Just the broken combing and frames breach the surface.
            box(0,0,2,48,21,4,0xff253540,STEEL);
            for(int side=-1;side<=1;side+=2){
                box(2,side*10,5,36,2,3,SCALE,RUST);
                for(int j=-1;j<=1;j++)beam(16*j,side*9,3,16*j+3,side*12,8+(side==j?5:0),1.3f,IRON,STEEL);
            }
            beam(-20,0,1,-26,0,14,1.5f,RUST_RED,RUST);
            box(-26,0,14,5,4,4,0xfffaba47,EMISSIVE);
            return;
        }
        if(type==BEAM){
            box(0,0,0,19,3,3,RUST_RED,RUST);
            box(0,0,2,20,5,1,IRON,STEEL);return;
        }
        box(0,0,2,70,55,4,INK,CONCRETE);
        box(0,0,5,68,53,4,FOOT,CONCRETE);
        if(type==RUIN){wreck();return;}
        if(type==TANKS){tanks();return;}
        if(type==PIPES){pipeRack();return;}
        if(type==SMELTER){furnace();return;}
        hall(type);
    }
    private void box(float x,float y,float z,float w,float d,float h,int ink,int mat){
        b.box(node,x,y,z,w,d,h,ink,mat);
    }
    private void beam(float x,float y,float z,float xx,float yy,float zz,float r,int ink,int mat){
        b.beam(node,x,y,z,xx,yy,zz,r,ink,mat);
    }
    private void light(String name,float x,float y,float z,float nx,float ny,float r,int color){
        if(!burnt)outlets.add(new Outlet(name,x,y,z,nx,ny,nx==0 && ny==0?1:0,r,color));
    }
    private void exhaust(String name,float x,float y,float z,float r){
        outlets.add(new Outlet(name,x,y,z,0,0,1,r,0));
    }
    /** Tapered shell with local texture axes, cap and an optional separate rim. */
    private void drum(float x,float y,float z,float radius,float top,float height,int ink,int mat){
        int n=far?8:12;float[] lid=new float[n*3];
        for(int i=0;i<n;i++){
            double a=2*StrictMath.PI*i/n,aa=2*StrictMath.PI*(i+1)/n;
            float u=(float)StrictMath.cos(a),v=(float)StrictMath.sin(a);
            float uu=(float)StrictMath.cos(aa),vv=(float)StrictMath.sin(aa);
            b.materialPolygon(node,ink,mat,x+radius*u,y+radius*v,z,x+radius*uu,y+radius*vv,z,
                    x+top*uu,y+top*vv,z+height,x+top*u,y+top*v,z+height);
            lid[3*i]=x+top*u;lid[3*i+1]=y+top*v;lid[3*i+2]=z+height;
        }
        b.materialPolygon(node,ink,mat,lid);
    }
    private void stack(String id,float x,float y,float z,float h){
        if(burnt)h*=.38f;
        drum(x,y,z,7.5f,5.8f,h,burnt?RIB:SCALE,RUST);
        for(int i=0;i<(far?2:4);i++){
            float t=i/(far?2f:4f),r=8.3f-1.6f*t;
            drum(x,y,z+h*t,r,r,2.4f,IRON,STEEL);
        }
        drum(x,y,z+h-2,7,7,3,IRON,STEEL);drum(x,y,z+h+1,4.6f,4.6f,.3f,0xff111820,STEEL);
        exhaust(id,x,y,z+h+1.5f,burnt?3.8f:2.2f);
    }
    private void hall(int type){
        boolean mill=type==MILL,power=type==POWER,shop=type==SHOP;
        float h=burnt?26:power?47:shop?32:38;
        int wall=burnt?0xff4c4242:mill?BRICK:shop?0xff855346:power?0xff6b7880:0xffb0644c;
        box(0,0,7+h/2,60,44,h,wall,power?CORRUGATED:BRICK_FACADE);
        float e=7+h;
        for(int side=-1;side<=1;side+=2){
            box(30*side,21,7+h/2,3,4,h+2,IRON,STEEL);
            box(-29,21*side,7+h/2,4,4,h+2,IRON,STEEL);
        }
        box(-30,0,10,3,43,5,FOOT,CONCRETE);
        box(0,22,10,60,3,5,FOOT,CONCRETE);
        // Recessed river-facing lintel and glowing smelting mouth.
        box(-31,0,17,3,24,21,INK,STEEL);
        box(-33,0,16,1,19,16,mill&&!burnt?0xffff932d:IRON,mill&&!burnt?EMISSIVE:CORRUGATED);
        box(-33,0,26,4,25,3,ZINC,STEEL);
        if(mill)light("hearth",-35,0,16,-1,0,5,0xffff751a);
        for(int side=-1;side<=1;side+=2){
            box(-33,side*11,16,3,2,17,IRON,STEEL);
            if(!far)box(-34,side*10,12,2,2,6,WARNING,SAFETY);
        }
        for(int i=-1;i<=1;i++){
            int win=power?0xffffb85c:shop?0xffffc56e:0xfffca148;
            box(i*19,22.7f,e-10,16,2,12,INK,STEEL);
            if(!burnt || i==1){
                box(i*19,24,e-10,13,1,8,burnt?0xff6f5245:win,burnt?RUST:EMISSIVE);
                box(i*19,24.7f,e-10,1,1,9,RIB,STEEL);
                if(!far)box(i*19,24.8f,e-10,14,1,1,RIB,STEEL);
            }
            if(!far || i!=0)box(i*19,22.5f,e/2-2,14,2,4,SCALE,BRICK_FACADE);
        }
        light("glazing",0,27,e-10,0,1,3.2f,0xffffa337);
        if(!burnt && e>37){
            box(-31,0,e-8,2,36,9,RIB,STEEL);
            for(int i=-1;i<=1;i++)box(-32.3f,i*11,e-8,1,9,5,0xffffb657,EMISSIVE);
            light("west",-34,0,e-8,-1,0,2,0xffff9634);
        }
        box(0,0,e,65,48,3,IRON,STEEL);
        if(burnt){
            for(int i=-1;i<=1;i++)beam(-26,i*16,e+2,i*10+6,i*14,e+10-i*5,3,RIB,RUST);
            box(0,0,e+2,33,21,3,INK,STEEL);
            stack("breach",15,-10,e+2,30);return;
        }
        if(mill){
            for(int i=-1;i<=1;i++){
                float y=i*15;
                roof(y-7,e+1,y+7,e+12,CORRUGATED);
                box(0,y+7,e+6,60,1,9,0xffffb34d,EMISSIVE);
                light("sawtooth."+i,0,y+8,e+7,0,1,1.9f,0xffffa13a);
            }
        }else if(shop){
            for(int i=0;i<6;i++){
                double a=i*StrictMath.PI/6,aa=(i+1)*StrictMath.PI/6;
                roof(-23*(float)StrictMath.cos(a),e+1+14*(float)StrictMath.sin(a),
                    -23*(float)StrictMath.cos(aa),e+1+14*(float)StrictMath.sin(aa),STEEL);
            }
            for(int s=-1;s<=1;s+=2)box(s*17,0,e+16,9,10,5,ZINC,STEEL);
        }else{
            roof(-24,e+1,0,e+16,CORRUGATED);roof(0,e+16,24,e+1,CORRUGATED);
            box(0,0,e+17,66,3,3,ZINC,STEEL);
            stack("main",13,-5,e+9,power?51:29);
            if(!power)stack("aux",-14,-5,e+9,23);
            else {
                // Upright transformer banks, cable insulators and a service walkway.
                for(int j=0;j<3;j++){
                    box(-14+j*13,-14,e+13,8,9,13,RIB,STEEL);
                    box(-14+j*13,-14,e+21,4,4,5,FOOT,CONCRETE);
                }
            }
        }
    }
    private void roof(float a,float za,float d,float zd,int mat){
        b.materialPolygon(node,0xff686f78,mat,-32,a,za,32,a,za,32,d,zd,-32,d,zd);
        b.materialPolygon(node,0xff5b4945,STEEL,-32,a,za,-32,d,zd,-32,d,Math.min(za,zd)-1,-32,a,Math.min(za,zd)-1);
        // Seal the far end of each roof panel with a thin edge band.
        for(int i=-2;i<=2;i++)if(!far || i%2==0)
            beam(i*15,a,za+.6f,i*15,d,zd+.6f,1.4f,i==0?ZINC:IRON,STEEL);
    }
    private void tanks(){
        for(int side=-1;side<=1;side+=2){
            int ink=side<0?0xffaa6043:0xff838479;
            float x=side*16,h=burnt && side<0?14:side<0?36:47;
            drum(x,0,7,14,14,h,burnt?RIB:ink,PAINTED_METAL);
            for(int j=0;j<3;j++)drum(x,0,7+j*(h/2),15,15,2,IRON,STEEL);
            drum(x,0,h+9,14,3,5,FOOT,STEEL);drum(x,0,h+14,3,3,3,INK,RUST);
            if(!far)for(int i=0;i<6;i++)box(x,14,11+i*5,5,2,1,WARNING,STEEL);
        }
        box(0,19,12,53,5,5,RUST_RED,RUST);
        if(burnt)exhaust("split",-16,0,26,4);
        else {box(-25,20,18,3,3,6,0xffffba46,EMISSIVE);light("valve",-25,21,19,0,1,2.4f,0xffffb53d);}
    }
    private void furnace(){
        drum(0,0,7,23,19,24,burnt?RIB:SCALE,RUST);
        drum(0,0,31,20,10,burnt?9:22,IRON,STEEL);
        for(int i=0;i<4;i++){
            int sx=i<2?-1:1,sy=i%2==0?-1:1;
            beam(sx*27,sy*22,7,sx*18,sy*16,47,5,IRON,STEEL);
            beam(sx*25,sy*21,12,sx*23,sy*20,21,6,WARNING,SAFETY);
            if(sy==1)box(sx*18,0,46,6,36,5,IRON,STEEL);
            if(sx==1)box(0,sy*16,46,40,5,6,IRON,STEEL);
        }
        if(!burnt){
            box(-21,0,21,4,17,10,0xffff9334,EMISSIVE);light("ore",-25,0,21,-1,0,5,0xffff7625);
            box(0,21,21,17,4,10,0xffffa127,EMISSIVE);light("pour",0,25,21,0,1,5,0xffff852d);
            beam(0,0,63,23,0,65,9,RUST_RED,RUST);stack("bypass",23,0,48,36);
        }
        stack("throat",0,0,burnt?38:51,39);
    }
    private void pipeRack(){
        for(int j=-1;j<=1;j++){
            box(j*27,0,18,5,20,24,RIB,STEEL);
            box(j*27,0,28,9,30,5,IRON,STEEL);
            if(!far)box(j*27,0,10,11,26,5,FOOT,CONCRETE);
        }
        for(int side=-1;side<=1;side+=2){
            if(burnt && side==1)continue;
            float y=side*7;
            beam(-27,y,9,-27,y,37,8,RUST_RED,RUST);beam(-27,y,37,22,y,37,8,RUST_RED,RUST);
            beam(22,y,37,27,y,9,8,RUST_RED,RUST);
            for(int k=-1;k<=1;k++)box(k*15,y,37,2,10,10,IRON,STEEL);
        }
        if(burnt)exhaust("vent",0,5,24,3);
    }
    private void wreck(){
        box(0,0,8,59,40,3,0xff302d2b,RUST);
        for(int i=0;i<9;i++){
            int x=-25+20*(i%3),y=-16+15*(i/3),h=4+(i*17)%11;
            box(x+3,y,9+h*.5f,12+i%5,10,h,i%3==0?SCALE:RIB,i%2==0?RUST:CONCRETE);
            if(i%2==0)beam(x-4,y-5,10+h,x+11,y+7,16+h,3,IRON,STEEL);
        }
        beam(-22,-16,10,-12,-11,36,5,INK,STEEL);
        beam(-12,-11,36,25,-17,14,4,IRON,STEEL);
        if(!far)beam(21,19,12,18,12,27,3,SCALE,RUST);
    }
}
