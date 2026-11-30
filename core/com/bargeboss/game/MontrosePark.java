package com.bargeboss.game;

/** Retained interior lawn relief and cache-only ground detail. Heights never alter navigation. */
final class MontrosePark {
    private static final float[][] RISES={{560,-270,180,110,48},{1450,-130,190,95,62},
        {310,-490,130,85,38},{1020,1130,115,40,22},{1900,360,65,90,30},{-80,-220,135,160,48},{1020,-220,130,115,42},{1770,-110,95,85,32}};
    private static final float[][] FACES=faces();
    private MontrosePark(){}
    private static boolean lawn(float x,float y){return !MontroseHarbor.openWater(x,y)
        && !MontroseBeach.sandy(MontroseHarbor.planX(x),MontroseHarbor.planY(y))
        && !MontroseBeach.buildingArea(MontroseHarbor.planX(x),MontroseHarbor.planY(y));}
    private static float[][] faces(){
        java.util.ArrayList<float[]> out=new java.util.ArrayList<float[]>();
        for(float[] h:RISES){
            float x=MontroseHarbor.mapX(h[0]),y=MontroseHarbor.mapY(h[1]),rx=h[2]*1.5f,ry=h[3]*1.5f;
            boolean safe=lawn(x,y);
            for(int k=0;k<16;k++){double a=k*StrictMath.PI/8;safe&=lawn(x+(rx+Math.max(45,h[4]*1.2f))*(float)StrictMath.cos(a),y+(ry+Math.max(45,h[4]*1.2f))*(float)StrictMath.sin(a));}
            if(!safe)continue;
            for(int k=0;k<16;k++){
                double a=k*StrictMath.PI/8,b=(k+1)*StrictMath.PI/8;
                float ax=rx*(float)StrictMath.cos(a),ay=ry*(float)StrictMath.sin(a),bx=rx*(float)StrictMath.cos(b),by=ry*(float)StrictMath.sin(b);
                float az=h[4]*.72f;
                out.add(new float[]{x+ax,y+ay,0,x+bx,y+by,0,x+bx*.52f,y+by*.52f,az});
                out.add(new float[]{x+ax,y+ay,0,x+bx*.52f,y+by*.52f,az,x+ax*.52f,y+ay*.52f,az});
                out.add(new float[]{x+ax*.52f,y+ay*.52f,az,x+bx*.52f,y+by*.52f,az,x+rx*.12f,y-ry*.1f,h[4]});
            }
        }
        return out.toArray(new float[out.size()][]);
    }
    static float height(float x,float y){
        for(float[] f:FACES){float ax=f[3]-f[0],ay=f[4]-f[1],bx=f[6]-f[0],by=f[7]-f[1];
            float d=ax*by-ay*bx,u=((x-f[0])*by-(y-f[1])*bx)/d,v=(ax*(y-f[1])-ay*(x-f[0]))/d;
            if(u>=0 && v>=0 && u+v<=1)return f[2]+u*(f[5]-f[2])+v*(f[8]-f[2]);
        }return 0;
    }
    static int faceCount(){return FACES.length;}
    /** Raised vertices mapped back onto the shared ground projection for tile clipping. */
    private static float shift(float rise){return rise/(2*RiverCamera.Q*RiverCamera.DEPTH);}
    private static void polygon(Painter p,float[] q,int color,float l,float t,float r,float b){
        q=PolygonWater.rectangle(q,l,t,r,b);if(q.length>=6)p.poly(q,color);
    }
    static void ground(Painter p,float l,float t,float r,float b){
        // Model relief is baked into the existing bounded terrain tiers, not drawn anew per frame.
        for(float[] f:FACES){float[] q=new float[6];for(int k=0;k<3;k++){float s=shift(f[k*3+2]);q[k*2]=f[k*3]+s;q[k*2+1]=f[k*3+1]-s;}
            float ax=f[3]-f[0],ay=f[4]-f[1],az=(f[5]-f[2])/ArticulatedModel.Z_SCALE;
            float bx=f[6]-f[0],by=f[7]-f[1],bz=(f[8]-f[2])/ArticulatedModel.Z_SCALE;
            float nx=ay*bz-az*by,ny=az*bx-ax*bz,nz=ax*by-ay*bx,len=(float)StrictMath.sqrt(nx*nx+ny*ny+nz*nz);
            int shade=Math.round(255*p.lighting().face(nx/len,ny/len,nz/len));
            int color=p.lighting().scenery(SceneLighting.scale(0xff65775a,shade,shade,shade));
            int alpha=35+Math.round((f[2]+f[5]+f[8])*1.2f);
            polygon(p,q,(color&0xffffff)|(Math.min(185,alpha)<<24),l,t,r,b);
        }
        // Low-contrast blades replace the repeating painted lawn diamonds.
        for(int row=(int)StrictMath.floor((t-12)/34);row<=StrictMath.ceil((b+12)/34);row++)
            for(int col=(int)StrictMath.floor((l-12)/34);col<=StrictMath.ceil((r+12)/34);col++){
                int seed=Math.floorMod(row*71+col*43,29);
                float x=col*34+seed*.7f,y=row*34+Math.floorMod(seed*13,27),h=height(x,y),s=shift(h);
                if(!lawn(x,y))continue;
                polygon(p,new float[]{x+s,y-s,x+s+4+seed%5,y-s-1,x+s+6,y-s+1},
                    p.lighting().scenery(seed%2==0?0x40869668:0x2025352d),l,t,r,b);
            }
        // Global staggered cells overlap tiles consistently; large patches and tiny clusters
        // share the same authored surface height. No random state or new raster allocations.
        int firstX=(int)StrictMath.floor((l-220)/210),lastX=(int)StrictMath.ceil((r+220)/210);
        int firstY=(int)StrictMath.floor((t-220)/210),lastY=(int)StrictMath.ceil((b+220)/210);
        for(int row=firstY;row<=lastY;row++)for(int col=firstX;col<=lastX;col++){
            int seed=Math.floorMod(row*73+col*137,97);
            float x=col*210+Math.floorMod(seed*19,87),y=row*210+Math.floorMod(seed*31,89);
            if(!lawn(x,y))continue;
            float size=100+seed%67;boolean safe=true;
            for(int k=0;k<8;k++){double a=k*StrictMath.PI/4;safe&=lawn(x+size*(float)StrictMath.cos(a),y+size*(float)StrictMath.sin(a));}
            if(!safe)continue;
            patch(p,x,y,size,size*.61f,seed,seed%3==0?0x228c9769:seed%3==1?0x24577b72:0x20536749,l,t,r,b);
            if(seed%4==0)for(int k=0;k<3;k++){
                float xx=x-18+k*13+Math.floorMod(seed+k*7,9),yy=y+Math.floorMod(seed+k*13,17)-8;
                patch(p,xx,yy,9,4,seed+k,0x3043573d,l,t,r,b);
                // Small leaf/grass fans, entirely within the land cache and its clip.
                for(int blade=0;blade<3;blade++){
                    float s=shift(height(xx,yy)),px=xx+s,py=yy-s;
                    polygon(p,new float[]{px-2+blade*2,py,px-5+blade*5,py-5-blade%2*3,px+blade*2,py+1},
                        p.lighting().scenery(blade==1?0xff59644a:0xff40543d),l,t,r,b);
                }
            }
        }
    }
    private static void patch(Painter p,float x,float y,float w,float h,int seed,int color,float l,float t,float r,float b){
        float[] q=new float[16];
        for(int k=0;k<8;k++){double a=k*StrictMath.PI/4;float radius=.77f+Math.floorMod(seed+k*13,17)*.013f;
            float xx=x+(float)StrictMath.cos(a)*w*radius,yy=y+(float)StrictMath.sin(a)*h*radius,s=shift(height(xx,yy));q[k*2]=xx+s;q[k*2+1]=yy-s;}
        polygon(p,q,p.lighting().scenery(color),l,t,r,b);
    }
}
