package com.example.dopaminemaxxing;

import java.util.ArrayDeque;
import java.util.Locale;

/** Local, bounded timing diagnostics. All relative times are monotonic milliseconds. */
final class TimingTrace {
    private final ArrayDeque<String> events=new ArrayDeque<>();
    private long startE,startU,due,lastE,lastU,maxGap;
    private boolean started;
    private int beats;
    private String kind="", actual="Belum dipicu";
    void begin(String kind,long e,long u){
        this.kind=kind;startE=e;startU=u;due=0;lastE=e;lastU=u;maxGap=0;beats=0;started=true;
        actual="Belum dipicu";events.clear();event("Sesi baru: "+kind,e,u);
    }
    boolean started(){return started;}
    void event(String s,long e,long u){
        if(!started)return;
        if(events.size()==36)events.removeFirst();
        events.addLast(String.format(Locale.US,"+%.3fs [uptime +%.3fs] %s",(e-startE)/1000.0,(u-startU)/1000.0,s));
    }
    void arm(long d,long e,long u){due=d;event("Deadline +"+(d-startE)+" ms",e,u);}
    boolean beat(long e,long u){
        if(!started)return false;
        long gap=e-lastE,ugap=u-lastU;maxGap=Math.max(maxGap,gap);beats++;
        boolean unusual=gap>2500;
        if(unusual)event("Jeda heartbeat: elapsed="+gap+" ms; uptime="+ugap+" ms",e,u);
        lastE=e;lastU=u;
        return unusual||beats%5==0;
    }
    void fired(String source,long deadline,long e,long u){
        actual=source+" | target +"+(deadline-startE)+" ms | aktual +"+(e-startE)+" ms | telat "+Math.max(0,e-deadline)+" ms";
        event("Callback: "+actual,e,u);
        event("Sejak heartbeat terakhir: elapsed="+(e-lastE)+" ms; uptime="+(u-lastU)+" ms",e,u);
    }
    String report(){
        if(!started)return "Belum ada pengujian.";
        StringBuilder b=new StringBuilder("Mode: ").append(kind)
            .append("\nMulai elapsed: ").append(startE).append(" ms")
            .append("\nMulai uptime: ").append(startU).append(" ms")
            .append("\nDeadline terakhir: ").append(due==0?"belum ada":"+"+(due-startE)+" ms")
            .append("\nHeartbeat terakhir: +").append(lastE-startE).append(" ms (uptime +").append(lastU-startU).append(" ms)")
            .append("\nJumlah heartbeat: ").append(beats)
            .append("\nJeda heartbeat maksimum: ").append(maxGap).append(" ms")
            .append("\nCallback terakhir: ").append(actual).append("\n\nRiwayat:\n");
        for(String s:events)b.append(s).append('\n');
        return b.toString();
    }
}
