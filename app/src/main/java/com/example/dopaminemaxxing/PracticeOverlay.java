package com.example.dopaminemaxxing;
import android.app.AppOpsManager;
import android.app.KeyguardManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.os.Build;
import android.os.PowerManager;
import android.os.Process;
import android.provider.Settings;
import java.util.HashSet;

/** Checks only whether the explicitly enabled, unlocked launcher test is eligible. */
final class PracticeOverlay {
    private final Context c;
    PracticeOverlay(Context context){c=context;}
    static boolean hasUsage(Context c){try{AppOpsManager a=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);return a!=null&&a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;}catch(RuntimeException e){return false;}}
    private boolean safePackage(String name){
        if(name==null)return false;
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo r=c.getPackageManager().resolveActivity(i,0);
        String home=r==null||r.activityInfo==null?null:r.activityInfo.packageName;
        return name.equals(home);
    }
    boolean allowed(){
        if(Build.VERSION.SDK_INT<29||!Settings.canDrawOverlays(c)||!hasUsage(c)||!c.getSharedPreferences("settings",0).getBoolean("overlay_enabled",false))return false;
        try{
            PowerManager power=(PowerManager)c.getSystemService(Context.POWER_SERVICE);KeyguardManager lock=(KeyguardManager)c.getSystemService(Context.KEYGUARD_SERVICE);
            if(power==null||!power.isInteractive()||lock==null||lock.isKeyguardLocked())return false;
            UsageStatsManager manager=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
            long now=System.currentTimeMillis();UsageEvents events=manager.queryEvents(now-30*60*1000L,now);if(events==null)return false;
            UsageEvents.Event event=new UsageEvents.Event();HashSet<String> resumed=new HashSet<>();String last=null;long lastResume=0;
            while(events.hasNextEvent()){events.getNextEvent(event);String pkg=event.getPackageName();int t=event.getEventType();if(pkg==null)continue;
                if(t==UsageEvents.Event.ACTIVITY_RESUMED){resumed.add(pkg);last=pkg;lastResume=event.getTimeStamp();}
                else if(t==UsageEvents.Event.ACTIVITY_PAUSED||t==UsageEvents.Event.ACTIVITY_STOPPED){resumed.remove(pkg);if(pkg.equals(last))last=null;}
                else if(t==UsageEvents.Event.SCREEN_NON_INTERACTIVE||t==UsageEvents.Event.KEYGUARD_SHOWN){resumed.clear();last=null;}
            }
            return last!=null&&now-lastResume>=0&&now-lastResume<=125000L&&resumed.size()==1&&resumed.contains(last)&&safePackage(last);
        }catch(RuntimeException e){return false;}
    }
}
