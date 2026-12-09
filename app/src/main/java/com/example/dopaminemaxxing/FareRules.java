package com.example.dopaminemaxxing;
import java.util.Random;
final class FareRules {
    static long pick(double min,double max,int service,Random random){
        if(service==1){min=Math.min(min,30000);max=Math.min(max,30000);}
        return Math.round(min+random.nextDouble()*(max-min));
    }
}
