package com.bargeboss.game;

/** Level ownership, lifecycle and independent mix preferences for streamed ambience. */
public final class AmbienceAudioTest {
    private static void check(boolean ok,String why){if(!ok)throw new AssertionError(why);}
    /** Java Sound is a desktop dependency. check.sh also runs this entry
     * point before the shared rules are replayed on Android ART. */
    public static void main(String[] args){
        for(int i=0;i<AmbienceAudio.COUNT;i++)try(javax.sound.sampled.AudioInputStream in=javax.sound.sampled.AudioSystem.getAudioInputStream(new java.io.File("assets/"+AmbienceAudio.asset(i)))){
            javax.sound.sampled.AudioFormat f=in.getFormat();
            check(f.getChannels()==2 && f.getSampleRate()==22050 && f.getSampleSizeInBits()==16 && !f.isBigEndian(),"consistent stereo streaming format");
            double seconds=in.getFrameLength()/f.getFrameRate();check(seconds>=30 && seconds<=60,"long bounded environmental loop");
            byte[] data=new byte[8192];long samples=0;double energy=0;int peak=0;int[] first=new int[2],last=new int[2];
            for(int n;(n=in.read(data))>0;)for(int b=0;b<n;b+=2){int v=(short)((data[b]&255)|(data[b+1]<<8));int channel=(int)(samples%2);
                if(samples<2)first[channel]=v;last[channel]=v;samples++;energy+=(double)v*v;peak=Math.max(peak,Math.abs(v));}
            double rms=Math.sqrt(energy/samples)/32768;
            check(rms>.003 && rms<.2 && peak<32767,"quiet non-silent mix with unclipped headroom");
            for(int channel=0;channel<2;channel++)check(Math.abs(last[channel]-first[channel])<2622,"no large sample discontinuity at loop boundary");
        }catch(Exception e){throw new AssertionError(e);}
        System.out.println("Ambience streaming format, headroom and loop seams passed");
    }
    public static void run(){
        Game g=new Game();
        for(int id=0;id<Challenges.COUNT;id++){
            if(Challenges.retired(id))continue;
            g.challengeId=id;
            int expected=id==Challenges.SWIMMER_RESCUE || id==Challenges.LOOSE_BOATS?AmbienceAudio.STORM:Challenges.locationIndex(id);
            check(AmbienceAudio.track(g)==expected,"correct location/mission track "+id);
        }
        java.util.Set<String> distinct=new java.util.HashSet<String>();
        for(int i=0;i<AmbienceAudio.COUNT;i++)check(distinct.add(AmbienceAudio.asset(i)),"every ambience has its own asset");
        for(int mode:new int[]{Game.TITLE,Game.PAUSE,Game.SETTINGS,Game.HELP,Game.FINISH,Game.CHALLENGES}){
            g.mode=mode;check(AmbienceAudio.gain(g)==0,"ambience silent outside active play");
        }
        g.mode=Game.PLAY;float base=AmbienceAudio.gain(g);check(base>0 && base<.4f,"quiet environmental bus");
        g.settings.setSoundLevel(40);check(Math.abs(AmbienceAudio.gain(g)-base*.4f)<.00001f,"sound level controls environmental sounds");
        g.settings.toggleMusicMute();check(Math.abs(AmbienceAudio.gain(g)-base*.4f)<.00001f,"music mute independent");
        g.radio.transmit(RadioAudio.TEACHER);check(Math.abs(AmbienceAudio.gain(g)-base*.4f*.25f)<.00001f,"radio ducks ambience");
        for(int i=0;i<54;i++)g.sounds.step();check(Math.abs(AmbienceAudio.gain(g)-base*.4f)<.00001f,"ambience restores after radio");
        g.settings.toggleSoundMute();check(AmbienceAudio.gain(g)==0,"sound mute silences ambience");
        g.startTutorial();check(AmbienceAudio.track(g)==AmbienceAudio.TRAINING,"nested tutorial owns its track");
        check(AmbienceAudio.gain(g)==AmbienceAudio.gain(g.activeGame()),"tutorial uses active settings/mode");
        System.out.println("Per-location ambience, storm variants, lifecycle, ducking and mute checks passed");
    }
}
