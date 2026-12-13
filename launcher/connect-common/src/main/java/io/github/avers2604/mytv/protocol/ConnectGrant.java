package io.github.avers2604.mytv.protocol;

import java.nio.charset.StandardCharsets;
import java.security.*;
import java.util.Base64;
import java.util.Locale;

/** High-entropy, separate long-lived grant, used only inside a pinned TLS channel. */
public final class ConnectGrant {
    private ConnectGrant() {}
    public static String generate(SecureRandom random) {
        byte[] raw = new byte[32];
        random.nextBytes(raw);
        String value = Base64.getUrlEncoder().withoutPadding().encodeToString(raw);
        java.util.Arrays.fill(raw,(byte)0);
        return value;
    }
    public static String digest(String secret) {
        if (!ConnectWire.token(secret)) return null;
        try {
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(secret.getBytes(StandardCharsets.US_ASCII));
            StringBuilder out=new StringBuilder(64);
            for(byte b:hash)out.append(String.format(Locale.ROOT,"%02x",b&255));
            return out.toString();
        } catch(NoSuchAlgorithmException e){throw new IllegalStateException(e);}
    }
    public static boolean validDigest(String value) { return value!=null&&value.matches("[0-9a-f]{64}"); }
    public static boolean matches(String secret,String digest){
        String calculated=digest(secret);
        return calculated!=null&&validDigest(digest)&&MessageDigest.isEqual(
            calculated.getBytes(StandardCharsets.US_ASCII),digest.getBytes(StandardCharsets.US_ASCII));
    }
}
