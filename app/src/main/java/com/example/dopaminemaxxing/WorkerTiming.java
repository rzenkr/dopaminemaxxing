package com.example.dopaminemaxxing;

/** Independent worker heartbeat, accessed by both loopers. All times monotonic. */
final class WorkerTiming {
    private final long deadline, startE, startU;
    private long lastE,lastU,maxGap,maxUptimeGap,dispatch=-1;
    private int count;
    WorkerTiming(long d,long e,long u){deadline=d;startE=e;startU=u;lastE=e;lastU=u;}
    synchronized void beat(long e,long u){
        maxGap=Math.max(maxGap,e-lastE);maxUptimeGap=Math.max(maxUptimeGap,u-lastU);
        lastE=e;lastU=u;count++;
    }
    synchronized void dispatched(long e){dispatch=e;}
    synchronized String report(){
        return "Worker HandlerThread (deadline ini)\nJumlah heartbeat: "+count
            +"\nHeartbeat terakhir: +"+(lastE-startE)+" ms (uptime +"+(lastU-startU)+" ms)"
            +"\nJeda worker maksimum: "+maxGap+" ms (uptime maksimum "+maxUptimeGap+" ms)"
            +"\nDeadline worker: +"+(deadline-startE)+" ms"
            +"\nDispatch worker: "+(dispatch<0?"belum tercatat":"+"+(dispatch-startE)+" ms | telat "+Math.max(0,dispatch-deadline)+" ms");
    }
}
