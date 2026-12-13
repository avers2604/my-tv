package io.github.avers2604.mytv.protocol;

import java.io.*;
import java.nio.charset.StandardCharsets;

/** Bounded ASCII frames on an already authenticated TLS connection. No arbitrary intents. */
public final class ConnectWire {
    public static final String GREETING = "MYTV-CONNECT-PROBE-1";
    public static final int MAX_LINE = 128;
    private ConnectWire() {}

    public static String read(InputStream input) throws IOException {
        StringBuilder text = new StringBuilder();
        for (;;) {
            int b = input.read();
            if (b == -1) {
                if (text.length() == 0) return null;
                throw new EOFException("Incomplete frame");
            }
            if (b == 10) return text.toString();
            if (b < 32 || b > 126 || text.length() >= MAX_LINE) throw new IOException("Invalid frame");
            text.append((char)b);
        }
    }

    public static void write(OutputStream output, String frame) throws IOException {
        if (frame == null || frame.length() > MAX_LINE || !frame.matches("[ -~]*"))
            throw new IOException("Invalid frame");
        output.write((frame + "\n").getBytes(StandardCharsets.US_ASCII));
        output.flush();
    }

    public static String pairingCode(String frame) {
        return frame != null && frame.matches("PAIR [0-9]{6}") ? frame.substring(5) : null;
    }
    public static boolean token(String value) {
        return value != null && value.matches("[A-Za-z0-9_-]{43}");
    }
    public static boolean volume(String action) {
        return "mytv:volume_up".equals(action) || "mytv:volume_down".equals(action) || "mytv:mute".equals(action);
    }
    public static final class Command {
        public final long sequence;
        public final String token, action;
        private Command(long sequence, String token, String action) {
            this.sequence = sequence; this.token = token; this.action = action;
        }
    }
    /** Separate opt-in service extension, never accepted by the legacy volume parser. */
    public static Command tricolorCommand(String frame) {
        if(frame==null||frame.length()>MAX_LINE)return null;
        String[] parts=frame.split(" ",-1);
        if(parts.length!=3||!"TRICOLOR".equals(parts[0])||!parts[1].matches("[1-9][0-9]{0,18}")||!token(parts[2]))return null;
        try{return new Command(Long.parseLong(parts[1]),parts[2],"mytv:tricolor");}
        catch(NumberFormatException invalid){return null;}
    }
    public static Command command(String frame) {
        if (frame == null || frame.length() > MAX_LINE) return null;
        String[] parts = frame.split(" ", -1);
        if (parts.length != 4 || !"CMD".equals(parts[0]) || !parts[1].matches("[1-9][0-9]{0,18}")
                || !token(parts[2]) || !volume(parts[3])) return null;
        try { return new Command(Long.parseLong(parts[1]), parts[2], parts[3]); }
        catch (NumberFormatException invalid) { return null; }
    }
}
