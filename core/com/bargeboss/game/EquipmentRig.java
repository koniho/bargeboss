package com.bargeboss.game;

/** Prepared rigid parts with continuous pivots and proven separating-plane draw order. */
public final class EquipmentRig {
    static final class Mesh {
        final String name;final ArticulatedModel.Rigid near,far;final float[] bounds;
        Mesh(String name,ArticulatedModel near,ArticulatedModel far){this.name=name;this.near=near.rigid();this.far=far.rigid();bounds=near.localBounds();}
    }
    static final class Part {
        final Mesh mesh;final float[] axes=new float[9];
        float x,y,z,yaw,pitch,cx,cy,cz,rx,ry,rz,minDepth,maxDepth,minU,maxU,minV,maxV;
        boolean visible=true;float groundRise=GroundArt.LAND_RISE;
        Part(Mesh mesh){this.mesh=mesh;}
        void set(float x,float y,float z,float yaw,float pitch){
            this.x=x;this.y=y;this.z=z;this.yaw=yaw;this.pitch=pitch;
            float c=(float)StrictMath.cos(yaw),s=(float)StrictMath.sin(yaw),cp=(float)StrictMath.cos(pitch),sp=(float)StrictMath.sin(pitch);
            axes[0]=c*cp;axes[1]=s*cp;axes[2]=-sp;axes[3]=-s;axes[4]=c;axes[5]=0;axes[6]=c*sp;axes[7]=s*sp;axes[8]=cp;
            float[] b=mesh.bounds;rx=(b[3]-b[0])*.5f;ry=(b[4]-b[1])*.5f;rz=(b[5]-b[2])*.5f;
            float lx=(b[0]+b[3])*.5f,ly=(b[1]+b[4])*.5f,lz=(b[2]+b[5])*.5f;
            cx=pointX(lx,ly,lz);cy=pointY(lx,ly,lz);cz=pointZ(lx,ly,lz);
            float r=radius(-1,1,0);minDepth=cy-cx-r;maxDepth=cy-cx+r;
            r=radius(1,1,0);minU=cx+cy-r;maxU=cx+cy+r;
            r=radius(-1,1,-2);minV=cy-cx-2*cz-r;maxV=cy-cx-2*cz+r;
        }
        void child(Part parent,float x,float y,float z,float yaw,float pitch){
            if(Math.abs(parent.pitch)>.001f && Math.abs(yaw)>.001f)throw new IllegalArgumentException("Yaw joint must precede boom pitch joints");
            set(parent.pointX(x,y,z),parent.pointY(x,y,z),parent.pointZ(x,y,z),parent.yaw+yaw,parent.pitch+pitch);
        }
        float pointX(float xx,float yy,float zz){return x+axes[0]*xx+axes[3]*yy+axes[6]*zz;}
        float pointY(float xx,float yy,float zz){return y+axes[1]*xx+axes[4]*yy+axes[7]*zz;}
        float pointZ(float xx,float yy,float zz){return z+axes[2]*xx+axes[5]*yy+axes[8]*zz;}
        float radius(float nx,float ny,float nz){return rx*Math.abs(nx*axes[0]+ny*axes[1]+nz*axes[2])+ry*Math.abs(nx*axes[3]+ny*axes[4]+nz*axes[5])+rz*Math.abs(nx*axes[6]+ny*axes[7]+nz*axes[8]);}
        void draw(Game g,Painter p,float lo,float hi){
            if(!visible || maxDepth<lo || minDepth>=hi)return;
            ArticulatedModel.Rigid meshDraw=g.layout.camera.scale*52<85?mesh.far:mesh.near;
            meshDraw.drawSolidRange(g,p,x,y,groundRise+z*ArticulatedModel.Z_SCALE,yaw,pitch,0,lo,hi);
        }
    }
    final Part[] parts;
    VehicleCatalog.Entry vehicle;private int[] localOrder,localDegrees;private boolean[] localEdges;private boolean ready;
    public void update(NpcWorld.Actor actor){if(vehicle==null || actor.kind!=vehicle.variant)throw new IllegalArgumentException("Actor does not match catalog vehicle");ConstructionModels.pose(this,actor);if(localOrder==null){localOrder=new int[parts.length];localDegrees=new int[parts.length];localEdges=new boolean[parts.length*parts.length];}sort(parts,localOrder,localDegrees,localEdges);ready=true;}
    public void drawRange(Game g,Painter p,float lo,float hi){if(!ready)throw new IllegalStateException("Update the catalog vehicle before drawing");for(int id:localOrder)parts[id].draw(g,p,lo,hi);}
    EquipmentRig(Mesh... meshes){parts=new Part[meshes.length];for(int i=0;i<meshes.length;i++)parts[i]=new Part(meshes[i]);}
    /** Compare disjoint oriented bounds only when their screen projections overlap. */
    static int relation(Part a,Part b){
        if(!a.visible || !b.visible || a.maxU<=b.minU || b.maxU<=a.minU || a.maxV<=b.minV || b.maxV<=a.minV)return 0;
        for(int i=0;i<9;i++){
            float x=i<3?(i==0?1:0):i<6?a.axes[(i-3)*3]:b.axes[(i-6)*3];
            float y=i<3?(i==1?1:0):i<6?a.axes[(i-3)*3+1]:b.axes[(i-6)*3+1];
            float z=i<3?(i==2?1:0):i<6?a.axes[(i-3)*3+2]:b.axes[(i-6)*3+2];
            float ac=a.cx*x+a.cy*y+a.cz*z,bc=b.cx*x+b.cy*y+b.cz*z,ar=a.radius(x,y,z),br=b.radius(x,y,z),view=-x+y+z;
            if(Math.abs(view)<.0001f)continue;
            if(ac+ar<=bc-br+.02f)return view>0?-1:1;
            if(bc+br<=ac-ar+.02f)return view>0?1:-1;
        }
        throw new IllegalStateException("Overlapping equipment part bounds: "+a.mesh.name+" / "+b.mesh.name);
    }
    static void sort(Part[] parts,int[] order,int[] degrees,boolean[] edges){
        int n=parts.length;java.util.Arrays.fill(degrees,0);java.util.Arrays.fill(edges,false);
        for(int i=0;i<n;i++)for(int j=i+1;j<n;j++){int relation=relation(parts[i],parts[j]);if(relation==0)continue;int from=relation<0?i:j,to=relation<0?j:i;edges[from*n+to]=true;degrees[to]++;}
        for(int k=0;k<n;k++){int chosen=-1;for(int i=0;i<n;i++)if(degrees[i]==0){chosen=i;break;}
            if(chosen<0)throw new IllegalStateException("Equipment separation cycle");order[k]=chosen;degrees[chosen]=-1;for(int i=0;i<n;i++)if(edges[chosen*n+i])degrees[i]--;}
    }
}
