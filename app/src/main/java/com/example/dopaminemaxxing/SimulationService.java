package com.example.dopaminemaxxing;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.Random;

/** A user-started practice session with a limited optional overlay and notification. Never launches an Activity automatically. */
public class SimulationService extends Service {
    static final String START="com.example.dopaminemaxxing.START", STOP="com.example.dopaminemaxxing.STOP", PREVIEW="com.example.dopaminemaxxing.PREVIEW";
    static final int STATUS_ID=101, OFFER_ID=102;
    static boolean active=false;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Random random=new Random();
    private NotificationManager manager;
    private PracticeOverlay overlay;
    private static final String[] SERVICES={"Bike Standard","Bike Hemat","GrabFood","GrabMart","GrabExpress Instant","GrabExpress Multi Instant","GrabExpress Same Day"};
    private long end;
    private final Runnable tick=new Runnable(){public void run(){
        if(!active || SystemClock.elapsedRealtime()>=end){stopSelf();return;}
        if(!manager.areNotificationsEnabled()){stopSelf();return;}
        SharedPreferences prefs=getSharedPreferences("settings",0);
        java.util.ArrayList<Integer> available=new java.util.ArrayList<>();for(int i=0;i<SERVICES.length;i++)if(prefs.getBoolean("s"+i,true))available.add(i);
        if(available.isEmpty()){schedule();return;}
        int service=available.get(random.nextInt(available.size()));int mode=prefs.getInt("mode",0);boolean turbo=mode==1||(mode==0&&random.nextBoolean());
        Intent preview=new Intent(SimulationService.this,MainActivity.class).setAction(PREVIEW).putExtra("service",service).putExtra("turbo",turbo)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        Notification notification=builder("practice_cards").setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("SIMULASI • Job card latihan")
            .setContentText(SERVICES[service]+" • Ketuk untuk melihat contoh. Bukan order asli.")
            .setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
            .setOnlyAlertOnce(true).setContentIntent(PendingIntent.getActivity(SimulationService.this,2,preview,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE)).build();
        manager.notify(OFFER_ID,notification);overlay.show(SERVICES[service],turbo);
        schedule();
    }};
    @Override public void onCreate(){super.onCreate();overlay=new PracticeOverlay(this);manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel status=new NotificationChannel("practice_status","Sesi simulasi",NotificationManager.IMPORTANCE_LOW);status.setSound(null,null);status.enableVibration(false);manager.createNotificationChannel(status);
            NotificationChannel cards=new NotificationChannel("practice_cards","Kartu latihan",NotificationManager.IMPORTANCE_LOW);cards.setSound(null,null);cards.enableVibration(false);manager.createNotificationChannel(cards);
        }
    }
    private Notification.Builder builder(String channel){return Build.VERSION.SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);}
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null||STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        if(!START.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        handler.removeCallbacksAndMessages(null);overlay.hide();manager.cancel(OFFER_ID);
        Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stopPi=PendingIntent.getService(this,1,new Intent(this,SimulationService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification status=builder("practice_status").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Dopaminemaxxing • SIMULASI")
            .setContentText("Sesi latihan aktif • hanya saat tidak berkendara").setOngoing(true).setContentIntent(openPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",stopPi).build();
        if(Build.VERSION.SDK_INT>=34)startForeground(STATUS_ID,status,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(STATUS_ID,status);
        active=true;end=SystemClock.elapsedRealtime()+30*60*1000L;
        handler.postDelayed(()->stopSelf(),30*60*1000L);schedule();return START_NOT_STICKY;
    }
    private void schedule(){
        SharedPreferences p=getSharedPreferences("settings",0);double lo=2,hi=5;
        try{lo=Double.parseDouble(p.getString("v0","2"));hi=Double.parseDouble(p.getString("v1","5"));}catch(Exception ignored){}
        if(!Double.isFinite(lo)||!Double.isFinite(hi)||lo<0.1||hi<lo||hi>30){lo=2;hi=5;}
        long delay=(long)((lo+random.nextDouble()*(hi-lo))*60000L);
        if(SystemClock.elapsedRealtime()+delay<end)handler.postDelayed(tick,delay);
    }
    @Override public void onDestroy(){active=false;handler.removeCallbacksAndMessages(null);overlay.hide();manager.cancel(OFFER_ID);stopForeground(true);super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
