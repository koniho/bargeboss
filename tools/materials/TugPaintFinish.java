package com.bargeboss.game;

/** Object-space surface wear. No view-dependent highlights or baked lamp glow. */
final class TugPaintFinish {
    private static double clamp(double v){return Math.max(0,Math.min(1,v));}
    private static int mix(int a,int b,double t){t=clamp(t);int out=0;for(int s:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((a>>s)&255)*(1-t)+((b>>s)&255)*t)<<s;return out;}
    private static double grain(double x,double y,double z){
        long n=(long)Math.floor(x)*73856093L^(long)Math.floor(y)*19349663L^(long)Math.floor(z)*83492791L;n=(n^(n>>>13))*1274126177L;return (n&65535)/65535.0;
    }
    private static double cloud(double x,double y){
        double ix=Math.floor(x),iy=Math.floor(y),u=x-ix,v=y-iy;u=u*u*(3-2*u);v=v*v*(3-2*v);
        double a=grain(ix,iy,0)*(1-u)+grain(ix+1,iy,0)*u,b=grain(ix,iy+1,0)*(1-u)+grain(ix+1,iy+1,0)*u;return a*(1-v)+b*v;
    }
    private static int scale(int color,double amount){int out=0;for(int s:new int[]{16,8,0})out|=BakeWatercraftMaterials.clamp(((color>>s)&255)*amount)<<s;return out;}
    private static double seam(double x,double spacing,double width){double r=x-Math.floor(x/spacing)*spacing;return 1-clamp(Math.min(r,spacing-r)/width);}
    static int apply(int source,int color,double x,double y,double z,double nx,double ny,double nz,double heightScale,WatercraftMesh.Anchor tire){
        // z is in the unscaled authoring datum; all marks follow the model, not the camera.
        double fine=grain(x*5,y*5,z*5),coarse=grain(x*.8,y*.8,z*.8);
        double streak=.5+.3*Math.sin(x*2.7+y*.71)+.2*Math.sin(x*5.3-y*1.83);
        boolean red=source==0x97402d||source==0x79392e;
        boolean cream=source==0xc6c6b4||source==0xcac9ba;
        boolean roof=source==0xb94929||source==0x9b3725;
        boolean hull=source==0x343b3e||source==0x693723;
        boolean stack=source==0x303638&&Math.abs(x+18-WatercraftModels.TUG_CABIN_FORWARD)<4.8&&Math.abs(y)<4.8&&z>30;
        if(source==0xffdd7d)return color;
        if(source==0x203641||source==0x263d43){
            double u=Math.abs(nx)>.7?y:x;
            color=mix(0x171f22,0x786348,.20+.18*(.5+.5*Math.sin(u*.85+z*.6)));
            return mix(color,0x9c9c83,.10*clamp(1-Math.abs(Math.sin(u*.53+z*.9))/.12));
        }
        if(source==0x71502e)return mix(color,0x392b23,.16+.15*clamp((z-14)/4));
        double u=Math.abs(nx)>.7?y:x,v=Math.abs(nz)>.7?y:z;
        double wash=cloud(u*1.8,v*1.8),broad=cloud(u*.15,v*.15);
        color=scale(color,.90+.16*wash+.03*broad);
        color=mix(color,0x1e2424,.07*fine+.035*coarse);
        if(red||cream||roof){
            double edge=roof?clamp((Math.max(Math.abs(x-12-WatercraftModels.TUG_CABIN_FORWARD)/15.5,Math.abs(y)/12.2)-.91)*11):cream?Math.max(clamp((33-z)*.7)*clamp((z-30)*2),clamp((24-z)*.7)):clamp((12-z)*.4);
            double grime=(.06+.13*streak)*(.3+.7*edge);
            color=mix(color,cream?0x716352:0x513e32,grime);
            double panel=seam(x+26,red?13:10,.12)*(Math.abs(nz)<.7?1:0);
            color=mix(color,cream?0x8f8979:0x632d25,panel*.3);
            double chip=clamp((coarse-.70)*4)*edge;
            color=mix(color,roof?0xeaaa62:cream?0xb2aa93:0xba7757,chip*.65);
            color=mix(color,0x4c4941,clamp((fine-.965)*25)*edge*.5);
            if(roof)color=mix(color,0xf6ad68,clamp((Math.max(Math.abs(x-12-WatercraftModels.TUG_CABIN_FORWARD)/15.5,Math.abs(y)/12.2)-.965)*25)*.35);
        }
        if(hull){
            color=mix(color,0x8a5b3e,.09*streak+.12*clamp((4-z)/4));
            color=mix(color,0x131d22,.35*seam(x+48,12,.16));
            double scuff=clamp((fine-.68)*2.1)*clamp((z-6.7)*.9);
            color=mix(color,0x94968b,scuff*.35);
            double bolt=seam(x+47,6,.23)*clamp(1-Math.abs(z-7.6)/.22);
            color=mix(color,0xa1a296,bolt*.65);
        }
        if(stack){
            color=mix(color,0x11191b,.22+.13*streak);
            color=mix(color,0x777b71,.13*seam(z-31,7,.16));
            color=mix(color,0x0d1517,.35*clamp((z-48)/5));
        }
        if(source==0x745040||source==0x9b9d89){
            color=mix(color,0x2b3030,.35);
            double joint=Math.max(seam(x+48,10,.16),seam(y+21,7,.13));
            color=mix(color,0x151e22,joint*.35);
            color=mix(color,0xc1ab7d,.12*coarse+.08*fine);
        }
        if(source==0x24292b&&tire!=null){
            double dx=x-tire.x,dz=z*heightScale-tire.z,r=Math.sqrt(dx*dx+dz*dz),a=Math.atan2(dz,dx);
            color=mix(color,0x131b1d,.25);
            double ring=Math.max(clamp(1-Math.abs(r-3.0)/.17),clamp(1-Math.abs(r-4.65)/.18));
            color=mix(color,0x929288,ring*.22);
            double tread=clamp((Math.cos(a*28+r*2)-.75)*4)*clamp((r-4.5)*2);
            color=mix(color,0x13191b,tread*.5);
            color=mix(color,0xa09a85,.12*fine*clamp((r-4)*.6));
        }
        if(source==0x2b3234){
            color=mix(color,0x0d191e,.28);
            color=mix(color,0x858b80,.25*seam(z, .65,.12));
            double side=Math.abs(Math.abs(y)-10);
            color=mix(color,0xb8ab8b,.32*clamp((side-2.6)*1.5));
        }
        if(source==0xc59235||source==0xc27c36||source==0xd6a24c||source==0xbe6c2d){
            color=mix(color,0x473b2c,.13*coarse+.08*fine);
            color=mix(color,0xf2c27e,.10*clamp((fine-.7)*3));
        }
        return color;
    }
}
