package com.example.dopaminemaxxing;

import android.Manifest;
import android.app.*;
import android.content.*;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.media.RingtoneManager;
import android.net.Uri;
import android.provider.Settings;
import android.text.TextUtils;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.text.*;

public class MainActivity extends Activity {
    private static final int NAVY=0xff191f2f,BODY=0xff262c42,GREEN=0xff00b94b,MUTED=0xffb8becd,WHITE=Color.WHITE;
    private final Handler handler=new Handler(Looper.getMainLooper());
    private final Random random=new Random();
    private final String[] names={"Bike Standard","Bike Hemat","GrabFood","GrabMart","GrabExpress Instant","GrabExpress Multi Instant","GrabExpress Same Day"};
    private final String[] labels={"Interval minimum (menit)","Interval maksimum (menit)","Argo minimum (Rp)","Argo maksimum (Rp)","Pickup minimum (km)","Pickup maksimum (km)","Drop-off minimum (km)","Drop-off maksimum (km)"};
    private final String[] defaults={"2","5","10000","50000","0.5","5","1","15"};
    private final EditText[] fields=new EditText[8];
    private final CheckBox[] checks=new CheckBox[7];
    private final double[] vals=new double[8];
    private final boolean[] enabled=new boolean[7];
    private Spinner mode;
    private SharedPreferences prefs;
    private TextView status, ringtoneTitle, overlayStatus;
    private PracticeSound sound;
    private static final int PICK_TONE=31;
    private int selectedMode, generation;
    private boolean cardVisible, launcherTest;
    private static MainActivity resumed;
    private int pendingTestSeconds=0;
    private EditText testSeconds;
    private final Handler statusHandler=new Handler(Looper.getMainLooper());
    private final Runnable statusTick=new Runnable(){public void run(){refreshStatus();statusHandler.postDelayed(this,250);}};
    static boolean deliverInApp(int service,boolean turbo){MainActivity a=resumed;if(a==null||a.isFinishing()||a.cardVisible||!a.hasWindowFocus())return false;a.load();a.show(turbo,service);return true;}
    @Override public void onCreate(Bundle state){super.onCreate(state);prefs=getSharedPreferences("settings",0);sound=new PracticeSound(this);getWindow().setStatusBarColor(NAVY);getWindow().setNavigationBarColor(NAVY);load();home();handleIntent(getIntent());}
    @Override protected void onNewIntent(Intent intent){super.onNewIntent(intent);setIntent(intent);handleIntent(intent);}
    private void handleIntent(Intent intent){if(intent!=null&&SimulationService.PREVIEW.equals(intent.getAction())){intent.setAction(null);if(SimulationService.active){boolean direct=intent.getBooleanExtra("launcher_test",false);if(SystemClock.elapsedRealtime()>intent.getLongExtra("expires",0))return;launcherTest=direct;if(direct){overridePendingTransition(0,0);SimulationService.lifecycle(this,"Launcher preview diterima Activity");}((NotificationManager)getSystemService(NOTIFICATION_SERVICE)).cancel(SimulationService.OFFER_ID);load();show(intent.getBooleanExtra("turbo",selectedMode==1||(selectedMode==0&&random.nextBoolean())),intent.getIntExtra("service",-1));}}}
    @Override protected void onResume(){super.onResume();SimulationService.lifecycle(this,"Activity onResume");resumed=this;refreshStatus();refreshOverlay();refreshTone();statusHandler.removeCallbacks(statusTick);statusHandler.post(statusTick);}
    @Override protected void onPause(){SimulationService.lifecycle(this,"Activity onPause");if(resumed==this)resumed=null;statusHandler.removeCallbacks(statusTick);super.onPause();}
    @Override protected void onStop(){super.onStop();SimulationService.lifecycle(this,"Activity onStop");sound.stop();launcherTest=false;if(cardVisible)home();}
    @Override protected void onDestroy(){handler.removeCallbacksAndMessages(null);statusHandler.removeCallbacksAndMessages(null);if(resumed==this)resumed=null;sound.stop();super.onDestroy();}
    @Override public void onBackPressed(){if(cardVisible)closeCard();else super.onBackPressed();}
    private int dp(float n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private LinearLayout col(int color){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.VERTICAL);l.setBackgroundColor(color);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(LinearLayout.HORIZONTAL);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private FrameLayout.LayoutParams fp(int w,int h,int g){return new FrameLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h),g);}
    private TextView text(String s,float size,int color,int weight){TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setTypeface(Typeface.create(weight==500?"sans-serif-medium":"sans-serif",weight>=700?Typeface.BOLD:Typeface.NORMAL));t.setIncludeFontPadding(false);return t;}
    private TextView add(LinearLayout l,String s,float size,int color,int weight){TextView t=text(s,size,color,weight);l.addView(t,lp(-1,-2));return t;}
    private void gap(LinearLayout l,int height){l.addView(new Space(this),lp(1,height));}
    private void padding(View v,int a,int b,int c,int d){v.setPadding(dp(a),dp(b),dp(c),dp(d));}
    private GradientDrawable shape(int color,int radius){GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;}
    private ImageView icon(int res){ImageView v=new ImageView(this);v.setImageResource(res);v.setScaleType(ImageView.ScaleType.FIT_CENTER);return v;}
    private void line(LinearLayout l){View v=new View(this);v.setBackgroundColor(0xff454d61);l.addView(v,lp(-1,1));}
    private void action(LinearLayout l,String s,Runnable a){Button b=new Button(this);b.setText(s);b.setAllCaps(false);l.addView(b,lp(-1,-2));b.setOnClickListener(v->a.run());}
    private void refreshStatus(){if(!cardVisible&&status!=null){long due=SimulationService.nextDue;String countdown=due>0?"\nEvent berikutnya: "+Math.max(0,(due-SystemClock.elapsedRealtime()+999)/1000)+" detik":"";status.setText((SimulationService.active?"Sesi aktif":"Sesi berhenti")+countdown+"\nTerakhir: "+SimulationService.lastResult);}}
    private void showDiagnostics(){
        String report=SimulationService.diagnosticReport(this);
        ScrollView scroll=new ScrollView(this);TextView body=text(report,13,WHITE,400);padding(body,16,10,16,10);body.setTextIsSelectable(true);scroll.addView(body);
        new AlertDialog.Builder(this).setTitle("Diagnostik timer v0.38").setView(scroll)
            .setNegativeButton("Tutup",null).setPositiveButton("Salin log",(d,w)->{
                android.content.ClipboardManager clipboard=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
                clipboard.setPrimaryClip(ClipData.newPlainText("Diagnostik timer",report));Toast.makeText(this,"Log disalin",Toast.LENGTH_SHORT).show();
            }).show();
    }
    private void closeCard(){boolean back=launcherTest;launcherTest=false;if(back){sound.stop();moveTaskToBack(true);overridePendingTransition(0,0);}home();}
    private void home(){sound.stop();generation++;handler.removeCallbacksAndMessages(null);cardVisible=false;
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);LinearLayout l=col(NAVY);padding(l,16,16,16,16);scroll.addView(l);setContentView(scroll);
        add(l,"Dopaminemaxxing",24,WHITE,700);gap(l,6);add(l,"v0.38 Hotfix • Simulator offline",14,MUTED,400);gap(l,10);add(l,"SIMULASI • BUKAN ORDER ASLI",14,0xffff8585,700);gap(l,6);add(l,"Gunakan hanya saat tidak berkendara. Preview otomatis hanya untuk countdown test di Home Android; aplikasi lain memakai notifikasi.",14,MUTED,400);gap(l,12);
        status=add(l,"",16,WHITE,500);refreshStatus();action(l,"Lihat / salin diagnostik",this::showDiagnostics);gap(l,8);
        add(l,"Countdown test (detik)",14,MUTED,500);
        LinearLayout testRow=row();l.addView(testRow,lp(-1,-2));testSeconds=new EditText(this);testSeconds.setSingleLine(true);testSeconds.setTextColor(WHITE);testSeconds.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);testSeconds.setText(prefs.getString("test_seconds","5"));testRow.addView(testSeconds,new LinearLayout.LayoutParams(0,-2,1));Button test=new Button(this);test.setAllCaps(false);test.setText("Mulai countdown");testRow.addView(test,lp(-2,-2));test.setOnClickListener(v->beginTest());
        add(l,"Test sekali jalan (1–120 detik), terpisah dari interval normal. Stop untuk membatalkan.",12,MUTED,400);gap(l,8);
        mode=new Spinner(this);ArrayAdapter<String> adapter=new ArrayAdapter<>(this,android.R.layout.simple_spinner_item,new String[]{"Random","Turbo","Sortir"});adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);mode.setAdapter(adapter);mode.setSelection(prefs.getInt("mode",0));l.addView(mode,lp(-1,48));
        for(int i=0;i<8;i++){gap(l,8);add(l,labels[i],14,MUTED,400);fields[i]=new EditText(this);fields[i].setTextColor(WHITE);fields[i].setSingleLine(true);fields[i].setInputType(android.text.InputType.TYPE_CLASS_NUMBER|(i<2||i>=4?android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL:0));String val=prefs.getString("v"+i,defaults[i]);if(i<2){try{if(Double.parseDouble(val)>30)val=defaults[i];}catch(Exception ignored){val=defaults[i];}}fields[i].setText(val);l.addView(fields[i],lp(-1,-2));}
        gap(l,10);add(l,"Jenis layanan",16,WHITE,700);for(int i=0;i<7;i++){checks[i]=new CheckBox(this);checks[i].setText(names[i]);checks[i].setTextColor(WHITE);checks[i].setChecked(prefs.getBoolean("s"+i,true));l.addView(checks[i],lp(-1,-2));}
        gap(l,16);add(l,"Ringtone simulasi",17,WHITE,700);
        CheckBox audio=new CheckBox(this);audio.setText("Aktifkan ringtone");audio.setTextColor(WHITE);audio.setChecked(prefs.getBoolean("ring_enabled",false));l.addView(audio,lp(-1,-2));audio.setOnCheckedChangeListener((b,on)->{prefs.edit().putBoolean("ring_enabled",on).apply();if(!on)sound.stop();});
        ringtoneTitle=add(l,"",14,MUTED,400);refreshTone();
        action(l,"Pilih ringtone Android",this::pickTone);action(l,"Test ringtone",()->{if(!sound.play(true))Toast.makeText(this,"Tidak ada suara (cek pilihan ringtone / mode senyap)",Toast.LENGTH_SHORT).show();});
        gap(l,16);add(l,"Overlay latihan (terbatas)",17,WHITE,700);
        CheckBox overlay=new CheckBox(this);overlay.setText("Aktifkan overlay latihan");overlay.setTextColor(WHITE);overlay.setChecked(prefs.getBoolean("overlay_enabled",false));l.addView(overlay,lp(-1,-2));overlay.setOnCheckedChangeListener((b,on)->prefs.edit().putBoolean("overlay_enabled",on).apply());
        overlayStatus=add(l,"",13,MUTED,400);refreshOverlay();
        action(l,"Izin tampil di atas aplikasi lain",()->openSetting(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,Uri.parse("package:"+getPackageName()))));
        action(l,"Izin akses penggunaan (cek aplikasi aktif)",()->openSetting(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        add(l,"Countdown test dapat membuka kartu SIMULASI langsung dari Home Android. Sesi reguler dan aplikasi lain memakai notifikasi. Akses penggunaan diperiksa lokal, tidak disimpan atau dikirim. Tanpa izin, notifikasi biasa tetap berfungsi.",13,MUTED,400);
        action(l,"Simpan pengaturan",()->{if(save())Toast.makeText(this,"Tersimpan",Toast.LENGTH_SHORT).show();});
        action(l,"Start sesi (30 menit)",()->{if(save())new AlertDialog.Builder(this).setTitle("Mulai sesi simulasi?").setMessage("Pastikan sedang tidak berkendara. Sesi latihan dapat dihentikan kapan saja melalui notifikasi.").setNegativeButton("Batal",null).setPositiveButton("Mulai",(d,w)->{pendingTestSeconds=0;startSession();}).show();});
        action(l,"Stop",()->{stopService(new Intent(this,SimulationService.class));status.setText("Sesi berhenti");});
        action(l,"Test Turbo",()->{if(save())show(true);});action(l,"Test Sortir",()->{if(save())show(false);});
    }
    private void openSetting(Intent intent){try{startActivity(intent);}catch(RuntimeException ex){Toast.makeText(this,"Menu izin tidak tersedia pada perangkat ini",Toast.LENGTH_LONG).show();}}
    private void refreshOverlay(){if(overlayStatus!=null)overlayStatus.setText("Tampil di atas aplikasi lain: "+(Settings.canDrawOverlays(this)?"diizinkan":"belum diizinkan")+"\nAkses penggunaan: "+(PracticeOverlay.hasUsage(this)?"diizinkan":"belum diizinkan"));}
    private void refreshTone(){if(ringtoneTitle!=null)ringtoneTitle.setText("Nada: "+sound.title());}
    private void pickTone(){sound.stop();Intent i=new Intent(RingtoneManager.ACTION_RINGTONE_PICKER);i.putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE,RingtoneManager.TYPE_RINGTONE|RingtoneManager.TYPE_NOTIFICATION);i.putExtra(RingtoneManager.EXTRA_RINGTONE_TITLE,"Pilih ringtone simulasi");i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT,true);i.putExtra(RingtoneManager.EXTRA_RINGTONE_DEFAULT_URI,Settings.System.DEFAULT_NOTIFICATION_URI);i.putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT,true);i.putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI,sound.uri());try{startActivityForResult(i,PICK_TONE);}catch(ActivityNotFoundException e){Toast.makeText(this,"Ringtone picker tidak tersedia",Toast.LENGTH_LONG).show();}}
    @Override protected void onActivityResult(int req,int result,Intent data){super.onActivityResult(req,result,data);if(req==PICK_TONE&&result==RESULT_OK&&data!=null){Uri chosen=data.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI);prefs.edit().putString("ring_uri",chosen==null?"":chosen.toString()).apply();refreshTone();}}
    private void load(){for(int i=0;i<8;i++){try{vals[i]=Double.parseDouble(prefs.getString("v"+i,defaults[i]));}catch(Exception e){vals[i]=Double.parseDouble(defaults[i]);}}for(int i=0;i<7;i++)enabled[i]=prefs.getBoolean("s"+i,true);selectedMode=prefs.getInt("mode",0);}
    private boolean save(){try{double[] tmp=new double[8];boolean[] en=new boolean[7];for(int i=0;i<8;i++){tmp[i]=Double.parseDouble(fields[i].getText().toString());if(!Double.isFinite(tmp[i])||tmp[i]<0||tmp[i]>(i<2?30:i<4?1000000:200))throw new Exception();}for(int i=0;i<8;i+=2)if(tmp[i]>tmp[i+1])throw new Exception();if(tmp[0]<0.1)throw new Exception();boolean any=false;for(int i=0;i<7;i++){en[i]=checks[i].isChecked();any|=en[i];}if(!any)throw new Exception();selectedMode=mode.getSelectedItemPosition();SharedPreferences.Editor e=prefs.edit().putInt("mode",selectedMode);for(int i=0;i<8;i++)e.putString("v"+i,fields[i].getText().toString());for(int i=0;i<7;i++)e.putBoolean("s"+i,en[i]);e.apply();System.arraycopy(tmp,0,vals,0,8);System.arraycopy(en,0,enabled,0,7);return true;}catch(Exception e){Toast.makeText(this,"Periksa rentang (interval 0,1–30 menit) dan pilih minimal satu layanan",Toast.LENGTH_LONG).show();return false;}}
    private void beginTest(){if(!save())return;int secs;try{secs=Integer.parseInt(testSeconds.getText().toString());if(secs<1||secs>120)throw new Exception();}catch(Exception e){Toast.makeText(this,"Masukkan 1–120 detik",Toast.LENGTH_SHORT).show();return;}prefs.edit().putString("test_seconds",String.valueOf(secs)).apply();new AlertDialog.Builder(this).setTitle("Mulai countdown test?").setMessage("Uji hanya saat tidak berkendara. Kartu penuh otomatis di simulator atau pada Home Android jika izin preview diaktifkan. Aplikasi lain memakai notifikasi.").setNegativeButton("Batal",null).setPositiveButton("Mulai",(d,w)->{pendingTestSeconds=secs;startSession();}).show();}
    private void startSession(){if(Build.VERSION.SDK_INT>=33&&checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)!=PackageManager.PERMISSION_GRANTED){requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},22);return;}NotificationManager n=(NotificationManager)getSystemService(NOTIFICATION_SERVICE);if(!n.areNotificationsEnabled()){Toast.makeText(this,"Aktifkan notifikasi aplikasi untuk memulai sesi",Toast.LENGTH_LONG).show();return;}int secs=pendingTestSeconds;pendingTestSeconds=0;Intent i=new Intent(this,SimulationService.class).setAction(secs>0?SimulationService.TEST:SimulationService.START).putExtra("seconds",secs);try{if(Build.VERSION.SDK_INT>=26)startForegroundService(i);else startService(i);status.setText("Sesi aktif • maksimal 30 menit");}catch(RuntimeException e){Toast.makeText(this,"Sesi gagal dimulai: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}}
    @Override public void onRequestPermissionsResult(int request,String[] permissions,int[] result){super.onRequestPermissionsResult(request,permissions,result);if(request==22&&result.length>0&&result[0]==PackageManager.PERMISSION_GRANTED)startSession();else if(request==22){pendingTestSeconds=0;Toast.makeText(this,"Test kartu tetap bisa digunakan tanpa notifikasi",Toast.LENGTH_LONG).show();}}
    private double pick(int i){return vals[i]+random.nextDouble()*(vals[i+1]-vals[i]);}
    private String eta(){return new SimpleDateFormat("hh:mm a",Locale.US).format(new Date(System.currentTimeMillis()+(15+random.nextInt(46))*60000L));}
    private TextView warning(){TextView t=text("SIMULASI • BUKAN ORDER ASLI",13,0xffff8585,700);padding(t,14,10,14,8);return t;}
    private void show(boolean turbo){show(turbo,-1);}
    private void show(boolean turbo,int requestedService){sound.stop();handler.removeCallbacksAndMessages(null);int token=++generation;cardVisible=true;ArrayList<Integer> available=new ArrayList<>();for(int i=0;i<7;i++)if(enabled[i])available.add(i);if(available.isEmpty()){home();return;}int s=available.contains(requestedService)?requestedService:available.get(random.nextInt(available.size()));String time=eta();if(turbo)showTurbo(s,time);else showSortir(s,time,token);sound.play(false);}
    private void showTurbo(int s,String time){
        LinearLayout page=col(0xff202329);page.addView(warning(),lp(-1,-2));
        FrameLayout center=new FrameLayout(this);page.addView(center,new LinearLayout.LayoutParams(-1,0,1));padding(center,8,6,8,6);
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);FrameLayout.LayoutParams sp=fp(-1,-2,Gravity.CENTER);center.addView(scroll,sp);
        LinearLayout dialog=col(0xfff4f4f4);scroll.addView(dialog);TextView header=add(dialog,names[s],21,WHITE,400);header.setGravity(Gravity.CENTER);header.setBackgroundColor(0xff555d6b);padding(header,8,12,8,12);
        TextView msg=add(dialog,"Orderan Turbo sudah diterima otomatis!",21,Color.BLACK,400);msg.setGravity(Gravity.CENTER);padding(msg,16,18,16,16);
        ImageView tick=icon(R.drawable.ic_turbo_check);LinearLayout.LayoutParams ip=lp(120,120);ip.gravity=Gravity.CENTER_HORIZONTAL;dialog.addView(tick,ip);gap(dialog,18);
        TextView sub=add(dialog,s<2?"Penumpang Anda sedang menunggu.":s<4?"Estimasi pengantaran tiba pada":"Yuk, mulai!",18,Color.BLACK,400);sub.setGravity(Gravity.CENTER);padding(sub,12,0,12,0);
        if(s>=2&&s<4){gap(dialog,5);TextView eta=add(dialog,time,22,Color.BLACK,700);eta.setGravity(Gravity.CENTER);}gap(dialog,24);
        TextView tap=add(page,"Tekan di mana saja untuk melanjutkan.",18,WHITE,400);tap.setGravity(Gravity.CENTER);padding(tap,8,10,8,16);
        page.setOnClickListener(v->closeCard());center.setOnClickListener(v->closeCard());dialog.setOnClickListener(v->closeCard());tap.setOnClickListener(v->closeCard());setContentView(page);
    }
    private TextView badge(String value,int bg,int fg){TextView t=text(value,12,fg,500);padding(t,5,4,5,4);t.setBackground(shape(bg,2));return t;}
    private void showSortir(int s,String time,int token){
        LinearLayout page=col(BODY);setContentView(page);ScrollView scroll=new ScrollView(this);scroll.setFillViewport(false);page.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));LinearLayout contents=col(BODY);scroll.addView(contents);
        FrameLayout head=new FrameLayout(this);head.setBackgroundColor(NAVY);contents.addView(head,lp(-1,-2));LinearLayout amount=col(Color.TRANSPARENT);padding(amount,34,40,18,30);head.addView(amount,fp(-1,-2,Gravity.TOP));
        TextView flag=warning();head.addView(flag,fp(-2,-2,Gravity.TOP|Gravity.LEFT));ImageView close=icon(R.drawable.ic_close);close.setContentDescription("Tutup simulasi");FrameLayout.LayoutParams cp=fp(28,28,Gravity.TOP|Gravity.RIGHT);cp.topMargin=dp(12);cp.rightMargin=dp(16);head.addView(close,cp);close.setOnClickListener(v->closeCard());
        long fare=FareRules.pick(vals[2],vals[3],s,random);add(amount,"Rp",12,MUTED,400);gap(amount,2);add(amount,String.format(new Locale("id","ID"),"%,d",fare),30,WHITE,400);gap(amount,2);add(amount,"Pendapatan bersih",14,WHITE,700);gap(amount,18);
        LinearLayout tags=row();amount.addView(tags,lp(-1,-2));boolean cash=random.nextBoolean();tags.addView(badge(cash?"Tunai":"Nontunai",cash?0xff356e50:0xff0865a9,WHITE),lp(-2,-2));if(random.nextBoolean()){Space space=new Space(this);tags.addView(space,lp(6,1));tags.addView(badge("Promosi",0xffffcf49,0xff262020),lp(-2,-2));}tags.addView(new Space(this),new LinearLayout.LayoutParams(0,1,1));tags.addView(text(String.valueOf(Math.min(70,Math.round(fare/1500.0))),17,WHITE,500),lp(-2,-2));ImageView gem=icon(R.drawable.ic_gem);LinearLayout.LayoutParams gp=lp(19,19);gp.leftMargin=dp(4);tags.addView(gem,gp);
        LinearLayout info=col(BODY);padding(info,14,14,14,14);contents.addView(info,lp(-1,-2));LinearLayout service=row();info.addView(service,lp(-1,-2));int serviceIcon=s<2?R.drawable.ic_bike:s==2?R.drawable.ic_food:s==3?R.drawable.ic_mart:R.drawable.ic_express;service.addView(icon(serviceIcon),lp(23,23));Space sp=new Space(this);service.addView(sp,lp(8,1));TextView serviceName=text(names[s],17,WHITE,700);serviceName.setMaxLines(2);service.addView(serviceName,new LinearLayout.LayoutParams(0,-2,1));if(random.nextBoolean()){service.addView(icon(R.drawable.ic_choice),lp(23,23));TextView choice=text("Pilihan",12,0xff31c589,400);padding(choice,5,0,0,0);service.addView(choice,lp(-2,-2));}gap(info,13);line(info);gap(info,13);
        LinearLayout er=row();info.addView(er,lp(-1,-2));TextView est=text(s<2?"Estimasi perjalanan tiba pada":"Estimasi pengantaran tiba pada",12,MUTED,400);er.addView(est,new LinearLayout.LayoutParams(0,-2,1));TextView et=text(time,15,WHITE,700);padding(et,5,0,0,0);er.addView(et,lp(-2,-2));gap(info,13);line(info);gap(info,12);
        String[] places={"Toko Sinar Pagi","Kedai Melati","Gedung Cendana","Apartemen Angkasa","Pasar Bintang","Ruko Pelangi"};String[] streets={"Jl. Contoh Melati","Jl. Simulasi Cendana","Jl. Contoh Angkasa","Jl. Simulasi Pelangi"};int x=random.nextInt(places.length),y=(x+1+random.nextInt(places.length-1))%places.length;
        LinearLayout route=row();route.setGravity(Gravity.TOP);info.addView(route,lp(-1,-2));LinearLayout points=col(Color.TRANSPARENT);route.addView(points,lp(22,-1));LinearLayout entries=col(Color.TRANSPARENT);route.addView(entries,new LinearLayout.LayoutParams(0,-2,1));
        LinearLayout first=place(entries,places[x],streets[random.nextInt(streets.length)]+" No. "+(1+random.nextInt(90))+", Tangerang (fiktif)",pick(4));gap(entries,10);LinearLayout second=place(entries,places[y],streets[random.nextInt(streets.length)]+" No. "+(1+random.nextInt(90))+", Jakarta (fiktif)",pick(6));
        View rail=new View(this){@Override protected void onDraw(android.graphics.Canvas c){super.onDraw(c);android.graphics.Paint p=new android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG);float cx=dp(7),top=dp(9),bottom=first.getHeight()+dp(10)+top;p.setColor(0xff747e92);p.setStrokeWidth(dp(1));c.drawLine(cx,top,cx,bottom,p);p.setColor(0xff10c47b);c.drawCircle(cx,top,dp(7),p);p.setColor(0xfff05259);c.drawCircle(cx,bottom,dp(7),p);p.setColor(WHITE);c.drawCircle(cx,top,dp(2),p);c.drawCircle(cx,bottom,dp(2),p);}};points.addView(rail,new LinearLayout.LayoutParams(-1,0,1));entries.post(()->rail.invalidate());
        FrameLayout button=new FrameLayout(this);button.setBackground(shape(GREEN,3));LinearLayout.LayoutParams bp=lp(-1,52);bp.setMargins(dp(14),dp(10),dp(14),dp(20));page.addView(button,bp);TextView accept=text("Terima",17,WHITE,700);button.addView(accept,fp(-2,-2,Gravity.CENTER));TextView count=text("",16,WHITE,700);count.setGravity(Gravity.CENTER);count.setBackground(shape(0xff008e3a,30));FrameLayout.LayoutParams c=fp(38,38,Gravity.RIGHT|Gravity.CENTER_VERTICAL);c.rightMargin=dp(8);button.addView(count,c);button.setContentDescription("Terima simulasi");button.setOnClickListener(v->closeCard());
        int seconds=s<2?10:s<4?30:60;long end=SystemClock.elapsedRealtime()+seconds*1000L;Runnable timer=new Runnable(){public void run(){if(token!=generation)return;long left=(end-SystemClock.elapsedRealtime()+999)/1000;if(left<=0){closeCard();return;}count.setText(String.valueOf(left));handler.postDelayed(this,200);}};timer.run();
    }
    private LinearLayout place(LinearLayout parent,String name,String address,double km){LinearLayout l=col(Color.TRANSPARENT);parent.addView(l,lp(-1,-2));LinearLayout r=row();l.addView(r,lp(-1,-2));TextView title=text(name,17,WHITE,700);title.setSingleLine(true);title.setEllipsize(TextUtils.TruncateAt.END);r.addView(title,new LinearLayout.LayoutParams(0,-2,1));TextView dist=text(String.format(Locale.US,"%.2f km",km),12,MUTED,400);padding(dist,6,0,0,0);r.addView(dist,lp(-2,-2));gap(l,3);TextView addressView=add(l,address,13,WHITE,400);addressView.setMaxLines(3);addressView.setEllipsize(TextUtils.TruncateAt.END);return l;}
}
