package com.example.dopaminemaxxing;

import android.app.*;
import android.content.*;
import android.os.*;
import java.util.Random;

/** User-started bounded practice. Full cards open in the simulator or during a user-started launcher countdown test. */
public class SimulationService extends Service {
    static final String START="com.example.dopaminemaxxing.START", STOP="com.example.dopaminemaxxing.STOP", TEST="com.example.dopaminemaxxing.TEST", PREVIEW="com.example.dopaminemaxxing.PREVIEW";
    static final int STATUS_ID=101, OFFER_ID=102;
    static boolean active=false;
    static long nextDue=0;
    static String lastResult="Belum ada event";
    private static final TimingTrace trace=new TimingTrace();
    private static WorkerTiming workerTrace;
    private static String timingReport(){return trace.report()+"\n\n"+(workerTrace==null?"Worker: belum dijadwalkan":workerTrace.report());}
    private static final String TRACE_PREF="timing_diagnostics";
    private static void checkpoint(Context c){
        if(trace.started())c.getSharedPreferences(TRACE_PREF,0).edit().putString("report",timingReport()).putInt("pid",android.os.Process.myPid()).apply();
    }
    static void lifecycle(Context c,String event){
        if(!trace.started()||!active)return;
        trace.event(event,SystemClock.elapsedRealtime(),SystemClock.uptimeMillis());checkpoint(c);
        android.util.Log.i("Dopaminemaxxing",event);
    }
    static String diagnosticReport(Context c){
        if(trace.started())return "PID: "+android.os.Process.myPid()+"\n"+timingReport();
        SharedPreferences p=c.getSharedPreferences(TRACE_PREF,0);
        String saved=p.getString("report","");
        if(saved.isEmpty())return "Belum ada pengujian. Mulai countdown terlebih dahulu.";
        return "Catatan tersimpan dari proses sebelumnya (PID "+p.getInt("pid",-1)+"); PID sekarang "+android.os.Process.myPid()+". Data mungkin berhenti sebelum proses selesai.\n\n"+saved;
    }
    private final Handler handler=new Handler(Looper.getMainLooper());
    private HandlerThread timerThread;
    private Handler worker;
    // State and UI delivery remain on the main looper; only timing runs on the worker.
    private volatile long timerGeneration;
    private void cancelWorker(){timerGeneration++;if(worker!=null)worker.removeCallbacksAndMessages(null);}
    private void armWorker(long deadline){
        cancelWorker();
        final long generation=timerGeneration;
        final WorkerTiming metrics=new WorkerTiming(deadline,SystemClock.elapsedRealtime(),SystemClock.uptimeMillis());
        workerTrace=metrics;
        worker.post(new Runnable(){public void run(){
            if(generation!=timerGeneration)return;
            long now=SystemClock.elapsedRealtime();
            metrics.beat(now,SystemClock.uptimeMillis());
            if(now>=deadline){
                metrics.dispatched(now);
                handler.post(()->{if(generation==timerGeneration&&nextDue==deadline){lifecycle(SimulationService.this,"Worker dispatch delay: "+(SystemClock.elapsedRealtime()-now)+" ms");fire("HandlerThread");}});
            }else if(generation==timerGeneration)worker.postDelayed(this,Math.min(1000L,Math.max(1L,deadline-now)));
        }});
    }
    private final Random random=new Random();
    private NotificationManager manager;
    private AlarmManager alarms;
    private AlarmManager.OnAlarmListener alarm;
    private final Runnable statusTick=new Runnable(){public void run(){if(!active)return;if(trace.beat(SystemClock.elapsedRealtime(),SystemClock.uptimeMillis()))checkpoint(SimulationService.this);manager.notify(STATUS_ID,statusNotification());if(nextDue>0)handler.postDelayed(this,1000);}};
    private PracticeOverlay overlay;
    private static final String[] SERVICES={"Bike Standard","Bike Hemat","GrabFood","GrabMart","GrabExpress Instant","GrabExpress Multi Instant","GrabExpress Same Day"};
    private long end;
    private boolean recurring, testing;
    private final Runnable finish=()->stopSelf();
    
