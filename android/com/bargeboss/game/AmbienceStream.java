package com.bargeboss.game;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.media.AudioAttributes;
import android.media.MediaPlayer;

/** One streamed environmental loop. Preparation is asynchronous; stale players cannot start. */
final class AmbienceStream {
    private final Context context;
    private MediaPlayer player;
    private String asset;
    private boolean ready;
    AmbienceStream(Context context){this.context=context.getApplicationContext();}
    void update(String next,float gain){
        if(gain<=0){pause();return;}
        if(!next.equals(asset)){
            close();asset=next;
            try(AssetFileDescriptor file=context.getAssets().openFd(next)){
                MediaPlayer created=new MediaPlayer();player=created;
                created.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build());
                created.setDataSource(file.getFileDescriptor(),file.getStartOffset(),file.getLength());created.setLooping(true);
                created.setVolume(0,0);
                created.setOnPreparedListener(p->{if(p==player)ready=true;});
                created.setOnErrorListener((p,what,extra)->{if(p==player){ready=false;p.release();player=null;}android.util.Log.w("BargeBoss","Ambience unavailable: "+next);return true;});
                created.prepareAsync();
            }catch(java.io.IOException | RuntimeException e){if(player!=null)player.release();player=null;ready=false;android.util.Log.w("BargeBoss","Ambience unavailable: "+next,e);}
        }
        if(ready && player!=null){player.setVolume(gain,gain);if(!player.isPlaying())player.start();}
    }
    void pause(){if(ready && player!=null && player.isPlaying())player.pause();}
    void close(){ready=false;if(player!=null)player.release();player=null;asset=null;}
}
