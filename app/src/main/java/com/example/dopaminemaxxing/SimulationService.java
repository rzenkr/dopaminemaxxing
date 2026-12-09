package com.example.dopaminemaxxing;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.Random;

/** User-started bounded practice. Full cards open automatically only inside the simulator. */
public class SimulationService extends Service {
    static final String START="com.example.dopaminemaxxing.START", STOP="com.example.dopaminemaxxing.STOP", TEST="com.example.dopaminemaxxing.TEST", PREVIEW="com.example.dopaminemaxxing.PREVIEW";
    static final int STATUS_ID=101, OFFER_ID=102;
    static boolean active=false;
    static long nextDue=0;
    static String lastResult="Belum ada event";
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Random random=new Random();
    private NotificationManager manager;
    private PracticeOverlay overlay;
    private PracticeSound sound;
    private static final String[] SERVICES={"Bike Standard","Bike Hemat","GrabFood","GrabMart","GrabExpress Instant","GrabExpress Multi Instant","GrabExpress Same Day"};
    private long end;
    private boolean recurring, testing;
    private final Runnable finish=()->stopSelf();
    private final Runnable tick=()->fire();
    @Override public void onCreate(){super.onCreate();overlay=new PracticeOverlay(this);sound=new PracticeSound(this);manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);
        if(Build.VERSION.SDK_INT>=26){
            NotificationChannel status=new NotificationChannel("practice_status","Sesi simulasi",NotificationManager.IMPORTANCE_LOW);status.setSound(null,null);status.enableVibration(false);manager.createNotificationChannel(status);
            NotificationChannel cards=new NotificationChannel("practice_cards","Kartu latihan",NotificationManager.IMPORTANCE_LOW);cards.setSound(null,null);cards.enableVibration(false);manager.createNotificationChannel(cards);
        }
    }
    private Notification.Builder builder(String channel){return Build.VERSION.SDK_INT>=26?new Notification.Builder(this,channel):new Notification.Builder(this).setPriority(Notification.PRIORITY_LOW);}
    private Notification statusNotification(){
        Intent open=new Intent(this,MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent openPi=PendingIntent.getActivity(this,0,open,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        PendingIntent stopPi=PendingIntent.getService(this,1,new Intent(this,SimulationService.class).setAction(STOP),PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE);
        Notification.Builder b=builder("practice_status").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("Dopaminemaxxing • SIMULASI")
            .setContentText(nextDue>0?(testing?"Countdown test":"Simulasi berikutnya"):"Sesi latihan • "+lastResult).setOngoing(true).setContentIntent(openPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",stopPi);
        if(nextDue>0&&Build.VERSION.SDK_INT>=24)b.setWhen(System.currentTimeMillis()+Math.max(0,nextDue-SystemClock.elapsedRealtime())).setUsesChronometer(true).setChronometerCountDown(true).setShowWhen(true);
        return b.build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null||STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        String action=intent.getAction();if(!START.equals(action)&&!TEST.equals(action)){stopSelf();return START_NOT_STICKY;}
        boolean wasRecurring=active&&recurring&&SystemClock.elapsedRealtime()<end;
        handler.removeCallbacksAndMessages(null);overlay.hide();sound.stop();manager.cancel(OFFER_ID);nextDue=0;
        active=true;testing=TEST.equals(action);recurring=!testing||wasRecurring;
        int secs=Math.max(1,Math.min(120,intent.getIntExtra("seconds",5)));
        long now=SystemClock.elapsedRealtime();
        if(!testing)end=now+30*60*1000L;
        else if(!wasRecurring)end=now+(secs+60)*1000L;
        if(testing&&now+secs*1000L>=end){recurring=false;end=now+(secs+60)*1000L;}
        if(testing)arm(secs*1000L);else schedule();
        Notification status=statusNotification();
        if(Build.VERSION.SDK_INT>=34)startForeground(STATUS_ID,status,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(STATUS_ID,status);
        handler.postDelayed(finish,Math.max(1,end-SystemClock.elapsedRealtime()));return START_NOT_STICKY;
    }
    private void arm(long delay){handler.removeCallbacks(tick);nextDue=SystemClock.elapsedRealtime()+delay;android.util.Log.i("Dopaminemaxxing","Scheduled in "+delay+" ms");handler.postDelayed(tick,delay);}
    private void schedule(){
        nextDue=0;SharedPreferences p=getSharedPreferences("settings",0);double lo=2,hi=5;
        try{lo=Double.parseDouble(p.getString("v0","2"));hi=Double.parseDouble(p.getString("v1","5"));}catch(Exception ignored){}
        if(!Double.isFinite(lo)||!Double.isFinite(hi)||lo<0.1||hi<lo||hi>30){lo=2;hi=5;}
        long delay=(long)((lo+random.nextDouble()*(hi-lo))*60000L);
        if(SystemClock.elapsedRealtime()+delay<end)arm(delay);
    }
    private void fire(){
        nextDue=0;if(!active||SystemClock.elapsedRealtime()>=end||!manager.areNotificationsEnabled()){stopSelf();return;}
        SharedPreferences prefs=getSharedPreferences("settings",0);
        java.util.ArrayList<Integer> available=new java.util.ArrayList<>();for(int i=0;i<SERVICES.length;i++)if(prefs.getBoolean("s"+i,true))available.add(i);
        if(!available.isEmpty()){
            int service=available.get(random.nextInt(available.size()));int mode=prefs.getInt("mode",0);boolean turbo=mode==1||(mode==0&&random.nextBoolean());
            if(MainActivity.deliverInApp(service,turbo)){manager.cancel(OFFER_ID);lastResult="Kartu tampil di simulator";}
            else {
                Intent preview=new Intent(this,MainActivity.class).setAction(PREVIEW).putExtra("service",service).putExtra("turbo",turbo).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                Notification notification=builder("practice_cards").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("SIMULASI • Job card latihan")
                    .setContentText(SERVICES[service]+" • Ketuk untuk melihat contoh. Bukan order asli.").setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
                    .setOnlyAlertOnce(true).setContentIntent(PendingIntent.getActivity(this,2,preview,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE)).build();
                manager.notify(OFFER_ID,notification);boolean shown=overlay.show(SERVICES[service],turbo);lastResult=shown?"Overlay latihan tampil":"Notifikasi (overlay tidak tersedia)";
                if(!shown){PowerManager p=(PowerManager)getSystemService(POWER_SERVICE);KeyguardManager k=(KeyguardManager)getSystemService(KEYGUARD_SERVICE);if(p!=null&&p.isInteractive()&&k!=null&&!k.isKeyguardLocked())sound.play(false);}
            }
        }else lastResult="Tidak ada layanan aktif";
        android.util.Log.i("Dopaminemaxxing","Event: "+lastResult);testing=false;if(recurring)schedule();manager.notify(STATUS_ID,statusNotification());
    }
    @Override public void onDestroy(){active=false;nextDue=0;handler.removeCallbacksAndMessages(null);overlay.hide();sound.stop();manager.cancel(OFFER_ID);stopForeground(true);super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
