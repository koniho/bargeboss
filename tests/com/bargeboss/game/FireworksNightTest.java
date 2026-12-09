package com.bargeboss.game;
public final class FireworksNightTest {
    static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    static void fire(Game g,Body b){g.abilities.selected=b;float x=g.abilities.buttonX(g,0),y=g.abilities.buttonY(g);g.abilities.down(g,17,x,y);g.abilities.up(g,17,x,y);}
    public static void main(String[] args){run();}
    private static final class Capture implements Painter {
        int tint,calls;
        public void spriteTint(int a,int f,float x,float y,float w,float h,float r,float alpha,int color){tint=color;calls++;}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){}
        public void spriteBlend(int a,int f,int b,float x,float y,float w,float h,float r,float mix,float alpha){}
        public void rect(float x,float y,float w,float h,int c){}public void line(float x,float y,float xx,float yy,float w,int c){}
        public void circle(float x,float y,float r,int c){}public void poly(float[] xy,int c){}
    }
    static void run(){
        Game g=ReplayInput.montroseJob(Challenges.FIREWORKS_NIGHT);g.mode=Game.PLAY;g.dialogue.close(g);g.dialogue.clearQueue();g.montroseArrival.clear();
        FireworksNightJob f=(FireworksNightJob)g.job;
        for(int i=0;i<2;i++){Body b=f.barges[i];float x=b.x,y=b.y;MontroseHarbor.collide(b,null);check(Physics.length(b.x-x,b.y-y)<.01f,"lighthouse pickup hull clears shore and docks "+i);check(Physics.length(x-MontroseHarbor.inletBeaconX(0),y-MontroseHarbor.inletBeaconY(0))<230,"pickup is beside lighthouse");}
        check(!Physics.touching(f.barges[0],f.barges[1],5),"pickup hulls are separated");
        fire(g,f.barges[0]);check(g.abilities.launches==0,"cannot fire before the show");
        for(int i=0;i<2;i++){Body b=f.barges[i];b.x=FireworksNightJob.markX(i);b.y=FireworksNightJob.MARK_Y;f.step(g);check(f.stationed[i] && !f.towable(b),"each barge anchors at its own station");if(i==0)check(!f.showing,"one barge does not start show");}
        check(f.showing,"both barges start show");int score=g.score;
        fire(g,f.barges[0]);fire(g,f.barges[0]);fire(g,f.barges[1]);f.step(g);
        check(g.delivered==2 && g.score-score==2*FireworksNightJob.POINTS,"separate cooldowns, each accepted volley scores once");
        f.step(g);check(g.delivered==2 && !f.done(g),"no duplicate score or early completion");
        for(int i=0;i<100;i++)g.abilities.step(g);boolean lit=false;for(int t:g.abilities.burstLight.left)lit|=t>0;check(lit,"real detonation emits local lights");
        FireworkLight light=new FireworkLight();light.burst(0,0,100,0xffff3040);MooredBoatLight.Lights near=new MooredBoatLight.Lights();light.lights(near,0,0,0);check(near.count==1 && near.color[0]==0xffff3040,"receiver keeps exact burst color");
        Capture capture=new Capture();Painter wrapped=new SceneryOcclusion(new ViewportPainter(new OpacityPainter(capture,.8f),960,600));
        light.tint(wrapped,SpriteAtlas.SHORT_TUG,0,480,300,120,0,0,1);
        check(capture.calls==1 && capture.tint==0xffff3040,"colored sprite survives scene, viewport and opacity wrappers");
        MooredBoatLight.Lights far=new MooredBoatLight.Lights();light.lights(far,1000,0,0);check(far.count==0,"distant boats remain unlit");
        for(int i=0;i<FireworkLight.LIFE;i++)light.step();near.count=0;light.lights(near,0,0,0);check(near.count==0,"light fades and expires");
        while(f.showTicks<FireworksNightJob.SHOW_TICKS)f.step(g);check(f.done(g) && !f.failed(g),"show ends on timer, not volley quota");
        f.barges[0].abilityCooldown=0;fire(g,f.barges[0]);check(g.abilities.launches==2,"no firing after show");
        g.delivered=20;check(f.stars(g)==3,"stars reward volley count");
        g.abilities.burstLight.reset();SceneryLighting.begin(g);
        int ambient=0xff101010,albedo=0xff808080;
        int base=SceneryLighting.get(g).shade(ambient,albedo,518,0,0,0,0,1);
        g.abilities.burstLight.burst(250,0,120,0xffff0000);SceneryLighting.begin(g);
        int red=SceneryLighting.get(g).shade(ambient,albedo,518,0,0,0,0,1);
        check((red>>16&255)>(base>>16&255) && (red&65535)==(base&65535),"red burst reaches building roof two grid cells away without changing other channels");
        check(SceneryLighting.get(g).shade(ambient,albedo,518,0,0,0,0,-1)==ambient,"back-facing roof is not lit by overhead burst");
        for(int i=0;i<FireworkLight.LIFE;i++)g.abilities.burstLight.step();SceneryLighting.begin(g);
        check(SceneryLighting.get(g).shade(ambient,albedo,518,0,0,0,0,1)==base,"building light returns to baseline after fade");
        Capture building=new Capture();g.abilities.burstLight.burst(0,0,100,0xff28e7ff);
        SpotlightArt.draw(g,building,SpriteAtlas.FACTORY,0,0,0,400,200,180,140,1);
        check(building.calls==1 && building.tint==0xff28e7ff,"painted building receives burst color without the searchlight");
        System.out.println("Fireworks: two clear lighthouse pickups, independent firing, fixed show score and colored burst lights passed");
    }
}
