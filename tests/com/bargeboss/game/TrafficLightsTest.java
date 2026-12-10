package com.bargeboss.game;

/** NPC watercraft show running lights only when underway at dusk or night, and an anchor lamp when stopped. */
public final class TrafficLightsTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static Body craft(Game g){Body b=g.harborTraffic.craft[0].body;check(b.traffic && b.active,"Montrose traffic craft is an active NPC");return b;}
    public static void run(){
        int P=VesselNavigationLights.PORT,S=VesselNavigationLights.STARBOARD,T=VesselNavigationLights.STERN,A=VesselNavigationLights.ANCHOR;
        for(int id:new int[]{Challenges.HAULOUT,Challenges.SWIMMER_RESCUE}){
            Game g=ReplayInput.montroseJob(id);Body b=craft(g);
            b.vx=20;b.vy=0;
            check(VesselNavigationLights.emitting(g,b,P) && VesselNavigationLights.emitting(g,b,S) && VesselNavigationLights.emitting(g,b,T) && !VesselNavigationLights.emitting(g,b,A),
                    Challenges.title(id)+": underway NPC shows sidelights and stern light");
            check(VesselNavigationLights.energy(g,b,false,P)+VesselNavigationLights.energy(g,b,false,S)+VesselNavigationLights.energy(g,b,false,T)>0,
                    Challenges.title(id)+": running lights are visible from the camera");
            b.vx=b.vy=0;
            check(!VesselNavigationLights.emitting(g,b,P) && VesselNavigationLights.emitting(g,b,A),Challenges.title(id)+": stopped NPC shows only its anchor lamp");
        }
        Game day=new Game();day.changeLighting(LightingProfile.DAYLIGHT.id);
        check(VesselNavigationLights.darkness(day)<VesselNavigationLights.TRAFFIC_DARK,"Daylight preset is not dark");
        Body b=new Body(day.nextId++,-1,300,300,0,false,true);b.traffic=true;b.vx=20;
        for(int f=0;f<=A;f++)check(!VesselNavigationLights.emitting(day,b,f),"NPC craft show no lights by day");
        System.out.println("NPC running lights at dusk and night passed");
    }
    public static void main(String[] args){run();}
}
