package com.bargeboss.game;
import java.nio.file.*;import java.nio.charset.StandardCharsets;import java.util.*;
/** Registration/factory boundary plus level-independent lift instances and rigid material UVs. */
public final class VehicleCatalogTest {
 private static int checks;private static void check(boolean v,String why){checks++;if(!v)throw new AssertionError(why);}
 public static void run(){
  Set<String> ids=new HashSet<String>(),providers=new HashSet<String>();for(VehicleCatalog.Entry e:VehicleCatalog.entries()){check(ids.add(e.id),"unique stable vehicle id");check(VehicleCatalog.get(e.id)==e,"catalog lookup is canonical");providers.add(e.provider);}
  check(ids.size()>=20,"catalog includes current construction, lifts, cranes, boats and parked scenery");VehicleCatalog.Entry[] copy=VehicleCatalog.entries();copy[0]=null;check(VehicleCatalog.get("dump-truck")!=null,"inventory cannot be mutated by callers");
  try{VehicleCatalog.get("unregistered");throw new AssertionError("unregistered vehicle accepted");}catch(IllegalArgumentException expected){checks++;}
  for(int kind=0;kind<4;kind++){EquipmentRig rig=VehicleCatalog.equipment(VehicleCatalog.construction(kind),31);for(EquipmentRig.Part p:rig.parts)check(p.groundRise==31,"catalog equipment accepts level surface height");}
  try{VehicleCatalog.equipment(VehicleCatalog.POLICE);throw new AssertionError("wrong factory accepted");}catch(IllegalArgumentException expected){checks++;}
  for(float heading:new float[]{0,.37f,1.57f,2.41f,3.14f,4.8f}){
   BoatLiftModel.Rig rig=VehicleCatalog.boatLift(321,-456,27,.9f,heading),other=VehicleCatalog.boatLift(321,-456,27,.9f,heading);
   check(rig!=other && rig.model==other.model,"definitions shared, mutable lift state independent");float[] start=rig.anchor(0,0,0);int fragments=rig.motion.fragmentCount();
   for(int tick=0;tick<=240;tick++){
    float phase=tick/240f;rig.update(phase);rig.move(tick*.2f,-tick*.1f);float[] a=rig.anchor(-26,24,0),b=rig.anchor(26,24,0),mid=rig.anchor(0,0,0);
    check(Math.abs(Physics.length(b[0]-a[0],b[1]-a[1])-52*.9f)<.001f,"rotated sling stays rigid");
    check(Math.abs(mid[0]-start[0]-tick*.2f)<.001f && Math.abs(mid[1]-start[1]+tick*.1f)<.001f,"two-axis travel follows placement");
    check(Math.abs(mid[2]-start[2]+64*.9f*phase)<.001f,"hoist height independent of level and heading");
    check(rig.motion.fragmentCount()==fragments,"no topology growth during hoist/travel");
   }
   check(other.offsetX==0 && other.offsetY==0 && other.amount==0,"second instance is unaffected");
  }
  sourceContract(providers);uvContract();System.out.println(checks+" catalog registration, factory boundary, independent lift and rigid texture assertions passed");
 }
 private static void sourceContract(Set<String> providers){
  Path root=Paths.get("core/com/bargeboss/game");try(DirectoryStream<Path> files=Files.newDirectoryStream(root,"*.java")){
   for(Path f:files){String name=f.getFileName().toString(),s=new String(Files.readAllBytes(f),StandardCharsets.UTF_8);
    if(name.equals("VehicleCatalog.java"))continue;
    for(String bypass:new String[]{"ConstructionModels.rig(","HarborBoatModel.get(","HarborBoatModel.prepare(","HarborCrane.cargo(","HarborCrane.build(","new BoatLiftModel(","new SweepBoomVehicleModel(","new SalvageSledVehicleModel("})check(!s.contains(bypass),name+" bypasses VehicleCatalog: "+bypass);
    String type=name.substring(0,name.length()-5);
    if(type.matches(".*(Vehicle|Boat|Truck|Lift).*Models?" ) || type.equals("ConstructionModels"))check(providers.contains(type),"vehicle model provider missing catalog registration: "+type);
   }
   String lift=new String(Files.readAllBytes(root.resolve("BoatLiftModel.java")),StandardCharsets.UTF_8);check(!lift.contains("Montrose") && !lift.contains("g.haulout"),"lift provider must not contain level/mission coupling");
  }catch(java.io.IOException e){throw new AssertionError(e);}
 }
 private static void uvContract(){
  ArticulatedModel.Builder b=new ArticulatedModel.Builder();int node=b.node("plate",-1,0,0,0,0,0);b.materialPolygon(node,0xffa09070,SurfaceMaterial.PAINTED_METAL,0,0,4,20,0,4,20,12,4,0,12,4);ArticulatedModel.Rigid model=b.build().rigid();Game g=new Game();Capture capture=new Capture();
  for(int i=0;i<32;i++){capture.uv=null;model.drawSolid(g,capture,100,-200,18,i*(float)Math.PI/16,.1f,0);check(capture.uv!=null,"solid rigid face keeps its material");float[] expected={0,0,20,0,20,12,0,12};for(int j=0;j<8;j++)check(Math.abs(capture.uv[j]-expected[j])<.0001f,"texture stays in local coordinates while turning/pitching");}
  capture.uv=null;model.drawSolidRange(g,capture,0,0,18,0,0,0,-5,5);check(capture.uv!=null,"depth-clipped material survives");for(float value:capture.uv)check(Float.isFinite(value) && value>=-.001f && value<=20.001f,"clipped UVs stay finite and inside source face");
 }
 private static final class Capture implements Painter {
  float[] uv;public void surfacePolygon(float[] xy,float[] uv,int mat,int c,float wet){check(mat==(SurfaceMaterial.PAINTED_METAL|SurfaceMaterial.LIT),"material is prelit once");this.uv=uv.clone();}
  public void poly(float[] a,int c){}public void rect(float x,float y,float w,float h,int c){}public void circle(float x,float y,float r,int c){}public void line(float x,float y,float xx,float yy,float w,int c){}public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float blend,float alpha){}
 }
 public static void main(String[] args){run();}
}
