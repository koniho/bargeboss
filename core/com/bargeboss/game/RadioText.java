package com.bargeboss.game;

/** Radio messages share the incoming panel body face; wrap instead of shrinking. */
final class RadioText {
    static final float SIZE=12,LEADING=16;
    private static final java.util.LinkedHashMap<String,String[]> CACHE=new java.util.LinkedHashMap<String,String[]>(32,.75f,true){
        protected boolean removeEldestEntry(java.util.Map.Entry<String,String[]> e){return size()>64;}
    };
    static String[] lines(String text,float width){return lines(text,width,SIZE);}
    static synchronized String[] lines(String text,float width,float size){
        String key=width+":"+size+":"+text;String[] found=CACHE.get(key);if(found!=null)return found;
        java.util.ArrayList<String> lines=new java.util.ArrayList<String>();String remaining=text.trim();
        while(!remaining.isEmpty()){
            int end=remaining.length();
            while(end>1 && Lettering.width(remaining.substring(0,end),size)>width)end--;
            if(end<remaining.length()){int space=remaining.lastIndexOf(' ',end);if(space>0)end=space;}
            lines.add(remaining.substring(0,end).trim());remaining=remaining.substring(end).trim();
        }
        found=lines.toArray(new String[lines.size()]);CACHE.put(key,found);return found;
    }
    static void prepare(Painter p,String text,float width){for(String line:lines(text,width))Lettering.prepare(p,line,SIZE,PilotGlass.TEXT);}
    static void draw(Painter p,String text,float x,float y,float width){for(String line:lines(text,width)){Lettering.draw(p,line,x,y,SIZE,PilotGlass.TEXT);y+=LEADING;}}
}
