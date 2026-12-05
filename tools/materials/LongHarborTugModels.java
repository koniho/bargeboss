package com.bargeboss.game;

/** Offline source model: long working tug with open aft deck and forward bridge. */
public final class LongHarborTugModels {
    public static final double LENGTH=145,BEAM=40,SPAN=LENGTH/.78,WORLD_SCALE=.55;
    static final int HULL=0x164a86,INNER=0x2367a0,DECK=0x386683,WHITE=0xd9d8ca,RED=0xa63e32,RUBBER=0x24292b,GLASS=0x203641,METAL=0x848b80,GOLD=0xc59235,LAMP=0xffdd7d;
    private final WatercraftMesh mesh=new WatercraftMesh();
    private void face(int color,double[]... p){mesh.face(p,color);}
    private void anchor(String id,String kind,double x,double y,double z,double nx,double ny,double nz,double radius){double n=Math.sqrt(nx*nx+ny*ny+nz*nz);mesh.anchor(id,kind,x,y,z,nx/n,ny/n,nz/n,radius);}
    private static double[][] rect(double x,double y,double l,double w,double r){double[][] p={{-l/2+r,-w/2},{l/2-r,-w/2},{l/2,-w/2+r},{l/2,w/2-r},{l/2-r,w/2},{-l/2+r,w/2},{-l/2,w/2-r},{-l/2,-w/2+r}};for(double[] q:p){q[0]+=x;q[1]+=y;}return p;}
    private void prism(double[][] outline,double z,double top,int c){double[][] roof=new double[outline.length][3];for(int i=0;i<outline.length;i++){int j=(i+1)%outline.length;double[] a=outline[i],b=outline[j];roof[i]=new double[]{a[0],a[1],top};face(c,new double[]{a[0],a[1],z},new double[]{b[0],b[1],z},new double[]{b[0],b[1],top},roof[i]);}face(c,roof);}
    private void box(double x,double y,double z,double l,double w,double h,double r,int c){prism(rect(x,y,l,w,r),z,z+h,c);}
    private void tube(double[] a,double[] b,double r,int c,int sides){double dx=b[0]-a[0],dy=b[1]-a[1],dz=b[2]-a[2],len=Math.sqrt(dx*dx+dy*dy+dz*dz);dx/=len;dy/=len;dz/=len;double ux=0,uy=dz,uz=-dy;if(Math.abs(dx)>.9){ux=-dz;uy=0;uz=dx;}double ul=Math.sqrt(ux*ux+uy*uy+uz*uz);ux/=ul;uy/=ul;uz/=ul;double vx=dy*uz-dz*uy,vy=dz*ux-dx*uz,vz=dx*uy-dy*ux;double[][] first=new double[sides][3],last=new double[sides][3];for(int i=0;i<sides;i++){double angle=i*2*Math.PI/sides,co=Math.cos(angle)*r,si=Math.sin(angle)*r;first[i]=new double[]{a[0]+ux*co+vx*si,a[1]+uy*co+vy*si,a[2]+uz*co+vz*si};last[i]=new double[]{b[0]+ux*co+vx*si,b[1]+uy*co+vy*si,b[2]+uz*co+vz*si};}for(int i=0;i<sides;i++)face(c,first[i],first[(i+1)%sides],last[(i+1)%sides],last[i]);face(c,last);}
    private void vertical(double x,double y,double z,double h,double r,int c){tube(new double[]{x,y,z},new double[]{x,y,z+h},r,c,16);}
    private static double sheer(double x){double t=Math.max(0,Math.min(1,(x+5)/65));return 8.5+8*t*t;}
    private static double width(double x){double t=x< -50?(x+50)/22.5:x>43?(x-43)/29.5:0;return 20*Math.sqrt(Math.max(.02,1-t*t));}
    private void hull(){
        double[][] outline=new double[80][2];for(int i=0;i<80;i++){double a=i*Math.PI/40,c=Math.cos(a);outline[i]=new double[]{c<0?-50+22.5*c:43+29.5*c,20*Math.sin(a)};}
        double[] scales={.86,.93,.976,1,.997,.982};double[] levels={-2,0,3,6,9,13};
        for(int k=0;k<5;k++)for(int i=0;i<80;i++){int j=(i+1)%80;double[] a=outline[i],b=outline[j];double za=levels[k]+(k>=2?Math.max(0,sheer(a[0])-8.5)*k/5:0),zb=levels[k]+(k>=2?Math.max(0,sheer(b[0])-8.5)*k/5:0),ta=levels[k+1]+Math.max(0,sheer(a[0])-8.5)*(k+1)/5,tb=levels[k+1]+Math.max(0,sheer(b[0])-8.5)*(k+1)/5;
            face(k==0?0x733e31:HULL,new double[]{a[0]*scales[k],a[1]*scales[k],za},new double[]{b[0]*scales[k],b[1]*scales[k],zb},new double[]{b[0]*scales[k+1],b[1]*scales[k+1],tb},new double[]{a[0]*scales[k+1],a[1]*scales[k+1],ta});}
        double[][] deck=new double[80][3];for(int i=0;i<80;i++){int j=(i+1)%80;double[] a=outline[i],b=outline[j];double za=sheer(a[0]),zb=sheer(b[0]);deck[i]=new double[]{a[0]*.95,a[1]*.95,za};
            face(INNER,new double[]{a[0]*.95,a[1]*.95,za},new double[]{b[0]*.95,b[1]*.95,zb},new double[]{b[0]*.95,b[1]*.95,zb+4.5},new double[]{a[0]*.95,a[1]*.95,za+4.5});
            face(METAL,new double[]{a[0]*.95,a[1]*.95,za+4.5},new double[]{b[0]*.95,b[1]*.95,zb+4.5},new double[]{b[0]*.982,b[1]*.982,zb+4.5},new double[]{a[0]*.982,a[1]*.982,za+4.5});
            tube(new double[]{a[0],a[1],za-1},new double[]{b[0],b[1],zb-1},.8,RUBBER,8);
        }
        // Deck strips keep the forward sheer actual geometry instead of a nonplanar polygon fan.
        for(double x=-68.8;x<68.8;x+=3){double nx=Math.min(68.8,x+3),wa=width(x/.95)*.95,wb=width(nx/.95)*.95;face(DECK,new double[]{x,-wa,sheer(x)},new double[]{nx,-wb,sheer(nx)},new double[]{nx,wb,sheer(nx)},new double[]{x,wa,sheer(x)});}
        for(int side:new int[]{-1,1})for(double x=-62;x<58;x+=12){double y=side*(width(x)*.94),z=sheer(x);box(x,y,z,.8,1.3,4.6,.1,HULL);}
    }
    private void bollard(String id,double x,double y){double z=sheer(x);box(x,y,z,4,3,.5,.3,HULL);vertical(x,y,z+.5,3,.95,METAL);vertical(x,y,z+3.4,.35,1.25,GOLD);tube(new double[]{x-1.9,y,z+2.6},new double[]{x+1.9,y,z+2.6},.45,METAL,8);anchor(id,"mooring",x,y,z+3,0,0,1,1.4);}
    private void lamp(String id,double x,double y,double z,int color){vertical(x,y,z-1.4,1.4,.35,HULL);vertical(x,y,z,1.5,.8,color);vertical(x,y,z+1.5,.25,1,METAL);anchor(id,"light",x,y,z+.75,0,0,1,.8);}
    private void fender(String id,double x,int side,double major){double y=side*(width(x)+1.25),z=sheer(x)-3;anchor(id,"tire",x,y,z,0,side,0,major+1.15);anchor("contact."+id,"contact",x,y+side*1.15,z,0,side,0,1.15);
        for(int i=0;i<32;i++)for(int j=0;j<12;j++){double[][] p=new double[4][3];int[][] ij={{i,j},{i+1,j},{i+1,j+1},{i,j+1}};for(int k=0;k<4;k++){double a=ij[k][0]*Math.PI/16,b=ij[k][1]*Math.PI/6;p[k]=new double[]{x+(major+1.15*Math.cos(b))*Math.cos(a),y+1.15*Math.sin(b),z+(major+1.15*Math.cos(b))*Math.sin(a)};}face(RUBBER,p);}
        tube(new double[]{x,y,z+major},new double[]{x,side*width(x)*.98,sheer(x)+4.5},.2,0x8a7660,8);
    }
    private void rail(double[] a,double[] b){tube(a,b,.27,WHITE,8);}
    private void house(){
        // Lower forward deckhouse with walk-around deck; aft half of the hull stays open.
        box(20,0,11,56,30,13,3,WHITE);box(20,0,24,59,33,1.3,3,HULL);
        box(23,0,25.3,42,27,6.2,2,WHITE);box(23,0,31.5,45,30,1.1,2,METAL);
        // Bridge tapers inward at its lower sill, including the glass surfaces.
        double[][] lo=rect(28,0,29,23,3),hi=rect(28,0,34,27,3.5);
        for(int i=0;i<8;i++){int j=(i+1)%8;face(WHITE,new double[]{lo[i][0],lo[i][1],32.6},new double[]{lo[j][0],lo[j][1],32.6},new double[]{hi[j][0],hi[j][1],45},new double[]{hi[i][0],hi[i][1],45});}
        box(28,0,45,38,31,1.2,4,WHITE);box(28,0,46.2,35.5,28.5,.3,3.5,0xb4b9ac);
        for(int side:new int[]{-1,1}){
            for(int i=0;i<5;i++)window(16.2+i*5.8,side,0,38.9,4.7,8.3);
            for(int i=0;i<3;i++){window(side>0?45:11,-7+i*7,1,38.9,5.6,8.3);}
            for(int i=0;i<6;i++){double x=-1+i*8;box(x,side*15.15,17.2,3.1,.2,3.4,.3,GLASS);}
            box(1,side*15.25,12,4,.25,8,.3,0xc7c7b9);box(1,side*15.5,16.5,2.3,.18,2.4,.2,GLASS);
            for(int i=0;i<5;i++)box(-4,side*15.5,17+i*.65,2,.15,.22,.03,HULL);
            for(double x=-5;x<=47;x+=8){vertical(x,side*16,25.3,4.5,.22,WHITE);}
            rail(new double[]{-5,side*16,29.8},new double[]{47,side*16,29.8});rail(new double[]{-5,side*16,27.7},new double[]{47,side*16,27.7});
            for(double x=2;x<=44;x+=7)vertical(x,side*14.6,32.6,3.4,.2,WHITE);
            rail(new double[]{2,side*14.6,36},new double[]{44,side*14.6,36});
            // Red firefighting risers turn forward toward the bow.
            tube(new double[]{7,side*16.8,13},new double[]{7,side*16.8,24.5},.55,RED,12);tube(new double[]{7,side*16.8,24.5},new double[]{14,side*16.8,26.5},.55,RED,12);
            lamp("light.bridge."+(side<0?"port":"starboard"),42,side*14.2,33.7,LAMP);
            lamp("light.navigation."+(side<0?"port":"starboard"),44,side*14.5,29.8,side<0?0xe95140:0x5bc49a);
            // Paired raked exhausts behind bridge, each with its own actual outlet.
            double[] start={3,side*10,26},end={-3,side*10,48};tube(start,end,1.9,HULL,24);tube(new double[]{-2.5,side*10,46.2},end,2.2,METAL,24);tube(new double[]{-3.05,side*10,48.02},new double[]{-3.1,side*10,48.2},1.45,0x111b21,24);anchor("stack."+(side<0?"port":"starboard"),"smokestack",-3.1,side*10,48.2,-6,0,22,1.45);
            // Stern deck safety rail outside machinery, preserving the working area.
            for(double x=-62;x< -9;x+=9)vertical(x,side*18,13,3.4,.23,WHITE);
            rail(new double[]{-62,side*18,16.4},new double[]{-9,side*18,16.4});
        }
        for(int j=0;j<6;j++)box(-11,-10,9+j*2.2,4,5,.7,.2,METAL);
        for(int side:new int[]{-1,1})rail(new double[]{-13,-10+side*3,10},new double[]{-1,-10+side*3,27});
        // Tall reference mast, crossbars and stays; height remains inside the encoded range.
        tube(new double[]{24,0,46.5},new double[]{21,0,73},.85,HULL,12);
        for(double z:new double[]{53,61,68})rail(new double[]{22,-6,z},new double[]{22,6,z});
        tube(new double[]{10,-8,46.5},new double[]{21,0,65},.22,HULL,8);tube(new double[]{10,8,46.5},new double[]{21,0,65},.22,HULL,8);
        lamp("light.mast",21,0,73,LAMP);vertical(34,-5,46.5,4,.55,METAL);vertical(34,-5,50.5,1.5,2.7,WHITE);
        vertical(31,7,46.5,4.5,.45,METAL);box(31,7,51,8,1,.7,.3,WHITE);
        box(27,0,46.5,7,6,.35,.7,METAL);
        for(int side:new int[]{-1,1}){box(18,side*8,46.5,4,3,1.2,.4,WHITE);for(int i=0;i<4;i++)box(18,side*8-1+i*.65,47.7,3,.18,.12,.02,HULL);}
        vertical(39,6,46.5,12,.15,WHITE);vertical(37,-8,46.5,9,.15,WHITE);
        tube(new double[]{35,0,47},new double[]{36.2,0,48.8},1.2,HULL,16);tube(new double[]{36.3,0,48.8},new double[]{36.6,0,48.8},1,LAMP,20);anchor("light.roof.work","light",36.6,0,48.8,1,0,0,1);
    }
    private void window(double a,double b,int axis,double z,double w,double h){
        for(int layer=0;layer<2;layer++){double[][] p=rect(0,0,w+(layer==0?.6:0),h+(layer==0?.6:0),.45);double[][] v=new double[8][3];for(int i=0;i<8;i++){double zz=z+p[i][1],t=(zz-32.6)/12.4;if(axis==0){double half=11.5+2*t;v[i]=new double[]{a+p[i][0],b*(half+.12+layer*.1),zz};}else{double xx=a>28?42.5+2.5*t:13.5-2.5*t;v[i]=new double[]{xx+Math.signum(a-28)*(.12+layer*.1),b+p[i][0],zz};}}face(layer==0?0x151f26:GLASS,v);}
    }
    private void equipment(){
        box(-31,0,9,14,13,2,1,HULL);tube(new double[]{-31,-5.2,14},new double[]{-31,5.2,14},3.4,0x8f8979,24);
        for(int side:new int[]{-1,1}){tube(new double[]{-31,side*5.2,14},new double[]{-31,side*6,14},4.3,GOLD,24);box(-31,side*6,10,5,1.5,4,.5,HULL);}
        for(int j=0;j<9;j++)for(int i=0;i<24;i++){double a=i*Math.PI/12,b=(i+1)*Math.PI/12,y=-4.6+j*1.15;tube(new double[]{-31+3.5*Math.cos(a),y,14+3.5*Math.sin(a)},new double[]{-31+3.5*Math.cos(b),y,14+3.5*Math.sin(b)},.18,0xa3977c,6);}
        box(-48,6,8.6,8,5,.45,.5,METAL);box(-50,-9,8.6,6,5,3,.4,WHITE);
        box(58,0,sheer(58),9,10,3.4,1,WHITE);vertical(58,0,sheer(58)+3.4,2,2.5,GOLD);
        for(int side:new int[]{-1,1}){
            bollard("mooring."+(side<0?"port":"starboard")+".stern",-62,side*10);bollard("mooring."+(side<0?"port":"starboard")+".mid",-14,side*14);bollard("mooring."+(side<0?"port":"starboard")+".bow",57,side*11);
            int i=0;for(double x:new double[]{-61,-45,-28,-10,12,32,49,61})fender("tire."+(side<0?"port":"starboard")+"."+(i++),x,side,x>40?3.9:3.1);
            lamp("light.aft.work."+(side<0?"port":"starboard"),-8,side*14,27,LAMP);
        }
        anchor("tow.stern","tow",-59,0,12,-1,0,0,2.2);tube(new double[]{-59,-5,10},new double[]{-59,5,10},1.1,HULL,16);
        for(int i=-5;i<5;i++){double a=i*Math.PI/20,b=(i+1)*Math.PI/20;double[] p={43+30*Math.cos(a),20.5*Math.sin(a),17},q={43+30*Math.cos(b),20.5*Math.sin(b),17};tube(p,q,2.3,RUBBER,12);tube(new double[]{p[0],p[1],13},new double[]{q[0],q[1],13},1.8,RUBBER,12);}
        anchor("contact.bow","contact",75.3,0,17,1,0,0,2.3);
    }
    public static WatercraftMesh build(){LongHarborTugModels m=new LongHarborTugModels();m.hull();m.house();m.equipment();return m.mesh;}
}
