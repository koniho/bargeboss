package com.bargeboss.game;

/** Training's authored work orders. The job runner and equipment kits have no level checks. */
final class ConstructionYard {
    final NpcWorld world;final EquipmentRig[] rigs;final EquipmentRig.Part[] parts;
    final int[] order,degrees;final boolean[] edges;
    private static NpcPath approach(){return new NpcPath(NpcPath.line(32,80,32,56),new float[]{32,56,32,42.745f,42.745f,32,56,32},NpcPath.line(56,32,152,32),new float[]{152,32,165.255f,32,176,42.745f,176,56},NpcPath.line(176,56,176,152),new float[]{176,152,176,165.255f,165.255f,176,152,176},NpcPath.line(152,176,104,176));}
    private static NpcPath reverseBay(){return new NpcPath(NpcPath.line(104,176,160,176));}
    private static NpcPath leaveBay(){return new NpcPath(NpcPath.line(160,176,104,176));}
    private static NpcPath home(){return new NpcPath(NpcPath.line(104,176,56,176),new float[]{56,176,42.745f,176,32,165.255f,32,152},NpcPath.line(32,152,32,80));}
    private static NpcScript dump(int site){return new NpcScript(
        NpcScript.claim(site),NpcScript.signal(site*2),NpcScript.await(site*2+1),
        NpcScript.work("SECURE LOADED BED",45,0,0,0,1),NpcScript.release(site),
        NpcScript.drive("HAUL TO SPOIL BAY",approach(),23,false),NpcScript.waitFor("CHECK REVERSING BAY",60),
        NpcScript.drive("REVERSE INTO TIP BAY",reverseBay(),12,true),NpcScript.work("RAISE DUMP BED",150,1,0,0,1),
        NpcScript.work("DISCHARGE AGGREGATE",90,1,0,0,0),NpcScript.work("LOWER AND LATCH BED",150,0,0,0,0),
        NpcScript.drive("CLEAR TIP BAY",leaveBay(),17,false),NpcScript.drive("RETURN FOR NEXT LOAD",home(),20,false));}
    private static NpcScript excavator(int site){return new NpcScript(
        NpcScript.await(site*2),NpcScript.work("DIG AGGREGATE",150,0,0,1,0),
        NpcScript.work("LIFT LOADED BUCKET",120,1,0,1,1),NpcScript.work("SLEW TO WAITING TRUCK",180,1,1,1,1),
        NpcScript.work("EMPTY BUCKET INTO BED",120,1,1,0,0),
        NpcScript.work("SLEW CLEAR OF TRUCK",180,1,0,0,0),NpcScript.signal(site*2+1),NpcScript.work("PARK BOOM CLEAR OF HAUL ROAD",120,1,0,0,0));}
    private static NpcScript loader(){return new NpcScript(
        NpcScript.work("SCOOP STOCKPILE",120,0,0,1,1),NpcScript.work("LIFT TO TRAVEL HEIGHT",100,.8f,0,1,1),
        NpcScript.drive("CARRY TO HOPPER",approach(),18,false),NpcScript.work("RAISE OVER HOPPER",160,1,0,1,1),
        NpcScript.work("FEED HOPPER",120,1,0,0,0),NpcScript.work("LOWER EMPTY BUCKET",140,.8f,0,0,0),
        NpcScript.drive("REVERSE CLEAR AND RETURN TO STOCKPILE",approach().reversed(),16,true),NpcScript.work("SET BUCKET FOR DIG",90,0,0,0,0));}
    private static NpcScript tanker(){return new NpcScript(
        NpcScript.waitFor("DISPATCH CHECK",120),NpcScript.drive("DRIVE TO SERVICE TERMINAL",approach(),20,false),
        NpcScript.waitFor("SECURE PARKING BRAKE",90),NpcScript.work("CONNECT DELIVERY HOSE",120,1,0,0,0),
        NpcScript.waitFor("TRANSFER TO FACTORY TANK",720),NpcScript.work("STOW HOSE AND CHECK VALVES",120,0,0,0,0),
        NpcScript.drive("RETURN TO DISPATCH",home(),20,false));}
    ConstructionYard(){
        java.util.ArrayList<NpcWorld.Actor> actors=new java.util.ArrayList<NpcWorld.Actor>();
        for(int i=0;i<ConstructionSites.PLOTS.length;i++){float[] p=ConstructionSites.PLOTS[i];
            if(i<2){actors.add(new NpcWorld.Actor(actors.size(),VehicleCatalog.DUMP.variant,p[0],p[1],32,80,-(float)StrictMath.PI/2,dump(i)));actors.add(new NpcWorld.Actor(actors.size(),VehicleCatalog.EXCAVATOR.variant,p[0],p[1],82,80,0,excavator(i)));}
            else actors.add(new NpcWorld.Actor(actors.size(),i==2?VehicleCatalog.LOADER.variant:VehicleCatalog.TANKER.variant,p[0],p[1],32,80,-(float)StrictMath.PI/2,i==2?loader():tanker()));
        }
        world=new NpcWorld(actors.toArray(new NpcWorld.Actor[actors.size()]));rigs=new EquipmentRig[world.actors.length];
        java.util.ArrayList<EquipmentRig.Part> all=new java.util.ArrayList<EquipmentRig.Part>();
        for(int i=0;i<rigs.length;i++){rigs[i]=VehicleCatalog.equipment(VehicleCatalog.construction(world.actors[i].kind));for(EquipmentRig.Part p:rigs[i].parts)all.add(p);}
        for(int site=0;site<ConstructionSites.PLOTS.length;site++){
            float[] at=ConstructionSites.PLOTS[site];
            if(site==2){addProp(all,18,at[0]+55,at[1]+176);}
            else if(site==3)addProp(all,19,at[0]+132,at[1]+144);
            else addProp(all,20,at[0]+148,at[1]+80);
        }
        parts=all.toArray(new EquipmentRig.Part[all.size()]);order=new int[parts.length];degrees=new int[parts.length];edges=new boolean[parts.length*parts.length];update();
    }
    private static void addProp(java.util.ArrayList<EquipmentRig.Part> all,int kind,float x,float y){EquipmentRig.Part part=new EquipmentRig.Part(ConstructionModels.prop(kind));part.set(x,y,0,0,0);all.add(part);}
    void step(){world.step();update();}
    private void update(){for(int i=0;i<rigs.length;i++)ConstructionModels.pose(rigs[i],world.actors[i]);EquipmentRig.sort(parts,order,degrees,edges);}
    void lights(Game g,SceneryLighting out){
        for(int i=0;i<rigs.length;i++){
            EquipmentRig.Part cab=rigs[i].parts[1];NpcWorld.Actor a=world.actors[i];
            float x=a.kind==VehicleCatalog.EXCAVATOR.variant?0:a.kind==VehicleCatalog.LOADER.variant?-5:15;
            float y=a.kind==VehicleCatalog.EXCAVATOR.variant?-6:0,z=a.kind==VehicleCatalog.EXCAVATOR.variant?25:a.kind==VehicleCatalog.LOADER.variant?26:33;
            out.add(cab.pointX(x,y,z),cab.pointY(x,y,z),GroundArt.LAND_RISE/ArticulatedModel.Z_SCALE+cab.pointZ(x,y,z),65,.20f+.12f*(float)StrictMath.sin(world.ticks*.13+i*2.1),0xffffb653);
        }
    }
    private static void patch(Game g,Painter p,float x,float y,float w,float h,int color){
        RiverCamera c=g.layout.camera;float rise=GroundArt.LAND_RISE*c.scale;
        p.poly(new float[]{c.screenX(x,y),c.screenY(x,y)-rise,c.screenX(x+w,y),c.screenY(x+w,y)-rise,c.screenX(x+w,y+h),c.screenY(x+w,y+h)-rise,c.screenX(x,y+h),c.screenY(x,y+h)-rise},SceneryLighting.face(g,color,-1,x+w/2,y+h/2,GroundArt.LAND_RISE/ArticulatedModel.Z_SCALE,0,0,1));
    }
    void ground(Game g,Painter p){
        for(int i=0;i<ConstructionSites.PLOTS.length;i++){
            float[] site=ConstructionSites.PLOTS[i];float x=site[0],y=site[1];RiverCamera c=g.layout.camera;
            float sx=c.screenX(x+96,y+96),sy=c.screenY(x+96,y+96);
            if(sx+250*c.scale<0 || sx-250*c.scale>g.layout.width || sy+200*c.scale<0 || sy-200*c.scale>g.layout.height)continue;
            patch(g,p,x+3,y+3,186,186,0xff454a43);
            // Worn aggregate apron, broken safety lines and a marked reversing bay.
            for(int j=0;j<12;j++){int seed=j*73+i*31;patch(g,p,x+9+seed%168,y+8+(seed*7)%168,4+seed%9,2,0xff52554a);}
            for(int j=0;j<6;j++){patch(g,p,x+14+j*26,y+16,12,1,0xff9a9068);patch(g,p,x+14+j*26,y+188,12,1,0xff9a9068);}
            patch(g,p,x+24,y+65,1,48,0xffbaaa79);patch(g,p,x+44,y+65,1,48,0xffbaaa79);
            if(i<2){patch(g,p,x+128,y+70,34,30,0xff777264);patch(g,p,x+175,y+161,14,27,0xff676358);}
            else if(i==2){patch(g,p,x+23,y+16,18,25,0xff827b62);patch(g,p,x+55,y+162,26,26,0xff525c59);}
            else {patch(g,p,x+72,y+146,40,8,0xff53645e);patch(g,p,x+24,y+65,20,1,0xffbaaa79);}
        }
        // Tight contact shadows stay on each reserved dry plot.
        for(NpcWorld.Actor a:world.actors){RiverCamera c=g.layout.camera;float co=(float)StrictMath.cos(a.yaw),si=(float)StrictMath.sin(a.yaw);float[] xy=new float[16];
            for(int j=0;j<8;j++){double t=j*StrictMath.PI/4;float x=27*(float)StrictMath.cos(t),y=12*(float)StrictMath.sin(t),xx=a.x+co*x-si*y,yy=a.y+si*x+co*y;xy[j*2]=c.screenX(xx,yy);xy[j*2+1]=c.screenY(xx,yy)-GroundArt.LAND_RISE*c.scale;}p.poly(xy,0x50202a2b);
        }
    }
    private void beacon(Game g,Painter p,int id,float lo,float hi){
        NpcWorld.Actor a=world.actors[id];EquipmentRig.Part cab=rigs[id].parts[1];
        float lx=a.kind==VehicleCatalog.EXCAVATOR.variant?0:a.kind==VehicleCatalog.LOADER.variant?-5:15;
        float ly=a.kind==VehicleCatalog.EXCAVATOR.variant?-6:0,lz=a.kind==VehicleCatalog.EXCAVATOR.variant?25:a.kind==VehicleCatalog.LOADER.variant?26:33;
        float x=cab.pointX(lx,ly,lz),y=cab.pointY(lx,ly,lz),z=cab.pointZ(lx,ly,lz);if(y-x<lo || y-x>=hi)return;
        RiverCamera c=g.layout.camera;float sx=c.screenX(x,y),sy=c.screenY(x,y)-(GroundArt.LAND_RISE+z*ArticulatedModel.Z_SCALE)*c.scale;
        float pulse=.5f+.5f*(float)StrictMath.sin(world.ticks*.13+id*2.1);
        SceneryEffects.compactGlow(p,sx,sy,1.4f*c.scale,0xffffaf45,.35f+.45f*pulse,world.ticks,id);p.circle(sx,sy,.8f*c.scale,0xffffd486);
    }
    private void hose(Game g,Painter p,float lo,float hi){
        for(NpcWorld.Actor a:world.actors)if(a.kind==VehicleCatalog.TANKER.variant && a.pose[0]>0){
            RiverCamera c=g.layout.camera;float startX=a.x+24,startY=a.y-10,ex=a.originX+132,ey=a.originY+154;
            for(int i=0;i<12;i++){
                float t=i/12f*a.pose[0],u=(i+1)/12f*a.pose[0];
                float x=startX+(ex-startX)*t+8*(float)StrictMath.sin(t*StrictMath.PI),y=startY+(ey-startY)*t;
                float xx=startX+(ex-startX)*u+8*(float)StrictMath.sin(u*StrictMath.PI),yy=startY+(ey-startY)*u;
                float d=y-x,dd=yy-xx;if(Math.max(d,dd)<lo || Math.min(d,dd)>=hi)continue;
                float low=0,high=1;if(d!=dd){float aa=(lo-d)/(dd-d),bb=(hi-d)/(dd-d);low=Math.max(0,Math.min(aa,bb));high=Math.min(1,Math.max(aa,bb));}if(high<=low)continue;
                float ax=x+(xx-x)*low,ay=y+(yy-y)*low,bx=x+(xx-x)*high,by=y+(yy-y)*high;
                float h=(GroundArt.LAND_RISE+3)*c.scale;p.line(c.screenX(ax,ay),c.screenY(ax,ay)-h,c.screenX(bx,by),c.screenY(bx,by)-h,2*c.scale,0xff596563);
            }
        }
    }
    void drawRange(Game g,Painter p,float lo,float hi){
        hose(g,p,lo,hi);
        RiverCamera c=g.layout.camera;
        for(int id:order){EquipmentRig.Part part=parts[id];if(!part.visible || part.maxDepth<lo || part.minDepth>=hi)continue;
            float sx=c.screenX(part.cx,part.cy),sy=c.screenY(part.cx,part.cy)-(GroundArt.LAND_RISE+part.cz*ArticulatedModel.Z_SCALE)*c.scale;
            float pad=100*c.scale;if(sx+pad<0 || sx-pad>g.layout.width || sy+pad<0 || sy-pad>g.layout.height)continue;
            part.draw(g,p,lo,hi);
            for(int actor=0;actor<rigs.length;actor++)if(part==rigs[actor].parts[1])beacon(g,p,actor,lo,hi);

        }
    }
}
