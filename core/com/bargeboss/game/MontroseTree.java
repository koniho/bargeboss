package com.bargeboss.game;

/** Mixed park woodland: retained rigid crowns, branches and distance-appropriate topology. */
final class MontroseTree {
    final ArticulatedModel near,far;
    final boolean conifer;
    final float x,y,rise,size;
    private final float[] shadow=new float[16];
    MontroseTree(int seed,float x,float y,float rise,float size){
        this.x=x;this.y=y;this.rise=rise;this.size=size;conifer=seed%5<2;
        near=build(seed,x,y,rise,size,false);far=build(seed,x,y,rise,size,true);
    }
    static int seed(int row,int col){int h=row*374761393+col*668265263;h=(h^(h>>>13))*1274126177;return (h^(h>>>16))&0x7fffffff;}
    static ArticulatedModel build(int seed,float x,float y,float rise,float size,boolean far){
        ArticulatedModel.Builder b=new ArticulatedModel.Builder();
        int n=b.node("montrose-park-tree",-1,x,y,rise/ArticulatedModel.Z_SCALE,0,0);
        boolean pine=seed%5<2;float h=size*(pine?.92f:.72f),r=size*(pine?.25f:.31f);
        int bark=0xff9a8870,leaf=pine?0xff58796a:seed%3==0?0xff75835c:0xff718d66;
        b.beam(n,0,0,0,2,-1,h*.62f,far?3:4.5f,bark,SurfaceMaterial.WOOD);
        if(pine){
            int tiers=far?1:seed%5==0?3:2,sides=far?5:7;
            for(int tier=0;tier<tiers;tier++){
                float z=h*((seed%5==0?.19f:.32f)+tier*.21f),top=far?h:tiers==2?h*(.78f+tier*.22f):h*(.64f+tier*.18f),radius=r*(1-tier*.23f);
                for(int k=0;k<sides;k++){
                    double a=(k+seed%7*.11)*StrictMath.PI*2/sides,aa=(k+1+seed%7*.11)*StrictMath.PI*2/sides;
                    float ra=radius*(.9f+(k+seed)%3*.07f),rb=radius*(.9f+(k+1+seed)%3*.07f),ox=tier*1.5f,oy=-tier;
                    b.materialPolygon(n,leaf,far?-1:SurfaceMaterial.FOLIAGE,ox+(float)StrictMath.cos(a)*ra,oy+(float)StrictMath.sin(a)*ra,z,
                        ox+(float)StrictMath.cos(aa)*rb,oy+(float)StrictMath.sin(aa)*rb,z,ox+1,oy-1,top);
                }
            }
        }else if(far){
            crown(b,n,2,0,h*.7f,r*1.14f,h*.4f,5,seed,leaf,false);
        }else{
            b.beam(n,1,0,h*.32f,-r*.51f,r*.18f,h*.66f,3,bark,SurfaceMaterial.WOOD);
            b.beam(n,1,0,h*.37f,r*.44f,-r*.25f,h*.76f,2.5f,bark,SurfaceMaterial.WOOD);
            crown(b,n,-r*.43f,r*.17f,h*.61f,r*.73f,h*.26f,6,seed,leaf,true);
            crown(b,n,r*.46f,-r*.19f,h*.7f,r*.66f,h*.25f,6,seed+3,leaf,true);
            crown(b,n,r*.03f,r*.06f,h*.82f,r*.72f,h*.28f,6,seed+7,leaf,true);
        }
        ArticulatedModel m=b.build();m.prepare(m.pose(0));return m;
    }
    private static void crown(ArticulatedModel.Builder b,int n,float x,float y,float z,float r,float h,int sides,int seed,int color,boolean full){
        float[] cap=full?new float[sides*3]:null;
        for(int k=0;k<sides;k++){
            double a=(k+seed%9*.09)*StrictMath.PI*2/sides,aa=(k+1+seed%9*.09)*StrictMath.PI*2/sides;
            float ra=r*(.88f+(k+seed)%4*.065f),rb=r*(.88f+(k+1+seed)%4*.065f);
            float ax=x+(float)StrictMath.cos(a)*ra,ay=y+(float)StrictMath.sin(a)*ra,bx=x+(float)StrictMath.cos(aa)*rb,by=y+(float)StrictMath.sin(aa)*rb;
            if(full){
                b.materialPolygon(n,color,full?SurfaceMaterial.FOLIAGE:-1,ax,ay,z-h*.2f,bx,by,z-h*.2f,x+(bx-x)*.59f,y+(by-y)*.59f,z+h*.52f,x+(ax-x)*.59f,y+(ay-y)*.59f,z+h*.52f);
                b.materialPolygon(n,color,full?SurfaceMaterial.FOLIAGE:-1,x+(ax-x)*.59f,y+(ay-y)*.59f,z+h*.52f,x+(bx-x)*.59f,y+(by-y)*.59f,z+h*.52f,
                    x+(bx-x)*.29f,y+(by-y)*.29f,z+h*.87f,x+(ax-x)*.29f,y+(ay-y)*.29f,z+h*.87f);
                cap[k*3]=x+(ax-x)*.29f;cap[k*3+1]=y+(ay-y)*.29f;cap[k*3+2]=z+h*.87f;
            }else b.materialPolygon(n,color,full?SurfaceMaterial.FOLIAGE:-1,ax,ay,z,bx,by,z,x+r*.07f,y-r*.09f,z+h);
            b.materialPolygon(n,color,full?SurfaceMaterial.FOLIAGE:-1,bx,by,full?z-h*.2f:z,ax,ay,full?z-h*.2f:z,x,y,z-h*.8f);
        }
        if(full)b.materialPolygon(n,color,full?SurfaceMaterial.FOLIAGE:-1,cap);
    }
    void draw(Game g,Painter p){ArticulatedModel m=size*g.layout.camera.scale<65?far:near;m.draw(g,p,m.pose(0));}
    /** Small geometric canopy shadow, independent of the removed painted tree silhouettes. */
    void shadow(Game g,Painter p){
        RiverCamera c=g.layout.camera;LightingProfile light=g.lighting();float radius=size*(conifer?.24f:.36f),h=size*(conifer?.62f:.47f);
        float dx=-light.sunX/Math.max(.3f,light.sunZ)*h,dy=-light.sunY/Math.max(.3f,light.sunZ)*h;
        for(int k=0;k<8;k++){double a=k*StrictMath.PI/4;float wx=x+dx+(float)StrictMath.cos(a)*radius,wy=y+dy+(float)StrictMath.sin(a)*radius*.75f;
            shadow[k*2]=c.screenX(wx,wy);shadow[k*2+1]=c.screenY(wx,wy)-rise*c.scale;}
        p.poly(shadow,(Math.round(48*light.shadowStrength)<<24)|0x091b20);
    }
}
