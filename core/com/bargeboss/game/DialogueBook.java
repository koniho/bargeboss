package com.bargeboss.game;

/** Validated authored text, compiled once for identical native/desktop behavior. */
final class DialogueBook {
    static final String[] LOCATIONS={"calumet","montrose","indiana","chicago","tag","islands"};
    static final class Entry {
        final String id,event,speaker,title,body,detail;final boolean enabled,once;final String[] locations,choices,next;final int cooldown,expiry;
        Entry(String id,String event,boolean enabled,String[] locations,String speaker,String title,String body,String detail,String[] choices,String[] next,boolean once,int cooldown,int expiry){this.id=id;this.event=event;this.enabled=enabled;this.locations=locations;this.speaker=speaker;this.title=title;this.body=body;this.detail=detail;this.choices=choices;this.next=next;this.once=once;this.cooldown=cooldown;this.expiry=expiry;}
        boolean matches(Game g){String location=location(g);for(String s:locations)if(s.equals(location))return true;return false;}
    }
    static final class Speaker {
        final String key,name;final int kind,atlas;
        Speaker(String key,String name,int kind,int atlas){this.key=key;this.name=name;this.kind=kind;this.atlas=atlas;}
    }
    static String location(Game g){if(g.tutorial!=null)return "training";int i=Challenges.locationIndex(g.challengeId);return i<0?"":LOCATIONS[i];}
    static Entry find(String event,Game g){for(Entry e:DialogueScript.ENTRIES)if(e.enabled && e.event.equals(event) && e.matches(g))return e;return null;}
    static String text(String text,Game g){return text.replace("{captain}",PlayerPortrait.name(g.settings.captain())).replace("{location}",g.tutorial!=null?"TRAINING HARBOR":Challenges.locationTitle(g.challengeId)).replace("{delivered}",Integer.toString(g.delivered)).replace("{tow_count}",Integer.toString(g.tow.loadCount(g.tug)));}
    static Speaker speaker(Entry e,Game g){if(e.speaker.equals("host"))return new Speaker("host",HarborMasters.name(g.challengeId),RadioAudio.DOCKMASTER,HarborMasters.atlas(g.challengeId));for(Speaker s:DialogueScript.SPEAKERS)if(s.key.equals(e.speaker))return s;throw new IllegalArgumentException("Unknown dialogue speaker");}
    static String[] choices(Entry e,Game g){String[] out=new String[e.choices.length];for(int i=0;i<out.length;i++)out[i]=text(e.choices[i],g);return out;}
    /** Mission-owned prompt overrides preserve the existing choice count and action order. */
    static boolean showOverride(Game g,String event){Entry e=find(event,g);if(e==null)return false;Speaker s=speaker(e,g);g.dialogue.showPortrait(g,s.kind,s.atlas,s.name+" / RADIO",text(e.title,g),text(e.body,g),choices(e,g));return true;}
    static boolean requiredPortrait(int atlas,String location){for(Entry e:DialogueScript.ENTRIES)if(e.enabled){boolean matches=false;for(String s:e.locations)if(s.equals(location))matches=true;if(matches)for(Speaker s:DialogueScript.SPEAKERS)if(s.key.equals(e.speaker) && s.atlas==atlas)return true;}return false;}
    static int[] prepare(int[] base,String location){boolean[] used=new boolean[SpriteAtlas.ATLAS_COUNT];for(int a:base)if(a>=0 && a<used.length)used[a]=true;int extra=0;
        for(Entry e:DialogueScript.ENTRIES)if(e.enabled){boolean matches=false;for(String s:e.locations)if(s.equals(location))matches=true;if(!matches || e.speaker.equals("host"))continue;for(Speaker s:DialogueScript.SPEAKERS)if(s.key.equals(e.speaker) && !used[s.atlas]){used[s.atlas]=true;extra++;}}
        int[] all=new int[base.length+extra];int cut=base.length-4;System.arraycopy(base,0,all,0,cut);int at=cut;for(int a=0;a<used.length;a++)if(used[a]){boolean original=false;for(int b:base)if(a==b)original=true;if(!original)all[at++]=a;}System.arraycopy(base,cut,all,at,4);return all;}
    private DialogueBook(){}
}
