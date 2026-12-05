package com.bargeboss.game;

import android.app.Activity;
import android.provider.Settings;
import android.view.WindowManager;

/** Window-only brightness hold. Never writes system settings or polls the sensor. */
final class PlayBrightness {
    private final Activity activity;
    private boolean requested,held;
    private float previous;
    PlayBrightness(Activity activity){this.activity=activity;}
    void update(boolean playing){
        if(playing==requested)return;
        requested=playing;
        if(!playing){release();return;}
        WindowManager.LayoutParams p=activity.getWindow().getAttributes();
        previous=p.screenBrightness;
        float current=previous;
        if(current<0)try {
            // Public setting, not a private display-service API. Some OEMs report
            // the preferred level rather than instantaneous adaptive luminance.
            int value=Settings.System.getInt(activity.getContentResolver(),Settings.System.SCREEN_BRIGHTNESS);
            if(value<1 || value>255)return;
            current=value/255f;
        }catch(Settings.SettingNotFoundException|SecurityException e){return;}
        if(Float.isNaN(current) || current<0 || current>1)return;
        p.screenBrightness=current;activity.getWindow().setAttributes(p);held=true;
    }
    void release(){
        requested=false;
        if(!held)return;
        WindowManager.LayoutParams p=activity.getWindow().getAttributes();
        p.screenBrightness=previous;activity.getWindow().setAttributes(p);held=false;
    }
}
