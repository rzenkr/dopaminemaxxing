package com.example.dopaminemaxxing;
import android.app.AppOpsManager;
import android.app.KeyguardManager;
import android.app.usage.UsageEvents;
import android.app.usage.UsageStatsManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.ResolveInfo;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.Process;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;
import java.util.HashSet;

/** Opt-in compact practice banner. Never automatically launches a full-screen Activity. */
final class PracticeOverlay {
    private final Context c;
    private final WindowManager windows;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final PracticeSound sound;
    private View shown;
    private final Runnable expire=this::hide;
    private final Runnable guard=new Runnable(){public void run(){if(shown==null)return;if(!allowed())hide();else handler.postDelayed(this,1000);}};
    PracticeOverlay(Context context){c=context;windows=(WindowManager)c.getSystemService(Context.WINDOW_SERVICE);sound=new PracticeSound(c);}
    static boolean hasUsage(Context c){try{AppOpsManager a=(AppOpsManager)c.getSystemService(Context.APP_OPS_SERVICE);return a!=null&&a.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS,Process.myUid(),c.getPackageName())==AppOpsManager.MODE_ALLOWED;}catch(RuntimeException e){return false;}}
    private boolean safePackage(String name){
        if(name==null)return false;
        Intent i=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME);
        ResolveInfo r=c.getPackageManager().resolveActivity(i,0);
        String home=r==null||r.activityInfo==null?null:r.activityInfo.packageName;
        return name.equals(home)||name.equals("com.google.android.calculator")||name.equals("com.android.calculator2")||name.equals("com.transsion.calculator");
    }
    private boolean allowed(){
        if(Build.VERSION.SDK_INT<29||windows==null||!Settings.canDrawOverlays(c)||!hasUsage(c)||!c.getSharedPreferences("settings",0).getBoolean("overlay_enabled",false))return false;
        try{
            PowerManager power=(PowerManager)c.getSystemService(Context.POWER_SERVICE);KeyguardManager lock=(KeyguardManager)c.getSystemService(Context.KEYGUARD_SERVICE);
            if(power==null||!power.isInteractive()||lock==null||lock.isKeyguardLocked())return false;
            UsageStatsManager manager=(UsageStatsManager)c.getSystemService(Context.USAGE_STATS_SERVICE);
            long now=System.currentTimeMillis();UsageEvents events=manager.queryEvents(now-30*60*1000L,now);if(events==null)return false;
            UsageEvents.Event event=new UsageEvents.Event();HashSet<String> resumed=new HashSet<>();String last=null;
            while(events.hasNextEvent()){events.getNextEvent(event);String pkg=event.getPackageName();int t=event.getEventType();if(pkg==null)continue;
                if(t==UsageEvents.Event.ACTIVITY_RESUMED){resumed.add(pkg);last=pkg;}
                else if(t==UsageEvents.Event.ACTIVITY_PAUSED||t==UsageEvents.Event.ACTIVITY_STOPPED){resumed.remove(pkg);if(pkg.equals(last))last=null;}
                else if(t==UsageEvents.Event.SCREEN_NON_INTERACTIVE||t==UsageEvents.Event.KEYGUARD_SHOWN){resumed.clear();last=null;}
            }
            return last!=null&&resumed.size()==1&&resumed.contains(last)&&safePackage(last);
        }catch(RuntimeException e){return false;}
    }
    private int dp(int n){return Math.round(n*c.getResources().getDisplayMetrics().density);}
    private TextView text(String s,int size,int color,boolean bold){TextView v=new TextView(c);v.setText(s);v.setTextSize(size);v.setTextColor(color);v.setTypeface(Typeface.DEFAULT,bold?Typeface.BOLD:Typeface.NORMAL);return v;}
    boolean show(String service,boolean turbo){hide();if(!allowed())return false;
        LinearLayout box=new LinearLayout(c);box.setOrientation(LinearLayout.VERTICAL);box.setPadding(dp(16),dp(12),dp(16),dp(12));
        GradientDrawable background=new GradientDrawable();background.setColor(0xff202c3a);background.setCornerRadius(dp(10));background.setStroke(dp(2),0xffffb86c);box.setBackground(background);
        box.addView(text("DOPAMINEMAXXING • SIMULASI",13,0xffffb86c,true));box.addView(text(service,18,Color.WHITE,true));
        box.addView(text(turbo?"Contoh Turbo tersedia":"Contoh Sortir tersedia",15,Color.WHITE,false));box.addView(text("Bukan order asli • buka notifikasi untuk melihat kartu",12,0xffd1d5db,false));
        WindowManager.LayoutParams lp=new WindowManager.LayoutParams(Math.max(dp(160),Math.min(dp(340),c.getResources().getDisplayMetrics().widthPixels-dp(32))),WindowManager.LayoutParams.WRAP_CONTENT,WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE|WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE,PixelFormat.TRANSLUCENT);
        lp.gravity=Gravity.TOP|Gravity.CENTER_HORIZONTAL;lp.y=dp(16);lp.alpha=0.75f;
        try{windows.addView(box,lp);shown=box;sound.play(false);handler.postDelayed(expire,8000);handler.postDelayed(guard,1000);return true;}catch(RuntimeException ex){hide();return false;}
    }
    void hide(){handler.removeCallbacks(expire);handler.removeCallbacks(guard);sound.stop();if(shown!=null){try{windows.removeViewImmediate(shown);}catch(RuntimeException ignored){}shown=null;}}
}
