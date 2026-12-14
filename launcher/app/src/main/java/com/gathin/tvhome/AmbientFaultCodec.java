package com.gathin.tvhome;

/** Strict, bounded format for the private fault journal; no arbitrary message fields. */
final class AmbientFaultCodec {
    static final int CAP=16,MAX=1024;
    static final class Event {
        final long timestampMs;
        final AmbientFaultHistory.Component component;
        final AmbientFaultHistory.Kind kind;
        Event(long timestampMs,AmbientFaultHistory.Component component,AmbientFaultHistory.Kind kind){
            this.timestampMs=timestampMs;this.component=component;this.kind=kind;
        }
    }
    private AmbientFaultCodec(){}
    static String encode(Event[] events){
        if(events==null||events.length>CAP)throw new IllegalArgumentException("fault history size");
        StringBuilder out=new StringBuilder("1\n");
        for(Event e:events){
            if(e==null||e.timestampMs<=0||e.component==null||e.kind==null)throw new IllegalArgumentException("fault event");
            out.append(e.timestampMs).append(',').append(e.component.name()).append(',').append(e.kind.name()).append('\n');
        }
        if(out.length()>MAX)throw new IllegalArgumentException("fault history size");
        return out.toString();
    }
    static Event[] decode(String text){
        if(text==null||text.length()>MAX||!text.startsWith("1\n")||!text.endsWith("\n"))return new Event[0];
        String[] lines=text.split("\n",-1);
        if(lines.length<2||lines.length>CAP+2)return new Event[0];
        Event[] out=new Event[lines.length-2];
        try{
            for(int i=0;i<out.length;i++){
                String[] fields=lines[i+1].split(",",-1);
                if(fields.length!=3||!fields[0].matches("[1-9][0-9]{0,18}"))return new Event[0];
                out[i]=new Event(Long.parseLong(fields[0]),AmbientFaultHistory.Component.valueOf(fields[1]),AmbientFaultHistory.Kind.valueOf(fields[2]));
            }
            return out;
        }catch(IllegalArgumentException invalid){return new Event[0];}
    }
}
