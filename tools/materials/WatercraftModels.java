package com.bargeboss.game;

/** Authored material meshes. Dimensions use the same 100-unit tug datum as the pose guide. */
public final class WatercraftModels {
    private final WatercraftMesh mesh=new WatercraftMesh();
    private boolean detailed;
    private double partOffsetX;
    private boolean pilotTaper;
    static final double TUG_CABIN_FORWARD=6;
    private void face(int c,double[]... p){
        if(partOffsetX==0&&!pilotTaper){mesh.face(p,c);return;}
        double[][] moved=new double[p.length][3];for(int i=0;i<p.length;i++){
            double taper=pilotTaper?.82+.18*Math.max(0,Math.min(1,(p[i][2]-32)/13)):1;
            moved[i]=new double[]{12+(p[i][0]-12)*taper+partOffsetX,p[i][1]*taper,p[i][2]};
        }mesh.face(moved,c);
    }
    private void anchor(String id,String kind,double x,double y,double z,double nx,double ny,double nz,double radius){
        mesh.anchor(id,kind,x+partOffsetX,y,z,nx,ny,nz,radius);
    }
    private void prism(double[][] outline,double z,double top,int c){
        double[][] roof=new double[outline.length][3];
        for(int i=0;i<outline.length;i++){int j=(i+1)%outline.length;double[] a=outline[i],b=outline[j];roof[i]=new double[]{a[0],a[1],top};face(c,new double[]{a[0],a[1],z},new double[]{b[0],b[1],z},new double[]{b[0],b[1],top},new double[]{a[0],a[1],top});}face(c,roof);
    }
    private double[][] rectangle(double x,double y,double l,double w,double bevel){double[][] p={{-l/2+bevel,-w/2},{l/2-bevel,-w/2},{l/2,-w/2+bevel},{l/2,w/2-bevel},{l/2-bevel,w/2},{-l/2+bevel,w/2},{-l/2,w/2-bevel},{-l/2,-w/2+bevel}};for(double[] v:p){v[0]+=x;v[1]+=y;}return p;}
    private void box(double x,double y,double z,double l,double w,double h,double bevel,int color){prism(rectangle(x,y,l,w,bevel),z,z+h,color);}
    private void tube(double[] a,double[] b,double r,int color,int sides){
        double dx=b[0]-a[0],dy=b[1]-a[1],dz=b[2]-a[2],len=Math.sqrt(dx*dx+dy*dy+dz*dz);dx/=len;dy/=len;dz/=len;
        double ux=0,uy=dz,uz=-dy;if(Math.abs(dx)>.9){ux=-dz;uy=0;uz=dx;}double ulen=Math.sqrt(ux*ux+uy*uy+uz*uz);ux/=ulen;uy/=ulen;uz/=ulen;
        double vx=dy*uz-dz*uy,vy=dz*ux-dx*uz,vz=dx*uy-dy*ux;double[][] first=new double[sides][3],last=new double[sides][3];
        for(int i=0;i<sides;i++){double angle=i*2*Math.PI/sides,c=Math.cos(angle)*r,s=Math.sin(angle)*r;first[i]=new double[]{a[0]+ux*c+vx*s,a[1]+uy*c+vy*s,a[2]+uz*c+vz*s};last[i]=new double[]{b[0]+ux*c+vx*s,b[1]+uy*c+vy*s,b[2]+uz*c+vz*s};}
        for(int i=0;i<sides;i++)face(color,first[i],first[(i+1)%sides],last[(i+1)%sides],last[i]);face(color,last);
    }
    private void vertical(double x,double y,double z,double height,double radius,int color){tube(new double[]{x,y,z},new double[]{x,y,z+height},radius,color,20);}
    private void tire(double x,double y,double z){
        for(int i=0;i<24;i++)for(int j=0;j<12;j++){
            double[][] p=new double[4][];int[][] corners={{i,j},{i+1,j},{i+1,j+1},{i,j+1}};
            for(int k=0;k<4;k++){double a=corners[k][0]*Math.PI/12,b=corners[k][1]*Math.PI/6;p[k]=new double[]{x+(3.2+1.25*Math.cos(b))*Math.cos(a),y+1.25*Math.sin(b),z+(3.2+1.25*Math.cos(b))*Math.sin(a)};}face(0x24292b,p);
        }
        tube(new double[]{x,y,9.7},new double[]{x,y,z+2},.22,0x69594b,6);
    }
    private void light(String id,double x,double y,double z){
        if(detailed&&id.equals("light.roof.work")){
            box(x,y,z,1.5,2,.7,.2,0x9d7339);
            tube(new double[]{x-.7,y,z+1.2},new double[]{x+1,y,z+1.2},1.2,0x626450,24);
            tube(new double[]{x+1,y,z+1.2},new double[]{x+1.1,y,z+1.2},1.03,0xffdd7d,24);
            anchor(id,"light",x+1.1,y,z+1.2,1,0,0,1.03);return;
        }
        double radius=detailed?1.8:1,height=detailed?2.6:1.7;
        anchor(id,"light",x,y,z+height/2,0,0,1,radius);
        vertical(x,y,detailed&&z<30?9.7:z-2,detailed&&z<30?z-9.7:2,.6,0x565b53);vertical(x,y,z,height,radius,0xffdd7d);vertical(x,y,z+height,.4,radius+.25,0x9d7339);
        if(detailed){vertical(x,y,z-.25,.25,radius+.25,0x9d7339);for(int i=0;i<4;i++){double a=i*Math.PI/2;vertical(x+Math.cos(a)*radius,y+Math.sin(a)*radius,z,height,.09,0x9d7339);}}
    }
    public static WatercraftMesh detailedTug(){WatercraftModels m=new WatercraftModels();m.detailed=true;m.tugGeometry();m.tugDetails();return m.mesh;}
    public static WatercraftMesh tug(){WatercraftModels m=new WatercraftModels();m.tugGeometry();return m.mesh;}
    private double[][] rounded(double l,double w,double r){
        double[][] p=new double[32][2];for(int corner=0;corner<4;corner++)for(int j=0;j<8;j++){
            double a=(corner*90+j*90.0/7)*Math.PI/180;
            p[corner*8+j]=new double[]{(corner==0||corner==3?1:-1)*(l/2-r)+r*Math.cos(a),(corner<2?1:-1)*(w/2-r)+r*Math.sin(a)};
        }return p;
    }
    private void band(double l,double w,double r,double l2,double w2,double r2,double z,double z2,int c){
        double[][] a=rounded(l,w,r),b=rounded(l2,w2,r2);for(int i=0;i<a.length;i++){int j=(i+1)%a.length;
            face(c,new double[]{a[i][0],a[i][1],z},new double[]{a[j][0],a[j][1],z},new double[]{b[j][0],b[j][1],z2},new double[]{b[i][0],b[i][1],z2});
        }
    }
    private void annulus(double l,double w,double r,double il,double iw,double ir,double z,int c){band(l,w,r,il,iw,ir,z,z,c);}
    private void bargeTire(double x,double y,double nx,double ny){
        for(int i=0;i<40;i++)for(int j=0;j<16;j++){
            double[][] p=new double[4][3];int[][] ij={{i,j},{i+1,j},{i+1,j+1},{i,j+1}};
            for(int k=0;k<4;k++){double a=ij[k][0]*Math.PI/20,b=ij[k][1]*Math.PI/8;
                double along=(2.6+1.15*Math.cos(b))*Math.cos(a),out=1.15*Math.sin(b);
                p[k]=new double[]{x+along*ny+out*nx,y-along*nx+out*ny,3.7+(2.6+1.15*Math.cos(b))*Math.sin(a)};
            }face(0x171f25,p);
        }
    }
    /** Painted-proportion study; revised height requires cargo registration before integration. */
    static final double BARGE_HEIGHT_SCALE=1.30, BARGE_TIRE_SCALE=1.4;
    public static WatercraftMesh barge(){
        WatercraftModels m=new WatercraftModels();
        BargePoseGuide.materialModel((v,c)->{
            switch(c){case 0x171f25:case 0x242d34:case 0x4b4740:case 0x5e3930:case 0x896048:case 0x8a412d:case 0xba6a3e:case 0xc88a37:case 0xd7a452:return;default:m.mesh.face(v,c);}
        });
        for(int side:new int[]{-1,1}){
            for(int i=0;i<4;i++)m.bargeTire(-27+i*18,side*18,0,side);
            m.bargeTire(-39,side*9,-1,0);
        }
        m.prism(m.rounded(76,33.5,4),0,3,0x4b4740);
        m.band(76,33.5,4,77.5,35,4.5,0,1,0x242d34);
        m.band(77.5,35,4.5,77.5,35,4.5,1,5.1,0x242d34);
        for(int step=0;step<4;step++){
            double a=step*Math.PI/8,b=(step+1)*Math.PI/8;
            m.band(76.2+1.3*Math.cos(a),33.7+1.3*Math.cos(a),4+.5*Math.cos(a),76.2+1.3*Math.cos(b),33.7+1.3*Math.cos(b),4+.5*Math.cos(b),5.1+.7*Math.sin(a),5.1+.7*Math.sin(b),0x896048);
        }
        m.annulus(76.2,33.7,4,63.7,24.6,1.37,5.8,0x896048);
        m.band(62,24,1,66.5,26.5,2.0,3.05,10.5,0x8a412d);
        m.band(70,30,3.5,70,30,3.5,5.8,10.3,0x8a412d);
        for(int step=0;step<4;step++){
            double a=step*Math.PI/8,b=(step+1)*Math.PI/8;
            m.band(68.8+1.2*Math.cos(a),28.8+1.2*Math.cos(a),2.9+.6*Math.cos(a),68.8+1.2*Math.cos(b),28.8+1.2*Math.cos(b),2.9+.6*Math.cos(b),10.3+.7*Math.sin(a),10.3+.7*Math.sin(b),0xd7a452);
            m.band(67.2-.7*Math.cos(a),27.2-.7*Math.cos(a),2.35-.35*Math.cos(a),67.2-.7*Math.cos(b),27.2-.7*Math.cos(b),2.35-.35*Math.cos(b),10.5+.5*Math.sin(a),10.5+.5*Math.sin(b),0xd7a452);
        }
        m.annulus(68.8,28.8,2.9,67.2,27.2,2.35,11,0xd7a452);
        for(int side:new int[]{-1,1}){
            for(int i=-3;i<=3;i++){
                m.box(i*9,side*15.12,5.8,.65,.55,4.5,.12,0x8a412d);
                double x=i*9,y0=side*11.7,y1=side*12.95;
                double[][] rib={{x-.45,y0,3.05},{x+.45,y0,3.05},{x+.45,y1,10.3},{x-.45,y1,10.3}};
                m.face(0xba6a3e,rib);
                m.face(0x8a412d,new double[]{x-.45,y0,3.05},new double[]{x-.45,y0+side*.55,3.05},new double[]{x-.45,y1+side*.55,10.3},new double[]{x-.45,y1,10.3});
                m.face(0x8a412d,new double[]{x+.45,y0,3.05},new double[]{x+.45,y0+side*.55,3.05},new double[]{x+.45,y1+side*.55,10.3},new double[]{x+.45,y1,10.3});
                m.tube(new double[]{i*9,side*15.45,9.3},new double[]{i*9,side*15.6,9.3},.22,0x797973,8);
            }
            for(int i=0;i<4;i++)m.tube(new double[]{-27+i*18,side*17,5.7},new double[]{-27+i*18,side*18,4.8},.15,0x797973,6);
        }
        // Reference-inspired rolled rubbing edge and raised steel weld beads.
        double[][] edge=m.rounded(76.5,34.5,4.3);
        for(int i=0;i<edge.length;i++){
            double[] a=edge[i],b=edge[(i+1)%edge.length];
            m.tube(new double[]{a[0],a[1],5.45},new double[]{b[0],b[1],5.45},.48,0x746b5a,10);
        }
        for(int side:new int[]{-1,1}){
            for(int i=-2;i<=2;i++)m.tube(new double[]{i*12,side*17.52,1.05},new double[]{i*12,side*17.52,5.05},.09,0x605044,6);
            for(int end:new int[]{-1,1}){
                double x=end*18,y=side*16.3;
                m.box(x,y,5.8,2.1,1.8,.22,.2,0x746b5a);
                m.vertical(x,y,6.02,1.35,.65,0xb99135);
                m.vertical(x,y,7.37,.24,.85,0xb99135);
            }
        }
        WatercraftMesh result=new WatercraftMesh();
        for(WatercraftMesh.Face face:m.mesh.faces){
            double[][] v=new double[face.xyz.length][3];
            double cx=0,cy=0;
            double avgX=0,avgY=0;for(double[] p:face.xyz){avgX+=p[0];avgY+=p[1];}avgX/=face.xyz.length;avgY/=face.xyz.length;
            boolean fitting=face.color==0x313941||face.color==0x555b5b||face.color==0x343a3d||face.color==0x737774;
            boolean cleat=fitting&&Math.abs(avgY)>8;
            boolean tow=(fitting||face.color==0x363b3e||face.color==0x797973)&&avgX < -33&&Math.abs(avgY)<4;
            if(face.color==0x171f25){
                double mx=0,my=0;for(double[] p:face.xyz){mx+=p[0];my+=p[1];}mx/=face.xyz.length;my/=face.xyz.length;
                if(mx < -35){cx=-39;cy=Math.copySign(9,my);}
                else {cx=-27+18*Math.round((mx+27)/18);cy=Math.copySign(18,my);}
            }
            for(int i=0;i<v.length;i++){
                double[] p=face.xyz[i];
                if(face.color==0x171f25)v[i]=new double[]{cx+(p[0]-cx)*BARGE_TIRE_SCALE,cy+(p[1]-cy)*BARGE_TIRE_SCALE,5.5+(p[2]-3.7)*BARGE_TIRE_SCALE};
                else if(cleat)v[i]=new double[]{p[0]-Math.copySign(.2,avgX),p[1]+Math.copySign(.8,avgY),(p[2]+4.8)*BARGE_HEIGHT_SCALE};
                else if(tow)v[i]=new double[]{p[0]-1.5,p[1],p[2]*BARGE_HEIGHT_SCALE};
                else v[i]=new double[]{p[0]+(face.color==0xefb844?1.5:0),p[1],p[2]*BARGE_HEIGHT_SCALE};
            }
            result.face(v,face.color);
        }
        BargePoseGuide.materialAnchors((id,kind,x,y,z,nx,ny,nz,radius)->{
            if(id.startsWith("mooring.")){x-=Math.copySign(.2,x);y+=Math.copySign(.8,y);z+=4.8;}
            if(id.equals("tow.stern"))x-=1.5;
            if(id.contains("tire.")){
                radius=id.startsWith("contact.")?1.61:5.25;
                if(id.startsWith("contact.")){if(id.contains("stern"))x=-39+(x+39)*2.3;else y=Math.copySign(18,y)+(y-Math.copySign(18,y))*2.3;}
                z=5.5;
            }else z*=BARGE_HEIGHT_SCALE;
            result.anchor(id,kind,x,y,z,nx,ny,nz,radius);
        });
        for(int side:new int[]{-1,1})for(int end:new int[]{-1,1})result.anchor("hardware.deck."+(side<0?"port":"starboard")+"."+(end<0?"stern":"bow"),"decorative",end*18,side*16.3,7.61*BARGE_HEIGHT_SCALE,0,0,1,.85);
        return result;
    }
    private void tugFender(String id,double x,double y){
        anchor(id,"tire",x,y,5.6,0,Math.signum(y),0,5.35);
        anchor("contact."+id,"contact",x,y+Math.copySign(1.55,y),5.6,0,Math.signum(y),0,1.55);
        for(int i=0;i<40;i++)for(int j=0;j<16;j++){
            double[][] p=new double[4][3];int[][] ij={{i,j},{i+1,j},{i+1,j+1},{i,j+1}};
            for(int k=0;k<4;k++){double a=ij[k][0]*Math.PI/20,b=ij[k][1]*Math.PI/8;
                p[k]=new double[]{x+(3.8+1.55*Math.cos(b))*Math.cos(a),y+1.55*Math.sin(b),5.6+(3.8+1.55*Math.cos(b))*Math.sin(a)};
            }face(0x24292b,p);
        }
        tube(new double[]{x,y,10},new double[]{x,y,8.8},.22,0x69594b,8);
        box(x,y*.973,9.2,2.1,.55,1.3,.1,0x50574f);
    }
    private void slantedStack(){
        anchor("stack.main","smokestack",-18,0,53.5,-1.3/3.42,0,1,2.70);
        for(int i=0;i<40;i++){
            double a=i*Math.PI/20,b=(i+1)*Math.PI/20;
            double[] p={-18+3.42*Math.cos(a),3.42*Math.sin(a),53.5+1.3*Math.cos(a)},q={-18+3.42*Math.cos(b),3.42*Math.sin(b),53.5+1.3*Math.cos(b)};
            double[] r={-18+2.70*Math.cos(a),2.70*Math.sin(a),53.5+1.3*Math.cos(a)},t={-18+2.70*Math.cos(b),2.70*Math.sin(b),53.5+1.3*Math.cos(b)};
            face(0x303638,new double[]{p[0],p[1],44.3},new double[]{q[0],q[1],44.3},q,p);
            face(0x747a72,p,q,t,r);
            face(0x10191b,r,t,new double[]{t[0],t[1],44.3},new double[]{r[0],r[1],44.3});
        }
        vertical(-18,0,44.3,.01,2.70,0x10191b);
    }
    /** Actual window opening, with a narrow frame ring instead of an opaque backing. */
    private void glassPane(double x,double y,double z,double w,double h,int axis,int direction){
        double[][] outer=rectangle(0,0,w+.65,h+.65,.35),inner=rectangle(0,0,w,h,.2);
        double[][] glass=new double[inner.length][3];
        for(int i=0;i<inner.length;i++){
            int j=(i+1)%inner.length;
            double[][] ring=new double[4][3];double[][] p={outer[i],outer[j],inner[j],inner[i]};
            for(int k=0;k<4;k++)ring[k]=axis==0?new double[]{x,y+p[k][0],z+p[k][1]}:new double[]{x+p[k][0],y,z+p[k][1]};
            face(0xcac9ba,ring);
            glass[i]=axis==0?new double[]{x-direction*.06,y+inner[i][0],z+inner[i][1]}:new double[]{x+inner[i][0],y-direction*.06,z+inner[i][1]};
        }
        face(0x52747b,glass);
    }
    private void wheelhouse(){
        pilotTaper=true;
        box(12,0,32,30,23,3.1,2.5,0xcac9ba);
        // Open window band: corner uprights, narrow intermediate mullions, upper lintel.
        for(int side:new int[]{-1,1}){
            for(double x:new double[]{-2.6,7,17,26.6})box(x,side*11.15,35,1,.5,9.2,.1,0xcac9ba);
            for(double y:new double[]{-3.75,3.75})box(side<0?-2.7:26.7,y,35,.65,1,9.2,.1,0xcac9ba);
        }
        box(12,0,43.9,30,23,1.1,2.5,0xcac9ba);
        pilotTaper=false;
        // Solid low-detail fittings visible through the glazing from every heading.
        box(12,0,35.15,25,18,.3,.3,0x68533e);
        box(21,0,35.5,5,13,3.1,.7,0x424b47);
        box(20.6,0,38.6,5.8,14,.55,.3,0x8d7957);
        for(double y:new double[]{-4,4})box(20,y,39.15,2.5,2.7,.35,.2,0x526e65);
        vertical(11,0,35.4,2.8,.65,0x747a72);
        box(11,0,38.1,4.5,4.5,.9,.7,0x79543b);
        box(8.8,0,38.7,.9,4.7,4.3,.6,0x79543b);
        tube(new double[]{17,0,37.8},new double[]{18,0,40},.3,0x747a72,8);
        for(int i=0;i<20;i++){double a=i*Math.PI/10,b=(i+1)*Math.PI/10;
            tube(new double[]{17.5,1.6*Math.cos(a),40+1.6*Math.sin(a)},new double[]{17.5,1.6*Math.cos(b),40+1.6*Math.sin(b)},.17,0x9d7434,6);
        }
        for(int i=0;i<3;i++){double a=i*Math.PI*2/3;tube(new double[]{17.5,0,40},new double[]{17.5,1.6*Math.cos(a),40+1.6*Math.sin(a)},.13,0x747a72,6);}
        box(3,-6,35.4,5,4,3,.4,0x68533e);
    }
    private void wheelhouseRoof(){
        double[][] lower=rounded(33,26,2.7),upper=rounded(31,24,2.2);
        double[][] top=new double[upper.length][3];
        for(int i=0;i<lower.length;i++){int j=(i+1)%lower.length;
            top[i]=new double[]{12+upper[i][0],upper[i][1],47};
            face(0xb94929,new double[]{12+lower[i][0],lower[i][1],45},new double[]{12+lower[j][0],lower[j][1],45},new double[]{12+upper[j][0],upper[j][1],47},top[i]);
        }face(0xb94929,top);
    }
    private void pane(double x,double y,double z,double w,double h,int axis,double direction,int color){
        for(int layer=0;layer<2;layer++){
            double ww=w+(layer==0?.7:0),hh=h+(layer==0?.7:0),r=.55;
            double[][] outline=rectangle(0,0,ww,hh,r),v=new double[outline.length][3];
            for(int i=0;i<v.length;i++)v[i]=axis==0?new double[]{x+direction*layer*.12,y+outline[i][0],z+outline[i][1]}:new double[]{x+outline[i][0],y+direction*layer*.12,z+outline[i][1]};
            face(layer==0?0x363b3e:color,v);
        }
    }
    private void softBox(double x,double y,double z,double l,double w,double h,double r,int color){
        double[][] lower=rounded(l,w,r),upper=rounded(l-.9,w-.9,Math.max(.2,r-.45));
        for(double[] p:lower){p[0]+=x;p[1]+=y;}for(double[] p:upper){p[0]+=x;p[1]+=y;}
        prism(lower,z,z+h-.45,color);double[][] top=new double[upper.length][3];
        for(int i=0;i<upper.length;i++){int j=(i+1)%upper.length;top[i]=new double[]{upper[i][0],upper[i][1],z+h};face(color,new double[]{lower[i][0],lower[i][1],z+h-.45},new double[]{lower[j][0],lower[j][1],z+h-.45},new double[]{upper[j][0],upper[j][1],z+h},top[i]);}face(color,top);
    }
    private void mooringBollard(String id,double x,double y,double z,double h,double radius){
        vertical(x,y,z,h,radius,0x50574f);vertical(x,y,z+h,.35,radius+.25,0xc59235);
        anchor(id,"mooring",x,y,z+h,0,0,1,radius+.25);
    }
    private void tugDetails(){
        // Recessed, individually framed windows in both lower red and upper cream bands.
        for(int side:new int[]{-1,1}){
            partOffsetX=TUG_CABIN_FORWARD;
            for(int i=0;i<3;i++){
                double x=-4+i*11;
                pane(x,side*13.3,15.425,3.45,3.95,1,side,0x71502e);
                anchor("light.window."+(side<0?"port":"starboard")+"."+i,"light",x,side*13.42,15.425,0,side,0,1.7);
            }
            for(int i=0;i<2;i++){
                double x=1+i*13;
                pane(x,side*13.3,27.15,3.9,3.4,1,side,0x203641);
            }
            // Three broad panes match the painted wheelhouse rhythm.
            pilotTaper=true;
            for(int i=0;i<3;i++)glassPane(2+i*10,side*11.55,39.5,8.7,8.8,1,side);
            if(side>0)for(int i=0;i<3;i++)for(int end:new int[]{-1,1})
                glassPane(end<0?-3.05:27.05,-7.5+i*7.5,39.5,6.2,8.8,0,end);
            pilotTaper=false;
            for(double x:new double[]{-10,23}){
                box(x,side*13.35,25.1,1.65,.65,2.1,.3,0x9d7339);
                box(x,side*13.73,25.45,1.05,.2,1.4,.2,0xffdd7d);
                anchor("light.cabin."+(side<0?"port":"starboard")+"."+(x<0?"aft":"forward"),"light",x,side*13.83,26.15,0,side,0,.8);
            }
            box(-22,side*13.3,25.4,3,.25,3.5,.15,0x9b9d89);
            for(int i=0;i<5;i++)box(-22,side*13.5,25.7+i*.55,2.4,.12,.16,.03,0x303638);
            box(5,side*13.2,10.1,5,.2,9,.25,0x79392e);
            if(side>0)tube(new double[]{-24,side*(detailed?14:15.6),36.7},new double[]{-24,-side*(detailed?14:15.6),36.7},.35,0xd1d0bd,8);
            if(side>0)tube(new double[]{-24,side*(detailed?14:14.6),34.3},new double[]{-24,-side*(detailed?14:14.6),34.3},.25,0xd1d0bd,8);
            partOffsetX=0;
            mooringBollard("mooring."+(side<0?"port":"starboard")+".stern",-43,side*10,9.7,2.5,1.15);
            mooringBollard("mooring."+(side<0?"port":"starboard")+".bow",39,side*7,9.7,2,1.1);
        }
        // Port rear access ladder with six rungs, utility cabinet and deck hatch.
        partOffsetX=TUG_CABIN_FORWARD;
        for(int side:new int[]{-1,1})tube(new double[]{-27.2,-8+side*1.7,10},new double[]{-27.2,-8+side*1.7,31.5},.25,0x626450,8);
        for(int i=0;i<7;i++)tube(new double[]{-27.4,-9.7,12+i*3},new double[]{-27.4,-6.3,12+i*3},.24,0x9b9d89,8);
        partOffsetX=0;
        box(-30,-10,9.7,5.8,4.5,5.8,.45,0xc59235);
        box(-30,-12.3,10.2,4.8,.13,4.7,.25,0xbda785);
        box(-28.3,-12.4,12,.3,.15,1,.05,0x303638);
        box(38,3,9.8,6,5,.2,.45,0x50574f);
        // Roof radar, vent, horn and antenna feet visible in accepted art.
        partOffsetX=TUG_CABIN_FORWARD;
        vertical(20,5,47,3.6,.9,0x626450);vertical(20,5,50.6,1.8,2.8,0xcac9ba);vertical(20,5,52.4,.35,2.5,0xe0d7bf);
        vertical(-1,-6,47,2.6,1.2,0x303638);vertical(-1,-6,49.6,.4,1.8,0x50574f);
        tube(new double[]{18,-7,48.7},new double[]{22,-7,48.7},.65,0xc59235,16);
        for(double x:new double[]{7,17,21})vertical(x,x==17?5:x==21?-5:0,47,.7,1.1,0x50574f);
        partOffsetX=0;
        anchor("tow.stern","tow",-37,0,15,0,-1,0,2.45);
        for(int side:new int[]{-1,1})anchor("contact.bow."+(side<0?"port":"starboard"),"contact",52.2,side*10,7.5,1,0,0,3.6);
        // Coiled cable is geometry around the fixed stern drum, not a painted spiral.
        for(int j=0;j<8;j++)for(int i=0;i<24;i++){
            double a=i*Math.PI/12,b=(i+1)*Math.PI/12,y=-4.2+j*1.1;
            tube(new double[]{-37+2.45*Math.cos(a),y,15+2.45*Math.sin(a)},new double[]{-37+2.45*Math.cos(b),y,15+2.45*Math.sin(b)},.22,0x9c896c,6);
        }
    }
    private void roundedTugHull(double[][] hull){
        double[] z={-2,0,1,3,5.5,8.5,10.5,12.2,13.3};
        double[] scale={.89,.95,.97,.993,1,.998,.992,.986,.98};
        for(int k=0;k<z.length-1;k++)for(int i=0;i<64;i++){
            int j=(i+1)%64;
            face(k<2?0x693723:0x343b3e,new double[]{hull[i][0]*scale[k],hull[i][1]*scale[k],z[k]},new double[]{hull[j][0]*scale[k],hull[j][1]*scale[k],z[k]},new double[]{hull[j][0]*scale[k+1],hull[j][1]*scale[k+1],z[k+1]},new double[]{hull[i][0]*scale[k+1],hull[i][1]*scale[k+1],z[k+1]});
        }
        for(int i=0;i<64;i++){
            int j=(i+1)%64;
            face(0x303f43,new double[]{hull[j][0]*.945,hull[j][1]*.945,9.7},new double[]{hull[i][0]*.945,hull[i][1]*.945,9.7},new double[]{hull[i][0]*.945,hull[i][1]*.945,13.3},new double[]{hull[j][0]*.945,hull[j][1]*.945,13.3});
            face(0xc27c36,new double[]{hull[i][0]*.98,hull[i][1]*.98,13.3},new double[]{hull[j][0]*.98,hull[j][1]*.98,13.3},new double[]{hull[j][0]*.945,hull[j][1]*.945,13.3},new double[]{hull[i][0]*.945,hull[i][1]*.945,13.3});
        }
    }
    static double tugRailY(double x){
        double cap=Math.max(0,Math.abs(x)/.945-29)/21;
        return Math.min(18.4,.945*20.5*Math.sqrt(Math.max(0,1-cap*cap))-.7);
    }
    private void deckRails(int side){
        for(int i=0;i<7;i++){
            double x=-39+i*13,y=side*tugRailY(x);vertical(x,y,9.7,6,.4,0xb4b8aa);
            vertical(x,y,9.7,.55,.58,0x747a72);
            if(i>0){double px=x-13,py=side*tugRailY(px);
                tube(new double[]{px,py,15.7},new double[]{x,y,15.7},.4,0xc4c6b7,8);
                tube(new double[]{px,py,12.9},new double[]{x,y,12.9},.25,0xc4c6b7,6);
            }
        }
    }
    private void tugGeometry(){
        double[][] hull=new double[64][2];for(int i=0;i<64;i++){double a=i*Math.PI/32;hull[i]=new double[]{Math.copySign(29,Math.cos(a))+21*Math.cos(a),20.5*Math.sin(a)};}
        if(detailed)roundedTugHull(hull);
        else {prism(hull,-2,1,0x693723);prism(hull,1,8.5,0x343b3e);prism(hull,8.5,9.3,0xc27c36);}
        double[][] deck=new double[64][2];for(int i=0;i<64;i++)deck[i]=new double[]{hull[i][0]*(detailed?.945:.975),hull[i][1]*(detailed?.945:.975)};prism(deck,9.3,9.7,0x745040);
        if(detailed)for(int i=0;i<64;i++){int j=(i+1)%64;tube(new double[]{hull[i][0],hull[i][1],4.3},new double[]{hull[j][0],hull[j][1],4.3},.48,0x343939,8);}
        for(int i=0;i<64;i++){int j=(i+1)%64;double scale=detailed?.98:1,z=detailed?13.3:8.7;tube(new double[]{hull[i][0]*scale,hull[i][1]*scale,z},new double[]{hull[j][0]*scale,hull[j][1]*scale,z},.48,0xd6a24c,8);}
        partOffsetX=detailed?TUG_CABIN_FORWARD:0;
        box(0,0,9.7,detailed?50:53,detailed?26:28,13,2,0x97402d);box(0,0,22.7,detailed?50:53,detailed?26:28,7.8,2,0xc6c6b4);
        box(0,0,30.5,detailed?54:57,detailed?30:32,1.5,2.2,0x9b9d89);
        // Raised wheelhouse, with individually framed windows rather than a dark box band.
        if(detailed){wheelhouse();}
        else box(12,0,32,32,25,13,3,0xcac9ba);
        partOffsetX=0;
        for(int side:new int[]{-1,1}){
            partOffsetX=detailed?TUG_CABIN_FORWARD:0;
            if(!detailed)for(int i=0;i<4;i++)box(1+i*7.2,side*12.55,36,5.6,.55,7.1,.2,0x203641);
            if(!detailed)for(int i=0;i<3;i++)box(side<0?28.05:-4.05,-7+i*7,36,.5,5.2,7.1,.2,0x203641);
            box(-17,side*(detailed?13.12:14.12),12.2,6.1,.4,10.3,.4,0x79392e);
            box(-17,side*(detailed?13.4:14.4),18.6,3.8,.25,3,.4,0x263d43);
            vertical(-17,side*(detailed?13.7:14.7),15.8,.65,.3,0xd1b06a);
            if(!detailed)for(int i=0;i<3;i++){
                double x=-4+i*10;tube(new double[]{x,side*14.1,17},new double[]{x,side*14.45,17},1.9,0xbda785,20);
                tube(new double[]{x,side*14.46,17},new double[]{x,side*14.6,17},1.35,0x253a41,20);
            }
            partOffsetX=0;
            for(int i=0;i<5;i++){if(detailed)tugFender("tire."+(side<0?"port":"starboard")+"."+i,-34+i*17,side*21.5);else tire(-34+i*17,side*21.2,4.7);}
            if(detailed)deckRails(side);
            else{
                for(int i=0;i<7;i++)vertical(-39+i*13,side*19.2,9.7,6,.4,0xb4b8aa);
                tube(new double[]{-39,side*19.2,15.7},new double[]{39,side*19.2,15.7},.4,0xc4c6b7,8);
                tube(new double[]{-39,side*19.2,12.9},new double[]{39,side*19.2,12.9},.25,0xc4c6b7,6);
            }
            partOffsetX=detailed?TUG_CABIN_FORWARD:0;
            for(int i=0;i<5;i++){double x=(detailed?-24:-23)+i*12,y=side*(detailed?14:15.6);vertical(x,y,32,4.7,.35,0xd1d0bd);if(detailed)vertical(x,y,32,.5,.55,0x747a72);}
            if(detailed)tube(new double[]{-24,side*14,34.3},new double[]{24,side*14,34.3},.25,0xd1d0bd,8);
            tube(new double[]{detailed?-24:-23,side*(detailed?14:15.6),36.7},new double[]{detailed?24:25,side*(detailed?14:15.6),36.7},.35,0xd1d0bd,8);
        }
        partOffsetX=detailed?TUG_CABIN_FORWARD:0;
        if(detailed)wheelhouseRoof();
        else {box(12,0,45,36,29,1.5,3.1,0x9b3725);box(12,0,46.5,34,27,.5,2.6,0xb94929);}
        partOffsetX=detailed?TUG_CABIN_FORWARD:0;
        vertical(-18,0,9.7,detailed?34.3:41.5,detailed?5.16:4.3,0x303638);vertical(-18,0,40,3.2,detailed?5.21:4.34,0xbe6c2d);vertical(-18,0,detailed?43.7:50.4,detailed?.6:1,detailed?5.58:4.65,0x343939);
        if(detailed)slantedStack();else vertical(-18,0,51.4,.25,3.7,0x10191b);
        partOffsetX=0;
        // Stern capstan, spool cheeks and drum.
        box(-37,0,9.7,11,13,2.5,1,0x9d7434);tube(new double[]{-37,-5,15},new double[]{-37,5,15},2.3,0x675749,20);
        for(int side:new int[]{-1,1})tube(new double[]{-37,side*5,15},new double[]{-37,side*5.6,15},3.2,0xc59235,20);
        partOffsetX=detailed?TUG_CABIN_FORWARD:0;
        vertical(7,0,47,17,.65,0x626450);tube(new double[]{7,-6,59},new double[]{7,6,59},.38,0x626450,8);
        vertical(17,5,47,13,.2,0x747a72);vertical(21,-5,47,9,.2,0x747a72);
        light("light.mast",7,0,64);
        partOffsetX=0;
        light("light.bow.port",38,-14,detailed?18:15);light("light.bow.starboard",38,14,detailed?18:15);light("light.stern",-42,0,detailed?19:16);
        partOffsetX=detailed?TUG_CABIN_FORWARD:0;light("light.roof.work",25,0,47.2);partOffsetX=0;
        for(int side:new int[]{-1,1}){if(detailed){
            box(49.6,side*10,1.5,5.2,7.2,12,1,0x2b3234);
            for(double z:new double[]{2.1,12.3})box(49.6,side*10,z,5.4,7.4,.55,.9,0x747a72);
        }else box(48,side*10,1.8,3.8,5.8,8.5,.6,0x2b3234);if(!detailed){vertical(39,side*7,9.7,2,1.1,0x50574f);tube(new double[]{37,side*7,11.7},new double[]{41,side*7,11.7},.6,0x50574f,8);}}
    }
}
