package com.bargeboss.game;

/** Title water-plane perspective: shared wakes and foam flatten toward the horizon; upright artwork is untouched. */
public final class TitleWaterView {
    private TitleWaterView() {}
    /** The title looks across the water at a lower angle than stage cameras: water-plane patches (foam, wake
     * ribbons, effects) flatten vertically about their own centre by this much, and crest rings flatten about
     * their source (WaterSurface.crestSquash), so nothing slides off the hull that made it. */
    static final float SQUASH=.55f;
    private static float sin(double a) { return (float)StrictMath.sin(a); }
    /** Clip title wake geometry to its water plane before shore sprites cover it. */
    public static Painter below(Painter target,float top) {return new WaterPlane(target,top);}
    /** Water-plane effects flatten continuously at the horizon; upright artwork is untouched. */
    public static Painter perspective(Painter target,float top,float foreground){
        return new Perspective(below(target,top),top,foreground);
    }
    static float projectedY(float y,float top,float foreground){
        float h=Math.max(1,foreground-top),t=(y-top)/h;
        if(t<=0)return top;if(t>=1)return y;
        return top+h*t*t*(2-t);
    }
    private static final class Perspective implements Painter {
        final Painter p;final float top,foreground;
        Perspective(Painter p,float top,float foreground){this.p=p;this.top=top;this.foreground=foreground;}
        float y(float y){return projectedY(y,top,foreground);}
        float thin(float y){return Physics.clamp((y-top)/Math.max(1,foreground-top),.06f,1);}
        /** Patch axis after the plane projection: vertical part flattened by SQUASH, both parts narrowed with distance. */
        float ax(float yy,float x){return x*thin(yy);}
        float ay(float yy,float y){return (y(yy+y*.5f)-y(yy-y*.5f))*SQUASH;}
        public void beginWaterFoamBatch(){p.beginWaterFoamBatch();}
        public void endWaterFoamBatch(){p.endWaterFoamBatch();}
        public void waterFoam(float x,float yy,float ax,float ay,float bx,float by,float phase,int kind,float alpha){
            p.waterFoam(x,y(yy),ax(yy,ax),ay(yy,ay),ax(yy,bx),ay(yy,by),phase,kind,alpha);
        }
        public void spriteAffine(int a,int f,float x,float yy,float ax,float ay,float bx,float by,float alpha){
            p.spriteAffine(a,f,x,y(yy),ax(yy,ax),ay(yy,ay),ax(yy,bx),ay(yy,by),alpha);
        }
        public void material(float x,float yy,float ax,float ay,float bx,float by,int kind,float detail,float amount,int color){
            p.material(x,y(yy),ax(yy,ax),ay(yy,ay),ax(yy,bx),ay(yy,by),kind,detail,amount,color);
        }
        public void line(float x,float yy,float xx,float y2,float w,int color){p.line(x,y(yy),xx,y(y2),w*thin((yy+y2)*.5f),color);}
        public void poly(float[] xy,int color){float[] q=xy.clone();for(int i=1;i<q.length;i+=2)q[i]=y(q[i]);p.poly(q,color);}
        public void rect(float x,float yy,float w,float h,int color){p.rect(x,y(yy),w,y(yy+h)-y(yy),color);}
        public void circle(float x,float yy,float r,int color){float[] q=new float[24];for(int i=0;i<12;i++){double a=i*Math.PI/6;q[i*2]=x+r*(float)StrictMath.cos(a);q[i*2+1]=y(yy+r*sin(a));}p.poly(q,color);}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){throw new IllegalStateException("Title perspective is water-only");}
        public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){throw new IllegalStateException("Title perspective is water-only");}
    }
    private static final class WaterPlane implements Painter {
        final Painter p;final float top;
        WaterPlane(Painter p,float top){this.p=p;this.top=top;}
        public void beginWaterFoamBatch(){p.beginWaterFoamBatch();}
        public void endWaterFoamBatch(){p.endWaterFoamBatch();}
        public void waterFoam(float x,float y,float ax,float ay,float bx,float by,float phase,int kind,float alpha) {
            float w=(Math.abs(ax)+Math.abs(bx))*.5f,h=(Math.abs(ay)+Math.abs(by))*.5f;
            if(y+h<=top)return;
            boolean clipped=y-h<top;
            if(clipped)p.pushClipOutside(new float[]{x-w-1,y-h-1,x+w+1,y-h-1,x-w-1,top,
                    x+w+1,y-h-1,x+w+1,top,x-w-1,top});
            try {p.waterFoam(x,y,ax,ay,bx,by,phase,kind,alpha);} finally {if(clipped)p.popClip();}
        }
        public void material(float x,float y,float ax,float ay,float bx,float by,int kind,float detail,float amount,int color){
            float w=(Math.abs(ax)+Math.abs(bx))*.5f,h=(Math.abs(ay)+Math.abs(by))*.5f;
            if(y+h<=top)return;boolean clip=y-h<top;
            if(clip)p.pushClipOutside(new float[]{x-w-1,y-h-1,x+w+1,y-h-1,x-w-1,top,x+w+1,y-h-1,x+w+1,top,x-w-1,top});
            try{p.material(x,y,ax,ay,bx,by,kind,detail,amount,color);}finally{if(clip)p.popClip();}
        }
        public void spriteAffine(int a,int f,float x,float y,float ax,float ay,float bx,float by,float alpha){
            float w=(Math.abs(ax)+Math.abs(bx))*.5f,h=(Math.abs(ay)+Math.abs(by))*.5f;
            if(y+h<=top)return;boolean clip=y-h<top;
            if(clip)p.pushClipOutside(new float[]{x-w-1,y-h-1,x+w+1,y-h-1,x-w-1,top,x+w+1,y-h-1,x+w+1,top,x-w-1,top});
            try{p.spriteAffine(a,f,x,y,ax,ay,bx,by,alpha);}finally{if(clip)p.popClip();}
        }
        public void line(float x,float y,float xx,float yy,float w,int color) {
            float edge=top+w*.5f;
            if(y<edge && yy<edge)return;
            if(y<edge){x+=(xx-x)*(edge-y)/(yy-y);y=edge;}
            else if(yy<edge){xx+=(x-xx)*(edge-yy)/(y-yy);yy=edge;}
            p.line(x,y,xx,yy,w,color);
        }
        public void poly(float[] xy,int color) {
            float[] clipped=new float[xy.length*2];int count=0;
            for(int i=0,j=xy.length-2;i<xy.length;j=i,i+=2) {
                float x=xy[i],y=xy[i+1],xx=xy[j],yy=xy[j+1];
                if((y>=top)!=(yy>=top)){clipped[count++]=xx+(x-xx)*(top-yy)/(y-yy);clipped[count++]=top;}
                if(y>=top){clipped[count++]=x;clipped[count++]=y;}
            }
            if(count<6)return;
            float[] result=new float[count];System.arraycopy(clipped,0,result,0,count);p.poly(result,color);
        }
        public void rect(float x,float y,float w,float h,int color) {
            float bottom=y+h;y=Math.max(y,top);if(bottom>y)p.rect(x,y,w,bottom-y,color);
        }
        public void circle(float x,float y,float r,int color) {
            if(y+r<top)return;
            if(y-r>=top){p.circle(x,y,r,color);return;}
            float[] xy=new float[40];for(int i=0;i<20;i++){double a=i*Math.PI/10;xy[i*2]=x+r*(float)StrictMath.cos(a);xy[i*2+1]=y+r*sin(a);}poly(xy,color);
        }
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){throw new IllegalStateException("Title water uses geometry only");}
        public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){throw new IllegalStateException("Title water uses geometry only");}
    }
}