    @Override public void onCreate(){super.onCreate();timerThread=new HandlerThread("practice-timer");timerThread.start();worker=new Handler(timerThread.getLooper());overlay=new PracticeOverlay(this);manager=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);alarms=(AlarmManager)getSystemService(ALARM_SERVICE);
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
            .setContentText(nextDue>0?(testing?"Countdown test: ":"Simulasi berikutnya: ")+Math.max(0,(nextDue-SystemClock.elapsedRealtime()+999)/1000)+" detik":"Sesi latihan • "+lastResult).setOngoing(true).setContentIntent(openPi)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel,"Stop",stopPi);
        b.setShowWhen(false).setOnlyAlertOnce(true);
        return b.build();
    }
    @Override public int onStartCommand(Intent intent,int flags,int id){
        if(intent==null||STOP.equals(intent.getAction())){stopSelf();return START_NOT_STICKY;}
        String action=intent.getAction();if(!START.equals(action)&&!TEST.equals(action)){stopSelf();return START_NOT_STICKY;}
        boolean wasRecurring=active&&recurring&&SystemClock.elapsedRealtime()<end;
        cancelAlarm();cancelWorker();handler.removeCallbacksAndMessages(null);manager.cancel(OFFER_ID);nextDue=0;workerTrace=null;
        active=true;testing=TEST.equals(action);recurring=!testing||wasRecurring;
        int secs=Math.max(1,Math.min(120,intent.getIntExtra("seconds",5)));
        long now=SystemClock.elapsedRealtime();
        lastResult=testing?"Countdown test baru • "+secs+" detik":"Sesi reguler baru";
        trace.begin(testing?"Test "+secs+" detik":"Reguler",now,SystemClock.uptimeMillis());
        lifecycle(this,"onStartCommand • PID "+android.os.Process.myPid());
        if(!testing)end=now+30*60*1000L;
        else if(!wasRecurring)end=now+(secs+60)*1000L;
        if(testing&&now+secs*1000L>=end){recurring=false;end=now+(secs+60)*1000L;}
        Notification status=statusNotification();
        if(Build.VERSION.SDK_INT>=34)startForeground(STATUS_ID,status,android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);else startForeground(STATUS_ID,status);
        lifecycle(this,"startForeground berhasil");
        if(testing)arm(secs*1000L);else schedule();
        manager.notify(STATUS_ID,statusNotification());
        handler.postDelayed(finish,Math.max(1,end-SystemClock.elapsedRealtime()));return START_NOT_STICKY;
    }
    private void cancelAlarm(){if(alarms!=null&&alarm!=null){alarms.cancel(alarm);alarm=null;}}
    private void arm(long delay){
        cancelAlarm();cancelWorker();handler.removeCallbacks(statusTick);
        nextDue=SystemClock.elapsedRealtime()+delay;final long deadline=nextDue;
        trace.arm(deadline,SystemClock.elapsedRealtime(),SystemClock.uptimeMillis());checkpoint(this);
        android.util.Log.i("Dopaminemaxxing","Scheduled in "+delay+" ms");
        armWorker(deadline);
        // Non-wakeup, process-bound alarm; never wakes the phone or restarts a stopped session.
        if(Build.VERSION.SDK_INT>=24&&alarms!=null){
            alarm=()->{if(nextDue==deadline)fire("AlarmManager");};
            try{alarms.setExact(AlarmManager.ELAPSED_REALTIME,deadline,"practice-test",alarm,handler);}
            catch(RuntimeException ex){alarm=null;lifecycle(this,"AlarmManager gagal: "+ex.getClass().getSimpleName());android.util.Log.w("Dopaminemaxxing","Alarm unavailable; worker fallback",ex);}
        }
        handler.post(statusTick);
    }
    private void schedule(){
        nextDue=0;SharedPreferences p=getSharedPreferences("settings",0);double lo=2,hi=5;
        try{lo=Double.parseDouble(p.getString("v0","2"));hi=Double.parseDouble(p.getString("v1","5"));}catch(Exception ignored){}
        if(!Double.isFinite(lo)||!Double.isFinite(hi)||lo<0.1||hi<lo||hi>30){lo=2;hi=5;}
        long delay=(long)((lo+random.nextDouble()*(hi-lo))*60000L);
        if(SystemClock.elapsedRealtime()+delay<end)arm(delay);
    }
    private void fire(String source){
        long now=SystemClock.elapsedRealtime();
        if(!active||nextDue==0||now<nextDue)return;
        trace.fired(source,nextDue,now,SystemClock.uptimeMillis());
        long late=now-nextDue;nextDue=0;cancelAlarm();cancelWorker();handler.removeCallbacks(statusTick);
        if(now>=end||!manager.areNotificationsEnabled()){lifecycle(this,"Event dibatalkan: sesi habis atau notifikasi nonaktif");stopSelf();return;}
        if(late>10000){lastResult="Event dilewati • terlambat "+(late/1000)+" detik";android.util.Log.w("Dopaminemaxxing",lastResult);lifecycle(this,lastResult);testing=false;if(recurring)schedule();manager.notify(STATUS_ID,statusNotification());return;}
        android.util.Log.i("Dopaminemaxxing","Callback late ms="+late);
        SharedPreferences prefs=getSharedPreferences("settings",0);
        java.util.ArrayList<Integer> available=new java.util.ArrayList<>();for(int i=0;i<SERVICES.length;i++)if(prefs.getBoolean("s"+i,true))available.add(i);
        if(!available.isEmpty()){
            int service=available.get(random.nextInt(available.size()));int mode=prefs.getInt("mode",0);boolean turbo=mode==1||(mode==0&&random.nextBoolean());
            if(MainActivity.deliverInApp(service,turbo)){manager.cancel(OFFER_ID);lastResult="Kartu tampil di simulator";}
            else {
                Intent preview=new Intent(this,MainActivity.class).setAction(PREVIEW).putExtra("service",service).putExtra("turbo",turbo).putExtra("expires",now+60000L).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP|Intent.FLAG_ACTIVITY_SINGLE_TOP);
                Notification.Builder cardBuilder=builder("practice_cards").setSmallIcon(android.R.drawable.ic_dialog_info).setContentTitle("SIMULASI • Job card latihan")
                    .setContentText(SERVICES[service]+" • Ketuk untuk melihat contoh. Bukan order asli.").setVisibility(Notification.VISIBILITY_PRIVATE).setAutoCancel(true)
                    .setOnlyAlertOnce(true).setContentIntent(PendingIntent.getActivity(this,2,preview,PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_IMMUTABLE));
                if(Build.VERSION.SDK_INT>=26)cardBuilder.setTimeoutAfter(60000L);
                manager.notify(OFFER_ID,cardBuilder.build());
                boolean requested=false;
                // Only explicit one-shot stationary tests on the recognized launcher.
                // No spontaneous full-screen cards over other apps or in recurring sessions.
                boolean eligible=testing&&late<=3000;boolean allowed=eligible&&overlay.allowed();
                lifecycle(this,"Preview: eligible="+eligible+", launcher allowed="+allowed);
                if(allowed){
                    try{startActivity(new Intent(preview).putExtra("launcher_test",true).putExtra("expires",now+10000L).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_NO_ANIMATION));requested=true;}
                    catch(RuntimeException ex){android.util.Log.w("Dopaminemaxxing","Preview launch unavailable",ex);}
                }
                lastResult=requested?"Preview launcher diminta • notifikasi cadangan":"Notifikasi simulasi tersedia";
                // Activity itself plays the tone if the test opens; no background audio.

            }
        }else lastResult="Tidak ada layanan aktif";
        android.util.Log.i("Dopaminemaxxing","Event: "+lastResult);lifecycle(this,lastResult);testing=false;if(recurring)schedule();manager.notify(STATUS_ID,statusNotification());
    }
    @Override public void onDestroy(){lifecycle(this,"Service onDestroy");active=false;nextDue=0;cancelAlarm();cancelWorker();handler.removeCallbacksAndMessages(null);if(timerThread!=null)timerThread.quitSafely();manager.cancel(OFFER_ID);stopForeground(true);super.onDestroy();}
    @Override public IBinder onBind(Intent intent){return null;}
}
