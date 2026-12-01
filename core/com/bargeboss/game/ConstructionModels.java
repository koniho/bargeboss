package com.bargeboss.game;

/** Reusable industrial equipment kits. +X is forward; all pivots and lamps are model-local. */
final class ConstructionModels {
    static final int DUMP=0,EXCAVATOR=1,LOADER=2,TANKER=3;
    static final int PAINT=0xffc99a48,PALE=0xffded4ad,DARK=0xff28313a,RUBBER=0xff20272b,GLASS=0xff42616b,STEEL=0xff7b8584;
    private static final EquipmentRig.Mesh[] PROPS=new EquipmentRig.Mesh[3];
    private static final EquipmentRig.Mesh[][] KITS=new EquipmentRig.Mesh[4][];
    static EquipmentRig rig(int kind){prepare();return new EquipmentRig(KITS[kind]);}
    static synchronized void prepare(){if(KITS[0]!=null)return;
        KITS[DUMP]=new EquipmentRig.Mesh[]{mesh("dump chassis",0),mesh("dump cab",1),mesh("tipping bed",2),mesh("loaded tipping bed",3)};
        KITS[EXCAVATOR]=new EquipmentRig.Mesh[]{mesh("excavator tracks",4),mesh("slewing house",5),mesh("boom",6),mesh("stick",7),mesh("dig bucket",8),mesh("loaded dig bucket",16)};
        KITS[LOADER]=new EquipmentRig.Mesh[]{mesh("loader chassis",9),mesh("loader cab",10),mesh("loader arms",11),mesh("loader bucket",12),mesh("loaded loader bucket",17)};
        KITS[TANKER]=new EquipmentRig.Mesh[]{mesh("tanker chassis",13),mesh("tanker cab",14),mesh("service tank",15)};
    }
    static synchronized EquipmentRig.Mesh prop(int kind){if(PROPS[kind-18]==null)PROPS[kind-18]=mesh("worksite fixture "+kind,kind);return PROPS[kind-18];}
    private static EquipmentRig.Mesh mesh(String name,int kind){return new EquipmentRig.Mesh(name,build(kind,false),build(kind,true));}
    private static final class Build {
        final ArticulatedModel.Builder b=new ArticulatedModel.Builder();final int n=b.node("part",-1,0,0,0,0,0);final boolean far;
        Build(boolean far){this.far=far;}
        int material(int color){return color==PAINT || color==PALE || color==STEEL || color==0xff718d88?SurfaceMaterial.PAINTED_METAL:-1;}
        void box(float x,float y,float z,float w,float d,float h,int c){if(material(c)>=0)VehicleWear.box(b,n,x,y,z,w,d,h,c,!far);else b.box(n,x,y,z,w,d,h,c);}
        void face(int c,float... p){b.materialPolygon(n,c,material(c),p);}
        void sheet(int color,float... p){face(color,p);float[] back=new float[p.length];for(int i=0;i<p.length;i+=3)for(int j=0;j<3;j++)back[i+j]=p[p.length-3-i+j];face(color,back);}
        void beam(float x,float y,float z,float xx,float yy,float zz,float w,int c){b.beam(n,x,y,z,xx,yy,zz,w,c,material(c));}
        void wheel(float x,float y,float r,float width){
            int sides=far?6:10;float[] inner=new float[sides*3],outer=new float[sides*3];
            for(int i=0;i<sides;i++){double a=2*StrictMath.PI*i/sides,aa=2*StrictMath.PI*(i+1)/sides;float xx=x+r*(float)StrictMath.cos(a),z=r+r*(float)StrictMath.sin(a),xxx=x+r*(float)StrictMath.cos(aa),zz=r+r*(float)StrictMath.sin(aa);
                face(RUBBER,xx,y-width/2,z,xx,y+width/2,z,xxx,y+width/2,zz,xxx,y-width/2,zz);
                inner[i*3]=xx;inner[i*3+1]=y-width/2;inner[i*3+2]=z;
                outer[(sides-1-i)*3]=xx;outer[(sides-1-i)*3+1]=y+width/2;outer[(sides-1-i)*3+2]=z;
            }face(RUBBER,inner);face(RUBBER,outer);
            if(!far){box(x,y+Math.signum(y)*(width/2+.12f),r,r*.95f,.35f,r*.95f,STEEL);box(x,y+Math.signum(y)*(width/2+.4f),r,r*.33f,.4f,r*.33f,DARK);}
        }
        void cab(float center,int paint){
            // Chamfered bonnet and raked windscreen give a recognizable truck silhouette.
            box(center,0,20,15,18,19,paint);box(center+10,0,13,7,17,5,paint);
            sheet(GLASS,center+7.55f,-7,18,center+7.55f,7,18,center+5.5f,7,27,center+5.5f,-7,27);
            for(int sign:new int[]{-1,1}){float y=sign*9.1f;sheet(GLASS,center-5,y,19,center+4,y,19,center+4,y,27,center-5,y,27);if(!far){box(center-2,sign*9.3f,16,3,.4f,.7f,DARK);box(center+4,sign*11,23,2,2,3,DARK);box(center,sign*10,11,7,3,1,STEEL);}}
            box(center,0,30,17,20,2,PALE);box(center+14,0,11,1,19,2,STEEL);
            for(int side:new int[]{-1,1})box(center+14.1f,side*6,14,.5f,3,2,0xffffd58a);
            if(!far){for(int i=-2;i<=2;i++)box(center+14.2f,i*1.4f,13,.3f,.5f,3,DARK);box(center-6,-10,24,2,2,12,DARK);}
            box(center,0,32,3,3,2,0xffffad45);
        }
        void bucket(float width){
            // The hinge is the upper rear lip; the scoop hangs below its pin.
            sheet(PAINT,0,-width/2,-8,10,-width/2,-8,10,width/2,-8,0,width/2,-8);
            sheet(PAINT,0,width/2,-8,0,-width/2,-8,0,-width/2,0,0,width/2,0);
            for(int side:new int[]{-1,1})sheet(PAINT,0,side*width/2,-8,10,side*width/2,-8,7,side*width/2,-5,0,side*width/2,0);
            box(8,0,-7.5f,4,width,1,STEEL);
            if(!far)for(int i=-2;i<=2;i++)box(11,i*width/5,-8,4,1.4f,1,DARK);
        }
        ArticulatedModel finish(){return b.build();}
    }
    private static ArticulatedModel build(int kind,boolean far){Build q=new Build(far);
        if(kind==0 || kind==13){
            q.box(0,0,7,55,16,4,DARK);q.box(-18,0,9,20,18,2,STEEL);
            for(int side:new int[]{-1,1}){q.wheel(18,side*10,5,4);q.wheel(-13,side*10,5,4);q.wheel(-23,side*10,5,4);}
            if(!far){q.box(0,-9,6,9,3,5,STEEL);q.box(-28,0,8,2,22,2,STEEL);}
        }else if(kind==1 || kind==14){q.cab(15,kind==1?PAINT:0xff718d88);
        }else if(kind==2 || kind==3){
            // Rear hinge is at local x=0. Positive local X runs toward the cab.
            q.box(18,0,1,36,22,2,DARK);q.box(18,0,2.5f,35,20,1,STEEL);
            for(int side:new int[]{-1,1}){q.box(18,side*11,6,36,1.5f,10,PAINT);if(!far)for(int i=0;i<4;i++)q.box(5+i*8,side*12,6,1,1,9,PALE);}
            q.box(35,0,6,2,22,10,PAINT);q.box(0,0,5,1.3f,22,8,PAINT);
            if(!far){q.box(1,0,10,1,22,1,STEEL);for(int side:new int[]{-1,1})q.box(33,side*12,8,3,.5f,2,0xffffce69);}
            if(kind==3){q.face(0xff737265,3,-9,3,33,-9,3,27,-5,12,8,-6,10);q.face(0xff858173,8,-6,10,27,-5,12,29,6,10,7,5,11);q.face(0xff69695e,7,5,11,29,6,10,33,9,3,3,9,3);}
        }else if(kind==4){
            for(int side:new int[]{-1,1}){q.box(0,side*10,4,36,6,8,DARK);q.box(0,side*10,8.2f,31,6,.8f,STEEL);if(!far)for(int i=-3;i<=3;i++)q.box(i*4.5f,side*13.1f,4,2.7f,.3f,4,0xff4a5355);}
            q.box(0,0,5,20,17,5,DARK);
        }else if(kind==5){
            q.box(-3,0,4,27,22,8,PAINT);q.box(13.5f,0,20,7,6,8,PAINT);q.box(-10,0,9,12,22,6,PAINT);q.box(1,-6,13,12,10,18,PAINT);
            q.box(1,-6,22.5f,14,12,1,PALE);q.box(1,-11.1f,15,9,.5f,11,GLASS);q.box(7.1f,-6,15,.5f,8,11,GLASS);
            if(!far){for(int i=-2;i<=2;i++)q.box(-13+i*2,11.1f,7,1,.3f,5,DARK);q.box(-10,6,15,2,2,9,DARK);q.box(0,-12,4,14,3,1,STEEL);}
            q.box(0,-6,24,3,3,2,0xffffad45);
        }else if(kind==6){
            q.box(16,0,0,24,5,5,PAINT);q.beam(7,0,3,25,0,3,1.5f,STEEL);if(!far){q.box(16,0,4,13,2,2,DARK);q.box(6,0,0,3,7,4,STEEL);}
        }else if(kind==7){q.box(12,0,0,24,4,4,PAINT);q.beam(3,0,2.5f,21,0,2.5f,1.2f,STEEL);
        }else if(kind==8 || kind==16){q.bucket(12);if(kind==16)load(q,12);
        }else if(kind==9){
            q.box(-2,0,7,42,15,5,DARK);for(int side:new int[]{-1,1}){q.wheel(-15,side*11,7,5);q.wheel(11,side*11,7,5);}
        }else if(kind==10){
            q.box(-12,0,3,19,18,6,PAINT);q.box(-5,0,13,12,15,19,PAINT);q.box(-5,0,23,15,18,2,PALE);
            for(int side:new int[]{-1,1})q.box(-5,side*7.6f,16,9,.4f,11,GLASS);q.box(1.1f,0,16,.4f,12,11,GLASS);
            q.box(-5,0,25,3,3,2,0xffffad45);if(!far){q.box(-18,-6,12,2,2,12,DARK);q.box(-7,-10,2,9,3,2,STEEL);}
        }else if(kind==11){
            for(int side:new int[]{-1,1}){q.box(10,side*7,0,20,3,4,PAINT);q.beam(3,side*7,3,18,side*7,3,1.2f,STEEL);}
        }else if(kind==12 || kind==17){q.bucket(25);if(kind==17)load(q,25);
        }else if(kind==15){
            int n=far?8:12;float[] front=new float[n*3],rear=new float[n*3];
            for(int i=0;i<n;i++){double a=i*StrictMath.PI*2/n,aa=(i+1)*StrictMath.PI*2/n;float y=10*(float)StrictMath.cos(a),z=11+10*(float)StrictMath.sin(a),yy=10*(float)StrictMath.cos(aa),zz=11+10*(float)StrictMath.sin(aa);
                q.face(PALE,-27,y,z,5,y,z,5,yy,zz,-27,yy,zz);front[i*3]=5;front[i*3+1]=y;front[i*3+2]=z;rear[(n-1-i)*3]=-27;rear[(n-1-i)*3+1]=y;rear[(n-1-i)*3+2]=z;
            }q.face(PALE,front);q.face(PALE,rear);
            q.box(-10,0,22,28,6,1,STEEL);q.box(-12,0,24,5,5,3,DARK);
            if(!far){for(int side:new int[]{-1,1}){q.beam(-24,side*4,26,2,side*4,26,.6f,STEEL);for(int x:new int[]{-24,-10,2})q.beam(x,side*4,22,x,side*4,26,.6f,STEEL);q.box(-10,side*10.1f,11,23,.4f,3,0xff58736b);q.box(-19,side*10.4f,11,4,.3f,4,0xffcba256);}}
        }else if(kind==18){
            for(int x:new int[]{-8,8})for(int y:new int[]{-8,8})q.box(x,y,3,2,2,6,DARK);
            q.box(0,0,5,14,14,2,DARK);
            q.face(STEEL,-11,-11,9,11,-11,9,7,-7,4,-7,-7,4);q.face(PAINT,11,-11,9,11,11,9,7,7,4,7,-7,4);
            q.face(PAINT,11,11,9,-11,11,9,-7,7,4,7,7,4);q.face(STEEL,-11,11,9,-11,-11,9,-7,-7,4,-7,7,4);
            q.box(0,0,5,13,13,1,0xff6b695b);
        }else if(kind==19){
            q.box(0,0,2,24,24,4,DARK);q.b.cylinder(q.n,4,26,9,9,far?8:12,0xff6f8780);
            q.b.cylinder(q.n,30,5,9,3,far?8:12,PALE);q.box(0,0,37,3,3,5,STEEL);
            q.box(-9,0,13,3,8,8,DARK);q.box(-11,0,14,.5f,6,5,0xffbaa86f);
        }else if(kind==20){
            q.face(0xff817c69,-10,-10,0,10,-10,0,3,0,4);q.face(0xff918975,10,-10,0,10,10,0,3,0,4);q.face(0xff6f7162,10,10,0,-10,10,0,3,0,4);q.face(0xff787765,-10,10,0,-10,-10,0,3,0,4);
        }
        return q.finish();
    }
    private static void load(Build q,float w){q.face(0xff8b826a,1,-w*.44f,-3,8,-w*.44f,-6,8,w*.44f,-6,1,w*.44f,-3);q.face(0xff78725f,1,-w*.44f,-3,4,0,-1,8,-w*.44f,-6);q.face(0xff989077,1,w*.44f,-3,8,w*.44f,-6,4,0,-1);}
    static void pose(EquipmentRig rig,NpcWorld.Actor a){
        EquipmentRig.Part[] p=rig.parts;p[0].set(a.x,a.y,0,a.yaw,0);
        if(a.kind==DUMP){
            p[1].child(p[0],0,0,0,0,0);p[2].child(p[0],-31,0,12,0,-a.pose[0]*.85f);
            p[3].child(p[2],0,0,0,0,0);p[3].visible=a.pose[3]>.1f;p[2].visible=!p[3].visible;
        }else if(a.kind==EXCAVATOR){
            p[1].child(p[0],0,0,10,a.pose[1]*2.6f,0);
            p[2].child(p[1],17,0,24,0,-(.28f+a.pose[0]*.7f));
            p[3].child(p[2],32,0,0,0,1.1f+a.pose[0]*.65f);
            p[4].child(p[3],26,0,0,0,-p[3].pitch+.1f+a.pose[2]*.35f);
            p[5].child(p[4],0,0,0,0,0);p[5].visible=a.pose[3]>.1f;p[4].visible=!p[5].visible;
        }else if(a.kind==LOADER){
            p[1].child(p[0],0,0,15,0,0);p[2].child(p[0],23,0,10,0,-a.pose[0]*.7f);
            p[3].child(p[2],24,0,0,0,a.pose[2]*.3f);
            p[4].child(p[3],0,0,0,0,0);p[4].visible=a.pose[3]>.1f;p[3].visible=!p[4].visible;
        }else{p[1].child(p[0],0,0,0,0,0);p[2].child(p[0],0,0,11,0,0);}
    }
    private ConstructionModels(){}
}
