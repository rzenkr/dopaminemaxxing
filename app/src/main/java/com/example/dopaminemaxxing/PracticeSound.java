package com.example.dopaminemaxxing;
import android.app.NotificationManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;

/** Local, short, non-looping preview. Does not change any system ringtone. */
final class PracticeSound {
    private final Context context;
    private final SharedPreferences prefs;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private Ringtone playing;
    private final Runnable timeout=this::stop;
    PracticeSound(Context c){context=c;prefs=c.getSharedPreferences("settings",0);}
    Uri uri(){String value=prefs.getString("ring_uri",Settings.System.DEFAULT_NOTIFICATION_URI.toString());return value.isEmpty()?null:Uri.parse(value);}
    String title(){Uri u=uri();if(u==null)return "Senyap";try{Ringtone r=RingtoneManager.getRingtone(context,u);return r==null?"Tidak tersedia":r.getTitle(context);}catch(RuntimeException e){return "Tidak tersedia";}}
    boolean play(boolean test){stop();if(!test&&!prefs.getBoolean("ring_enabled",false))return false;Uri u=uri();if(u==null)return false;
        try{
            AudioManager audio=(AudioManager)context.getSystemService(Context.AUDIO_SERVICE);
            NotificationManager nm=(NotificationManager)context.getSystemService(Context.NOTIFICATION_SERVICE);
            if(audio==null||audio.getRingerMode()!=AudioManager.RINGER_MODE_NORMAL||audio.getStreamVolume(AudioManager.STREAM_NOTIFICATION)==0)return false;
            if(nm!=null&&nm.getCurrentInterruptionFilter()!=NotificationManager.INTERRUPTION_FILTER_ALL)return false;
            playing=RingtoneManager.getRingtone(context,u);if(playing==null)return false;
            playing.setAudioAttributes(new AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build());
            if(Build.VERSION.SDK_INT>=28)playing.setLooping(false);
            playing.play();handler.postDelayed(timeout,8000);return true;
        }catch(RuntimeException e){stop();return false;}
    }
    void stop(){handler.removeCallbacks(timeout);if(playing!=null){try{playing.stop();}catch(RuntimeException ignored){}playing=null;}}
}
