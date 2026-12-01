package com.bargeboss.game;

/** Fixed-step job runner. Each level owns its actors, mailboxes and work-bay reservations. */
public final class NpcWorld {
    public static final class Actor {
        public final int id,kind;public final float originX,originY;
        final NpcScript script;public final float[] pose=new float[4];private final float[] start=new float[4],sample=new float[3];
        public float x,y,yaw,speed;public int cycles,step,ticks;private float distance;private boolean entered;
        public String task="READY";
        public Actor(int id,int kind,float ox,float oy,float x,float y,float yaw,NpcScript script){this.id=id;this.kind=kind;originX=ox;originY=oy;this.x=ox+x;this.y=oy+y;this.yaw=yaw;this.script=script;}
        private void next(){if(++step==script.steps.length){step=0;cycles++;}ticks=0;distance=0;entered=false;}
    }
    public final Actor[] actors;
    private final int[] mail=new int[64],owner=new int[64];
    public int ticks;
    public NpcWorld(Actor... actors){this.actors=actors.clone();java.util.Arrays.fill(owner,-1);
        for(int i=0;i<actors.length;i++)for(int j=0;j<i;j++)if(actors[i].id==actors[j].id)throw new IllegalArgumentException("Duplicate NPC identity");}
    public int owner(int resource){return owner[resource];}
    public void step(){ticks++;for(Actor a:actors)step(a);}
    private void step(Actor a){
        a.speed=0;
        for(int budget=0;budget<16;budget++){
            NpcScript.Step s=a.script.steps[a.step];a.task=s.task;
            if(s.op==NpcScript.SIGNAL){mail[s.key]=Math.min(actors.length,mail[s.key]+1);a.next();continue;}
            if(s.op==NpcScript.AWAIT){if(mail[s.key]==0)return;mail[s.key]--;a.next();continue;}
            if(s.op==NpcScript.CLAIM){if(owner[s.key]>=0 && owner[s.key]!=a.id)return;owner[s.key]=a.id;a.next();continue;}
            if(s.op==NpcScript.RELEASE){if(owner[s.key]!=a.id)throw new IllegalStateException("NPC released another actor's bay");owner[s.key]=-1;a.next();continue;}
            if(!a.entered){System.arraycopy(a.pose,0,a.start,0,4);a.entered=true;
                if(s.op==NpcScript.DRIVE){s.path.sample(0,a.sample);if(Physics.length(a.x-a.originX-a.sample[0],a.y-a.originY-a.sample[1])>.02f)throw new IllegalStateException("NPC route teleports at "+a.task);}}
            a.ticks++;
            if(s.op==NpcScript.DRIVE){
                // Smooth acceleration and braking, with a small final approach speed.
                float target=Math.min(s.speed,(float)StrictMath.sqrt(2*18*Math.max(0,s.path.length-a.distance)));
                float v=Math.min(target,18*a.ticks/60f);float delta=Math.min(s.path.length-a.distance,Math.max(.4f,v)/60);
                a.distance+=delta;s.path.sample(a.distance,a.sample);a.x=a.originX+a.sample[0];a.y=a.originY+a.sample[1];
                a.yaw=a.sample[2]+(s.reverse?(float)StrictMath.PI:0);a.speed=s.reverse?-delta*60:delta*60;
                if(a.distance>=s.path.length-.0001f)a.next();return;
            }
            if(s.op==NpcScript.POSE){float t=Math.min(1,a.ticks/(float)s.duration);t=t*t*(3-2*t);for(int i=0;i<4;i++)a.pose[i]=a.start[i]+(s.pose[i]-a.start[i])*t;}
            if(a.ticks>=s.duration)a.next();return;
        }
        throw new IllegalStateException("NPC instantaneous loop exhausted its instruction budget");
    }
}
