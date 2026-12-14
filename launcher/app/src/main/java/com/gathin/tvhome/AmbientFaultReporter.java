package com.gathin.tvhome;
final class AmbientFaultReporter {
    private AmbientFaultReporter(){}
    static void report(AmbientFaultHistory.Component component,Throwable failure){
        try{AmbientFaultHistory.LOCAL.record(android.os.SystemClock.elapsedRealtime(),component,
            failure instanceof OutOfMemoryError?AmbientFaultHistory.Kind.MEMORY:
            failure==null?AmbientFaultHistory.Kind.RECOVERY:AmbientFaultHistory.Kind.RUNTIME);}
        catch(RuntimeException|OutOfMemoryError ignored){}
    }
}
