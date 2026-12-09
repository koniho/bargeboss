package com.bargeboss.game;

/** Small angled speech with an open leader line, shared by every speaking boat. */
final class BoatCallout {
    static final float COS=.9902681f,SIN=.1391731f,WRAP=180;
    private static int nextKey=0x64000000;
    private static final java.util.LinkedHashMap<String,Text> CACHE=new java.util.LinkedHashMap<String,Text>(32,.75f,true){
        protected boolean removeEldestEntry(java.util.Map.Entry<String,Text> e){return size()>64;}
    };
    static synchronized Text text(String words,int size){
        String key=size+":"+words;Text t=CACHE.get(key);if(t==null){t=new Text(words,size,nextKey++);CACHE.put(key,t);}return t;
    }
    static final class Text extends StaticLayer {
        final String[] lines;final int size,id;final float wide,high;
        Text(String words,int size,int id){
            this.size=size;this.id=id;java.util.ArrayList<String> rows=new java.util.ArrayList<String>();String rest=words.trim();float w=0;
            while(!rest.isEmpty()){
                int end=rest.length();while(end>1 && Lettering.boatWidth(rest.substring(0,end),size)>WRAP)end--;
                if(end<rest.length()){int space=rest.lastIndexOf(' ',end);if(space>0)end=space;}
                String line=rest.substring(0,end).trim();rows.add(line);w=Math.max(w,Lettering.boatWidth(line,size));rest=rest.substring(end).trim();
            }
            lines=rows.toArray(new String[rows.size()]);wide=w;high=Math.max(size,lines.length*size*1.45f);
        }
        public boolean backgroundSafe(){return true;}
        public int key(){return id;}
        public float width(){return wide*COS+high*SIN+8;}
        public float height(){return wide*SIN+high*COS+8;}
        public void paint(Painter p){
            for(int pass=0;pass<2;pass++){
                float shadow=pass==0?1.2f:0;int color=pass==0?0xc00a1016:0xffffe27a;
                for(int row=0;row<lines.length;row++){
                    float cursor=0,y=row*size*1.45f;
                    for(int n=0;n<lines[row].length();n++){
                        int glyph=ArcadeGlyphs.CHARS.indexOf(Character.toUpperCase(lines[row].charAt(n)));
                        if(glyph>=0){float[] data=ArcadeGlyphs.FACES[glyph];float[][] faces=new float[data.length/8][8];
                            for(int i=0;i<faces.length;i++)for(int j=0;j<8;j+=2){float gx=cursor+data[i*8+j]*size,gy=y+data[i*8+j+1]*size;
                                faces[i][j]=4+gx*COS+gy*SIN+shadow;faces[i][j+1]=4+wide*SIN-gx*SIN+gy*COS+shadow;}
                            p.polygons(faces,faces.length,color);
                        }
                        cursor+=(glyph<0?.4f:ArcadeGlyphs.ADVANCES[glyph])*size;
                    }
                }
            }
        }
    }
    static float textX(float boatX,float screenWidth,Text t){return Physics.clamp(boatX+34,12,screenWidth-12-t.width());}
    static float textY(float boatY,float screenHeight,Text t){return Physics.clamp(boatY-42-t.wide*SIN,78,screenHeight-24-t.height());}
    static void draw(Game g,Painter p,Body b,String words,int age,int left){
        if(words==null || words.isEmpty() || left<=0)return;
        RiverCamera c=g.layout.camera;float sx=c.screenX(b.x,b.y),sy=c.screenY(b.x,b.y)-(12*ArticulatedModel.Z_SCALE+WaterSurface.lift(g,b))*c.scale;
        if(sx<0 || sx>g.layout.width || sy<0 || sy>g.layout.height)return;
        int size=Math.round(Physics.clamp(7*c.scale,6,10));Text t=text(words,size);
        float x=textX(sx,g.layout.width,t),y=textY(sy,g.layout.height,t),tx=x+2,ty=y+4+t.wide*SIN+size*.5f;
        float alpha=Physics.clamp(left/20f,0,1),reveal=Physics.clamp(age/8f,0,1),ex=sx+(tx-sx)*reveal,ey=sy+(ty-sy)*reveal;
        p.line(sx+1,sy+1,ex+1,ey+1,1.5f,SoftCue.alpha(0xff0a1016,.65f*alpha));
        p.line(sx,sy,ex,ey,.8f,SoftCue.alpha(0xffffe27a,.6f*alpha));
        p.layer(t,x,y,1,alpha*reveal);
    }
}
