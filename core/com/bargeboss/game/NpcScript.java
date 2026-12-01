package com.bargeboss.game;

/** Reusable, immutable NPC jobs: travel, timed work, hand-offs and exclusive work bays. */
public final class NpcScript {
    static final int DRIVE=0,POSE=1,WAIT=2,SIGNAL=3,AWAIT=4,CLAIM=5,RELEASE=6;
    public static final class Step {
        final int op,duration,key;final String task;final NpcPath path;final float speed;final boolean reverse;final float[] pose;
        private Step(int op,String task,int duration,int key,NpcPath path,float speed,boolean reverse,float[] pose){
            this.op=op;this.task=task;this.duration=duration;this.key=key;this.path=path;this.speed=speed;this.reverse=reverse;this.pose=pose==null?null:pose.clone();
        }
    }
    final Step[] steps;
    public NpcScript(Step... steps){if(steps.length==0)throw new IllegalArgumentException("Empty NPC script");this.steps=steps.clone();}
    public static Step drive(String task,NpcPath path,float speed,boolean reverse){if(speed<=0 || !Float.isFinite(speed))throw new IllegalArgumentException("NPC speed");return new Step(DRIVE,task,0,0,path,speed,reverse,null);}
    public static Step work(String task,int ticks,float... pose){if(ticks<1 || pose.length!=4)throw new IllegalArgumentException("NPC work requires duration and four pose channels");return new Step(POSE,task,ticks,0,null,0,false,pose);}
    public static Step waitFor(String task,int ticks){if(ticks<1)throw new IllegalArgumentException("NPC wait duration");return new Step(WAIT,task,ticks,0,null,0,false,null);}
    public static Step signal(int key){return event(SIGNAL,key);}
    public static Step await(int key){return event(AWAIT,key);}
    public static Step claim(int key){return event(CLAIM,key);}
    public static Step release(int key){return event(RELEASE,key);}
    private static Step event(int op,int key){if(key<0 || key>=64)throw new IllegalArgumentException("NPC event/resource outside bounded bank");return new Step(op,"WAIT FOR CREW",0,key,null,0,false,null);}
}
