package com.bargeboss.game;

/** Native draw traces must never crossfade 64-pose hulls or their registered layers. */
final class WatercraftPoseTest {
    static void run(){
        Game g=new Game();g.resetPracticeYard();
        int[] sources={SpriteAtlas.TUG,SpriteAtlas.TEACHER_TUG,SpriteAtlas.BARGE,SpriteAtlas.FIREWORKS,SpriteAtlas.FIRE_BARGE};
        for(int source:sources)for(boolean river:new boolean[]{false,true})for(int sector=-64;sector<128;sector++)for(float fraction:new float[]{.39f,.49f,.51f,.61f}){
            float angle=(sector+fraction)*(float)(Math.PI/32);int expected=(sector+(fraction<.5f?0:1)+(river?56:0)+192)%64;
            Probe p=new Probe(expected);Painter target=river?new RiverPainter(p):p;
            SpriteAtlas.draw(target,source,angle,300,500,100,100,.4f);
            if(p.sprites!=1)throw new AssertionError("64-pose draw must submit one sprite");
            SurfaceLighting.directional(g,target,source,angle,300,500,100,1,g.tug);
            if(source==SpriteAtlas.TUG || source==SpriteAtlas.BARGE){
                Body b=new Body(source==SpriteAtlas.TUG?0:1,source==SpriteAtlas.TUG?-1:0,300,500,angle);
                if(river)ShadowView.vessel(g,target,b,source==SpriteAtlas.TUG,100);
            }
        }
        System.out.println("64-pose hull, equipment, directional masks and shadows select one matching frame without crossfades");
    }
    private static final class Probe implements Painter {
        final int expected;int sprites;
        Probe(int expected){this.expected=expected;}
        private void frame(int atlas,int frame){if(SpriteAtlas.rotationCount(atlas)==64 && frame%64!=expected)throw new AssertionError("Layer pose mismatch: "+atlas+"/"+frame+" expected "+expected);}
        public void sprite(int a,int f,float x,float y,float w,float h,float r,float alpha){frame(a,f);sprites++;}
        public void spriteAffine(int a,int f,float x,float y,float ax,float ay,float bx,float by,float alpha){frame(a,f);}
        public void spriteBlend(int a,int f,int ff,float x,float y,float w,float h,float r,float mix,float alpha){if(SpriteAtlas.rotationCount(a)==64)throw new AssertionError("64-pose crossfade: "+a);}
        public void rect(float x,float y,float w,float h,int c){}public void circle(float x,float y,float r,int c){}
        public void poly(float[] p,int c){}public void line(float x,float y,float xx,float yy,float w,int c){}
    }
}
